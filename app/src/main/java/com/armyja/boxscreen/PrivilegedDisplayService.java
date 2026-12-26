package com.armyja.boxscreen;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.ContextWrapper;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.hardware.display.VirtualDisplayConfig;
import android.hardware.input.InputManager;
import android.media.AudioManager;
import android.view.InputDevice;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.SystemClock;
import android.util.Log;
import android.view.Display;
import android.view.InputEvent;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.WindowManager;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Executor;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.io.ByteArrayOutputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.IOException;

/** Runs inside Shizuku's shell-UID UserService process. */
public final class PrivilegedDisplayService extends IDisplayService.Stub {
    private static final int IME_POLICY_RETRY_ATTEMPTS = 8;
    private static final long IME_POLICY_RETRY_DELAY_MS = 100;
    private static final Set<String> ALLOWED_KEYS = new HashSet<>(Arrays.asList(
            "DPAD_UP", "DPAD_DOWN", "DPAD_LEFT", "DPAD_RIGHT", "DPAD_CENTER",
            "BACK", "MENU", "HOME", "VOLUME_UP", "VOLUME_DOWN", "MEDIA_PLAY_PAUSE"));

    private final Context baseContext;
    private VirtualDisplay virtualDisplay;
    private SplitSession splitSession;
    private static final int SPLIT_STACK_ENTRY = -1;
    private final ArrayList<Integer> displayStack = new ArrayList<>();
    private String pendingLaunchPackage;
    private long pendingLaunchUntilMs;
    private int displayWidth;
    private int displayHeight;
    private Object virtualDevice;
    private static final String ASSOCIATION_MAC = "02:42:4f:58:53:02";
    private static final String ASSOCIATION_PROFILE = "android.app.role.COMPANION_DEVICE_APP_STREAMING";
    private int associationId = -1;
    private boolean associationCreatedByService;
    private volatile Surface outputSurface;
    private String mouseAssociationDescriptor;
    private WindowManager imeWindowManager;
    private int imePolicyDisplayId = -1;
    private int previousDisplayImePolicy = -1;
    private AudioManager shellAudioManager;
    public PrivilegedDisplayService(Context context) {
        useShellIdentity();
        baseContext = context;
    }

    public PrivilegedDisplayService() {
        useShellIdentity();
        baseContext = null;
    }

    private static void useShellIdentity() {
        if (android.os.Process.myUid() != 0) return;
        try {
            android.system.Os.setgid(2000);
            android.system.Os.setuid(2000);
            Log.i("BoxScreenService", "user service switched to shell uid=" + android.os.Process.myUid());
        } catch (android.system.ErrnoException e) {
            throw new IllegalStateException("Cannot switch display service to shell identity", e);
        }
    }

    @Override
    public synchronized int getVirtualDisplayId() {
        return virtualDisplay == null || virtualDisplay.getDisplay() == null
                ? -1 : virtualDisplay.getDisplay().getDisplayId();
    }

