package com.example.hotelmanagement.activities;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.hotelmanagement.utils.LanguageHelper;

/**
 * Base activity class that all activities should extend
 * to ensure consistent language handling
 */
public abstract class BaseActivity extends AppCompatActivity {

    @Override
    protected void attachBaseContext(Context base) {
        // Apply the saved language
        super.attachBaseContext(LanguageHelper.applyLanguage(base));
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        // Apply language again if configuration changes
        LanguageHelper.applyLanguage(this);
    }
    
    /**
     * Called when the language is changed at runtime
     * Override in subclasses to update UI elements with new text
     */
    protected void onLanguageChanged() {
        // Default implementation - no action
        // Subclasses should override to update their UI elements
    }
    
    /**
     * Update the language and refresh the UI
     * @param languageCode The language code to apply
     */
    protected void updateLanguage(String languageCode) {
        // Save the selected language preference
        LanguageHelper.setLanguage(this, languageCode);
        
        // Apply the language to get updated context
        Context updatedContext = LanguageHelper.applyLanguage(this);
        
        // Call the method to update UI elements
        onLanguageChanged();
    }
} 