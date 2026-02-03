package com.example.hotelmanagement.fragments;

import android.content.Context;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.hotelmanagement.utils.LanguageChangeListener;
import com.example.hotelmanagement.utils.LanguageHelper;

/**
 * Base fragment class that all fragments should extend
 * to ensure consistent language handling
 */
public abstract class BaseFragment extends Fragment implements LanguageChangeListener {

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(LanguageHelper.applyLanguage(context));
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Initialize views with correct language
        updateViewTexts(view);
    }

    /**
     * Called when the app language has been changed
     * Default implementation updates all text views
     */
    @Override
    public void onLanguageChanged() {
        if (getView() != null) {
            updateViewTexts(getView());
        }
    }

    /**
     * Update all text elements in the fragment
     * Subclasses should override this method to update specific views
     */
    protected abstract void updateViewTexts(View rootView);
} 