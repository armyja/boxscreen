package com.armyja.boxscreen;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import android.os.RemoteException;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Manages the user-customizable Quick Settings tile registry, order, column count,
 * and system toggle execution for BoxScreen's external pull-down panel.
 */
final class QuickTileManager {
    private static final String TAG = "BoxScreenTiles";
    private static final String PREF_ENABLED_TILES = "quick_tiles_enabled";
    private static final String PREF_COLUMNS = "quick_tiles_columns";
    static final int DEFAULT_COLUMNS = 4;

    static final String ID_WIFI = "wifi";
    static final String ID_BLUETOOTH = "bluetooth";
    static final String ID_MOBILE_DATA = "mobile_data";
    static final String ID_DND = "dnd";
    static final String ID_DARK_MODE = "dark_mode";
    static final String ID_AUTO_ROTATE = "auto_rotate";
    static final String ID_FLASHLIGHT = "flashlight";
    static final String ID_MUTE = "mute";
    static final String ID_INPUT_MODE = "input_mode";
    static final String ID_ORIENTATION = "orientation";
    static final String ID_SCREENSHOT = "screenshot";
    static final String ID_SPLIT = "split";
    static final String ID_DENSITY_COMPAT = "density_compat";

    static final class TileSpec {
        final String id;
        final String label;
        final int iconRes;
        final boolean systemToggle;

        TileSpec(String id, String label, int iconRes, boolean systemToggle) {
            this.id = id;
            this.label = label;
            this.iconRes = iconRes;
            this.systemToggle = systemToggle;
        }
    }

    private static final Map<String, TileSpec> REGISTRY = new LinkedHashMap<>();
    private static final List<String> DEFAULT_ENABLED = Arrays.asList(
            ID_WIFI, ID_BLUETOOTH, ID_DND, ID_DARK_MODE,
            ID_INPUT_MODE, ID_ORIENTATION, ID_SCREENSHOT, ID_SPLIT);

    static {
        register(ID_WIFI, "Wi-Fi", R.drawable.ic_qs_wifi, true);
        register(ID_BLUETOOTH, "蓝牙", R.drawable.ic_qs_bluetooth, true);
        register(ID_MOBILE_DATA, "移动数据", R.drawable.ic_qs_data, true);
        register(ID_DND, "勿扰模式", R.drawable.ic_qs_dnd, true);
        register(ID_DARK_MODE, "深色模式", R.drawable.ic_qs_dark_mode, true);
        register(ID_AUTO_ROTATE, "自动旋转", R.drawable.ic_qs_auto_rotate, true);
        register(ID_FLASHLIGHT, "手电筒", R.drawable.ic_qs_flashlight, true);
        register(ID_MUTE, "静音", R.drawable.ic_qs_mute, true);
        register(ID_INPUT_MODE, "鼠/触模式", R.drawable.ic_touch_app, false);
        register(ID_ORIENTATION, "横/竖屏", R.drawable.ic_screen_orientation, false);
        register(ID_SCREENSHOT, "外屏截屏", R.drawable.ic_screenshot, false);
        register(ID_SPLIT, "外屏分屏", R.drawable.ic_qs_split, false);
        register(ID_DENSITY_COMPAT, "DPI 同步", R.drawable.ic_qs_density_sync, false);
    }

    private static void register(String id, String label, int iconRes, boolean systemToggle) {
        REGISTRY.put(id, new TileSpec(id, label, iconRes, systemToggle));
    }

