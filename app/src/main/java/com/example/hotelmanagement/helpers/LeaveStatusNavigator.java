package com.example.hotelmanagement.helpers;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.StaffManagementActivity;
import com.example.hotelmanagement.fragments.LeaveStatusFragment;

/**
 * Helper class for navigating to the LeaveStatusFragment
 * This handles different navigation methods depending on the current activity
 */
public class LeaveStatusNavigator {

    /**
     * Navigate to the LeaveStatusFragment from any context
     * @param view Current view for Navigation Component
     * @param context Current context
     * @param staffId Staff ID to pass to the fragment
     * @param readOnly Whether the view should be read-only
     */
    public static void navigateToLeaveStatus(View view, Context context, String staffId, boolean readOnly) {
        try {
            // Try using Navigation Component first
            NavController navController = Navigation.findNavController(view);
            Bundle args = new Bundle();
            args.putString("staffId", staffId);
            args.putBoolean("readOnly", readOnly);
            navController.navigate(R.id.action_nav_staff_to_leaveStatusFragment, args);
        } catch (Exception e) {
            // If Navigation Component fails, try using StaffManagementActivity if available
            if (context instanceof StaffManagementActivity) {
                StaffManagementActivity activity = (StaffManagementActivity) context;
                activity.loadLeaveManagementFragment();
            } else if (context instanceof FragmentActivity) {
                // Last resort - create and navigate to fragment directly
                FragmentActivity activity = (FragmentActivity) context;
                LeaveStatusFragment fragment = new LeaveStatusFragment();
                Bundle args = new Bundle();
                args.putString("staffId", staffId);
                args.putBoolean("readOnly", readOnly);
                fragment.setArguments(args);
                
                try {
                    // Try to use a generic container ID that exists in many activities
                    activity.getSupportFragmentManager()
                            .beginTransaction()
                            .replace(R.id.nav_host_fragment, fragment)
                            .addToBackStack(null)
                            .commit();
                } catch (Exception innerException) {
                    // If all else fails, show an error
                    Toast.makeText(context, 
                            "Navigation error: " + innerException.getMessage(), 
                            Toast.LENGTH_SHORT).show();
                }
            } else {
                // Show error
                Toast.makeText(context, 
                        "Navigation error: " + e.getMessage(), 
                        Toast.LENGTH_SHORT).show();
            }
        }
    }
} 