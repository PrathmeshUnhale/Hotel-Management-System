package com.example.hotelmanagement.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Build;
import android.os.LocaleList;
import java.util.Locale;

/**
 * Helper class to manage language preferences
 */
public class LanguageHelper {
    private static final String PREFS_NAME = "language_prefs";
    private static final String KEY_LANGUAGE = "app_language";

    /**
     * Language codes
     */
    public static final String LANGUAGE_ENGLISH = "en";
    public static final String LANGUAGE_SPANISH = "es";
    public static final String LANGUAGE_FRENCH = "fr";
    public static final String LANGUAGE_MARATHI = "mr";
    public static final String LANGUAGE_HINDI = "hi";
    public static final String LANGUAGE_SYSTEM = "system";

    /**
     * Apply the saved language
     */
    public static Context applyLanguage(Context context) {
        String languageCode = getLanguageCode(context);
        
        System.out.println("======= LANGUAGE HELPER =======");
        System.out.println("Applying language: " + languageCode);
        System.out.println("Current system locale: " + Locale.getDefault().getLanguage());
        
        // Skip if system language is selected
        if (LANGUAGE_SYSTEM.equals(languageCode)) {
            System.out.println("Using system language");
            return context;
        }
        
        Context updatedContext = updateResources(context, languageCode);
        System.out.println("Language applied, new context locale: " + updatedContext.getResources().getConfiguration().getLocales().get(0).getLanguage());
        return updatedContext;
    }

    /**
     * Save the selected language and force an immediate locale refresh
     */
    public static void setLanguage(Context context, String languageCode) {
        System.out.println("======= LANGUAGE HELPER =======");
        System.out.println("Setting language to: " + languageCode);
        
        // Store the selected language code in SharedPreferences
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(KEY_LANGUAGE, languageCode);
        editor.apply();
        
        // Ensure that Locale is updated immediately for this process
        if (!LANGUAGE_SYSTEM.equals(languageCode)) {
            try {
                // Create and set the new locale
                Locale newLocale = new Locale(languageCode);
                
                // Set as default locale for Java operations
                Locale.setDefault(newLocale);
                
                // For API 24+ (Nougat and later), use LocaleList
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    LocaleList localeList = new LocaleList(newLocale);
                    LocaleList.setDefault(localeList);
                }
                
                // Force refresh of current resources using new locale
                Configuration config = new Configuration(context.getResources().getConfiguration());
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    config.setLocales(new LocaleList(newLocale));
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
                    config.setLocale(newLocale);
                } else {
                    config.locale = newLocale;
                }
                
                // Update resources with new configuration if possible
                try {
                    context.getResources().updateConfiguration(config, context.getResources().getDisplayMetrics());
                } catch (Exception e) {
                    System.out.println("Error updating resources: " + e.getMessage());
                }
                
                System.out.println("Default locale updated to: " + Locale.getDefault().getLanguage());
            } catch (Exception e) {
                System.out.println("Error setting language: " + e.getMessage());
            }
        } else {
            // Use the system's locale
            System.out.println("Reverting to system locale");
            try {
                Locale systemLocale = Resources.getSystem().getConfiguration().getLocales().get(0);
                Locale.setDefault(systemLocale);
                
                // Update configuration with system locale
                Configuration config = new Configuration(context.getResources().getConfiguration());
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    config.setLocales(Resources.getSystem().getConfiguration().getLocales());
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
                    config.setLocale(systemLocale);
                } else {
                    config.locale = systemLocale;
                }
                
                // Update resources with new configuration
                context.getResources().updateConfiguration(config, context.getResources().getDisplayMetrics());
            } catch (Exception e) {
                System.out.println("Error reverting to system locale: " + e.getMessage());
            }
        }
    }

    /**
     * Get the saved language code
     */
    public static String getLanguageCode(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_LANGUAGE, LANGUAGE_SYSTEM);
    }
    
    /**
     * Get the saved language
     */
    public static String getLanguage(Context context) {
        return getLanguageCode(context);
    }

    /**
     * Get the current language name for display
     */
    public static String getLanguageName(Context context) {
        String languageCode = getLanguageCode(context);
        
        switch (languageCode) {
            case LANGUAGE_ENGLISH:
                return context.getString(com.example.hotelmanagement.R.string.english);
            case LANGUAGE_SPANISH:
                return context.getString(com.example.hotelmanagement.R.string.spanish);
            case LANGUAGE_FRENCH:
                return context.getString(com.example.hotelmanagement.R.string.french);
            case LANGUAGE_MARATHI:
                return context.getString(com.example.hotelmanagement.R.string.marathi);
            case LANGUAGE_HINDI:
                return context.getString(com.example.hotelmanagement.R.string.hindi);
            case LANGUAGE_SYSTEM:
            default:
                return context.getString(com.example.hotelmanagement.R.string.system_language);
        }
    }

    /**
     * Update app resources to use the specified language
     */
    private static Context updateResources(Context context, String languageCode) {
        Locale locale = new Locale(languageCode);
        Locale.setDefault(locale);
        
        Resources resources = context.getResources();
        Configuration config = new Configuration(resources.getConfiguration());
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            LocaleList localeList = new LocaleList(locale);
            LocaleList.setDefault(localeList);
            config.setLocales(localeList);
            context = context.createConfigurationContext(config);
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
            config.setLocale(locale);
            context = context.createConfigurationContext(config);
        } else {
            config.locale = locale;
            resources.updateConfiguration(config, resources.getDisplayMetrics());
        }
        
        return context;
    }
} 