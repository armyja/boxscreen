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

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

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
 * custom shortcut tiles, and system toggle execution for BoxScreen's external pull-down panel.
 */
final class QuickTileManager {
    private static final String TAG = "BoxScreenTiles";
    private static final String PREF_ENABLED_TILES = "quick_tiles_enabled";
    private static final String PREF_BOXSCREEN_TILE_ADDED = "quick_tiles_boxscreen_added";
    private static final String PREF_COLUMNS = "quick_tiles_columns_v2";
    private static final String PREF_CUSTOM_TILES = "quick_tiles_custom_json";
    static final int COLUMNS_AUTO = 0;
    static final int DEFAULT_COLUMNS = COLUMNS_AUTO;

    static final String ID_WIFI = "wifi";
    static final String ID_BLUETOOTH = "bluetooth";
    static final String ID_MOBILE_DATA = "mobile_data";
    static final String ID_DND = "dnd";
    static final String ID_DARK_MODE = "dark_mode";
    static final String ID_AUTO_ROTATE = "auto_rotate";
    static final String ID_FLASHLIGHT = "flashlight";
    static final String ID_MUTE = "mute";
    static final String ID_LOCATION = "location";
    static final String ID_WIRELESS_ADB = "wireless_adb";
    static final String ID_JUMP_WIRELESS_ADB = "jump_wireless_adb";
    static final String ID_DEV_OPTIONS = "dev_options";
    static final String ID_HOTSPOT = "hotspot";
    static final String ID_NFC = "nfc_settings";
    static final String ID_SYSTEM_SETTINGS = "system_settings";
    static final String ID_APP_SETTINGS = "app_settings";
    static final String ID_INPUT_MODE = "input_mode";
    static final String ID_ORIENTATION = "orientation";
    static final String ID_SCREENSHOT = "screenshot";
    static final String ID_SPLIT = "split";
    static final String ID_DENSITY_COMPAT = "density_compat";
    private static final String ID_BOXSCREEN = "boxscreen";

    static final class TileSpec {
        final String id;
        final String label;
        final int iconRes;
        final boolean systemToggle;
        final boolean custom;
        final String settingsAction;
        final String settingsFragmentKey;
        final String targetPackage;
        final String targetClass;

        TileSpec(String id, String label, int iconRes, boolean systemToggle, boolean custom,
                String settingsAction, String settingsFragmentKey,
                String targetPackage, String targetClass) {
            this.id = id;
            this.label = label;
            this.iconRes = iconRes;
            this.systemToggle = systemToggle;
            this.custom = custom;
            this.settingsAction = settingsAction;
            this.settingsFragmentKey = settingsFragmentKey;
            this.targetPackage = targetPackage;
            this.targetClass = targetClass;
        }
    }

    private static final Map<String, TileSpec> BUILTIN_REGISTRY = new LinkedHashMap<>();
    private static final List<String> DEFAULT_ENABLED = Arrays.asList(
            ID_WIFI, ID_BLUETOOTH, ID_DND, ID_DARK_MODE,
            ID_INPUT_MODE, ID_ORIENTATION, ID_SCREENSHOT, ID_SPLIT, ID_BOXSCREEN);

