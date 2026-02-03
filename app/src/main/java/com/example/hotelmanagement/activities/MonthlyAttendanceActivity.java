package com.example.hotelmanagement.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.MonthlyAttendanceAdapter;
import com.example.hotelmanagement.database.AttendanceDBHelper;
import com.example.hotelmanagement.database.StaffDBHelper;
import com.example.hotelmanagement.models.AttendanceModel;
import com.example.hotelmanagement.models.StaffModel;
import com.example.hotelmanagement.models.MonthlyAttendanceSummary;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MonthlyAttendanceActivity extends AppCompatActivity 
        implements MonthlyAttendanceAdapter.OnItemClickListener {
    private static final String TAG = "MonthlyAttendanceActivity";
    
    private Spinner spinnerMonth;
    private Spinner spinnerYear;
    private Spinner spinnerStaff;
    private RecyclerView recyclerViewAttendance;
    private ProgressBar progressBar;
    private TextView tvEmptyView;
    
    private AttendanceDBHelper attendanceDBHelper;
    private StaffDBHelper staffDBHelper;
    private MonthlyAttendanceAdapter adapter;
    
    private List<StaffModel> staffList = new ArrayList<>();
    private List<MonthlyAttendanceSummary> summaryList = new ArrayList<>();
    
    private String selectedMonth;
    private String selectedYear;
    private StaffModel selectedStaff;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_monthly_attendance);
        
        // Set up action bar
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Monthly Attendance");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        
        // Initialize database helpers
        attendanceDBHelper = AttendanceDBHelper.getInstance(this);
        staffDBHelper = StaffDBHelper.getInstance(this);
        
        // Initialize views
        spinnerMonth = findViewById(R.id.spinnerMonth);
        spinnerYear = findViewById(R.id.spinnerYear);
        spinnerStaff = findViewById(R.id.spinnerStaff);
        recyclerViewAttendance = findViewById(R.id.recyclerViewAttendance);
        progressBar = findViewById(R.id.progressBar);
        tvEmptyView = findViewById(R.id.tvEmptyView);
        
        // Setup RecyclerView
        recyclerViewAttendance.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MonthlyAttendanceAdapter(this, summaryList);
        recyclerViewAttendance.setAdapter(adapter);
        
        // Load staff list
        loadStaffMembers();
        
        // Setup spinners
        setupMonthSpinner();
        setupYearSpinner();
        setupStaffSpinner();
        
        // Load initial data based on default selections
        loadAttendanceData();
    }
    
    private void setupMonthSpinner() {
        String[] months = new String[] {
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        };
        
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, 
                android.R.layout.simple_spinner_item, months);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMonth.setAdapter(adapter);
        
        // Set current month as default
        Calendar cal = Calendar.getInstance();
        int currentMonth = cal.get(Calendar.MONTH);
        spinnerMonth.setSelection(currentMonth);
        selectedMonth = String.format(Locale.US, "%02d", currentMonth + 1);
        
        // Set listener
        spinnerMonth.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedMonth = String.format(Locale.US, "%02d", position + 1);
                loadAttendanceData();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Do nothing
            }
        });
    }
    
    private void setupYearSpinner() {
        // Get current year and few years back
        int currentYear = Calendar.getInstance().get(Calendar.YEAR);
        List<String> years = new ArrayList<>();
        for (int i = currentYear - 2; i <= currentYear; i++) {
            years.add(String.valueOf(i));
        }
        
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, 
                android.R.layout.simple_spinner_item, years);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerYear.setAdapter(adapter);
        
        // Set current year as default
        spinnerYear.setSelection(years.size() - 1);
        selectedYear = String.valueOf(currentYear);
        
        // Set listener
        spinnerYear.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedYear = years.get(position);
                loadAttendanceData();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Do nothing
            }
        });
    }
    
    private void setupStaffSpinner() {
        List<String> staffNames = new ArrayList<>();
        staffNames.add("All Staff");
        
        for (StaffModel staff : staffList) {
            staffNames.add(staff.getName());
        }
        
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, 
                android.R.layout.simple_spinner_item, staffNames);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStaff.setAdapter(adapter);
        
        // Set "All Staff" as default
        spinnerStaff.setSelection(0);
        selectedStaff = null;
        
        // Set listener
        spinnerStaff.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position == 0) {
                    selectedStaff = null;
                } else {
                    selectedStaff = staffList.get(position - 1);
                }
                loadAttendanceData();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Do nothing
            }
        });
    }
    
    private void loadStaffMembers() {
        showProgress(true);
        
        // Load from SQLite
        staffList = staffDBHelper.getAllStaff();
        
        if (staffList.isEmpty()) {
            // If no staff found, add sample data
            staffDBHelper.addSampleStaffData();
            staffList = staffDBHelper.getAllStaff();
        }
        
        showProgress(false);
    }
    
    private void loadAttendanceData() {
        showProgress(true);
        
        // Get the number of days in the selected month
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.YEAR, Integer.parseInt(selectedYear));
        cal.set(Calendar.MONTH, Integer.parseInt(selectedMonth) - 1);
        int daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        
        // Prepare date range for the selected month
        String startDate = selectedYear + "-" + selectedMonth + "-01";
        String endDate = selectedYear + "-" + selectedMonth + "-" + daysInMonth;
        
        // Get attendance records for the date range
        List<AttendanceModel> attendanceRecords;
        if (selectedStaff != null) {
            // For a specific staff member
            attendanceRecords = attendanceDBHelper.getAttendanceByStaffAndDateRange(
                    selectedStaff.getId(), startDate, endDate);
        } else {
            // For all staff members
            attendanceRecords = attendanceDBHelper.getAttendanceByDateRange(startDate, endDate);
        }
        
        // Process the attendance records
        processAttendanceRecords(attendanceRecords, daysInMonth);
        
        showProgress(false);
    }
    
    private void processAttendanceRecords(List<AttendanceModel> attendanceRecords, int daysInMonth) {
        summaryList.clear();
        
        if (attendanceRecords.isEmpty()) {
            showEmptyView(true);
            return;
        }
        
        // Group attendance by staff
        Map<String, List<AttendanceModel>> staffAttendanceMap = new HashMap<>();
        for (AttendanceModel attendance : attendanceRecords) {
            String staffId = attendance.getStaffId();
            if (!staffAttendanceMap.containsKey(staffId)) {
                staffAttendanceMap.put(staffId, new ArrayList<>());
            }
            staffAttendanceMap.get(staffId).add(attendance);
        }
        
        // Create summary for each staff
        for (Map.Entry<String, List<AttendanceModel>> entry : staffAttendanceMap.entrySet()) {
            String staffId = entry.getKey();
            List<AttendanceModel> staffAttendance = entry.getValue();
            
            // Get staff details
            StaffModel staff = staffDBHelper.getStaffById(staffId);
            if (staff == null) continue;
            
            // Calculate attendance metrics
            int presentDays = 0;
            int absentDays = 0;
            int totalWorkingHours = 0;
            
            for (AttendanceModel attendance : staffAttendance) {
                if ("PRESENT".equals(attendance.getStatus())) {
                    presentDays++;
                    
                    // Calculate working hours if check-in and check-out times are available
                    String checkInTime = attendance.getCheckInTime();
                    String checkOutTime = attendance.getCheckOutTime();
                    
                    if (checkInTime != null && !checkInTime.isEmpty() && 
                        checkOutTime != null && !checkOutTime.isEmpty()) {
                        // Parse times and calculate hours
                        try {
                            SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
                            Date checkIn = timeFormat.parse(checkInTime);
                            Date checkOut = timeFormat.parse(checkOutTime);
                            
                            if (checkIn != null && checkOut != null) {
                                long diffMillis = checkOut.getTime() - checkIn.getTime();
                                int hours = (int) (diffMillis / (1000 * 60 * 60));
                                totalWorkingHours += hours;
                            }
                        } catch (Exception e) {
                            // Ignore parsing errors
                        }
                    }
                } else if ("ABSENT".equals(attendance.getStatus())) {
                    absentDays++;
                }
            }
            
            // Create summary object
            MonthlyAttendanceSummary summary = new MonthlyAttendanceSummary(
                    staff.getId(),
                    staff.getName(),
                    presentDays,
                    absentDays,
                    daysInMonth - presentDays - absentDays,  // Missing days
                    totalWorkingHours
            );
            
            summaryList.add(summary);
        }
        
        // Update adapter
        adapter.updateData(summaryList);
        adapter.setOnItemClickListener(this);
        showEmptyView(false);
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
        if (recyclerViewAttendance != null) {
            recyclerViewAttendance.setVisibility(show ? View.GONE : View.VISIBLE);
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

    @Override
    public void onItemClick(MonthlyAttendanceSummary summary) {
        // Open staff attendance detail activity
        Intent intent = new Intent(this, StaffAttendanceDetailActivity.class);
        intent.putExtra("staffId", summary.getStaffId());
        intent.putExtra("staffName", summary.getStaffName());
        startActivity(intent);
    }
} 