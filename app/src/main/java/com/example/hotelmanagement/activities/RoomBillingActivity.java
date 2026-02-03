package com.example.hotelmanagement.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.hotelmanagement.R;

/**
 * This activity acts as a launcher for the room billing functionality.
 * It automatically redirects to BillManagementActivity with the appropriate flags.
 */
public class RoomBillingActivity extends AppCompatActivity {

    private static final String TAG = "RoomBillingActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            // Try to set the content view
            setContentView(R.layout.activity_loading);
            
            Log.d(TAG, "Launching Room Billing functionality");
            
            // Try to find and show progress indicator
            ProgressBar progressIndicator = findViewById(R.id.progressIndicator);
            if (progressIndicator != null) {
                progressIndicator.setVisibility(View.VISIBLE);
            }
            
            // Show toast message
            Toast.makeText(this, "Loading room billing...", Toast.LENGTH_SHORT).show();
            
            // Add a small delay to show the loading screen
            new Handler().postDelayed(() -> {
                try {
                    // Create intent to launch BillManagementActivity with room billing flag
                    Intent intent = new Intent(RoomBillingActivity.this, BillManagementActivity.class);
                    intent.putExtra("show_room_bills", true);
                    
                    // Start BillManagementActivity
                    startActivity(intent);
                    
                    // Finish this activity so it's not in the back stack
                    finish();
                } catch (Exception e) {
                    Log.e(TAG, "Error launching BillManagementActivity: " + e.getMessage(), e);
                    Toast.makeText(this, "Error launching room billing. Please try again.", Toast.LENGTH_LONG).show();
                    finish();
                }
            }, 800);
        } catch (Exception e) {
            // Handle layout errors gracefully
            Log.e(TAG, "Error initializing RoomBillingActivity: " + e.getMessage(), e);
            
            // Show error toast and directly launch BillManagementActivity
            Toast.makeText(this, "Launching room billing...", Toast.LENGTH_SHORT).show();
            
            try {
                Intent intent = new Intent(this, BillManagementActivity.class);
                intent.putExtra("show_room_bills", true);
                startActivity(intent);
            } catch (Exception e2) {
                Log.e(TAG, "Fatal error launching BillManagementActivity: " + e2.getMessage(), e2);
                Toast.makeText(this, "Error launching room billing.", Toast.LENGTH_LONG).show();
            }
            
            finish();
        }
    }
} 