    static {
        registerBuiltin(ID_WIFI, "Wi-Fi", R.drawable.ic_qs_wifi, true, Settings.ACTION_WIFI_SETTINGS, null);
        registerBuiltin(ID_BLUETOOTH, "蓝牙", R.drawable.ic_qs_bluetooth, true, Settings.ACTION_BLUETOOTH_SETTINGS, null);
        registerBuiltin(ID_MOBILE_DATA, "移动数据", R.drawable.ic_qs_data, true, Settings.ACTION_DATA_ROAMING_SETTINGS, null);
        registerBuiltin(ID_DND, "勿扰模式", R.drawable.ic_qs_dnd, true, "android.settings.ZEN_MODE_PRIORITY_SETTINGS", null);
        registerBuiltin(ID_DARK_MODE, "深色模式", R.drawable.ic_qs_dark_mode, true, Settings.ACTION_DISPLAY_SETTINGS, null);
        registerBuiltin(ID_AUTO_ROTATE, "自动旋转", R.drawable.ic_qs_auto_rotate, true, Settings.ACTION_DISPLAY_SETTINGS, null);
        registerBuiltin(ID_FLASHLIGHT, "手电筒", R.drawable.ic_qs_flashlight, true, null, null);
        registerBuiltin(ID_MUTE, "声音模式", R.drawable.ic_qs_mute, true, Settings.ACTION_SOUND_SETTINGS, null);
        registerBuiltin(ID_LOCATION, "位置信息", R.drawable.ic_qs_location, true, Settings.ACTION_LOCATION_SOURCE_SETTINGS, null);
        registerBuiltin(ID_WIRELESS_ADB, "无线调试", R.drawable.ic_qs_dev, true, Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, "toggle_adb_wireless");
        registerBuiltin(ID_JUMP_WIRELESS_ADB, "定位无线调试", R.drawable.ic_qs_dev, false, Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, "toggle_adb_wireless");
        registerBuiltin(ID_DEV_OPTIONS, "开发者选项", R.drawable.ic_qs_dev, false, Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, null);
        registerBuiltin(ID_HOTSPOT, "个人热点", R.drawable.ic_qs_wifi, false, "android.settings.TETHER_SETTINGS", null);
        registerBuiltin(ID_NFC, "NFC 设置", R.drawable.ic_qs_settings, false, Settings.ACTION_NFC_SETTINGS, null);
        registerBuiltin(ID_SYSTEM_SETTINGS, "系统设置", R.drawable.ic_qs_settings, false, Settings.ACTION_SETTINGS, null);
        registerBuiltin(ID_APP_SETTINGS, "应用管理", R.drawable.ic_qs_settings, false, Settings.ACTION_APPLICATION_SETTINGS, null);
        registerBuiltin(ID_INPUT_MODE, "鼠/触模式", R.drawable.ic_touch_app, false, null, null);
        registerBuiltin(ID_ORIENTATION, "横/竖屏", R.drawable.ic_screen_orientation, false, null, null);
        registerBuiltin(ID_SCREENSHOT, "外屏截屏", R.drawable.ic_screenshot, false, null, null);
        registerBuiltin(ID_SPLIT, "外屏分屏", R.drawable.ic_qs_split, false, null, null);
        registerBuiltin(ID_DENSITY_COMPAT, "DPI 同步", R.drawable.ic_qs_density_sync, false, null, null);
        BUILTIN_REGISTRY.put(ID_BOXSCREEN, new TileSpec(ID_BOXSCREEN, "BoxScreen",
                R.drawable.ic_qs_boxscreen, false, false, null, null,
                "com.armyja.boxscreen", MainActivity.class.getName()));
    }

    private static void registerBuiltin(String id, String label, int iconRes, boolean systemToggle,
            String settingsAction, String fragmentKey) {
        BUILTIN_REGISTRY.put(id, new TileSpec(
                id, label, iconRes, systemToggle, false, settingsAction, fragmentKey, null, null));
    }

