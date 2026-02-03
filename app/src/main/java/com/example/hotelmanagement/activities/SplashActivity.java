package com.example.hotelmanagement.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.database.StaffDBHelper;
import com.example.hotelmanagement.database.AttendanceDBHelper;
import com.example.hotelmanagement.models.StaffModel;
import java.util.List;

public class SplashActivity extends AppCompatActivity {

    private static final int SPLASH_DURATION = 1500; // 1.5 seconds

    /**
     * Delete specific staff members (Rushii, Neel, and Shubham) who don't have proper IDs
     * This is a one-time cleanup method
     */
    private void deleteProblematicStaffMembers() {
        try {
            // Get database helpers
            StaffDBHelper staffDBHelper = StaffDBHelper.getInstance(this);
            AttendanceDBHelper attendanceDBHelper = AttendanceDBHelper.getInstance(this);
            
            // Import Firebase helper to delete from Firebase
            com.example.hotelmanagement.firebase.StaffFirebaseHelper firebaseHelper = 
                new com.example.hotelmanagement.firebase.StaffFirebaseHelper(this);
            
            // First, directly delete from local database using the new method
            staffDBHelper.removeProblematicStaffByName();
            
            // Get all staff members
            List<StaffModel> allStaff = staffDBHelper.getAllStaff();
            int count = 0;
            
            // Then delete from Firebase for each problematic staff
            for (StaffModel staff : allStaff) {
                if (staff.getName() != null) {
                    String name = staff.getName().toLowerCase();
                    if (name.contains("rushii") || name.contains("neel") || name.contains("shubham") || 
                        staff.getId() == null || staff.getId().isEmpty()) {
                        
                        // Delete from Firebase 
                        if (staff.getId() != null && !staff.getId().isEmpty()) {
                            final String staffName = staff.getName(); // Save for logging
                            final String staffId = staff.getId();     // Save for attendance deletion
                            
                            firebaseHelper.deleteStaff(staff.getId(), new com.example.hotelmanagement.firebase.StaffFirebaseHelper.FirebaseCallback<Boolean>() {
                                @Override
                                public void onSuccess(Boolean result) {
                                    Log.d("SplashActivity", "Deleted staff from Firebase: " + staffName);
                                    
                                    // Delete attendance records after successful Firebase deletion
                                    attendanceDBHelper.deleteAttendanceByStaffId(staffId);
                                }
                                
                                @Override
                                public void onError(Exception exception) {
                                    Log.e("SplashActivity", "Error deleting staff from Firebase: " + exception.getMessage());
                                }
                            });
                            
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
                    Log.d("SplashActivity", "Reloaded clean staff data from Firebase");
                }
                
                @Override
                public void onError(Exception exception) {
                    Log.e("SplashActivity", "Error reloading staff data: " + exception.getMessage());
                }
            });
            
            Log.d("SplashActivity", "Successfully processed " + count + " problematic staff members");
        } catch (Exception e) {
            Log.e("SplashActivity", "Error deleting problematic staff members: " + e.getMessage(), e);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Set the splash screen theme in onCreate
        setContentView(R.layout.activity_splash);
        
        // Hide status bar for full screen experience
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN
        );
        
        // Find the logo image view
        ImageView logoImage = findViewById(R.id.splashLogo);
        
        // Apply a pulse animation to the logo
        Animation pulseAnimation = AnimationUtils.loadAnimation(this, R.anim.pulse);
        logoImage.startAnimation(pulseAnimation);
        
        // Delete problematic staff immediately
        deleteProblematicStaffMembers();
        
        // Delayed transition to UserSelectionActivity
        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                Intent intent = new Intent(SplashActivity.this, UserSelectionActivity.class);
                startActivity(intent);
                
                // Apply a fade transition when switching activities
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                
                // Close this activity
                finish();
            }
        }, SPLASH_DURATION);
    }
} 