    @Override
    public synchronized int createDisplay(String name, int width, int height, int densityDpi, Surface surface,
            boolean blockPointerCapture, boolean nativeStatusBar) {
        if (width < 1 || height < 1 || densityDpi < 1 || surface == null || !surface.isValid()) {
            throw new IllegalArgumentException("Invalid display dimensions or surface");
        }
        releaseDisplay();
        int flags = DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC
                | DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION
                | DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY
                | (1 << 10); // VIRTUAL_DISPLAY_FLAG_TRUSTED
        if (nativeStatusBar) flags |= 1 << 9; // VIRTUAL_DISPLAY_FLAG_SHOULD_SHOW_SYSTEM_DECORATIONS
        try {
            outputSurface = surface;
            virtualDisplay = blockPointerCapture
                    ? createCaptureIneligibleDisplay(name, width, height, densityDpi, outputSurface, flags)
                    : createShellDisplayManager().createVirtualDisplay(name, width, height,
                            densityDpi, outputSurface, flags);
            if (virtualDisplay == null || virtualDisplay.getDisplay() == null) {
                throw new IllegalStateException("Android did not create the virtual display");
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.e("BoxScreenService", "failed to create virtual display", e);
            cleanupPartialDisplay(e);
            throw new IllegalStateException("Cannot create virtual display: "
                    + describeFailure(e), e);
        }

        displayWidth = width;
        displayHeight = height;
        displayStack.clear();
        pendingLaunchPackage = null;
        pendingLaunchUntilMs = 0;
        int displayId = virtualDisplay.getDisplay().getDisplayId();
        try {
            setDisplayImePolicyLocal(displayId);
            return displayId;
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.e("BoxScreenService", "failed to set local IME policy for virtual display="
                    + displayId, e);
            cleanupPartialDisplay(e);
            throw new IllegalStateException("Cannot set local IME policy for virtual display "
                    + displayId + ": " + describeFailure(e), e);
        }
    }

    private VirtualDisplay createCaptureIneligibleDisplay(String name, int width, int height,
            int densityDpi, Surface surface, int flags) throws ReflectiveOperationException {
        String[] list = {"/system/bin/cmd", "companiondevice", "list", "0"};
        List<Integer> associationIds = findShellAssociationIds(run(list));
        associationCreatedByService = false;
        if (associationIds.isEmpty()) {
            run(new String[]{"/system/bin/cmd", "companiondevice", "associate", "0",
                    "com.android.shell", ASSOCIATION_MAC, ASSOCIATION_PROFILE});
            associationIds = findShellAssociationIds(run(list));
            if (associationIds.isEmpty()) {
                throw new IllegalStateException("Cannot find BoxScreen association after creating it; "
                        + "check companiondevice list output format");
            }
            associationCreatedByService = true;
        }
        associationId = associationIds.get(0);
        Context shell = createShellContext();
        Log.i("BoxScreenService", "UU display association selected id=" + associationId
                + " matches=" + associationIds.size() + " created=" + associationCreatedByService
                + " serviceUid=" + android.os.Process.myUid()
                + " contextPackage=" + shell.getPackageName());
        Class<?> managerClass = Class.forName("android.companion.virtual.VirtualDeviceManager");
        Object manager = shell.getSystemService(managerClass);
        java.lang.reflect.Field service = managerClass.getDeclaredField("mService");
        service.setAccessible(true);
        manager = managerClass.getConstructors()[0].newInstance(service.get(manager), shell);
        Class<?> builderClass = Class.forName("android.companion.virtual.VirtualDeviceParams$Builder");
        Object builder = builderClass.getConstructor().newInstance();
        Object params = builderClass.getMethod("build").invoke(builder);
        Class<?> paramsClass = Class.forName("android.companion.virtual.VirtualDeviceParams");
        virtualDevice = managerClass.getMethod("createVirtualDevice", int.class, paramsClass)
                .invoke(manager, associationId, params);
        VirtualDisplayConfig config = new VirtualDisplayConfig.Builder(name, width, height, densityDpi)
                .setFlags(flags).setSurface(surface).build();
        return (VirtualDisplay) virtualDevice.getClass().getMethod("createVirtualDisplay",
                VirtualDisplayConfig.class, Executor.class, VirtualDisplay.Callback.class)
                .invoke(virtualDevice, config, null, null);
    }

    private static List<Integer> findShellAssociationIds(String output) {
        List<Integer> ids = new ArrayList<>();
        Pattern tableRow = Pattern.compile("^\\s*(\\d+)\\s*\\|\\s*com\\.android\\.shell\\s*\\|\\s*"
                + Pattern.quote(ASSOCIATION_MAC) + "\\s*$",
                Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);
        Matcher tableMatcher = tableRow.matcher(output);
        while (tableMatcher.find()) addAssociationId(ids, tableMatcher.group(1));

        Pattern associationObject = Pattern.compile("Association\\{mId=(\\d+),[^\\n]*"
                + "mPackageName='com\\.android\\.shell'[^\\n]*mDeviceMacAddress="
                + Pattern.quote(ASSOCIATION_MAC), Pattern.CASE_INSENSITIVE);
        Matcher objectMatcher = associationObject.matcher(output);
        while (objectMatcher.find()) addAssociationId(ids, objectMatcher.group(1));
        return ids;
    }

    private static void addAssociationId(List<Integer> ids, String value) {
        int id = Integer.parseInt(value);
        if (!ids.contains(id)) ids.add(id);
    }

    private void closeVirtualDevice() {
        if (virtualDevice != null) {
            try { virtualDevice.getClass().getMethod("close").invoke(virtualDevice); }
            catch (ReflectiveOperationException | RuntimeException e) { Log.w("BoxScreenService", "virtual device close failed", e); }
            virtualDevice = null;
        }
        if (associationId >= 0 && associationCreatedByService) {
            try { run(new String[]{"/system/bin/cmd", "companiondevice", "disassociate", "0", "com.android.shell", ASSOCIATION_MAC}); }
            catch (RuntimeException e) { Log.w("BoxScreenService", "association cleanup failed", e); }
        }
        associationId = -1;
        associationCreatedByService = false;
    }

    private DisplayManager createShellDisplayManager() throws ReflectiveOperationException {
        if (baseContext == null) {
            throw new IllegalStateException("Shizuku UserService did not provide a Context");
        }
        Context shellContext = createShellContext();
        Constructor<DisplayManager> constructor = DisplayManager.class
                .getDeclaredConstructor(Context.class);
        constructor.setAccessible(true);
        return constructor.newInstance(shellContext);
    }

    private Context createShellContext() {
        return new ContextWrapper(baseContext) {
            @Override public Context getApplicationContext() { return this; }
            @Override public String getPackageName() { return "com.android.shell"; }
            @Override public String getOpPackageName() { return "com.android.shell"; }
            @Override public android.content.AttributionSource getAttributionSource() {
                return new android.content.AttributionSource.Builder(2000).setPackageName("com.android.shell").build();
            }
            public String getBasePackageName() { return "com.android.shell"; }
            @Override public String getAttributionTag() { return null; }
        };
    }

    private void setDisplayImePolicyLocal(int displayId) throws ReflectiveOperationException {
        WindowManager windowManager = (WindowManager) createShellContext()
                .getSystemService(Context.WINDOW_SERVICE);
        if (windowManager == null) {
            throw new IllegalStateException("WindowManager is unavailable in shell context");
        }
        Method getPolicy = windowManager.getClass()
                .getMethod("getDisplayImePolicy", int.class);
        Method setPolicy = windowManager.getClass()
                .getMethod("setDisplayImePolicy", int.class, int.class);
        int previousPolicy = -1;
        InvocationTargetException lastInvocationFailure = null;
        for (int attempt = 1; attempt <= IME_POLICY_RETRY_ATTEMPTS; attempt++) {
            try {
                if (previousPolicy < 0) {
                    previousPolicy = (Integer) getPolicy.invoke(windowManager, displayId);
                    imeWindowManager = windowManager;
                    imePolicyDisplayId = displayId;
                    previousDisplayImePolicy = previousPolicy;
                }
                setPolicy.invoke(windowManager, displayId, 0); // DISPLAY_IME_POLICY_LOCAL
                Log.i("BoxScreenService", "set display IME policy=LOCAL display=" + displayId
                        + " previous=" + previousPolicy + " attempt=" + attempt);
                return;
            } catch (InvocationTargetException e) {
                lastInvocationFailure = e;
                Log.w("BoxScreenService", "IME policy attempt " + attempt + "/"
                        + IME_POLICY_RETRY_ATTEMPTS + " failed for display=" + displayId
                        + ": " + describeFailure(e), e);
                if (attempt < IME_POLICY_RETRY_ATTEMPTS) {
                    SystemClock.sleep(IME_POLICY_RETRY_DELAY_MS);
                }
            }
        }
        throw new ReflectiveOperationException("IME policy retries exhausted for display="
                + displayId + " after " + IME_POLICY_RETRY_ATTEMPTS + " attempts",
                lastInvocationFailure);
    }

    private void cleanupPartialDisplay(Throwable originalFailure) {
        clearMouseAssociation();
        restoreDisplayImePolicy();
        if (virtualDisplay != null) {
            try {
                virtualDisplay.release();
            } catch (RuntimeException cleanupFailure) {
                originalFailure.addSuppressed(cleanupFailure);
                Log.e("BoxScreenService", "failed to release partially created virtual display",
                        cleanupFailure);
            } finally {
                virtualDisplay = null;
            }
        }
        closeVirtualDevice();
        if (outputSurface != null) {
            try {
                outputSurface.release();
            } catch (RuntimeException cleanupFailure) {
                originalFailure.addSuppressed(cleanupFailure);
                Log.e("BoxScreenService", "failed to release partial display surface",
                        cleanupFailure);
            } finally {
                outputSurface = null;
            }
        }
    }

    private static String describeFailure(Throwable failure) {
        Throwable root = failure;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String message = root.getMessage();
        return root.getClass().getSimpleName() + (message == null ? "" : ": " + message);
    }

    private void restoreDisplayImePolicy() {
        if (imeWindowManager == null || imePolicyDisplayId < 0 || previousDisplayImePolicy < 0) return;
        try {
            Method setPolicy = imeWindowManager.getClass()
                    .getMethod("setDisplayImePolicy", int.class, int.class);
            setPolicy.invoke(imeWindowManager, imePolicyDisplayId, previousDisplayImePolicy);
            Log.i("BoxScreenService", "restored display IME policy=" + previousDisplayImePolicy
                    + " display=" + imePolicyDisplayId);
        } catch (Exception e) {
            Log.e("BoxScreenService", "failed to restore display IME policy", e);
        } finally {
            imeWindowManager = null;
            imePolicyDisplayId = -1;
            previousDisplayImePolicy = -1;
        }
    }

    @Override
    public void resizeDisplay(int width, int height, int densityDpi) {
        resizeDisplayInternal(width, height, densityDpi, true);
    }

    @Override
    public void resizeDisplaySize(int width, int height, int densityDpi) {
        resizeDisplayInternal(width, height, densityDpi, false);
    }

    private synchronized void resizeDisplayInternal(int width, int height, int densityDpi,
                                       boolean forceDensityOverride) {
        if (virtualDisplay == null) throw new IllegalStateException("Virtual display is not running");
        if (width < 1 || height < 1 || densityDpi < 1) {
            throw new IllegalArgumentException("Invalid display dimensions");
        }
        int displayId = virtualDisplay.getDisplay().getDisplayId();
        Log.i("BoxScreenService", "resize display=" + displayId + " to " + width + "x" + height
                + " densityDpi=" + densityDpi);
        virtualDisplay.resize(width, height, densityDpi);
        displayWidth = width;
        displayHeight = height;
        if (splitSession != null) {
            try {
                splitSession.resize(width, height);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("无法更新分屏布局", e);
            }
        }
        if (!forceDensityOverride) return;
        try {
            String result = run(new String[]{"/system/bin/wm", "density", Integer.toString(densityDpi),
                    "-d", Integer.toString(displayId)});
            Log.i("BoxScreenService", "wm density display=" + displayId + " dpi=" + densityDpi
                    + " result=" + result);
        } catch (RuntimeException e) {
            Log.w("BoxScreenService", "could not force density refresh for display=" + displayId, e);
        }
    }

    @Override
    public synchronized void setDisplaySurface(Surface surface) {
        if (virtualDisplay == null) {
            throw new IllegalStateException("Virtual display is not running");
        }
        if (surface != null && !surface.isValid()) {
            throw new IllegalArgumentException("Display surface is invalid");
        }
        int displayId = virtualDisplay.getDisplay().getDisplayId();
        Surface previousSurface = outputSurface;
        virtualDisplay.setSurface(surface);
        outputSurface = surface;
        if (surface == null) clearMouseAssociation();
        if (previousSurface != null && previousSurface != surface) {
            previousSurface.release();
        }
        Log.i("BoxScreenService", (surface == null ? "detached" : "attached")
                + " output surface display=" + displayId);
    }

    @Override
    public synchronized void releaseDisplay() {
        try {
            closeSplit();
        } catch (RuntimeException e) {
            Log.w("BoxScreenService", "failed to close split before releasing display", e);
        }
        displayStack.clear();
        pendingLaunchPackage = null;
        pendingLaunchUntilMs = 0;
        clearMouseAssociation();
        restoreDisplayImePolicy();
        if (virtualDisplay != null) {
            int displayId = virtualDisplay.getDisplay().getDisplayId();
            try {
                run(new String[]{"/system/bin/wm", "density", "reset", "-d",
                        Integer.toString(displayId)});
            } catch (RuntimeException e) {
                Log.w("BoxScreenService", "could not reset density override for display=" + displayId, e);
            }
            virtualDisplay.release();
            virtualDisplay = null;
        }
        closeVirtualDevice();
        if (outputSurface != null) {
            outputSurface.release();
            outputSurface = null;
        }
    }

    @Override
    @SuppressLint("BlockedPrivateApi")
    public synchronized int clearGamepadAssociations() {
        if (virtualDisplay == null || outputSurface == null) return 0;
        InputManager inputManager = (InputManager) baseContext.getSystemService(Context.INPUT_SERVICE);
        if (inputManager == null) return 0;
        int cleared = 0;
        for (int id : inputManager.getInputDeviceIds()) {
            InputDevice device = inputManager.getInputDevice(id);
            if (device == null) continue;
            int sources = device.getSources();
            // Onboard switches and jack detectors report GAMEPAD in their class mask on
            // some OEM builds; only real controllers expose joystick axes. Some 2.4G
            // receivers also fold extra sources into the mouse device, so never touch
            // anything that reports a pointer (mouse/touchpad) or keyboard class.
            boolean gamepad = (sources & InputDevice.SOURCE_JOYSTICK) != 0;
            boolean pointer = (sources & (InputDevice.SOURCE_CLASS_POINTER
                    | InputDevice.SOURCE_CLASS_BUTTON)) != 0
                    && (sources & (InputDevice.SOURCE_MOUSE | InputDevice.SOURCE_TOUCHPAD)) != 0;
            boolean keyboardLike = (sources & InputDevice.SOURCE_KEYBOARD) != 0
                    && (sources & (InputDevice.SOURCE_GAMEPAD | InputDevice.SOURCE_JOYSTICK)) != 0;
            if (!gamepad || pointer || keyboardLike) continue;
            String descriptor = device.getDescriptor();
            if (descriptor == null || descriptor.isEmpty()) continue;
            try {
                Method remove = InputManager.class.getDeclaredMethod(
                        "removeUniqueIdAssociationByDescriptor", String.class);
                remove.setAccessible(true);
                remove.invoke(inputManager, descriptor);
                cleared++;
                Log.i("BoxScreenService", "cleared display association for gamepad="
                        + device.getName() + " descriptor=" + descriptor);
            } catch (ReflectiveOperationException e) {
                Throwable cause = e.getCause() == null ? e : e.getCause();
                Log.w("BoxScreenService", "unable to clear association for " + device.getName(), cause);
            }
        }
        return cleared;
    }

    // Resolve the current display in the shell process. A FLAG_PRESENTATION
    // virtual display can be owned by shell, just like our own virtual display.
    private Display physicalOutput(int displayId) throws ReflectiveOperationException {
        Display target = createShellDisplayManager().getDisplay(displayId);
        if (target == null || !target.isValid()) return null;
        int type = (int) Display.class.getMethod("getType").invoke(target);
        return ExternalDisplayPolicy.allows(target.getDisplayId(), target.getFlags(),
                getVirtualDisplayId(), type) ? target : null;
    }

    @Override
    public boolean isPhysicalExternalDisplay(int displayId) {
        try {
            return physicalOutput(displayId) != null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.w("BoxScreenService", "Cannot verify output display=" + displayId, e);
            return false;
        }
    }

    @Override
    @SuppressLint("BlockedPrivateApi")
    public synchronized boolean setMouseDisplay(String inputDescriptor, int displayId) {
        if (inputDescriptor == null || inputDescriptor.isEmpty()) {
            throw new IllegalArgumentException("Mouse descriptor is empty");
        }
        try {
            InputManager inputManager = (InputManager) baseContext.getSystemService(Context.INPUT_SERVICE);
            if (inputManager == null) throw new IllegalStateException("InputManager is unavailable");
            if (displayId < 0) {
                if (!inputDescriptor.equals(mouseAssociationDescriptor)) return false;
                Method remove = InputManager.class.getDeclaredMethod(
                        "removeUniqueIdAssociationByDescriptor", String.class);
                remove.setAccessible(true);
                remove.invoke(inputManager, inputDescriptor);
                mouseAssociationDescriptor = null;
                return false;
            }
            if (virtualDisplay == null || outputSurface == null) {
                throw new IllegalStateException("External output is detached");
            }
            Display target = physicalOutput(displayId);
            if (target == null) throw new IllegalStateException("Not a physical external display");
            Method getUniqueId = Display.class.getDeclaredMethod("getUniqueId");
            getUniqueId.setAccessible(true);
            String uniqueId = (String) getUniqueId.invoke(target);
            if (uniqueId == null || uniqueId.isEmpty()) {
                throw new IllegalStateException("Target display has no unique ID");
            }
            if (mouseAssociationDescriptor != null
                    && !mouseAssociationDescriptor.equals(inputDescriptor)) clearMouseAssociation();
            Method add = InputManager.class.getDeclaredMethod(
                    "addUniqueIdAssociationByDescriptor", String.class, String.class);
            add.setAccessible(true);
            add.invoke(inputManager, inputDescriptor, uniqueId);
            mouseAssociationDescriptor = inputDescriptor;
            return true;
        } catch (ReflectiveOperationException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            throw new IllegalStateException("Unable to route mouse: " + cause.getMessage(), cause);
        }
    }

    @Override
    @SuppressLint("BlockedPrivateApi")
    public boolean injectInputEvent(MotionEvent event, int displayId) {
        if (event == null || outputSurface == null || virtualDisplay == null || virtualDisplay.getDisplay() == null
                || displayId != virtualDisplay.getDisplay().getDisplayId()) {
            return false;
        }
        MotionEvent forwarded = null;
        try {
            int pointerCount = event.getPointerCount();
            MotionEvent.PointerProperties[] properties = new MotionEvent.PointerProperties[pointerCount];
            MotionEvent.PointerCoords[] coordinates = new MotionEvent.PointerCoords[pointerCount];
            for (int i = 0; i < pointerCount; i++) {
                properties[i] = new MotionEvent.PointerProperties();
                coordinates[i] = new MotionEvent.PointerCoords();
                event.getPointerProperties(i, properties[i]);
                event.getPointerCoords(i, coordinates[i]);
            }
            forwarded = MotionEvent.obtain(event.getDownTime(), event.getEventTime(),
                    event.getAction(), pointerCount, properties, coordinates,
                    event.getMetaState(), event.getButtonState(), event.getXPrecision(),
                    event.getYPrecision(), event.getDeviceId(), event.getEdgeFlags(),
                    event.getSource(), event.getFlags());
            Method setDisplayId = InputEvent.class.getDeclaredMethod("setDisplayId", int.class);
            setDisplayId.setAccessible(true);
            setDisplayId.invoke(forwarded, displayId);
            InputManager inputManager = (InputManager) baseContext.getSystemService(Context.INPUT_SERVICE);
            if (inputManager == null) throw new IllegalStateException("InputManager is unavailable");
            Method inject = InputManager.class.getDeclaredMethod("injectInputEvent", InputEvent.class, int.class);
            inject.setAccessible(true);
            // INJECTION_ASYNC (1): enqueue and return. The synchronous mode waits
            // for the target window to finish the event; during app teardown the
            // virtual display can have a dying focused window and that wait would
            // block the caller's main thread for up to 5 seconds (input ANR).
            inject.invoke(inputManager, forwarded, 1);
            return true;
        } catch (ReflectiveOperationException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            Log.e("BoxScreen", "input event injection failed: " + cause.getMessage(), cause);
            return false;
        } finally {
            if (forwarded != null) forwarded.recycle();
        }
    }

    private void clearMouseAssociation() {
        if (mouseAssociationDescriptor == null || baseContext == null) return;
        try {
            InputManager inputManager = (InputManager) baseContext.getSystemService(Context.INPUT_SERVICE);
            Method remove = InputManager.class.getDeclaredMethod("removeUniqueIdAssociationByDescriptor",
                    String.class);
            remove.setAccessible(true);
            remove.invoke(inputManager, mouseAssociationDescriptor);
        } catch (Exception ignored) { }
        mouseAssociationDescriptor = null;
    }

    @Override
    public boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
        if (code == 16777115) {
            try {
                releaseDisplay();
            } catch (RuntimeException e) {
                Log.w("BoxScreenService", "display cleanup failed during user service exit", e);
            } finally {
                try {
                    if (reply != null) reply.writeNoException();
                } finally {
                    System.exit(0);
                }
            }
            return true;
        }
        return super.onTransact(code, data, reply, flags);
    }

