package com.example.hotelmanagement.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.example.hotelmanagement.R;

public class LauncherActivity extends AppCompatActivity {

    private static final int SPLASH_DELAY = 2000; // 2 seconds

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_launcher);

        // Delay for splash screen
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            // Start MainNavigationActivity with admin flag
            Intent intent = new Intent(LauncherActivity.this, MainNavigationActivity.class);
            intent.putExtra("isAdmin", true); // Set the admin flag - you can change this as needed
            startActivity(intent);
            
            // Close this activity
            finish();
        }, SPLASH_DELAY);
    }
} 