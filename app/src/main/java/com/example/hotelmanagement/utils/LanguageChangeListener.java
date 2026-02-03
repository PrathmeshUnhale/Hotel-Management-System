package com.example.hotelmanagement.utils;

/**
 * Interface to be implemented by fragments that need to respond to language changes
 * This allows fragments to update their UI elements when the app language is changed
 */
public interface LanguageChangeListener {
    
    /**
     * Called when the app language has been changed
     * Implementations should update all text elements and other locale-dependent resources
     */
    void onLanguageChanged();
} 