package com.example.hotelmanagement.activities;

import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.database.StaffDBHelper;
import com.example.hotelmanagement.fragments.AttendanceFragment;

/**
 * Activity for managing staff attendance
 * This is a standalone activity that can be used to test the attendance functionality
 */
public class StaffAttendanceActivity extends AppCompatActivity {
    private StaffDBHelper staffDBHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_attendance);

        // Set up action bar
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Staff Attendance");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // Initialize database helper and add sample data if empty
        staffDBHelper = StaffDBHelper.getInstance(this);
        if (staffDBHelper.getAllStaff().isEmpty()) {
            staffDBHelper.addSampleStaffData();
            Toast.makeText(this, "Added sample staff data", Toast.LENGTH_SHORT).show();
        }

        // Load the attendance fragment
        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, new AttendanceFragment())
                    .commit();
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
} 