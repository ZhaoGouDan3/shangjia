package com.pitchboard.football.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

/**
 * Persists and applies in-app theme mode (System / Light / Dark) and language
 * (System / zh-CN / en / es / pt) using AndroidX AppCompatDelegate without restarting the app.
 */
public final class AppSettings {

    private static final String PREFS_NAME = "pitchboard_settings";
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_LANGUAGE_TAG = "language_tag";

    public static final String LANG_SYSTEM = "";
    public static final String LANG_ZH = "zh-CN";
    public static final String LANG_EN = "en";
    public static final String LANG_ES = "es";
    public static final String LANG_PT = "pt";

    private AppSettings() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static int getThemeMode(Context context) {
        return prefs(context).getInt(KEY_THEME_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    public static void setThemeMode(Context context, int mode) {
        int current = getThemeMode(context);
        prefs(context).edit().putInt(KEY_THEME_MODE, mode).apply();
        if (current != mode || AppCompatDelegate.getDefaultNightMode() != mode) {
            AppCompatDelegate.setDefaultNightMode(mode);
        }
    }

    public static String getLanguageTag(Context context) {
        // Prefer AppCompatDelegate's active locales if already set (syncs with Android 13+ system per-app language)
        LocaleListCompat active = AppCompatDelegate.getApplicationLocales();
        if (active != null && !active.isEmpty()) {
            String tags = active.toLanguageTags();
            if (tags != null && !tags.isEmpty()) {
                return normalizeTag(tags);
            }
        }
        return normalizeTag(prefs(context).getString(KEY_LANGUAGE_TAG, LANG_SYSTEM));
    }

    public static void setLanguageTag(Context context, String languageTag) {
        String normalized = normalizeTag(languageTag);
        prefs(context).edit().putString(KEY_LANGUAGE_TAG, normalized).apply();
        LocaleListCompat target = normalized.isEmpty()
                ? LocaleListCompat.getEmptyLocaleList()
                : LocaleListCompat.forLanguageTags(normalized);
        LocaleListCompat current = AppCompatDelegate.getApplicationLocales();
        if (!target.equals(current)) {
            AppCompatDelegate.setApplicationLocales(target);
        }
    }

    public static void applySavedSettings(Context context) {
        int mode = prefs(context).getInt(KEY_THEME_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        AppCompatDelegate.setDefaultNightMode(mode);

        String savedLang = normalizeTag(prefs(context).getString(KEY_LANGUAGE_TAG, LANG_SYSTEM));
        if (!savedLang.isEmpty()) {
            LocaleListCompat target = LocaleListCompat.forLanguageTags(savedLang);
            if (!target.equals(AppCompatDelegate.getApplicationLocales())) {
                AppCompatDelegate.setApplicationLocales(target);
            }
        }
    }

    public static String normalizeTag(String raw) {
        if (raw == null) return LANG_SYSTEM;
        String lower = raw.trim().toLowerCase();
        if (lower.isEmpty()) return LANG_SYSTEM;
        if (lower.startsWith("zh")) return LANG_ZH;
        if (lower.startsWith("es")) return LANG_ES;
        if (lower.startsWith("pt")) return LANG_PT;
        if (lower.startsWith("en")) return LANG_EN;
        return LANG_SYSTEM;
    }
}
