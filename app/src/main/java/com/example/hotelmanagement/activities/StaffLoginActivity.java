package com.example.hotelmanagement.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.database.StaffAuthDBHelper;

/**
 * Activity to handle staff login with different access roles
 * Allows users to authenticate as either admin or staff
 */
public class StaffLoginActivity extends AppCompatActivity {

    private EditText usernameEditText, passwordEditText;
    private RadioGroup roleRadioGroup;
    private RadioButton adminRadioButton, staffRadioButton;
    private Button loginButton;
    private StaffAuthDBHelper dbHelper;
    
    // Shared preferences to store login status and role
    private static final String PREF_NAME = "StaffLoginPrefs";
    private static final String KEY_IS_LOGGED_IN = "isStaffLoggedIn";
    private static final String KEY_USER_ROLE = "userRole";
    private static final String KEY_USERNAME = "username";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_login);
        
        // Initialize the database helper
        dbHelper = new StaffAuthDBHelper(this);
        
        // Initialize views
        usernameEditText = findViewById(R.id.etUsername);
        passwordEditText = findViewById(R.id.etPassword);
        roleRadioGroup = findViewById(R.id.radioGroupRole);
        adminRadioButton = findViewById(R.id.radioAdmin);
        staffRadioButton = findViewById(R.id.radioStaff);
        loginButton = findViewById(R.id.btnLogin);
        
        // Set default selection
        staffRadioButton.setChecked(true);
        
        // Set click listener for login button
        loginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptLogin();
            }
        });
        
        // Check if user is already logged in
        if (isLoggedIn()) {
            navigateToMainActivity();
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
        
        // Get selected role
        boolean isAdminSelected = adminRadioButton.isChecked();
        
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
            String userRole = dbHelper.authenticateUser(username, password);
            
            if (userRole != null) {
                // Check if the authenticated user role matches the selected role
                if ((isAdminSelected && StaffAuthDBHelper.ROLE_ADMIN.equals(userRole)) || 
                   (!isAdminSelected && StaffAuthDBHelper.ROLE_STAFF.equals(userRole))) {
                    
                    // Save login state and role
                    saveLoginState(true, userRole, username);
                    
                    // Navigate to main activity
                    navigateToMainActivity();
                } else {
                    // Role mismatch
                    String message = isAdminSelected ? 
                            "This user doesn't have admin privileges" : 
                            "Invalid staff credentials";
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                }
            } else {
                // Authentication failed
                Toast.makeText(this, "Invalid credentials", Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    /**
     * Save the login state and role to shared preferences
     * @param isLoggedIn Whether user is logged in
     * @param userRole Role of the logged-in user
     * @param username Username of the logged-in user
     */
    private void saveLoginState(boolean isLoggedIn, String userRole, String username) {
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean(KEY_IS_LOGGED_IN, isLoggedIn);
        editor.putString(KEY_USER_ROLE, userRole);
        editor.putString(KEY_USERNAME, username);
        editor.apply();
    }
    
    /**
     * Check if user is already logged in
     * @return true if user is logged in, false otherwise
     */
    private boolean isLoggedIn() {
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false);
    }
    
    /**
     * Navigate to the main activity with appropriate flags
     */
    private void navigateToMainActivity() {
        // Get user role
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        String userRole = prefs.getString(KEY_USER_ROLE, "");
        
        // Start main activity with appropriate flags
        Intent intent = new Intent(StaffLoginActivity.this, MainNavigationActivity.class);
        intent.putExtra("isCustomer", false);
        intent.putExtra("isAdmin", StaffAuthDBHelper.ROLE_ADMIN.equals(userRole));
        intent.putExtra("isStaff", StaffAuthDBHelper.ROLE_STAFF.equals(userRole));
        startActivity(intent);
        finish();
    }
} 