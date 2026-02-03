package com.example.hotelmanagement.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.hotelmanagement.R;

/**
 * Sample fragment to demonstrate language change handling
 * This serves as an example for how to implement language-aware fragments
 */
public class SampleFragment extends BaseFragment {

    private TextView titleTextView;
    private TextView descriptionTextView;
    private Button actionButton;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_sample, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        // Initialize views
        titleTextView = view.findViewById(R.id.sample_title);
        descriptionTextView = view.findViewById(R.id.sample_description);
        actionButton = view.findViewById(R.id.sample_button);
        
        // Set up button click listener
        actionButton.setOnClickListener(v -> {
            // Handle button click
        });
    }

    /**
     * Updates all text elements in the fragment to the current language
     * This method is called automatically when the language changes
     */
    @Override
    protected void updateViewTexts(View rootView) {
        if (titleTextView != null) {
            titleTextView.setText(R.string.sample_title);
        }
        
        if (descriptionTextView != null) {
            descriptionTextView.setText(R.string.sample_description);
        }
        
        if (actionButton != null) {
            actionButton.setText(R.string.sample_button);
        }
    }
} 