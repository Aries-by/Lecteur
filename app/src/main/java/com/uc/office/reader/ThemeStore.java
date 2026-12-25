package com.uc.office.reader;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * User-selectable app appearance: follow system, light or dark.
 */
public final class ThemeStore {
    public static final int MODE_SYSTEM = 0;
    public static final int MODE_LIGHT = 1;
    public static final int MODE_DARK = 2;

    private static final String PREFS = "reader_settings";
    private static final String KEY_THEME = "theme_mode";

    private ThemeStore() {
    }

    public static int getMode(Context ctx) {
        if (ctx == null) {
            return MODE_SYSTEM;
        }
        int mode = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_THEME, MODE_SYSTEM);
        if (mode != MODE_LIGHT && mode != MODE_DARK) {
            mode = MODE_SYSTEM;
        }
        return mode;
    }

    public static void setMode(Context ctx, int mode) {
        if (ctx == null) {
            return;
        }
        if (mode != MODE_LIGHT && mode != MODE_DARK) {
            mode = MODE_SYSTEM;
        }
        SharedPreferences.Editor ed = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        ed.putInt(KEY_THEME, mode);
        ed.apply();
    }

    public static String label(int mode) {
        if (mode == MODE_LIGHT) {
            return "浅色";
        }
        if (mode == MODE_DARK) {
            return "深色";
        }
        return "跟随系统";
    }
}
