package com.example.hotelmanagement.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.database.AdminRoomDBHelper;

/**
 * Activity to handle admin login for accessing room management
 * Only authenticated admins can access room management features
 */
public class AdminLoginActivity extends AppCompatActivity {

    private EditText usernameEditText, passwordEditText;
    private Button loginButton;
    private AdminRoomDBHelper dbHelper;
    
    // Shared preferences to store admin login status
    private static final String PREF_NAME = "AdminLoginPrefs";
    private static final String KEY_IS_LOGGED_IN = "isAdminLoggedIn";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_login);
        
        // Initialize the database helper
        dbHelper = new AdminRoomDBHelper(this);
        
        // Initialize views
        usernameEditText = findViewById(R.id.etAdminUsername);
        passwordEditText = findViewById(R.id.etAdminPassword);
        loginButton = findViewById(R.id.btnAdminLogin);
        
        // Set click listener for login button
        loginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptLogin();
            }
        });
        
        // Check if admin is already logged in
        if (isAdminLoggedIn()) {
            navigateToRoomManagement();
        }
    }
    
    /**
     * Attempt to log in with the provided credentials
     */
    private void attemptLogin() {
        // Reset errors
        usernameEditText.setError(null);
        passwordEditText.setError(null);
        
        // Get values from edit texts
        String username = usernameEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString().trim();
        
        // Check for empty fields
        boolean cancel = false;
        View focusView = null;
        
        if (TextUtils.isEmpty(password)) {
            passwordEditText.setError("Password is required");
            focusView = passwordEditText;
            cancel = true;
        }
        
        if (TextUtils.isEmpty(username)) {
            usernameEditText.setError("Username is required");
            focusView = usernameEditText;
            cancel = true;
        }
        
        if (cancel) {
            // There was an error; focus the first form field with an error
            focusView.requestFocus();
        } else {
            // Attempt authentication with the database
            if (dbHelper.authenticateAdmin(username, password)) {
                // Save login state
                saveLoginState(true);
                
                // Navigate to room management
                navigateToRoomManagement();
            } else {
                // Authentication failed
                Toast.makeText(this, "Invalid admin credentials", Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    /**
     * Save the admin login state to shared preferences
     * @param isLoggedIn Whether admin is logged in
     */
    private void saveLoginState(boolean isLoggedIn) {
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean(KEY_IS_LOGGED_IN, isLoggedIn);
        editor.apply();
    }
    
    /**
     * Check if admin is already logged in
     * @return true if admin is logged in, false otherwise
     */
    public boolean isAdminLoggedIn() {
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false);
    }
    
    /**
     * Navigate to the room management screen
     */
    private void navigateToRoomManagement() {
        Intent intent = new Intent(this, DashboardActivity.class);
        intent.putExtra("isAdmin", true);
        startActivity(intent);
        finish();
    }
    
    /**
     * Static method to log out admin from any activity
     * @param activity The activity from which to log out
     */
    public static void logoutAdmin(AppCompatActivity activity) {
        SharedPreferences prefs = activity.getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean(KEY_IS_LOGGED_IN, false);
        editor.apply();
        
        Intent intent = new Intent(activity, AdminLoginActivity.class);
        activity.startActivity(intent);
        activity.finish();
    }
} 