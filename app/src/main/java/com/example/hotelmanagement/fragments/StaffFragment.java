package com.example.hotelmanagement.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.activities.MainNavigationActivity;
import com.example.hotelmanagement.activities.StaffNotificationsActivity;
import com.example.hotelmanagement.adapters.NoticeAdapter;
import com.example.hotelmanagement.firebase.StaffFirebaseHelper;
import com.example.hotelmanagement.helpers.LeaveStatusNavigator;
import com.example.hotelmanagement.models.LeaveRequestModel;
import com.example.hotelmanagement.models.NoticeModel;
import com.example.hotelmanagement.models.StaffModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointForward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class StaffFragment extends Fragment implements NoticeAdapter.OnNoticeClickListener {

    private MaterialButton applyLeaveButton;
    private MaterialButton viewLeaveStatusButton;
    private RecyclerView noticesRecyclerView;
    private TextView emptyNoticesText;
    private StaffFirebaseHelper firebaseHelper;
    private StaffModel currentStaff; // This should be set from login/session
    private NoticeAdapter noticeAdapter;
    private List<NoticeModel> notices = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_staff, container, false);

        // Initialize Firebase helper
        firebaseHelper = new StaffFirebaseHelper(requireContext());
        
        // TODO: Get current staff from session/login - for now using a placeholder
        currentStaff = new StaffModel();
        currentStaff.setId("staff_1");
        currentStaff.setName("John Doe");
        currentStaff.setRole("Staff");

        // Initialize views
        applyLeaveButton = view.findViewById(R.id.applyLeaveButton);
        viewLeaveStatusButton = view.findViewById(R.id.viewLeaveStatusButton);
        noticesRecyclerView = view.findViewById(R.id.noticesRecyclerView);
        emptyNoticesText = view.findViewById(R.id.emptyNoticesText);

        // Set up RecyclerView for notices
        setupNoticesRecyclerView();
        
        // Load active notices
        loadNotices();
        
        // Set click listeners
        applyLeaveButton.setOnClickListener(v -> {
            // Show leave application dialog
            showLeaveApplicationDialog();
        });

        viewLeaveStatusButton.setOnClickListener(v -> {
            // Use the helper to navigate safely to leave status
            LeaveStatusNavigator.navigateToLeaveStatus(
                view,
                requireContext(),
                currentStaff.getId(),
                true
            );
        });

        return view;
    }
    
    private void setupNoticesRecyclerView() {
        noticeAdapter = new NoticeAdapter(requireContext(), this);
        noticesRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        noticesRecyclerView.setAdapter(noticeAdapter);
    }
    
    private void loadNotices() {
        // Show loading state
        noticesRecyclerView.setVisibility(View.GONE);
        emptyNoticesText.setVisibility(View.VISIBLE);
        emptyNoticesText.setText("Loading notices...");
        
        // Load the latest notices from admin, sorted by timestamp (newest first)
        firebaseHelper.getActiveNotices(new StaffFirebaseHelper.FirebaseCallback<List<NoticeModel>>() {
            @Override
            public void onSuccess(List<NoticeModel> result) {
                notices.clear();
                if (result != null && !result.isEmpty()) {
                    // Keep only the admin notices and sort by timestamp (newest first)
                    for (NoticeModel notice : result) {
                        if (notice.getPostedBy() != null && notice.getPostedBy().contains("admin")) {
                            notices.add(notice);
                        }
                    }
                    
                    if (!notices.isEmpty()) {
                        noticeAdapter.setNotices(notices);
                        
                        // Show recycler view and hide empty state
                        noticesRecyclerView.setVisibility(View.VISIBLE);
                        emptyNoticesText.setVisibility(View.GONE);
                    } else {
                        // Show empty state
                        noticesRecyclerView.setVisibility(View.GONE);
                        emptyNoticesText.setVisibility(View.VISIBLE);
                        emptyNoticesText.setText("No notices available from admin");
                    }
                } else {
                    // Show empty state
                    noticesRecyclerView.setVisibility(View.GONE);
                    emptyNoticesText.setVisibility(View.VISIBLE);
                    emptyNoticesText.setText("No notices available");
                }
            }
            
            @Override
            public void onError(Exception exception) {
                Toast.makeText(requireContext(), 
                        "Error loading notices: " + exception.getMessage(), 
                        Toast.LENGTH_SHORT).show();
                
                // Show empty state
                noticesRecyclerView.setVisibility(View.GONE);
                emptyNoticesText.setVisibility(View.VISIBLE);
                emptyNoticesText.setText("Failed to load notices");
            }
        });
    }
    
    @Override
    public void onNoticeClick(NoticeModel notice, int position) {
        // Show notice details in a dialog
        showNoticeDetailsDialog(notice);
        
        // Mark the notice as viewed by setting it as inactive
        // This will remove it from the active notices list next time
        firebaseHelper.updateNoticeStatus(notice.getId(), false, new StaffFirebaseHelper.FirebaseCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean result) {
                // Remove the notice from the current list and update UI
                notices.remove(position);
                noticeAdapter.notifyItemRemoved(position);
                
                if (notices.isEmpty()) {
                    noticesRecyclerView.setVisibility(View.GONE);
                    emptyNoticesText.setVisibility(View.VISIBLE);
                    emptyNoticesText.setText("No notices available");
                }
                
                Toast.makeText(requireContext(), "Notice marked as read", Toast.LENGTH_SHORT).show();
            }
            
            @Override
            public void onError(Exception exception) {
                Toast.makeText(requireContext(), 
                        "Error marking notice as read: " + exception.getMessage(), 
                        Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    @Override
    public void onNoticeLongClick(NoticeModel notice, int position, View view) {
        // Not needed for staff view
    }
    
    private void showNoticeDetailsDialog(NoticeModel notice) {
        // Format date
        SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault());
        String formattedDate = dateFormat.format(new Date(notice.getTimestamp()));
        
        // Build the message with formatted details
        String message = notice.getMessage() + "\n\n" +
                "Posted by: " + notice.getPostedByName() + "\n" +
                "Date: " + formattedDate;
        
        // Show dialog
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(notice.getTitle())
                .setMessage(message)
                .setPositiveButton("Close", null)
                .show();
    }
    
    private void showLeaveApplicationDialog() {
        // Inflate the dialog layout
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_leave_application, null);
        
        // Get dialog views
        AutoCompleteTextView spinnerLeaveType = dialogView.findViewById(R.id.spinnerLeaveType);
        TextInputEditText etStartDate = dialogView.findViewById(R.id.etStartDate);
        TextInputEditText etEndDate = dialogView.findViewById(R.id.etEndDate);
        TextInputEditText etReason = dialogView.findViewById(R.id.etReason);
        TextView tvDaysCount = dialogView.findViewById(R.id.tvDaysCount);
        
        // Setup leave type dropdown
        String[] leaveTypes = getResources().getStringArray(R.array.leave_types);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), 
                android.R.layout.simple_dropdown_item_1line, leaveTypes);
        spinnerLeaveType.setAdapter(adapter);
        spinnerLeaveType.setText(leaveTypes[0], false); // Set default to Sick Leave
        
        // Set up date pickers
        setupDatePicker(etStartDate, "Select Start Date");
        setupDatePicker(etEndDate, "Select End Date");
        
        // Set current date as default
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String currentDate = dateFormat.format(new Date());
        etStartDate.setText(currentDate);
        etEndDate.setText(currentDate);
        
        // Setup days count calculation
        TextWatcher dateWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                String startDate = etStartDate.getText().toString();
                String endDate = etEndDate.getText().toString();
                
                if (!startDate.isEmpty() && !endDate.isEmpty()) {
                    int days = calculateDays(startDate, endDate);
                    tvDaysCount.setText(String.format("Duration: %d day(s)", days));
                }
            }
        };
        
        etStartDate.addTextChangedListener(dateWatcher);
        etEndDate.addTextChangedListener(dateWatcher);
        
        // Build and show the dialog
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Apply for Leave")
                .setView(dialogView)
                .setPositiveButton("Submit", (dialog, which) -> {
                    // Get user input
                    String leaveTypeText = spinnerLeaveType.getText().toString();
                    String startDate = etStartDate.getText().toString();
                    String endDate = etEndDate.getText().toString();
                    String reason = etReason.getText().toString();
                    
                    // Validate input
                    if (leaveTypeText.isEmpty() || startDate.isEmpty() || endDate.isEmpty() || reason.isEmpty()) {
                        Toast.makeText(requireContext(), "Please fill all fields", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    
                    // Map displayed leave type to value
                    String leaveTypeValue = mapLeaveTypeToValue(leaveTypeText);
                    
                    // Calculate number of days
                    int days = calculateDays(startDate, endDate);
                    
                    // Validate date range
                    if (days <= 0) {
                        Toast.makeText(requireContext(), "End date must be after start date", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    
                    // Create leave request
                    LeaveRequestModel leaveRequest = new LeaveRequestModel(
                            currentStaff.getId(),
                            currentStaff.getName(),
                            leaveTypeValue,
                            startDate,
                            endDate,
                            days,
                            reason
                    );
                    
                    // Submit leave request
                    submitLeaveRequest(leaveRequest);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
    
    private void setupDatePicker(TextInputEditText editText, String title) {
        editText.setOnClickListener(v -> {
            // Create date constraints (no dates before today)
            CalendarConstraints constraints = new CalendarConstraints.Builder()
                    .setValidator(DateValidatorPointForward.now())
                    .build();
            
            // Create date picker
            MaterialDatePicker<Long> datePicker = MaterialDatePicker.Builder.datePicker()
                    .setTitleText(title)
                    .setCalendarConstraints(constraints)
                    .setSelection(MaterialDatePicker.todayInUtcMilliseconds())
                    .build();
            
            // Set up listener
            datePicker.addOnPositiveButtonClickListener(selection -> {
                SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                editText.setText(dateFormat.format(new Date(selection)));
            });
            
            // Show the picker
            datePicker.show(getChildFragmentManager(), "DATE_PICKER");
        });
    }
    
    private String mapLeaveTypeToValue(String displayText) {
        String[] displayTypes = getResources().getStringArray(R.array.leave_types);
        String[] valueTypes = getResources().getStringArray(R.array.leave_types_values);
        
        for (int i = 0; i < displayTypes.length; i++) {
            if (displayTypes[i].equals(displayText)) {
                return valueTypes[i];
            }
        }
        
        return "CASUAL"; // Default if not found
    }
    
    private int calculateDays(String startDate, String endDate) {
        try {
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Date start = dateFormat.parse(startDate);
            Date end = dateFormat.parse(endDate);
            
            if (start != null && end != null) {
                long diff = end.getTime() - start.getTime();
                return (int) (diff / (1000 * 60 * 60 * 24)) + 1; // +1 to include both start and end days
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        return 1; // Default to 1 day if calculation fails
    }
    
    private void submitLeaveRequest(LeaveRequestModel leaveRequest) {
        firebaseHelper.submitLeaveRequest(leaveRequest, new StaffFirebaseHelper.FirebaseCallback<String>() {
            @Override
            public void onSuccess(String result) {
                Toast.makeText(requireContext(), "Leave request submitted successfully", Toast.LENGTH_SHORT).show();
                
                // Use the helper to navigate safely to leave status
                LeaveStatusNavigator.navigateToLeaveStatus(
                    requireView(),
                    requireContext(),
                    currentStaff.getId(),
                    true
                );
            }
            
            @Override
            public void onError(Exception exception) {
                Toast.makeText(requireContext(), 
                    "Error submitting leave request: " + exception.getMessage(), 
                    Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    @Override
    public void onResume() {
        super.onResume();
        // Refresh notices when fragment resumes
        loadNotices();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull android.view.MenuItem item) {
        // Implementation of onOptionsItemSelected method
        return super.onOptionsItemSelected(item);
    }
} 