    private final Context appContext;
    private final SharedPreferences prefs;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService toggleExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "boxscreen-qs-toggle");
        t.setDaemon(true);
        return t;
    });

    private final List<String> enabledIds = new ArrayList<>();
    private int columns = DEFAULT_COLUMNS;
    private String torchCameraId;
    private volatile boolean torchOn;
    private Runnable onStateChanged;

    private final CameraManager.TorchCallback torchCallback = new CameraManager.TorchCallback() {
        @Override
        public void onTorchModeChanged(String cameraId, boolean enabled) {
            if (torchCameraId == null || cameraId.equals(torchCameraId)) {
                torchOn = enabled;
                if (onStateChanged != null) mainHandler.post(onStateChanged);
            }
        }
    };

    QuickTileManager(Context context, SharedPreferences prefs, Runnable onStateChanged) {
        this.appContext = context.getApplicationContext();
        this.prefs = prefs;
        this.onStateChanged = onStateChanged;
        reloadFromPrefs();
        initTorchWatcher();
    }

    void setOnStateChanged(Runnable callback) {
        this.onStateChanged = callback;
    }

    void release() {
        CameraManager cm = (CameraManager) appContext.getSystemService(Context.CAMERA_SERVICE);
        if (cm != null) {
            try { cm.unregisterTorchCallback(torchCallback); } catch (RuntimeException ignored) {}
        }
        toggleExecutor.shutdownNow();
    }

    void reloadFromPrefs() {
        enabledIds.clear();
        String saved = prefs.getString(PREF_ENABLED_TILES, null);
        if (saved == null) {
            enabledIds.addAll(DEFAULT_ENABLED);
        } else if (!saved.trim().isEmpty()) {
            for (String token : saved.split(",")) {
                String id = token.trim();
                if (REGISTRY.containsKey(id) && !enabledIds.contains(id)) {
                    enabledIds.add(id);
                }
            }
        }
        int cols = prefs.getInt(PREF_COLUMNS, DEFAULT_COLUMNS);
        columns = Math.max(3, Math.min(5, cols));
    }

    private void savePrefs() {
        prefs.edit()
                .putString(PREF_ENABLED_TILES, TextUtils.join(",", enabledIds))
                .putInt(PREF_COLUMNS, columns)
                .apply();
    }

    int getColumns() {
        return columns;
    }

    void setColumns(int cols) {
        int clamped = Math.max(3, Math.min(5, cols));
        if (clamped == columns) return;
        columns = clamped;
        savePrefs();
        if (onStateChanged != null) onStateChanged.run();
    }

    List<TileSpec> enabledTiles() {
        List<TileSpec> out = new ArrayList<>(enabledIds.size());
        for (String id : enabledIds) {
            TileSpec spec = REGISTRY.get(id);
            if (spec != null) out.add(spec);
        }
        return Collections.unmodifiableList(out);
    }

    List<TileSpec> allTilesOrdered() {
        List<TileSpec> out = new ArrayList<>(REGISTRY.size());
        for (String id : enabledIds) {
            TileSpec spec = REGISTRY.get(id);
            if (spec != null) out.add(spec);
        }
        for (TileSpec spec : REGISTRY.values()) {
            if (!enabledIds.contains(spec.id)) out.add(spec);
        }
        return Collections.unmodifiableList(out);
    }

    boolean isEnabled(String id) {
        return enabledIds.contains(id);
    }

    void setEnabled(String id, boolean enabled) {
        if (!REGISTRY.containsKey(id)) return;
        if (enabled) {
            if (!enabledIds.contains(id)) enabledIds.add(id);
        } else {
            if (enabledIds.size() <= 1 && enabledIds.contains(id)) return;
            enabledIds.remove(id);
        }
        savePrefs();
        if (onStateChanged != null) onStateChanged.run();
    }

    void moveEnabledTile(String id, int delta) {
        int idx = enabledIds.indexOf(id);
        if (idx < 0) return;
        int next = idx + delta;
        if (next < 0 || next >= enabledIds.size()) return;
        Collections.swap(enabledIds, idx, next);
        savePrefs();
        if (onStateChanged != null) onStateChanged.run();
    }

    void resetDefaults() {
        enabledIds.clear();
        enabledIds.addAll(DEFAULT_ENABLED);
        columns = DEFAULT_COLUMNS;
        savePrefs();
        if (onStateChanged != null) onStateChanged.run();
    }

    boolean isSystemTileActive(String id) {
        switch (id) {
            case ID_WIFI: {
                WifiManager wm = (WifiManager) appContext.getSystemService(Context.WIFI_SERVICE);
                if (wm != null) {
                    try { return wm.isWifiEnabled(); } catch (SecurityException ignored) {}
                }
                return Settings.Global.getInt(appContext.getContentResolver(), Settings.Global.WIFI_ON, 0) != 0;
            }
            case ID_BLUETOOTH:
                return Settings.Global.getInt(appContext.getContentResolver(), Settings.Global.BLUETOOTH_ON, 0) != 0;
            case ID_MOBILE_DATA:
                return Settings.Global.getInt(appContext.getContentResolver(), "mobile_data", 0) != 0;
            case ID_DND:
                return Settings.Global.getInt(appContext.getContentResolver(), "zen_mode", 0) != 0;
            case ID_DARK_MODE:
                return (appContext.getResources().getConfiguration().uiMode
                        & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
            case ID_AUTO_ROTATE:
                return Settings.System.getInt(appContext.getContentResolver(),
                        Settings.System.ACCELEROMETER_ROTATION, 0) != 0;
            case ID_FLASHLIGHT:
                return torchOn;
            case ID_MUTE: {
                AudioManager am = (AudioManager) appContext.getSystemService(Context.AUDIO_SERVICE);
                return am != null && am.getRingerMode() != AudioManager.RINGER_MODE_NORMAL;
            }
            default:
                return false;
        }
    }

    void toggleSystemTile(String id, IDisplayService displayService, Runnable onResult) {
        boolean next = !isSystemTileActive(id);
        if (ID_FLASHLIGHT.equals(id)) {
            toggleFlashlight(next, onResult);
            return;
        }
        if (displayService == null) {
            Log.w(TAG, "Cannot toggle system tile without Shizuku service: " + id);
            return;
        }
        toggleExecutor.execute(() -> {
            try {
                displayService.setSystemToggle(id, next);
            } catch (RemoteException | RuntimeException e) {
                Log.w(TAG, "setSystemToggle failed for " + id, e);
            }
            if (onResult != null) {
                mainHandler.post(onResult);
                mainHandler.postDelayed(onResult, 350);
            }
        });
    }

    private void initTorchWatcher() {
        CameraManager cm = (CameraManager) appContext.getSystemService(Context.CAMERA_SERVICE);
        if (cm == null) return;
        try {
            for (String cid : cm.getCameraIdList()) {
                CameraCharacteristics chars = cm.getCameraCharacteristics(cid);
                Boolean hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                Integer facing = chars.get(CameraCharacteristics.LENS_FACING);
                if (Boolean.TRUE.equals(hasFlash) && facing != null
                        && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    torchCameraId = cid;
                    break;
                }
            }
            cm.registerTorchCallback(torchCallback, mainHandler);
        } catch (CameraAccessException | RuntimeException e) {
            Log.w(TAG, "Unable to watch torch state", e);
        }
    }

    private void toggleFlashlight(boolean enable, Runnable onResult) {
        CameraManager cm = (CameraManager) appContext.getSystemService(Context.CAMERA_SERVICE);
        if (cm == null || torchCameraId == null) return;
        try {
            cm.setTorchMode(torchCameraId, enable);
            torchOn = enable;
            if (onResult != null) onResult.run();
        } catch (CameraAccessException | RuntimeException e) {
            Log.w(TAG, "setTorchMode failed", e);
        }
    }
}
