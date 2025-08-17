package com.example.pdfchat.utils;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.appcompat.app.AppCompatDelegate;

/**
 * Utility class for managing app themes and dark/light mode switching
 */
public class ThemeManager {
    
    private static final String PREFS_NAME = "theme_prefs";
    private static final String KEY_THEME_MODE = "theme_mode";
    
    // Theme modes
    public static final int THEME_AUTO = 0;
    public static final int THEME_LIGHT = 1;
    public static final int THEME_DARK = 2;
    
    private static ThemeManager instance;
    private SharedPreferences prefs;
    
    private ThemeManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
    
    public static ThemeManager getInstance(Context context) {
        if (instance == null) {
            instance = new ThemeManager(context);
        }
        return instance;
    }
    
    /**
     * Apply the saved theme or default auto theme
     */
    public void applyTheme() {
        int themeMode = getThemeMode();
        switch (themeMode) {
            case THEME_LIGHT:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                break;
            case THEME_DARK:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                break;
            case THEME_AUTO:
            default:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                break;
        }
    }
    
    /**
     * Toggle between light and dark themes
     */
    public void toggleTheme() {
        int currentMode = getCurrentNightMode();
        if (currentMode == AppCompatDelegate.MODE_NIGHT_YES) {
            setThemeMode(THEME_LIGHT);
        } else {
            setThemeMode(THEME_DARK);
        }
        applyTheme();
    }
    
    /**
     * Set specific theme mode
     */
    public void setThemeMode(int themeMode) {
        prefs.edit().putInt(KEY_THEME_MODE, themeMode).apply();
    }
    
    /**
     * Get saved theme mode
     */
    public int getThemeMode() {
        return prefs.getInt(KEY_THEME_MODE, THEME_AUTO);
    }
    
    /**
     * Check if current theme is dark
     */
    public boolean isDarkTheme() {
        return getCurrentNightMode() == AppCompatDelegate.MODE_NIGHT_YES;
    }
    
    /**
     * Get current night mode from AppCompatDelegate
     */
    private int getCurrentNightMode() {
        return AppCompatDelegate.getDefaultNightMode();
    }
    
    /**
     * Get theme name for display
     */
    public String getThemeName() {
        switch (getThemeMode()) {
            case THEME_LIGHT:
                return "Light";
            case THEME_DARK:
                return "Dark";
            case THEME_AUTO:
            default:
                return "Auto";
        }
    }
    
    /**
     * Get appropriate icon resource for current theme
     */
    public int getThemeToggleIcon() {
        if (isDarkTheme()) {
            return com.example.pdfchat.R.drawable.ic_light_mode;
        } else {
            return com.example.pdfchat.R.drawable.ic_dark_mode;
        }
    }
}