    private static void checkComponent(String packageName, String className) {
        if (packageName == null || !packageName.matches("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+")
                || className == null || !className.matches("[A-Za-z0-9_.$]+")) {
            throw new IllegalArgumentException("Invalid activity component");
        }
    }

    private void startOnDisplay(String packageName, String className, boolean separateTask) {
        if (virtualDisplay == null) throw new IllegalStateException("Virtual display is not running");
        checkComponent(packageName, className);
        java.util.ArrayList<String> args = new java.util.ArrayList<>(Arrays.asList(
                "/system/bin/am", "start", "--display",
                Integer.toString(virtualDisplay.getDisplay().getDisplayId())));
        if (separateTask) args.addAll(Arrays.asList("-f", "0x18000000"));
        args.addAll(Arrays.asList("-n", packageName + "/" + className));
        run(args.toArray(new String[0]));
    }

    private void moveStackEntryToTop(int entry) {
        displayStack.remove(Integer.valueOf(entry));
        displayStack.add(0, entry);
    }

    private void removeStackEntry(int entry) {
        displayStack.remove(Integer.valueOf(entry));
    }

    private void replaceSplitInStackWithTasks(int[] taskIds, boolean moveToTop) {
        int splitIndex = displayStack.indexOf(SPLIT_STACK_ENTRY);
        if (splitIndex >= 0) {
            displayStack.remove(splitIndex);
        }
        int insertAt = moveToTop ? 0 : (splitIndex >= 0 ? splitIndex : displayStack.size());
        if (taskIds != null) {
            for (int id : taskIds) {
                if (id <= 0) continue;
                int existing = displayStack.indexOf(id);
                if (existing >= 0) {
                    displayStack.remove(existing);
                    if (!moveToTop && existing < insertAt) {
                        insertAt--;
                    }
                }
            }
        }
        insertAt = Math.max(0, Math.min(insertAt, displayStack.size()));
        if (taskIds != null) {
            for (int id : taskIds) {
                if (id <= 0 || displayStack.contains(id)) continue;
                displayStack.add(insertAt++, id);
            }
        }
    }

