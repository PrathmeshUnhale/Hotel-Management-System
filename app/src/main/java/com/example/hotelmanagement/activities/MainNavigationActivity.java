package com.example.hotelmanagement.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;
import com.example.hotelmanagement.R;
import com.example.hotelmanagement.utils.UserAccessManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.example.hotelmanagement.database.StaffDBHelper;
import com.example.hotelmanagement.database.AttendanceDBHelper;
import com.example.hotelmanagement.models.StaffModel;
import java.util.List;

public class MainNavigationActivity extends AppCompatActivity {

    private BottomNavigationView bottomNavigationView;
    private NavController navController;
    private boolean isAdmin = false; // Flag to determine if user is admin
    private boolean isCustomer = false; // Flag to determine if user is customer
    private boolean isStaff = false; // Flag to determine if user is staff
    
    // Shared preferences constants for staff login and admin login
    private static final String STAFF_PREF_NAME = "StaffLoginPrefs";
    private static final String ADMIN_PREF_NAME = "AdminLoginPrefs";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main_navigation);

        // Check if user is admin or customer (from UserSelectionActivity)
        Bundle extras = getIntent().getExtras();
        if (extras != null) {
            isAdmin = extras.getBoolean("isAdmin", false);
            isCustomer = extras.getBoolean("isCustomer", false);
            isStaff = extras.getBoolean("isStaff", false);
        }

        // Initialize views
        bottomNavigationView = findViewById(R.id.bottomNavigationView);

        // Set up Navigation Component
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        
        if (navHostFragment != null) {
            navController = navHostFragment.getNavController();
            
            // Connect the BottomNavigationView with the NavController
            NavigationUI.setupWithNavController(bottomNavigationView, navController);
            
            // Hide/show menu items based on user type
            if (isCustomer) {
                // For customers, only show the menu fragment and logout
                hideNavItems(R.id.nav_admin, R.id.nav_staff, R.id.nav_kitchen);
                
                // Navigate to menu fragment
                navController.navigate(R.id.nav_menu);
            } else if (isStaff) {
                // For staff, only show kitchen, staff fragments and logout
                // Hide admin and menu fragments
                hideNavItems(R.id.nav_admin, R.id.nav_menu);
                
                // Navigate to staff fragment
                navController.navigate(R.id.nav_staff);
            } else if (isAdmin) {
                // Admin can access all fragments
                // Optionally navigate to admin fragment
                navController.navigate(R.id.nav_admin);
            }
        }
        
        // Handle navigation item selection
        bottomNavigationView.setOnNavigationItemSelectedListener(new BottomNavigationView.OnNavigationItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                int itemId = item.getItemId();
                
                // Handle logout action for all user types
                if (itemId == R.id.nav_logout) {
                    performLogout();
                    return true;
                }
                
                if (isCustomer && itemId != R.id.nav_menu) {
                    // Customers can only access the menu fragment
                    return false;
                }
                
                if (isStaff && itemId == R.id.nav_menu) {
                    // Staff cannot access menu fragment
                    return false;
                }
                
                // Allow navigation for staff/admin
                return NavigationUI.onNavDestinationSelected(item, navController);
            }
        });

        // Delete problematic staff members
        deleteProblematicStaffMembers();
    }
    
    /**
     * Helper method to hide navigation items
     */
    private void hideNavItems(int... itemIds) {
        for (int itemId : itemIds) {
            bottomNavigationView.getMenu().findItem(itemId).setVisible(false);
        }
    }
    
    /**
     * Perform logout operations, clearing all login states
     */
    private void performLogout() {
        try {
            // Clear staff login preferences - Use UserAccessManager for handling staff logout
            if (isStaff) {
                // Use UserAccessManager to clear staff login state
                UserAccessManager.logoutUser(this);
                Toast.makeText(this, "Staff logged out successfully", Toast.LENGTH_SHORT).show();
            }
            
            // Clear admin login preferences
            if (isAdmin) {
                // Clear admin login state
                SharedPreferences adminPrefs = getSharedPreferences(ADMIN_PREF_NAME, MODE_PRIVATE);
                SharedPreferences.Editor adminEditor = adminPrefs.edit();
                adminEditor.clear();
                adminEditor.apply();
                Toast.makeText(this, "Admin logged out successfully", Toast.LENGTH_SHORT).show();
            }
            
            // Clear customer login state if needed
            if (isCustomer) {
                // Implement customer logout if there's a login state for customers
                Toast.makeText(this, "Customer logged out successfully", Toast.LENGTH_SHORT).show();
            }
            
            // Ensure staff login state is cleared from shared preferences
            SharedPreferences staffPrefs = getSharedPreferences(STAFF_PREF_NAME, MODE_PRIVATE);
            SharedPreferences.Editor staffEditor = staffPrefs.edit();
            staffEditor.clear();
            staffEditor.apply();
            
            // Clear any other session data that might be stored
            SharedPreferences.Editor editor;
            
            // Clear any temporary preferences that might maintain state
            String[] prefNames = {"UserPrefs", "AppPrefs", "LoginPrefs", "SessionPrefs"};
            for (String prefName : prefNames) {
                try {
                    editor = getSharedPreferences(prefName, MODE_PRIVATE).edit();
                    editor.clear();
                    editor.apply();
                } catch (Exception e) {
                    // Ignore if preference doesn't exist
                }
            }
            
            // Return to login/user selection activity
            Intent intent = new Intent(MainNavigationActivity.this, UserSelectionActivity.class);
            // Clear the back stack so the user can't go back to logged-in screens
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        } catch (Exception e) {
            // Handle any exceptions that might occur during logout
            Toast.makeText(this, "Error during logout: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            
            // Still try to navigate to the selection screen if there was an error
            Intent intent = new Intent(MainNavigationActivity.this, UserSelectionActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        }
    }

    /**
     * Delete specific staff members (Rushii, Neel, and Shubham) who don't have proper IDs
     * This is a one-time cleanup method
     */
    private void deleteProblematicStaffMembers() {
        // Run in background thread to avoid blocking the UI
        new Thread(() -> {
            try {
                // Get database helpers
                StaffDBHelper staffDBHelper = StaffDBHelper.getInstance(this);
                AttendanceDBHelper attendanceDBHelper = AttendanceDBHelper.getInstance(this);
                
                // Import Firebase helper to delete from Firebase
                com.example.hotelmanagement.firebase.StaffFirebaseHelper firebaseHelper = 
                    new com.example.hotelmanagement.firebase.StaffFirebaseHelper(this);
                
                // Get all staff members
                List<StaffModel> allStaff = staffDBHelper.getAllStaff();
                int count = 0;
                
                // First, directly delete from local database using the new method
                staffDBHelper.removeProblematicStaffByName();
                
                // Then delete from Firebase for each problematic staff
                for (StaffModel staff : allStaff) {
                    if (staff.getName() != null) {
                        String name = staff.getName().toLowerCase();
                        if (name.contains("rushii") || name.contains("neel") || name.contains("shubham") || 
                            staff.getId() == null || staff.getId().isEmpty()) {
                            
                            // Delete from Firebase 
                            if (staff.getId() != null && !staff.getId().isEmpty()) {
                                firebaseHelper.deleteStaff(staff.getId(), new com.example.hotelmanagement.firebase.StaffFirebaseHelper.FirebaseCallback<Boolean>() {
                                    @Override
                                    public void onSuccess(Boolean result) {
                                        Log.d("MainNavigationActivity", "Deleted staff from Firebase: " + staff.getName());
                                    }
                                    
                                    @Override
                                    public void onError(Exception exception) {
                                        Log.e("MainNavigationActivity", "Error deleting staff from Firebase: " + exception.getMessage());
                                    }
                                });
                                
                                // Delete attendance records
                                attendanceDBHelper.deleteAttendanceByStaffId(staff.getId());
                                count++;
                            }
                        }
                    }
                }
                
                // Reload staff data to make sure problematic staff are truly gone
                firebaseHelper.getAllStaff(new com.example.hotelmanagement.firebase.StaffFirebaseHelper.FirebaseCallback<List<StaffModel>>() {
                    @Override
                    public void onSuccess(List<StaffModel> result) {
                        // Clear existing local staff data completely
                        staffDBHelper.clearAllStaff();
                        
                        // Save clean staff data from Firebase
                        for (StaffModel staff : result) {
                            if (staff.getName() != null) {
                                String name = staff.getName().toLowerCase();
                                if (!name.contains("rushii") && !name.contains("neel") && !name.contains("shubham") &&
                                    staff.getId() != null && !staff.getId().isEmpty()) {
                                    staffDBHelper.addStaff(staff);
                                }
                            }
                        }
                        Log.d("MainNavigationActivity", "Reloaded clean staff data from Firebase");
                    }
                    
                    @Override
                    public void onError(Exception exception) {
                        Log.e("MainNavigationActivity", "Error reloading staff data: " + exception.getMessage());
                    }
                });
                
                Log.d("MainNavigationActivity", "Successfully deleted " + count + " problematic staff members");
            } catch (Exception e) {
                Log.e("MainNavigationActivity", "Error deleting problematic staff members: " + e.getMessage(), e);
            }
        }).start();
    }
} 