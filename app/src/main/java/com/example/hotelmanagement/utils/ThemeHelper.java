package com.example.hotelmanagement.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import androidx.appcompat.app.AppCompatDelegate;

/**
 * Helper class to manage theme preferences
 */
public class ThemeHelper {
    private static final String PREFS_NAME = "theme_prefs";
    private static final String KEY_THEME_MODE = "theme_mode";

    // Constants for theme modes
    public static final int MODE_SYSTEM = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
    public static final int MODE_LIGHT = AppCompatDelegate.MODE_NIGHT_NO;
    public static final int MODE_DARK = AppCompatDelegate.MODE_NIGHT_YES;
    public static final int MODE_AUTO_TIME = AppCompatDelegate.MODE_NIGHT_AUTO_TIME;

    /**
     * Apply the saved theme mode
     */
    public static void applyTheme(Context context) {
        int themeMode = getThemeMode(context);
        AppCompatDelegate.setDefaultNightMode(themeMode);
    }

    /**
     * Save the user selected theme mode
     */
    public static void setThemeMode(Context context, int themeMode) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putInt(KEY_THEME_MODE, themeMode);
        editor.apply();
        
        // Apply the theme mode immediately
        AppCompatDelegate.setDefaultNightMode(themeMode);
    }

    /**
     * Get the saved theme mode
     */
    public static int getThemeMode(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        // Always default to light theme regardless of Android version
        return prefs.getInt(KEY_THEME_MODE, MODE_LIGHT);
    }
    
    /**
     * Check if dark theme is currently active
     */
    public static boolean isDarkTheme(Context context) {
        int currentMode = getThemeMode(context);
        if (currentMode == MODE_DARK) {
            return true;
        } else if (currentMode == MODE_LIGHT) {
            return false;
        } else {
            // For system mode or auto time mode, check the resources configuration
            int nightModeFlags = context.getResources().getConfiguration().uiMode & 
                    android.content.res.Configuration.UI_MODE_NIGHT_MASK;
            return nightModeFlags == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        }
    }
} 