    private void recordActiveSplitOnTop(SplitSession activeSession) throws ReflectiveOperationException {
        if (activeSession == null) return;
        for (int id : activeSession.stageTaskIds()) {
            if (id > 0) removeStackEntry(id);
        }
        moveStackEntryToTop(SPLIT_STACK_ENTRY);
        pendingLaunchPackage = null;
        pendingLaunchUntilMs = 0;
    }

    private void reconcileDisplayStack(int displayId) throws ReflectiveOperationException {
        if (splitSession != null && !splitSession.isForeground()) {
            int[] beforeIds = splitSession.stageTaskIds();
            if (!splitSession.validateOrDissolveIfIncomplete()) {
                splitSession = null;
                replaceSplitInStackWithTasks(beforeIds, false);
            }
        }
        SplitSession helper = splitSession != null ? splitSession : new SplitSession(displayId);
        List<Integer> liveIds = helper.nonSplitRootTaskIds();
        HashSet<Integer> liveSet = new HashSet<>(liveIds);
        for (int i = displayStack.size() - 1; i >= 0; i--) {
            int entry = displayStack.get(i);
            if (entry > 0 && !liveSet.contains(entry)) {
                displayStack.remove(i);
            }
        }
        if (splitSession == null) {
            removeStackEntry(SPLIT_STACK_ENTRY);
        } else if (splitSession.isForeground()) {
            moveStackEntryToTop(SPLIT_STACK_ENTRY);
        } else if (!displayStack.contains(SPLIT_STACK_ENTRY)) {
            displayStack.add(Math.min(1, displayStack.size()), SPLIT_STACK_ENTRY);
        }
        if (splitSession == null || !splitSession.isForeground()) {
            int topTaskId = findTopTaskId(displayId);
            if (topTaskId > 0 && liveSet.contains(topTaskId)) {
                boolean promote = true;
                if (pendingLaunchPackage != null) {
                    String topPkg = helper.packageForTaskId(topTaskId);
                    if (pendingLaunchPackage.equals(topPkg)
                            || SystemClock.uptimeMillis() >= pendingLaunchUntilMs) {
                        pendingLaunchPackage = null;
                        pendingLaunchUntilMs = 0;
                    } else {
                        promote = false;
                    }
                }
                if (promote) {
                    moveStackEntryToTop(topTaskId);
                }
            }
        }
        for (int id : liveIds) {
            if (!displayStack.contains(id)) {
                displayStack.add(id);
            }
        }
    }

    private String[] restoreTopAfterClose(int displayId, SplitSession helper)
            throws ReflectiveOperationException {
        if (!displayStack.isEmpty() && displayStack.get(0) == SPLIT_STACK_ENTRY
                && splitSession != null && !splitSession.isForeground()) {
            String[] pair = splitSession.bringToFront(displayWidth, displayHeight);
            if (pair != null && pair.length == 2 && pair[0] != null && pair[1] != null) {
                pendingLaunchPackage = null;
                pendingLaunchUntilMs = 0;
                return pair;
            }
            splitSession = null;
            removeStackEntry(SPLIT_STACK_ENTRY);
        }
        if (!displayStack.isEmpty() && displayStack.get(0) > 0) {
            int expectedTop = displayStack.get(0);
            int actualTop = findTopTaskId(displayId);
            if (actualTop != expectedTop && helper.isTaskAlive(expectedTop)) {
                helper.bringTaskToFront(expectedTop);
            }
        }
        return null;
    }

    @Override
    public synchronized void launchActivity(String packageName, String className) {
        checkComponent(packageName, className);
        if (virtualDisplay == null) throw new IllegalStateException("Virtual display is not running");
        int displayId = virtualDisplay.getDisplay().getDisplayId();
        try {
            reconcileDisplayStack(displayId);
        } catch (ReflectiveOperationException e) {
            Log.w("BoxScreenService", "could not reconcile stack before launch", e);
        }
        if (splitSession != null) {
            try {
                if (splitSession.containsPackage(packageName) || !splitSession.isCompletePair()) {
                    int[] oldIds = splitSession.stageTaskIds();
                    boolean reused = splitSession.leaveSplitForLaunch(packageName);
                    splitSession = null;
                    replaceSplitInStackWithTasks(oldIds, false);
                    if (reused) {
                        SplitSession helper = new SplitSession(displayId);
                        int taskId = helper.taskIdForPackage(packageName);
                        if (taskId > 0) moveStackEntryToTop(taskId);
                        pendingLaunchPackage = null;
                        pendingLaunchUntilMs = 0;
                        return;
                    }
                    pendingLaunchPackage = packageName;
                    pendingLaunchUntilMs = SystemClock.uptimeMillis() + 3000;
                    startOnDisplay(packageName, className, false);
                    return;
                } else {
                    if (splitSession.isForeground()) {
                        splitSession.background();
                        moveStackEntryToTop(SPLIT_STACK_ENTRY);
                    }
                    if (splitSession.bringFullscreenTaskToFront(packageName)) {
                        int taskId = splitSession.taskIdForPackage(packageName);
                        if (taskId > 0) moveStackEntryToTop(taskId);
                        pendingLaunchPackage = null;
                        pendingLaunchUntilMs = 0;
                        return;
                    }
                    pendingLaunchPackage = packageName;
                    pendingLaunchUntilMs = SystemClock.uptimeMillis() + 3000;
                    startOnDisplay(packageName, className, false);
                    return;
                }
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("无法保留分栏应用：" + describeFailure(e), e);
            }
        } else {
            try {
                SplitSession fullscreen = new SplitSession(displayId);
                if (fullscreen.bringFullscreenTaskToFront(packageName)) {
                    int taskId = fullscreen.taskIdForPackage(packageName);
                    if (taskId > 0) moveStackEntryToTop(taskId);
                    pendingLaunchPackage = null;
                    pendingLaunchUntilMs = 0;
                    return;
                }
            } catch (ReflectiveOperationException e) {
                Log.w("BoxScreenService", "could not look up reusable fullscreen task", e);
            }
        }
        pendingLaunchPackage = packageName;
        pendingLaunchUntilMs = SystemClock.uptimeMillis() + 3000;
        startOnDisplay(packageName, className, false);
    }

    @Override
    public synchronized void launchSettingsAction(String action, String fragmentKey) {
        if (action == null || !action.startsWith("android.")
                || !action.matches("[A-Za-z0-9._]+")) {
            throw new IllegalArgumentException("Invalid settings action");
        }
        if (virtualDisplay == null) throw new IllegalStateException("Virtual display is not running");
        int displayId = virtualDisplay.getDisplay().getDisplayId();
        try {
            reconcileDisplayStack(displayId);
            if (splitSession != null && splitSession.isForeground()) {
                splitSession.background();
                moveStackEntryToTop(SPLIT_STACK_ENTRY);
            }
        } catch (ReflectiveOperationException e) {
            Log.w("BoxScreenService", "could not background split before settings launch", e);
        }
        java.util.ArrayList<String> args = new java.util.ArrayList<>(Arrays.asList(
                "/system/bin/am", "start", "--display", Integer.toString(displayId),
                "-f", "0x10008000", "-a", action));
        if (fragmentKey != null && !fragmentKey.isEmpty()
                && fragmentKey.matches("[A-Za-z0-9_.:-]+")) {
            args.add("--es");
            args.add(":settings:fragment_args_key");
            args.add(fragmentKey);
        }
        run(args.toArray(new String[0]));
    }

    @Override
    public synchronized void launchSplit(String firstPackage, String firstClass,
            String secondPackage, String secondClass) {
        checkComponent(firstPackage, firstClass);
        checkComponent(secondPackage, secondClass);
        if (firstPackage.equals(secondPackage)) throw new IllegalArgumentException("请选择不同的应用");
        if (virtualDisplay == null) throw new IllegalStateException("Virtual display is not running");
        int displayId = virtualDisplay.getDisplay().getDisplayId();
        SplitSession next = null;
        try {
            reconcileDisplayStack(displayId);
            // Check that this firmware exposes the organizer before launching either app.
            next = new SplitSession(displayId);
            if (splitSession != null) {
                if (splitSession.isForeground()) closeSplit();
                else {
                    int[] oldIds = splitSession.stageTaskIds();
                    splitSession.dissolveToBackground();
                    splitSession = null;
                    replaceSplitInStackWithTasks(oldIds, false);
                }
            }
            Set<Integer> before = next.taskIds();
            startOnDisplay(firstPackage, firstClass, true);
            Object first = next.awaitTask(firstPackage, before);
            before = next.taskIds();
            startOnDisplay(secondPackage, secondClass, true);
            Object second = next.awaitTask(secondPackage, before);
            next.open(first, second, displayWidth, displayHeight);
            splitSession = next;
            recordActiveSplitOnTop(next);
        } catch (Exception e) {
            if (next != null) {
                try {
                    next.close();
                } catch (Exception cleanup) {
                    e.addSuppressed(cleanup);
                }
            }
            Log.e("BoxScreenService", "split launch failed", e);
            throw new IllegalStateException("无法创建分屏：" + describeFailure(e), e);
        }
    }

