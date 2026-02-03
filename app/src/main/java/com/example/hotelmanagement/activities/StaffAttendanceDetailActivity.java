package com.example.hotelmanagement.activities;

import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.DailyAttendanceAdapter;
import com.example.hotelmanagement.database.AttendanceDBHelper;
import com.example.hotelmanagement.models.AttendanceModel;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Activity to display detailed daily attendance for a specific staff member
 */
public class StaffAttendanceDetailActivity extends AppCompatActivity {
    
    private String staffId;
    private String staffName;
    private RecyclerView recyclerView;
    private TextView tvTitle;
    private TextView tvEmptyView;
    private ProgressBar progressBar;
    private AttendanceDBHelper dbHelper;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_attendance_detail);
        
        // Get staff information from intent
        if (getIntent() != null) {
            staffId = getIntent().getStringExtra("staffId");
            staffName = getIntent().getStringExtra("staffName");
        }
        
        // Set up action bar
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Attendance Details");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        
        // Initialize database helper
        dbHelper = AttendanceDBHelper.getInstance(this);
        
        // Initialize views
        recyclerView = findViewById(R.id.recyclerViewDailyAttendance);
        tvTitle = findViewById(R.id.tvStaffName);
        tvEmptyView = findViewById(R.id.tvEmptyView);
        progressBar = findViewById(R.id.progressBar);
        
        // Set staff name
        if (staffName != null) {
            tvTitle.setText(staffName + "'s Attendance");
        }
        
        // Set up RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        
        // Load attendance data
        loadAttendanceData();
    }
    
    private void loadAttendanceData() {
        showProgress(true);
        
        // Get the current month and year
        Calendar calendar = Calendar.getInstance();
        int currentMonth = calendar.get(Calendar.MONTH) + 1; // Calendar months are 0-based
        int currentYear = calendar.get(Calendar.YEAR);
        
        // Load attendance records for current month
        List<AttendanceModel> attendanceList = dbHelper.getMonthlyAttendanceForStaff(
                staffId, currentMonth, currentYear);
        
        if (attendanceList.isEmpty()) {
            showEmptyView(true);
        } else {
            showEmptyView(false);
            
            // Set up adapter
            DailyAttendanceAdapter adapter = new DailyAttendanceAdapter(this, attendanceList);
            recyclerView.setAdapter(adapter);
        }
        
        showProgress(false);
    }
    
    private void showProgress(boolean show) {
        if (progressBar != null) {
            progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        }
    }
    
    private void showEmptyView(boolean show) {
        if (tvEmptyView != null) {
            tvEmptyView.setVisibility(show ? View.VISIBLE : View.GONE);
        }
        if (recyclerView != null) {
            recyclerView.setVisibility(show ? View.GONE : View.VISIBLE);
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