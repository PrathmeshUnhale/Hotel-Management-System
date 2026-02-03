package com.example.hotelmanagement.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.activities.AdminLoginActivity;
import com.example.hotelmanagement.activities.DashboardActivity;
import com.example.hotelmanagement.utils.UserAccessManager;
import com.google.android.material.button.MaterialButton;

public class AdminFragment extends Fragment {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_admin, container, false);

        MaterialButton goToAdminButton = view.findViewById(R.id.goToAdminButton);
        goToAdminButton.setOnClickListener(v -> {
            try {
                // Go directly to dashboard since we're already in the admin section
                Intent intent = new Intent(requireActivity(), DashboardActivity.class);
                intent.putExtra("isAdmin", true);
                startActivity(intent);
            } catch (Exception e) {
                Toast.makeText(requireContext(), "Error navigating to dashboard: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
        
        // Set up user management button
        MaterialButton goToUserManagementButton = view.findViewById(R.id.goToUserManagementButton);
        goToUserManagementButton.setOnClickListener(v -> {
            try {
                // Check if user is admin
                if (UserAccessManager.isAdmin(requireContext())) {
                    // Navigate to user management fragment
                    navigateToUserManagement();
                } else {
                    // Show login prompt
                    Toast.makeText(requireContext(), "Admin authentication required", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(requireActivity(), AdminLoginActivity.class);
                    startActivity(intent);
                }
            } catch (Exception e) {
                Toast.makeText(requireContext(), "Error navigating to user management: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });

        return view;
    }
    
    /**
     * Navigate to the user management fragment
     */
    private void navigateToUserManagement() {
        try {
            // Navigate using the Navigation Component's action
            androidx.navigation.Navigation.findNavController(requireView())
                    .navigate(R.id.action_nav_admin_to_userManagementFragment);
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Navigation error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
} 