    @Override
    public synchronized String beginSplit() {
        if (virtualDisplay == null) throw new IllegalStateException("当前无法开始分屏");
        int displayId = virtualDisplay.getDisplay().getDisplayId();
        SplitSession next = null;
        try {
            reconcileDisplayStack(displayId);
            if (splitSession != null) {
                if (splitSession.isForeground()) throw new IllegalStateException("当前已处于分屏");
                int[] oldIds = splitSession.stageTaskIds();
                splitSession.dissolveToBackground();
                splitSession = null;
                replaceSplitInStackWithTasks(oldIds, false);
            }
            int foregroundTaskId = findTopTaskId(displayId);
            if (foregroundTaskId < 0) throw new IllegalStateException("虚拟屏没有可分屏的前台应用");
            next = new SplitSession(displayId);
            String firstPackage = next.openFromForegroundTask(
                    foregroundTaskId, displayWidth, displayHeight);
            splitSession = next;
            recordActiveSplitOnTop(next);
            return firstPackage;
        } catch (Exception e) {
            if (next != null) {
                try { next.close(); } catch (Exception cleanup) { e.addSuppressed(cleanup); }
            }
            throw new IllegalStateException("无法开始分屏：" + describeFailure(e), e);
        }
    }

    @Override
    public synchronized void fillSplit(String packageName, String className, boolean firstSide) {
        checkComponent(packageName, className);
        if (splitSession == null || !splitSession.isForeground()) throw new IllegalStateException("分屏已关闭");
        try {
            splitSession.fill(packageName, className, firstSide, displayWidth, displayHeight);
            recordActiveSplitOnTop(splitSession);
        } catch (Exception e) {
            throw new IllegalStateException("无法打开另一侧应用：" + describeFailure(e), e);
        }
    }

    @Override
    public synchronized void adjustSplit(float ratio, boolean swap) {
        if (splitSession == null || !splitSession.isForeground() || !Float.isFinite(ratio)) {
            return;
        }
        try {
            splitSession.adjust(ratio, swap, displayWidth, displayHeight);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("无法调整分屏", e);
        }
    }

    @Override
    public synchronized String[] getSplitPackages() {
        if (splitSession == null || !splitSession.isForeground()) return null;
        try {
            return splitSession.packages();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("无法读取分栏状态", e);
        }
    }

    @Override
    public synchronized String expandSplit(boolean firstSide) {
        if (splitSession == null || !splitSession.isForeground()) throw new IllegalStateException("分屏已关闭");
        try {
            int[] oldIds = splitSession.stageTaskIds();
            String packageName = splitSession.expand(firstSide);
            splitSession = null;
            int firstId = firstSide ? oldIds[0] : oldIds[1];
            int secondId = firstSide ? oldIds[1] : oldIds[0];
            replaceSplitInStackWithTasks(new int[]{firstId, secondId}, true);
            pendingLaunchPackage = null;
            pendingLaunchUntilMs = 0;
            return packageName;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("无法退出分屏：" + describeFailure(e), e);
        }
    }

    @Override
    public synchronized boolean hideSplitSide(boolean firstSide) {
        if (splitSession == null || !splitSession.isForeground()) throw new IllegalStateException("分屏已关闭");
        try {
            boolean hidden = splitSession.hideSide(firstSide);
            if (hidden && virtualDisplay != null && virtualDisplay.getDisplay() != null) {
                reconcileDisplayStack(virtualDisplay.getDisplay().getDisplayId());
            }
            return hidden;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("无法最小化该栏应用", e);
        }
    }

    @Override
    public synchronized String killSplitSide(boolean firstSide) {
        if (splitSession == null || !splitSession.isForeground()) throw new IllegalStateException("分屏已关闭");
        try {
            return splitSession.killSide(firstSide);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("无法关闭该栏应用", e);
        }
    }

    @Override
    public synchronized boolean closeSplit() {
        SplitSession session = splitSession;
        if (session == null) return false;
        splitSession = null;
        removeStackEntry(SPLIT_STACK_ENTRY);
        try {
            session.close();
            return true;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("无法关闭分屏", e);
        }
    }

    @Override
    public synchronized void launchViewOnVirtualDisplay(String packageName, String className, String uri,
            String mimeType) {
        if (virtualDisplay == null || virtualDisplay.getDisplay() == null) {
            throw new IllegalStateException("Virtual display is not running");
        }
        if (packageName == null || !packageName.matches("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+")
                || className == null || !className.matches("[A-Za-z0-9_.$]+")
                || uri == null || !uri.matches("content://[A-Za-z0-9_./:%?=&-]+")
                || mimeType == null || !mimeType.matches("[A-Za-z0-9.+-]+/[A-Za-z0-9.+-]+")) {
            throw new IllegalArgumentException("Invalid image viewer request");
        }
        int displayId = virtualDisplay.getDisplay().getDisplayId();
        try {
            reconcileDisplayStack(displayId);
        } catch (ReflectiveOperationException e) {
            Log.w("BoxScreenService", "could not reconcile stack before view launch", e);
        }
        if (splitSession != null && splitSession.isForeground()) {
            try {
                if (splitSession.isCompletePair()) {
                    splitSession.background();
                    moveStackEntryToTop(SPLIT_STACK_ENTRY);
                } else {
                    int[] oldIds = splitSession.stageTaskIds();
                    splitSession.leaveSplitForLaunch(packageName);
                    splitSession = null;
                    replaceSplitInStackWithTasks(oldIds, false);
                }
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("无法保留分栏应用：" + describeFailure(e), e);
            }
        }
        pendingLaunchPackage = packageName;
        pendingLaunchUntilMs = SystemClock.uptimeMillis() + 3000;
        run(new String[]{"/system/bin/am", "start", "--display",
                Integer.toString(displayId),
                "--grant-read-uri-permission", "-a", "android.intent.action.VIEW",
                "-d", uri, "-t", mimeType, "-n", packageName + "/" + className});
    }

    private static final Set<Integer> ALLOWED_KEY_CODES = new HashSet<>(Arrays.asList(
            android.view.KeyEvent.KEYCODE_BACK, android.view.KeyEvent.KEYCODE_MENU));

    @Override
    @SuppressLint("BlockedPrivateApi")
    public boolean injectKey(int keyCode, boolean down) {
        if (virtualDisplay == null || virtualDisplay.getDisplay() == null) return false;
        if (!ALLOWED_KEY_CODES.contains(keyCode)) return false;
        int displayId = virtualDisplay.getDisplay().getDisplayId();
        long now = android.os.SystemClock.uptimeMillis();
        // KeyEvent(downTime, eventTime, action, code, repeat, metaState, deviceId, scanCode, flags, source)
        android.view.KeyEvent event = new android.view.KeyEvent(
                now, now,
                down ? android.view.KeyEvent.ACTION_DOWN : android.view.KeyEvent.ACTION_UP,
                keyCode, 0, 0, 0, 0,
                android.view.KeyEvent.FLAG_SOFT_KEYBOARD | android.view.KeyEvent.FLAG_KEEP_TOUCH_MODE,
                android.view.InputDevice.SOURCE_KEYBOARD);
        try {
            Method setDisplayId = android.view.InputEvent.class.getDeclaredMethod("setDisplayId", int.class);
            setDisplayId.setAccessible(true);
            setDisplayId.invoke(event, displayId);
            InputManager inputManager = (InputManager) baseContext.getSystemService(Context.INPUT_SERVICE);
            if (inputManager == null) return false;
            Method inject = InputManager.class.getDeclaredMethod("injectInputEvent", android.view.InputEvent.class, int.class);
            inject.setAccessible(true);
            // INJECTION_ASYNC (1): the dispatcher enqueues the event and returns
            // immediately. The synchronous mode waits until the target window
            // handles the event, and when the virtual display is between tasks
            // (no focused window, e.g. right after the last app exits) that wait
            // blocks the caller for up to 5 seconds and trips an input ANR.
            inject.invoke(inputManager, event, 1);
            return true;
        } catch (ReflectiveOperationException e) {
            Log.w("BoxScreenService", "injectKey failed for " + keyCode, e);
            return false;
        }
    }

    @Override
    public void sendKey(String keyCode) {
        if (virtualDisplay == null) throw new IllegalStateException("Virtual display is not running");
        if (!ALLOWED_KEYS.contains(keyCode)) throw new IllegalArgumentException("Unsupported key");
        run(new String[]{"/system/bin/input", "-d",
                Integer.toString(virtualDisplay.getDisplay().getDisplayId()),
                "keyevent", "KEYCODE_" + keyCode});
    }

    private long taskProbeAt;
    private boolean taskProbeResult;

    @Override
    public boolean hasVirtualDisplayTask() {
        if (virtualDisplay == null || virtualDisplay.getDisplay() == null) return false;
        long now = android.os.SystemClock.uptimeMillis();
        if (now - taskProbeAt < 400) return taskProbeResult;
        boolean result = findTopTaskId(virtualDisplay.getDisplay().getDisplayId()) >= 0;
        taskProbeAt = now;
        taskProbeResult = result;
        return result;
    }

