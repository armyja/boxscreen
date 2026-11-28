package com.armyja.boxscreen;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;

import org.xmlpull.v1.XmlPullParser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Loads standard ADW/Nova-compatible appfilter.xml mappings from installed icon packs. */
final class IconPackManager {
    private static final String TAG = "BoxScreenIconPack";
    private static final String[] ICON_PACK_ACTIONS = {
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "org.adw.ActivityStarter.THEMES",
            "com.anddoes.launcher.THEME",
            "com.teslacoilsw.launcher.THEME",
            "com.gau.go.launcherex.theme",
            "com.fede.launcher.THEME",
            "com.atom.launcher.THEME"
    };
    private static final String[] ICONS_META_KEYS = {
            "org.adw.launcher.icons",
            "com.novalauncher.icons",
            "com.anddoes.launcher.icons",
            "com.teslacoilsw.launcher.icons"
    };

    static final class PackInfo {
        final String packageName;
        final String label;

        PackInfo(String packageName, String label) {
            this.packageName = packageName;
            this.label = label;
        }
    }

    private final Context context;
    private String selectedPackage;
    private Context packContext;
    private Resources packResources;
    private final Map<String, String> drawableByComponent = new HashMap<>();
    private final Map<String, String> drawableByPackage = new HashMap<>();

    IconPackManager(Context context) {
        this.context = context.getApplicationContext();
    }

    static List<PackInfo> discover(Context context) {
        PackageManager pm = context.getPackageManager();
        LinkedHashMap<String, PackInfo> packs = new LinkedHashMap<>();
        for (String action : ICON_PACK_ACTIONS) {
            Intent intent = new Intent(action).addCategory(Intent.CATEGORY_DEFAULT);
            List<ResolveInfo> matches;
            if (Build.VERSION.SDK_INT >= 33) {
                matches = pm.queryIntentActivities(intent,
                        PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY));
            } else {
                //noinspection deprecation
                matches = pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY);
            }
            for (ResolveInfo match : matches) {
                if (match.activityInfo == null || match.activityInfo.packageName == null) continue;
                String packageName = match.activityInfo.packageName;
                if (packageName.equals(context.getPackageName()) || packs.containsKey(packageName)) continue;
                try {
                    ApplicationInfo info = pm.getApplicationInfo(packageName, 0);
                    String label = String.valueOf(pm.getApplicationLabel(info));
                    packs.put(packageName, new PackInfo(packageName, label));
                } catch (PackageManager.NameNotFoundException | RuntimeException ignored) { }
            }
        }
        ArrayList<PackInfo> result = new ArrayList<>(packs.values());
        Collections.sort(result, Comparator.comparing(p -> p.label, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    void select(String packageName) {
        if (packageName == null) packageName = "";
        if (packageName.equals(selectedPackage) && (packageName.isEmpty() || packResources != null)) return;
        selectedPackage = packageName;
        packContext = null;
        packResources = null;
        drawableByComponent.clear();
        drawableByPackage.clear();
        if (selectedPackage.isEmpty()) return;
        try {
            packContext = context.createPackageContext(selectedPackage, 0);
            packResources = packContext.getResources();
            loadAppFilter();
            Log.i(TAG, "loaded icon pack " + selectedPackage + " mappings=" + drawableByComponent.size());
        } catch (PackageManager.NameNotFoundException | RuntimeException e) {
            Log.w(TAG, "could not load icon pack " + selectedPackage, e);
            packContext = null;
            packResources = null;
        }
    }

    Drawable loadIcon(String targetPackage, String activityClass) {
        if (packContext == null || packResources == null || targetPackage == null) return null;
        String drawableName = null;
        if (activityClass != null) {
            drawableName = drawableByComponent.get(componentKey(targetPackage, activityClass));
        }
        if (drawableName == null) drawableName = drawableByPackage.get(targetPackage);
        if (drawableName == null) return null;
        try {
            int id = packResources.getIdentifier(drawableName, "drawable", selectedPackage);
            if (id == 0) id = packResources.getIdentifier(drawableName, "mipmap", selectedPackage);
            if (id == 0) return null;
            Drawable icon = Build.VERSION.SDK_INT >= 21
                    ? packResources.getDrawable(id, packContext.getTheme())
                    : packResources.getDrawable(id);
            return icon == null ? null : icon.mutate();
        } catch (RuntimeException e) {
            Log.w(TAG, "icon resource not found pack=" + selectedPackage + " drawable=" + drawableName, e);
            return null;
        }
    }

    private void loadAppFilter() {
        if (packResources == null) return;
        int xmlId = findAppFilterResource();
        if (xmlId == 0) return;
        XmlResourceParser parser = null;
        try {
            parser = packResources.getXml(xmlId);
            int event;
            while ((event = parser.next()) != XmlPullParser.END_DOCUMENT) {
                if (event != XmlPullParser.START_TAG || !"item".equals(parser.getName())) continue;
                String component = parser.getAttributeValue(null, "component");
                String drawable = parser.getAttributeValue(null, "drawable");
                if (component == null || drawable == null || drawable.isEmpty()) continue;
                String normalized = component.trim();
                if (normalized.startsWith("ComponentInfo{") && normalized.endsWith("}")) {
                    normalized = normalized.substring("ComponentInfo{".length(), normalized.length() - 1);
                }
                int slash = normalized.indexOf('/');
                if (slash <= 0 || slash == normalized.length() - 1) continue;
                String targetPackage = normalized.substring(0, slash);
                String className = normalized.substring(slash + 1);
                if (className.startsWith(".")) className = targetPackage + className;
                drawableByComponent.put(componentKey(targetPackage, className), drawable);
                drawableByPackage.putIfAbsent(targetPackage, drawable);
            }
        } catch (Exception e) {
            Log.w(TAG, "could not parse icon pack appfilter " + selectedPackage, e);
        } finally {
            if (parser != null) parser.close();
        }
    }

    private int findAppFilterResource() {
        try {
            ApplicationInfo appInfo;
            if (Build.VERSION.SDK_INT >= 33) {
                appInfo = context.getPackageManager().getApplicationInfo(selectedPackage,
                        PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA));
            } else {
                //noinspection deprecation
                appInfo = context.getPackageManager().getApplicationInfo(selectedPackage, PackageManager.GET_META_DATA);
            }
            Bundle metadata = appInfo.metaData;
            if (metadata != null) {
                for (String key : ICONS_META_KEYS) {
                    Object value = metadata.get(key);
                    if (value instanceof Number) {
                        int id = ((Number) value).intValue();
                        if (id != 0) return id;
                    }
                    if (value instanceof String) {
                        int id = packResources.getIdentifier((String) value, "xml", selectedPackage);
                        if (id != 0) return id;
                    }
                }
            }
        } catch (PackageManager.NameNotFoundException | RuntimeException e) {
            Log.w(TAG, "could not read icon pack metadata " + selectedPackage, e);
        }
        int id = packResources.getIdentifier("appfilter", "xml", selectedPackage);
        if (id == 0) id = packResources.getIdentifier("app_filter", "xml", selectedPackage);
        return id;
    }

    private static String componentKey(String packageName, String activityClass) {
        return packageName + "/" + activityClass;
    }
}
