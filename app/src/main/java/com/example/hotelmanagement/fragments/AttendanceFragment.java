package com.example.hotelmanagement.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CalendarView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.activities.MonthlyAttendanceActivity;
import com.example.hotelmanagement.activities.StaffAttendanceDetailActivity;
import com.example.hotelmanagement.adapters.StaffAttendanceAdapter;
import com.example.hotelmanagement.database.AttendanceDBHelper;
import com.example.hotelmanagement.database.StaffDBHelper;
import com.example.hotelmanagement.firebase.StaffFirebaseHelper;
import com.example.hotelmanagement.models.AttendanceModel;
import com.example.hotelmanagement.models.StaffModel;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AttendanceFragment extends Fragment implements StaffAttendanceAdapter.OnAttendanceActionListener {
    private static final String TAG = "AttendanceFragment";
    
    private StaffFirebaseHelper firebaseHelper;
    private AttendanceDBHelper dbHelper;
    private StaffDBHelper staffDBHelper;
    private List<StaffModel> staffList = new ArrayList<>();
    private List<AttendanceModel> attendanceList = new ArrayList<>();
    private StaffAttendanceAdapter staffAdapter;
    
    private TextView tvCurrentDate, tvEmptyView;
    private Button btnAttendanceInfo;
    private CalendarView calendarView;
    private RecyclerView recyclerViewStaff;
    private ProgressBar progressBar;
    
    private String selectedDate;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_attendance, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        firebaseHelper = new StaffFirebaseHelper(requireContext());
        dbHelper = AttendanceDBHelper.getInstance(requireContext());
        staffDBHelper = StaffDBHelper.getInstance(requireContext());
        selectedDate = AttendanceDBHelper.getCurrentDate();
        
        // Initialize UI components
        setupViews(view);
        
        // Set up listeners
        setupListeners();
    }
    
    @Override
    public void onResume() {
        super.onResume();
        
        // Reload staff list when fragment becomes visible
        // This ensures newly added staff appear in attendance
        loadStaffMembers();
    }
    
    private void setupViews(View view) {
        tvCurrentDate = view.findViewById(R.id.tvCurrentDate);
        tvEmptyView = view.findViewById(R.id.tvEmptyAttendance);
        btnAttendanceInfo = view.findViewById(R.id.btnAttendanceInfo);
        calendarView = view.findViewById(R.id.calendarView);
        recyclerViewStaff = view.findViewById(R.id.recyclerViewAttendance);
        progressBar = view.findViewById(R.id.progressBar);
        
        // Set up RecyclerView
        recyclerViewStaff.setLayoutManager(new LinearLayoutManager(getContext()));
        staffAdapter = new StaffAttendanceAdapter(requireContext(), staffList);
        staffAdapter.setOnAttendanceActionListener(this);
        recyclerViewStaff.setAdapter(staffAdapter);
        
        // Set current date
        tvCurrentDate.setText(selectedDate);
    }
    
    private void setupListeners() {
        // Calendar listener for date selection
        calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            // Format the selected date
            String formattedDate = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, dayOfMonth);
            selectedDate = formattedDate;
            tvCurrentDate.setText(selectedDate);
            
            // Update adapter with new date
            if (staffAdapter != null) {
                staffAdapter.setCurrentDate(selectedDate);
            }
            
            // Load attendance for the selected date
            loadAttendanceData();
        });
        
        // Set up attendance info button click listener
        btnAttendanceInfo.setOnClickListener(v -> showAttendanceInfo());
    }
    
    private void loadStaffMembers() {
        showProgress(true);
        
        // Try to load staff from local SQLite database first
        List<StaffModel> localStaffList = staffDBHelper.getAllStaff();
        
        if (localStaffList != null && !localStaffList.isEmpty()) {
            // Use local data
            staffList.clear();
            staffList.addAll(localStaffList);
            staffAdapter.updateData(staffList);
            loadAttendanceData();
            showEmptyView(false);
            showProgress(false);
        } else {
            // If database is empty, add sample data
            staffDBHelper.addSampleStaffData();
            localStaffList = staffDBHelper.getAllStaff();
            
            // Use the sample data
            staffList.clear();
            staffList.addAll(localStaffList);
            staffAdapter.updateData(staffList);
            loadAttendanceData();
            showEmptyView(false);
            showProgress(false);
            
            // Optionally try to fetch from Firebase for future use
            fetchStaffFromFirebase();
        }
    }
    
    private void fetchStaffFromFirebase() {
        firebaseHelper.getAllStaff(new StaffFirebaseHelper.FirebaseCallback<List<StaffModel>>() {
            @Override
            public void onSuccess(List<StaffModel> result) {
                if (result != null && !result.isEmpty()) {
                    // Save to local database without affecting UI
                    staffDBHelper.importStaffFromFirebase(result);
                    Log.d(TAG, "Updated staff data from Firebase");
                }
            }
            
            @Override
            public void onError(Exception exception) {
                Log.e(TAG, "Error fetching staff from Firebase: " + exception.getMessage());
            }
        });
    }
    
    private void loadAttendanceData() {
        showProgress(true);
        
        // Get attendance records from SQLite
        attendanceList = dbHelper.getAttendanceByDate(selectedDate);
        
        if (attendanceList.isEmpty()) {
            // No attendance records for the selected date
            Log.d(TAG, "No attendance records for " + selectedDate);
        } else {
            Log.d(TAG, "Found " + attendanceList.size() + " attendance records for " + selectedDate);
        }
        
        // Update UI
        showProgress(false);
        showEmptyView(staffList.isEmpty());
        
        // Refresh adapter to update attendance status for each staff
        if (staffAdapter != null) {
            staffAdapter.notifyDataSetChanged();
        }
    }
    
    /**
     * Shows the monthly attendance summary for all staff
     */
    private void showAttendanceInfo() {
        // Launch the MonthlyAttendanceActivity
        Intent intent = new Intent(requireContext(), MonthlyAttendanceActivity.class);
        startActivity(intent);
    }
    
    @Override
    public void onAttendanceMarked(StaffModel staff, String action, boolean success) {
        if (success) {
            Log.d(TAG, "Attendance marked: " + staff.getName() + " - " + action);
            
            // You can add additional logic here if needed
        } else {
            Log.e(TAG, "Failed to mark attendance: " + staff.getName() + " - " + action);
        }
    }
    
    @Override
    public void onStaffDetailClick(StaffModel staff) {
        // Navigate to StaffAttendanceDetailActivity
        Intent intent = new Intent(requireContext(), StaffAttendanceDetailActivity.class);
        intent.putExtra("staffId", staff.getId());
        intent.putExtra("staffName", staff.getName());
        startActivity(intent);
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
        if (recyclerViewStaff != null) {
            recyclerViewStaff.setVisibility(show ? View.GONE : View.VISIBLE);
        }
    }
} 