    @Override
    @SuppressLint("BlockedPrivateApi")
    public synchronized boolean closeTopTaskOnVirtualDisplay() {
        if (splitSession != null && splitSession.isForeground() && closeSplit()) return true;
        if (virtualDisplay == null || virtualDisplay.getDisplay() == null) {
            throw new IllegalStateException("Virtual display is not running");
        }
        int displayId = virtualDisplay.getDisplay().getDisplayId();
        try {
            reconcileDisplayStack(displayId);
        } catch (ReflectiveOperationException e) {
            Log.w("BoxScreenService", "could not reconcile stack before closing top task", e);
        }
        int taskId = findTopTaskId(displayId);
        if (taskId < 0) {
            Log.w("BoxScreenService", "no foreground app task on virtual display=" + displayId);
            return false;
        }
        try {
            Class<?> activityTaskManager = Class.forName("android.app.ActivityTaskManager");
            Method getService = activityTaskManager.getDeclaredMethod("getService");
            getService.setAccessible(true);
            Object service = getService.invoke(null);
            Method removeTask = service.getClass().getMethod("removeTask", int.class);
            boolean removed = Boolean.TRUE.equals(removeTask.invoke(service, taskId));
            Log.i("BoxScreenService", "remove virtual display task=" + taskId
                    + " display=" + displayId + " result=" + removed);
            if (removed) {
                removeStackEntry(taskId);
                pendingLaunchPackage = null;
                pendingLaunchUntilMs = 0;
                restoreTopAfterClose(displayId,
                        splitSession != null ? splitSession : new SplitSession(displayId));
            }
            return removed;
        } catch (ReflectiveOperationException | RuntimeException e) {
            Throwable cause = e instanceof InvocationTargetException && e.getCause() != null
                    ? e.getCause() : e;
            Log.e("BoxScreenService", "failed to remove task=" + taskId
                    + " from display=" + displayId, cause);
            throw new IllegalStateException("Unable to close virtual display app: "
                    + cause.getMessage(), cause);
        }
    }

    @Override
    public synchronized String[] getVirtualDisplayRecentTasks() {
        if (virtualDisplay == null || virtualDisplay.getDisplay() == null) return new String[0];
        int displayId = virtualDisplay.getDisplay().getDisplayId();
        try {
            reconcileDisplayStack(displayId);
            String[] rows = RecentTaskReader.read(displayId);
            String[] pair = (splitSession != null && splitSession.isCompletePair())
                    ? splitSession.packages() : null;
            int splitRootId = splitSession != null ? splitSession.rootTaskId() : -1;
            HashMap<Integer, String> rowByTaskId = new HashMap<>();
            ArrayList<String> extraRows = new ArrayList<>();
            for (String row : rows) {
                if (row == null) continue;
                int separator = row.indexOf('\t');
                if (separator <= 0 || separator == row.length() - 1) continue;
                int id;
                try {
                    id = Integer.parseInt(row.substring(0, separator));
                } catch (NumberFormatException ignored) {
                    continue;
                }
                if (id == splitRootId) continue;
                String pkg = row.substring(separator + 1);
                if (pkg.equals("com.armyja.boxscreen")) continue;
                rowByTaskId.putIfAbsent(id, row);
                extraRows.add(row);
            }
            ArrayList<String> ordered = new ArrayList<>(rows.length + 1);
            HashSet<String> seenPackages = new HashSet<>();
            SplitSession helper = splitSession != null ? splitSession : new SplitSession(displayId);
            if (splitSession != null && splitSession.isForeground() && !splitSession.isCompletePair()) {
                for (int childId : splitSession.stageTaskIds()) {
                    if (childId <= 0) continue;
                    String row = rowByTaskId.get(childId);
                    String pkg = null;
                    if (row == null) {
                        pkg = helper.packageForTaskId(childId);
                        if (pkg != null) row = childId + "\t" + pkg;
                    } else {
                        pkg = row.substring(row.indexOf('\t') + 1);
                    }
                    if (row != null && pkg != null && !pkg.equals("com.armyja.boxscreen")
                            && seenPackages.add(pkg)) {
                        ordered.add(row);
                    }
                }
            }
            boolean addedPair = false;
            String pairRow = (pair != null && pair[0] != null && pair[1] != null)
                    ? "split\t" + pair[0] + "\t" + pair[1] : null;
            for (int entry : displayStack) {
                if (entry == SPLIT_STACK_ENTRY) {
                    if (pairRow != null && !addedPair) {
                        ordered.add(pairRow);
                        addedPair = true;
                        int[] stageIds = splitSession.stageTaskIds();
                        for (int i = 0; i < stageIds.length; i++) {
                            int childId = stageIds[i];
                            String childPkg = i < pair.length ? pair[i] : null;
                            if (childId <= 0 || childPkg == null
                                    || childPkg.equals("com.armyja.boxscreen")) continue;
                            String childRow = rowByTaskId.get(childId);
                            if (childRow == null) childRow = childId + "\t" + childPkg;
                            if (seenPackages.add(childPkg)) {
                                ordered.add(childRow);
                            }
                        }
                    }
                    continue;
                }
                String row = rowByTaskId.get(entry);
                String pkg;
                if (row == null) {
                    pkg = helper.packageForTaskId(entry);
                    if (pkg == null) continue;
                    row = entry + "\t" + pkg;
                } else {
                    pkg = row.substring(row.indexOf('\t') + 1);
                }
                if (pkg.equals("com.armyja.boxscreen")) continue;
                if (seenPackages.add(pkg)) {
                    ordered.add(row);
                }
            }
            for (String row : extraRows) {
                int separator = row.indexOf('\t');
                String pkg = row.substring(separator + 1);
                if (seenPackages.add(pkg)) {
                    ordered.add(row);
                }
            }
            return ordered.toArray(new String[0]);
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException("无法读取虚拟屏最近任务：" + describeFailure(e), e);
        }
    }

    @Override
    public synchronized String activateVirtualDisplayTask(int taskId) {
        if (virtualDisplay == null || virtualDisplay.getDisplay() == null || taskId <= 0) return null;
        int displayId = virtualDisplay.getDisplay().getDisplayId();
        SplitSession tasks = splitSession;
        try {
            reconcileDisplayStack(displayId);
            tasks = splitSession;
            if (tasks != null) {
                if (tasks.containsTaskId(taskId) || (tasks.isForeground() && !tasks.isCompletePair())) {
                    int[] oldIds = tasks.stageTaskIds();
                    String packageName = tasks.activateTask(taskId);
                    splitSession = null;
                    replaceSplitInStackWithTasks(oldIds, false);
                    if (packageName != null) {
                        int activeId = new SplitSession(displayId).taskIdForPackage(packageName);
                        moveStackEntryToTop(activeId > 0 ? activeId : taskId);
                        pendingLaunchPackage = null;
                        pendingLaunchUntilMs = 0;
                    }
                    return packageName;
                }
                boolean wasForeground = tasks.isForeground();
                String packageName = tasks.activateExternalTask(taskId);
                if (wasForeground) moveStackEntryToTop(SPLIT_STACK_ENTRY);
                if (packageName != null) {
                    int activeId = tasks.taskIdForPackage(packageName);
                    moveStackEntryToTop(activeId > 0 ? activeId : taskId);
                    pendingLaunchPackage = null;
                    pendingLaunchUntilMs = 0;
                }
                return packageName;
            }
            tasks = new SplitSession(displayId);
            String packageName = tasks.activateTask(taskId);
            if (packageName != null) {
                int activeId = tasks.taskIdForPackage(packageName);
                moveStackEntryToTop(activeId > 0 ? activeId : taskId);
                pendingLaunchPackage = null;
                pendingLaunchUntilMs = 0;
            }
            return packageName;
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException("无法切换虚拟屏任务：" + describeFailure(e), e);
        }
    }

    @Override
    public synchronized String[] activateSplitPair() {
        if (virtualDisplay == null || virtualDisplay.getDisplay() == null) return null;
        if (splitSession == null) return null;
        int displayId = virtualDisplay.getDisplay().getDisplayId();
        try {
            reconcileDisplayStack(displayId);
            if (splitSession == null) return null;
            int[] oldIds = splitSession.stageTaskIds();
            String[] pair = splitSession.bringToFront(displayWidth, displayHeight);
            if (pair == null) {
                splitSession = null;
                replaceSplitInStackWithTasks(oldIds, false);
            } else {
                recordActiveSplitOnTop(splitSession);
            }
            return pair;
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException("无法恢复分屏组合：" + describeFailure(e), e);
        }
    }

    @Override
    public synchronized String[] closeSplitPair() {
        if (virtualDisplay == null || virtualDisplay.getDisplay() == null) return null;
        if (splitSession == null) return null;
        int displayId = virtualDisplay.getDisplay().getDisplayId();
        boolean wasForeground = splitSession.isForeground();
        try {
            reconcileDisplayStack(displayId);
            if (splitSession == null) return null;
            wasForeground = splitSession.isForeground();
            splitSession.killAllAndClose();
            splitSession = null;
            removeStackEntry(SPLIT_STACK_ENTRY);
            if (wasForeground) {
                pendingLaunchPackage = null;
                pendingLaunchUntilMs = 0;
                restoreTopAfterClose(displayId, new SplitSession(displayId));
                String nextPackage = getVirtualDisplayForegroundPackage();
                return new String[]{"foreground", nextPackage};
            }
            return new String[]{"background", null};
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException("无法关闭分屏组合：" + describeFailure(e), e);
        }
    }