    private final Context appContext;
    private final SharedPreferences prefs;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService toggleExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "boxscreen-qs-toggle");
        t.setDaemon(true);
        return t;
    });

    private final Map<String, TileSpec> customTiles = new LinkedHashMap<>();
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

    private TileSpec findSpec(String id) {
        TileSpec spec = BUILTIN_REGISTRY.get(id);
        return spec != null ? spec : customTiles.get(id);
    }

    void reloadFromPrefs() {
        loadCustomTiles();
        enabledIds.clear();
        String saved = prefs.getString(PREF_ENABLED_TILES, null);
        if (saved == null) {
            enabledIds.addAll(DEFAULT_ENABLED);
        } else if (!saved.trim().isEmpty()) {
            for (String token : saved.split(",")) {
                String id = token.trim();
                if (findSpec(id) != null && !enabledIds.contains(id)) {
                    enabledIds.add(id);
                }
            }
        }
        int cols = prefs.getInt(PREF_COLUMNS, DEFAULT_COLUMNS);
        columns = normalizeColumns(cols);
        if (saved != null && !prefs.getBoolean(PREF_BOXSCREEN_TILE_ADDED, false)) {
            if (!enabledIds.contains(ID_BOXSCREEN)) enabledIds.add(ID_BOXSCREEN);
            savePrefs();
        }
    }

    private void loadCustomTiles() {
        customTiles.clear();
        String json = prefs.getString(PREF_CUSTOM_TILES, "");
        if (TextUtils.isEmpty(json)) return;
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.optJSONObject(i);
                if (obj == null) continue;
                String id = obj.optString("id", "").trim();
                String label = obj.optString("label", "").trim();
                String action = obj.optString("action", "").trim();
                String fragmentKey = obj.optString("fragmentKey", "").trim();
                String pkg = obj.optString("pkg", "").trim();
                String cls = obj.optString("cls", "").trim();
                if (id.isEmpty() || label.isEmpty()) continue;
                if (action.isEmpty() && pkg.isEmpty()) continue;
                int icon = !action.isEmpty()
                        ? (action.contains("DEVELOPMENT") ? R.drawable.ic_qs_dev : R.drawable.ic_qs_settings)
                        : R.drawable.ic_qs_split;
                customTiles.put(id, new TileSpec(
                        id, label, icon, false, true,
                        action.isEmpty() ? null : action,
                        fragmentKey.isEmpty() ? null : fragmentKey,
                        pkg.isEmpty() ? null : pkg,
                        cls.isEmpty() ? null : cls));
            }
        } catch (JSONException e) {
            Log.w(TAG, "Failed parsing custom tiles JSON", e);
        }
    }

    private void saveCustomTiles() {
        JSONArray array = new JSONArray();
        for (TileSpec spec : customTiles.values()) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("id", spec.id);
                obj.put("label", spec.label);
                if (spec.settingsAction != null) obj.put("action", spec.settingsAction);
                if (spec.settingsFragmentKey != null) obj.put("fragmentKey", spec.settingsFragmentKey);
                if (spec.targetPackage != null) obj.put("pkg", spec.targetPackage);
                if (spec.targetClass != null) obj.put("cls", spec.targetClass);
                array.put(obj);
            } catch (JSONException ignored) {}
        }
        prefs.edit().putString(PREF_CUSTOM_TILES, array.toString()).apply();
    }

    private static int normalizeColumns(int cols) {
        if (cols == 4 || cols == 5 || cols == 6) return cols;
        return COLUMNS_AUTO;
    }

    private void savePrefs() {
        prefs.edit()
                .putString(PREF_ENABLED_TILES, TextUtils.join(",", enabledIds))
                .putBoolean(PREF_BOXSCREEN_TILE_ADDED, true)
                .putInt(PREF_COLUMNS, columns)
                .apply();
    }

    int getColumns() {
        return columns;
    }

    void setColumns(int cols) {
        int clamped = normalizeColumns(cols);
        if (clamped == columns) return;
        columns = clamped;
        savePrefs();
        if (onStateChanged != null) onStateChanged.run();
    }

    TileSpec addCustomSettingsTile(String label, String action, String fragmentKey) {
        String cleanLabel = label == null ? "" : label.trim();
        String cleanAction = action == null ? "" : action.trim();
        String cleanKey = fragmentKey == null ? "" : fragmentKey.trim();
        if (cleanLabel.isEmpty() || cleanAction.isEmpty()) return null;
        String id = "custom_" + System.currentTimeMillis();
        int icon = cleanAction.contains("DEVELOPMENT") ? R.drawable.ic_qs_dev : R.drawable.ic_qs_settings;
        TileSpec spec = new TileSpec(
                id, cleanLabel, icon, false, true,
                cleanAction, cleanKey.isEmpty() ? null : cleanKey, null, null);
        customTiles.put(id, spec);
        enabledIds.add(id);
        saveCustomTiles();
        savePrefs();
        if (onStateChanged != null) onStateChanged.run();
        return spec;
    }

    TileSpec addCustomAppTile(String label, String packageName, String className) {
        String cleanLabel = label == null ? "" : label.trim();
        String cleanPkg = packageName == null ? "" : packageName.trim();
        String cleanCls = className == null ? "" : className.trim();
        if (cleanLabel.isEmpty() || cleanPkg.isEmpty() || cleanCls.isEmpty()) return null;
        String id = "custom_app_" + System.currentTimeMillis();
        TileSpec spec = new TileSpec(
                id, cleanLabel, R.drawable.ic_qs_split, false, true,
                null, null, cleanPkg, cleanCls);
        customTiles.put(id, spec);
        enabledIds.add(id);
        saveCustomTiles();
        savePrefs();
        if (onStateChanged != null) onStateChanged.run();
        return spec;
    }

    void removeCustomTile(String id) {
        if (!customTiles.containsKey(id)) return;
        customTiles.remove(id);
        enabledIds.remove(id);
        if (enabledIds.isEmpty()) enabledIds.addAll(DEFAULT_ENABLED);
        saveCustomTiles();
        savePrefs();
        if (onStateChanged != null) onStateChanged.run();
    }

    List<TileSpec> enabledTiles() {
        List<TileSpec> out = new ArrayList<>(enabledIds.size());
        for (String id : enabledIds) {
            TileSpec spec = findSpec(id);
            if (spec != null) out.add(spec);
        }
        return Collections.unmodifiableList(out);
    }

    List<TileSpec> allTilesOrdered() {
        List<TileSpec> out = new ArrayList<>(BUILTIN_REGISTRY.size() + customTiles.size());
        for (String id : enabledIds) {
            TileSpec spec = findSpec(id);
            if (spec != null) out.add(spec);
        }
        for (TileSpec spec : BUILTIN_REGISTRY.values()) {
            if (!enabledIds.contains(spec.id)) out.add(spec);
        }
        for (TileSpec spec : customTiles.values()) {
            if (!enabledIds.contains(spec.id)) out.add(spec);
        }
        return Collections.unmodifiableList(out);
    }

    boolean isEnabled(String id) {
        return enabledIds.contains(id);
    }

    void setEnabled(String id, boolean enabled) {
        if (findSpec(id) == null) return;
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
            case ID_LOCATION:
                return Settings.Secure.getInt(appContext.getContentResolver(),
                        Settings.Secure.LOCATION_MODE, Settings.Secure.LOCATION_MODE_OFF)
                        != Settings.Secure.LOCATION_MODE_OFF;
            case ID_WIRELESS_ADB:
                return Settings.Global.getInt(appContext.getContentResolver(), "adb_wifi_enabled", 0) != 0;
            case ID_FLASHLIGHT:
                return torchOn;
            default:
                return false;
        }
    }

    boolean swapEnabledTiles(String id, String targetId) {
        int from = enabledIds.indexOf(id);
        int to = enabledIds.indexOf(targetId);
        if (from < 0 || to < 0 || from == to) return false;
        Collections.swap(enabledIds, from, to);
        savePrefs();
        if (onStateChanged != null) onStateChanged.run();
        return true;
    }

    int ringerMode() {
        AudioManager audio = appContext.getSystemService(AudioManager.class);
        return audio == null ? -1 : audio.getRingerMode();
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
                if (ID_MUTE.equals(id)) {
                    displayService.cycleRingerMode();
                } else {
                    displayService.setSystemToggle(id, next);
                }
            } catch (RemoteException | RuntimeException e) {
                Log.w(TAG, "setSystemToggle failed for " + id, e);
            }
            if (onResult != null) {
                mainHandler.post(onResult);
                mainHandler.postDelayed(onResult, 350);
            }
        });
    }

    boolean openTileSettings(TileSpec spec, IDisplayService displayService, Runnable onComplete) {
        if (spec == null || TextUtils.isEmpty(spec.settingsAction) || displayService == null) {
            return false;
        }
        String action = spec.settingsAction;
        String fragmentKey = spec.settingsFragmentKey;
        toggleExecutor.execute(() -> {
            try {
                displayService.launchSettingsAction(action, fragmentKey);
            } catch (RemoteException | RuntimeException e) {
                Log.w(TAG, "launchSettingsAction failed for " + action, e);
            }
            if (onComplete != null) mainHandler.post(onComplete);
        });
        return true;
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
