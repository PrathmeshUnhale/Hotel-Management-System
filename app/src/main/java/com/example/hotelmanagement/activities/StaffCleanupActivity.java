package com.example.hotelmanagement.activities;

import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.database.AttendanceDBHelper;
import com.example.hotelmanagement.database.StaffDBHelper;
import com.example.hotelmanagement.firebase.StaffFirebaseHelper;
import com.example.hotelmanagement.models.StaffModel;

import java.util.List;

/**
 * This activity performs a deep cleanup of problematic staff members
 * It forcefully removes all staff members with specific names from:
 * 1. Firebase database
 * 2. Local SQLite database
 * 3. Attendance records
 */
public class StaffCleanupActivity extends AppCompatActivity {

    private static final String TAG = "StaffCleanupActivity";
    
    // UI components
    private Button btnStartCleanup;
    private ProgressBar progressBar;
    private TextView tvStatus;
    
    // Helper classes
    private StaffDBHelper staffDBHelper;
    private AttendanceDBHelper attendanceDBHelper;
    private StaffFirebaseHelper firebaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_cleanup);
        
        // Set up action bar
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Staff Database Cleanup");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        
        // Initialize UI components
        btnStartCleanup = findViewById(R.id.btnStartCleanup);
        progressBar = findViewById(R.id.progressBar);
        tvStatus = findViewById(R.id.tvStatus);
        
        // Initialize database helpers
        staffDBHelper = StaffDBHelper.getInstance(this);
        attendanceDBHelper = AttendanceDBHelper.getInstance(this);
        firebaseHelper = new StaffFirebaseHelper(this);
        
        // Set up click listener
        btnStartCleanup.setOnClickListener(view -> performDeepCleanup());
        
        // Start cleanup automatically
        performDeepCleanup();
    }
    
    /**
     * Performs a complete, thorough cleanup of problematic staff members
     */
    private void performDeepCleanup() {
        // Show progress UI
        showProgress(true);
        updateStatus("Starting cleanup process...");
        
        // Step 1: Delete local problematic staff first
        new Thread(() -> {
            try {
                updateStatus("Removing from local database...");
                
                // Remove problematic staff by name
                int localCount = staffDBHelper.removeProblematicStaffByName();
                Log.d(TAG, "Removed " + localCount + " problematic staff from local database");
                
                // Step 2: Delete from Firebase
                updateStatus("Removing from Firebase...");
                firebaseHelper.deleteProblematicStaffByName(new StaffFirebaseHelper.FirebaseCallback<Integer>() {
                    @Override
                    public void onSuccess(Integer count) {
                        Log.d(TAG, "Removed " + count + " problematic staff from Firebase");
                        
                        // Step 3: Force reload clean data from Firebase to local
                        updateStatus("Reloading clean data...");
                        reloadCleanData();
                    }
                    
                    @Override
                    public void onError(Exception exception) {
                        Log.e(TAG, "Error removing from Firebase: " + exception.getMessage(), exception);
                        updateStatus("Error removing from Firebase: " + exception.getMessage());
                        
                        // Still try to reload clean data
                        reloadCleanData();
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "Error performing cleanup: " + e.getMessage(), e);
                updateStatus("Error during cleanup: " + e.getMessage());
                showProgress(false);
            }
        }).start();
    }
    
    /**
     * Reloads clean data from Firebase to local database
     */
    private void reloadCleanData() {
        try {
            updateStatus("Reloading clean staff data...");
            
            // First, clear all local data
            staffDBHelper.clearAllStaff();
            
            // Get clean data from Firebase
            firebaseHelper.getAllStaff(new StaffFirebaseHelper.FirebaseCallback<List<StaffModel>>() {
                @Override
                public void onSuccess(List<StaffModel> staffList) {
                    // Filter out any remaining problematic staff
                    int validCount = 0;
                    
                    for (StaffModel staff : staffList) {
                        // Skip problematic records
                        if (staff.getName() == null) continue;
                        if (staff.getId() == null || staff.getId().isEmpty()) continue;
                        
                        String name = staff.getName().toLowerCase();
                        if (name.contains("rushii") || name.contains("neel") || name.contains("shubham")) {
                            // Skip this staff member
                            continue;
                        }
                        
                        // This staff member is valid, add to local database
                        staffDBHelper.addStaff(staff);
                        validCount++;
                    }
                    
                    Log.d(TAG, "Reloaded " + validCount + " valid staff to local database");
                    
                    // Final step: Wait a moment, then finish with success
                    new Handler().postDelayed(() -> {
                        updateStatus("Cleanup completed successfully. All problematic staff removed.");
                        showProgress(false);
                        Toast.makeText(StaffCleanupActivity.this, 
                                "Staff database cleanup completed", Toast.LENGTH_LONG).show();
                        
                        // Finish the activity after showing the success message
                        new Handler().postDelayed(() -> finish(), 3000);
                    }, 1000);
                }
                
                @Override
                public void onError(Exception exception) {
                    Log.e(TAG, "Error reloading staff: " + exception.getMessage(), exception);
                    updateStatus("Error reloading staff: " + exception.getMessage());
                    showProgress(false);
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error reloading clean data: " + e.getMessage(), e);
            updateStatus("Error reloading data: " + e.getMessage());
            showProgress(false);
        }
    }
    
    /**
     * Show or hide the progress UI
     */
    private void showProgress(boolean show) {
        runOnUiThread(() -> {
            progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
            btnStartCleanup.setEnabled(!show);
        });
    }
    
    /**
     * Update the status text
     */
    private void updateStatus(String status) {
        runOnUiThread(() -> tvStatus.setText(status));
    }
} 