    @Override
    public synchronized String[] ungroupSplitPair(boolean preferFirstSide) {
        if (virtualDisplay == null || virtualDisplay.getDisplay() == null) return null;
        if (splitSession == null) return null;
        int displayId = virtualDisplay.getDisplay().getDisplayId();
        try {
            reconcileDisplayStack(displayId);
            if (splitSession == null) return null;
            int[] oldIds = splitSession.stageTaskIds();
            if (splitSession.isForeground()) {
                String expanded = splitSession.expand(preferFirstSide);
                splitSession = null;
                int firstId = preferFirstSide ? oldIds[0] : oldIds[1];
                int secondId = preferFirstSide ? oldIds[1] : oldIds[0];
                replaceSplitInStackWithTasks(new int[]{firstId, secondId}, true);
                pendingLaunchPackage = null;
                pendingLaunchUntilMs = 0;
                return new String[]{"foreground", expanded};
            } else {
                splitSession.dissolveToBackground();
                splitSession = null;
                replaceSplitInStackWithTasks(oldIds, false);
                return new String[]{"background", null};
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException("无法拆散分屏组合：" + describeFailure(e), e);
        }
    }

    @Override
    public synchronized String getVirtualDisplayForegroundPackage() {
        if (virtualDisplay == null || virtualDisplay.getDisplay() == null) return null;
        int displayId = virtualDisplay.getDisplay().getDisplayId();
        int taskId = findTopTaskId(displayId);
        if (taskId < 0) return null;
        try {
            SplitSession tasks = splitSession != null ? splitSession : new SplitSession(displayId);
            return tasks.packageForTaskId(taskId);
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException("无法读取虚拟屏前台应用：" + describeFailure(e), e);
        }
    }

    @Override
    public synchronized String[] dropAppIntoSplit(String packageName, String className,
            int taskId, boolean firstSide, String foregroundPackage) {
        if (virtualDisplay == null || virtualDisplay.getDisplay() == null) {
            throw new IllegalStateException("虚拟屏未运行");
        }
        if (packageName == null) throw new IllegalArgumentException("缺少应用包名");
        if (taskId <= 0) checkComponent(packageName, className);
        int displayId = virtualDisplay.getDisplay().getDisplayId();
        SplitSession session = null;
        boolean created = false;
        int foregroundTaskId = -1;
        try {
            reconcileDisplayStack(displayId);
            session = splitSession;
            if (session != null && !session.isForeground()) {
                int[] oldIds = session.stageTaskIds();
                session.dissolveToBackground();
                splitSession = null;
                session = null;
                replaceSplitInStackWithTasks(oldIds, false);
            }
            int[] beforeDropIds = session != null ? session.stageTaskIds() : null;
            if (session == null) {
                foregroundTaskId = findTopTaskId(displayId);
                session = new SplitSession(displayId);
                if (foregroundTaskId < 0 && foregroundPackage != null) {
                    foregroundTaskId = session.taskIdForPackage(foregroundPackage);
                }
                if (foregroundTaskId < 0) throw new IllegalStateException("虚拟屏没有可分屏的前台应用");
                created = true;
            }
            String[] result = session.dropIntoSplit(
                    foregroundTaskId, foregroundPackage,
                    packageName, className, taskId, firstSide, displayWidth, displayHeight);
            if (result.length == 1) {
                splitSession = null;
                replaceSplitInStackWithTasks(beforeDropIds, false);
                int remainingId = new SplitSession(displayId).taskIdForPackage(result[0]);
                if (remainingId > 0) moveStackEntryToTop(remainingId);
                pendingLaunchPackage = null;
                pendingLaunchUntilMs = 0;
                reconcileDisplayStack(displayId);
            } else {
                splitSession = session;
                recordActiveSplitOnTop(session);
            }
            return result;
        } catch (Exception e) {
            if (created && session != null) {
                try { session.close(); } catch (Exception cleanup) { e.addSuppressed(cleanup); }
            }
            throw new IllegalStateException("无法将应用放入分屏：" + describeFailure(e), e);
        }
    }

    private String resolveLaunchClassName(String packageName) {
        if (baseContext == null || packageName == null) return null;
        try {
            android.content.Intent launch = baseContext.getPackageManager()
                    .getLaunchIntentForPackage(packageName);
            if (launch != null && launch.getComponent() != null
                    && packageName.equals(launch.getComponent().getPackageName())) {
                return launch.getComponent().getClassName();
            }
        } catch (RuntimeException e) {
            Log.w("BoxScreenService", "could not resolve launch class for " + packageName, e);
        }
        return null;
    }

    @Override
    public synchronized String[] restartDisplayedApp(String packageName, String foregroundPackage) {
        if (virtualDisplay == null || virtualDisplay.getDisplay() == null) return null;
        if (packageName == null || !packageName.matches("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+")) {
            throw new IllegalArgumentException("Invalid package name");
        }
        try {
            if (splitSession != null && splitSession.isForeground()) {
                String[] pair = splitSession.packages();
                boolean firstSide = pair != null && packageName.equals(pair[0]);
                boolean secondSide = pair != null && packageName.equals(pair[1]);
                if (!firstSide && !secondSide) return null;
                int taskId = splitSession.splitTaskId(packageName, firstSide);
                if (taskId <= 0) return null;
                String fallbackClass = resolveLaunchClassName(packageName);
                if (fallbackClass == null) {
                    fallbackClass = splitSession.splitTaskClassName(packageName, firstSide);
                }
                run(new String[]{"/system/bin/am", "force-stop", packageName});
                splitSession.restartSplitSide(
                        taskId, packageName, fallbackClass, firstSide, displayWidth, displayHeight);
                recordActiveSplitOnTop(splitSession);
                return splitSession.packages();
            }

            int displayId = virtualDisplay.getDisplay().getDisplayId();
            int taskId = findTopTaskId(displayId);
            SplitSession tasks = splitSession != null ? splitSession : new SplitSession(displayId);
            if (taskId < 0 && findTopTaskId(displayId, true) >= 0
                    && packageName.equals(foregroundPackage)) {
                taskId = tasks.taskIdForPackage(packageName);
                if (taskId > 0 && !tasks.isTaskVisible(taskId)) return null;
            }
            if (taskId < 0 || !packageName.equals(tasks.packageForTaskId(taskId))) return null;
            run(new String[]{"/system/bin/am", "force-stop", packageName});
            tasks.restartFullscreenTask(taskId);
            return new String[]{packageName};
        } catch (Exception e) {
            throw new IllegalStateException("无法在原位置重启应用：" + describeFailure(e), e);
        }
    }

    @Override
    public synchronized String[] closeDisplayedApp(String packageName, String foregroundPackage) {
        if (virtualDisplay == null || virtualDisplay.getDisplay() == null) return null;
        if (packageName == null || !packageName.matches("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+")
                || "com.armyja.boxscreen".equals(packageName)) {
            throw new IllegalArgumentException("Invalid package name");
        }
        try {
            if (splitSession != null && splitSession.isForeground()) {
                String[] pair = splitSession.packages();
                boolean firstSide = pair != null && packageName.equals(pair[0]);
                boolean secondSide = pair != null && packageName.equals(pair[1]);
                if (firstSide || secondSide) {
                    String killed = splitSession.killSide(firstSide);
                    if (!packageName.equals(killed)) return null;
                    return splitSession.packages();
                }
                if (!closeBackgroundApp(virtualDisplay.getDisplay().getDisplayId(), packageName)) {
                    return null;
                }
                return new String[]{"background"};
            }

            int displayId = virtualDisplay.getDisplay().getDisplayId();
            reconcileDisplayStack(displayId);
            int taskId = findTopTaskId(displayId);
            SplitSession tasks = splitSession != null ? splitSession : new SplitSession(displayId);
            if (taskId < 0 && findTopTaskId(displayId, true) >= 0
                    && packageName.equals(foregroundPackage)) {
                int candidateId = tasks.taskIdForPackage(packageName);
                if (candidateId > 0 && tasks.isTaskVisible(candidateId)) {
                    taskId = candidateId;
                }
            }
            if (taskId > 0 && packageName.equals(tasks.packageForTaskId(taskId))) {
                run(new String[]{"/system/bin/am", "force-stop", packageName});
                if (!tasks.removeTaskById(taskId)) {
                    throw new IllegalStateException("系统未能移除虚拟屏任务");
                }
                removeStackEntry(taskId);
                pendingLaunchPackage = null;
                pendingLaunchUntilMs = 0;
                String[] restoredPair = restoreTopAfterClose(displayId, tasks);
                if (restoredPair != null) return restoredPair;
                String nextPackage = getVirtualDisplayForegroundPackage();
                return nextPackage == null ? new String[0] : new String[]{nextPackage};
            }
            if (!closeBackgroundApp(displayId, packageName)) return null;
            return new String[]{"background"};
        } catch (Exception e) {
            throw new IllegalStateException("无法关闭虚拟屏应用：" + describeFailure(e), e);
        }
    }

    private boolean closeBackgroundApp(int displayId, String packageName)
            throws ReflectiveOperationException {
        if (splitSession != null && !splitSession.isForeground()
                && splitSession.containsPackage(packageName)) {
            int[] oldIds = splitSession.stageTaskIds();
            splitSession.dissolveToBackground();
            splitSession = null;
            replaceSplitInStackWithTasks(oldIds, false);
        }
        SplitSession tasks = splitSession != null ? splitSession : new SplitSession(displayId);
        LinkedHashSet<Integer> targetIds = new LinkedHashSet<>();
        int displayTaskId = tasks.taskIdForPackage(packageName);
        if (displayTaskId > 0) targetIds.add(displayTaskId);
        for (String row : RecentTaskReader.read(displayId)) {
            if (row == null) continue;
            int sep = row.indexOf('\t');
            if (sep <= 0 || sep == row.length() - 1) continue;
            if (!packageName.equals(row.substring(sep + 1))) continue;
            try {
                int id = Integer.parseInt(row.substring(0, sep));
                if (id > 0) targetIds.add(id);
            } catch (NumberFormatException ignored) { }
        }
        if (targetIds.isEmpty()) return false;
        run(new String[]{"/system/bin/am", "force-stop", packageName});
        for (int id : targetIds) {
            try {
                tasks.removeTaskById(id);
            } catch (ReflectiveOperationException | RuntimeException error) {
                Log.w("BoxScreenService", "removeTask failed for background task=" + id, error);
            }
            removeStackEntry(id);
        }
        return true;
    }

    @Override
    public synchronized int getForegroundBoxScreenTaskId() {
        return virtualDisplay == null ? -1
                : findTopTaskId(virtualDisplay.getDisplay().getDisplayId(), true);
    }

    @Override
    public synchronized void returnBoxScreenTaskToPrimary(int taskId) {
        if (taskId < 0 || taskId != getForegroundBoxScreenTaskId()) return;
        run(new String[]{"/system/bin/am", "display", "move-stack",
                Integer.toString(taskId), "0"});
    }

    private int findTopTaskId(int displayId) {
        return findTopTaskId(displayId, false);
    }

    private int findTopTaskId(int displayId, boolean boxScreenOnly) {
        Process process = null;
        try {
            process = new ProcessBuilder("/system/bin/dumpsys", "activity", "activities")
                    .redirectErrorStream(true).start();
            boolean inTargetDisplay = false;
            String line;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("Display #")) {
                        inTargetDisplay = line.startsWith("Display #" + displayId + " ");
                        continue;
                    }
                    if (!inTargetDisplay || !line.contains("topResumedActivity=ActivityRecord{")) continue;
                    int marker = line.lastIndexOf(" t");
                    int end = line.indexOf('}', marker);
                    if (marker < 0 || end <= marker + 2) continue;
                    if (line.contains(RecentTaskReader.SECONDARY_HOME_CLASS)) return -1;
                    if (line.contains(" com.armyja.boxscreen/") != boxScreenOnly) return -1;
                    try {
                        return Integer.parseInt(line.substring(marker + 2, end));
                    } catch (NumberFormatException ignored) { }
                }
            }
            if (!process.waitFor(5, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new IllegalStateException("Timed out while locating virtual display task");
            }
            if (process.exitValue() != 0) throw new IllegalStateException("dumpsys activity failed");
            return -1;
        } catch (IOException e) {
            throw new IllegalStateException("Unable to inspect virtual display task: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while inspecting virtual display task", e);
        } finally {
            if (process != null) process.destroy();
        }
    }

    @Override public String getPrimaryDensity() {
        return run(new String[]{"/system/bin/wm", "density", "-d", "0"});
    }

    @Override public void setPrimaryDensity(int dpi) {
        if (dpi != 0 && (dpi < 72 || dpi > 10000)) throw new IllegalArgumentException("Invalid density");
        run(new String[]{"/system/bin/wm", "density", dpi == 0 ? "reset" : Integer.toString(dpi), "-d", "0"});
    }

    private synchronized AudioManager getShellAudioManager() throws ReflectiveOperationException {
        if (shellAudioManager != null) return shellAudioManager;
        if (baseContext == null) {
            throw new IllegalStateException("Shizuku UserService did not provide a Context");
        }
        Constructor<AudioManager> constructor = AudioManager.class.getDeclaredConstructor(Context.class);
        constructor.setAccessible(true);
        shellAudioManager = constructor.newInstance(createShellContext());
        return shellAudioManager;
    }

    @Override
    public boolean setStreamVolume(int streamType, int index, int flags) {
        try {
            AudioManager audio = getShellAudioManager();
            int max = audio.getStreamMaxVolume(streamType);
            int clamped = Math.max(0, Math.min(max, index));
            audio.setStreamVolume(streamType, clamped, flags);
            if (audio.getStreamVolume(streamType) == clamped) return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.w("BoxScreenService", "shell AudioManager setStreamVolume failed", e);
        }
        try {
            run(new String[]{"/system/bin/cmd", "media_session", "volume",
                    "--stream", Integer.toString(streamType),
                    "--set", Integer.toString(Math.max(0, index))});
            return true;
        } catch (RuntimeException e) {
            Log.w("BoxScreenService", "cmd media_session volume fallback failed", e);
            return false;
        }
    }

    @Override
    public boolean allowNotificationListener(String componentName) {
        if (componentName == null || componentName.isEmpty() || !componentName.contains("/")) {
            return false;
        }
        try {
            run(new String[]{"/system/bin/cmd", "notification", "allow_listener", componentName});
            return true;
        } catch (RuntimeException e) {
            Log.w("BoxScreenService", "allowNotificationListener failed", e);
            return false;
        }
    }

    @Override
    public boolean setSystemToggle(String toggleId, boolean enabled) {
        if (toggleId == null) return false;
        try {
            switch (toggleId) {
                case "wifi":
                    run(new String[]{"/system/bin/cmd", "wifi", "set-wifi-enabled",
                            enabled ? "enabled" : "disabled"});
                    return true;
                case "bluetooth":
                    run(new String[]{"/system/bin/cmd", "bluetooth_manager",
                            enabled ? "enable" : "disable"});
                    return true;
                case "mobile_data":
                    run(new String[]{"/system/bin/svc", "data",
                            enabled ? "enable" : "disable"});
                    return true;
                case "dnd":
                    run(new String[]{"/system/bin/cmd", "notification", "set_dnd",
                            enabled ? "on" : "off"});
                    return true;
                case "dark_mode":
                    run(new String[]{"/system/bin/cmd", "uimode", "night",
                            enabled ? "yes" : "no"});
                    return true;
                case "auto_rotate":
                    run(new String[]{"/system/bin/settings", "put", "system",
                            "accelerometer_rotation", enabled ? "1" : "0"});
                    return true;
                case "location":
                    run(new String[]{"/system/bin/cmd", "location",
                            "set-location-enabled", enabled ? "true" : "false"});
                    return true;
                case "wireless_adb":
                    run(new String[]{"/system/bin/settings", "put", "global",
                            "adb_wifi_enabled", enabled ? "1" : "0"});
                    return true;
                case "mute":
                    getShellAudioManager().setRingerMode(enabled
                            ? AudioManager.RINGER_MODE_SILENT : AudioManager.RINGER_MODE_NORMAL);
                    return true;
                default:
                    return false;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.w("BoxScreenService", "setSystemToggle failed id=" + toggleId + " enabled=" + enabled, e);
            return false;
        }
    }

    @Override
    public synchronized void cycleRingerMode() {
        try {
            AudioManager audio = getShellAudioManager();
            int next;
            switch (audio.getRingerMode()) {
                case AudioManager.RINGER_MODE_NORMAL:
                    next = AudioManager.RINGER_MODE_VIBRATE;
                    break;
                case AudioManager.RINGER_MODE_VIBRATE:
                    next = AudioManager.RINGER_MODE_SILENT;
                    break;
                default:
                    next = AudioManager.RINGER_MODE_NORMAL;
            }
            audio.setRingerMode(next);
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.w("BoxScreenService", "Failed to change ringer mode", e);
        }
    }

    private static String run(String[] args) {
        Process process = null;
        try {
            process = new ProcessBuilder(args).redirectErrorStream(true).start();
            if (!process.waitFor(8, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new IllegalStateException("System command timed out");
            }
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int count;
            while ((count = process.getInputStream().read(buffer)) != -1) bytes.write(buffer, 0, count);
            byte[] output = bytes.toByteArray();
            String result = new String(output).trim();
            if (process.exitValue() != 0 || result.contains("Error:") || result.contains("Exception")) {
                throw new IllegalStateException(result);
            }
            return result;
        } catch (Exception e) {
            throw new IllegalStateException("System command failed: " + e.getMessage(), e);
        } finally {
            if (process != null) process.destroy();
        }
    }
}
