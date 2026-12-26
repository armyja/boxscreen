package com.armyja.boxscreen;

import android.content.SharedPreferences;

/** Surface style and light/dark mode are independent preferences. */
enum ThemeStyle {
    SMARTISAN("smartisan", "锤子"),
    FROSTED("frosted", "磨砂玻璃"),
    CLEAR("clear", "清透玻璃");

    private static final String STYLE = "theme_style";
    private static final String LEGACY_GLASS = "glass_style";
    private final String key;
    final String label;

    ThemeStyle(String key, String label) {
        this.key = key;
        this.label = label;
    }

    static ThemeStyle read(SharedPreferences prefs) {
        String key = prefs.getString(STYLE, null);
        for (ThemeStyle style : values()) {
            if (style.key.equals(key)) return style;
        }
        return prefs.getBoolean(LEGACY_GLASS, false) ? FROSTED : SMARTISAN;
    }

    void save(SharedPreferences prefs) {
        prefs.edit().putString(STYLE, key)
                .putBoolean(LEGACY_GLASS, this != SMARTISAN).apply();
    }
}
