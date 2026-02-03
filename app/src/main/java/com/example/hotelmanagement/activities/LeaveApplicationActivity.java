package com.example.hotelmanagement.activities;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.firebase.StaffFirebaseHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class LeaveApplicationActivity extends AppCompatActivity {
    private static final String TAG = "LeaveApplicationActivity";
    private EditText startDateEditText;
    private EditText endDateEditText;
    private EditText reasonEditText;
    private Spinner leaveTypeSpinner;
    private ProgressBar progressBar;
    private Button submitButton;
    private StaffFirebaseHelper firebaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_leave_application);

        // Initialize Firebase Helper
        firebaseHelper = new StaffFirebaseHelper(this);

        // Initialize views
        startDateEditText = findViewById(R.id.startDateEditText);
        endDateEditText = findViewById(R.id.endDateEditText);
        reasonEditText = findViewById(R.id.reasonEditText);
        leaveTypeSpinner = findViewById(R.id.leaveTypeSpinner);
        progressBar = findViewById(R.id.progressBar);
        submitButton = findViewById(R.id.submitButton);

        // Set current date as default
        String currentDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        startDateEditText.setText(currentDate);
        endDateEditText.setText(currentDate);

        submitButton.setOnClickListener(v -> submitLeaveApplication());
    }

    private void submitLeaveApplication() {
        String startDate = startDateEditText.getText().toString();
        String endDate = endDateEditText.getText().toString();
        String reason = reasonEditText.getText().toString();
        String leaveType = leaveTypeSpinner.getSelectedItem().toString();

        if (startDate.isEmpty() || endDate.isEmpty() || reason.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        // TODO: Get actual staff ID from user session
        String staffId = "1"; // Temporary staff ID - note Firebase uses String IDs

        // Show loading indicator
        showLoading(true);
        
        // Submit leave application using Firebase
        firebaseHelper.submitLeaveApplication(staffId, startDate, endDate, leaveType, reason, 
            new StaffFirebaseHelper.FirebaseCallback<String>() {
                @Override
                public void onSuccess(String leaveId) {
                    showLoading(false);
                    Toast.makeText(LeaveApplicationActivity.this, 
                        "Leave application submitted successfully", Toast.LENGTH_SHORT).show();
                    finish();
                }

                @Override
                public void onError(Exception e) {
                    showLoading(false);
                    Log.e(TAG, "Error submitting leave application", e);
                    Toast.makeText(LeaveApplicationActivity.this, 
                        "Failed to submit leave application: " + e.getMessage(), 
                        Toast.LENGTH_SHORT).show();
                }
            });
    }
    
    private void showLoading(boolean isLoading) {
        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            submitButton.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            submitButton.setEnabled(true);
        }
    }
} 