package com.example.hotelmanagement.fragments;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.LeaveRequestAdapter;
import com.example.hotelmanagement.firebase.StaffFirebaseHelper;
import com.example.hotelmanagement.models.LeaveRequestModel;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class LeaveRequestFragment extends Fragment implements LeaveRequestAdapter.LeaveActionListener {
    
    private RecyclerView recyclerView;
    private LeaveRequestAdapter adapter;
    private Button btnSubmitLeave;
    private TextView tvStartDate, tvEndDate;
    private EditText etReason;
    private Spinner spinnerLeaveType;
    private MaterialCardView cardLeaveForm;
    private FloatingActionButton fabApplyLeave;
    private TextView tvEmptyState;
    
    private StaffFirebaseHelper firebaseHelper;
    private Calendar startDateCalendar, endDateCalendar;
    private String staffId, staffName;
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, 
                            @Nullable ViewGroup container, 
                            @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_leave_request, container, false);
        
        setupViews(view);
        getCurrentUser();
        setupListeners();
        loadLeaveRequests();
        
        return view;
    }
    
    private void setupViews(View view) {
        recyclerView = view.findViewById(R.id.recyclerViewLeaveRequests);
        btnSubmitLeave = view.findViewById(R.id.btnSubmitLeave);
        tvStartDate = view.findViewById(R.id.tvStartDate);
        tvEndDate = view.findViewById(R.id.tvEndDate);
        etReason = view.findViewById(R.id.etLeaveReason);
        spinnerLeaveType = view.findViewById(R.id.spinnerLeaveType);
        cardLeaveForm = view.findViewById(R.id.cardLeaveForm);
        fabApplyLeave = view.findViewById(R.id.fabApplyLeave);
        tvEmptyState = view.findViewById(R.id.tvEmptyState);
        
        // Initialize Firebase helper
        firebaseHelper = new StaffFirebaseHelper(requireContext());
        
        // Set up RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new LeaveRequestAdapter(new ArrayList<>(), this);
        recyclerView.setAdapter(adapter);
        
        // Initialize calendars
        startDateCalendar = Calendar.getInstance();
        endDateCalendar = Calendar.getInstance();
        
        // Set initial date text
        updateDateTexts();
    }
    
    private void getCurrentUser() {
        // For demo purposes - in a real app, you would get the current user ID and name from Firebase Auth
        
        // Using a placeholder staff ID and name
        staffId = "staff_1"; // Replace with actual user ID from Auth
        staffName = "John Doe"; // Replace with actual user name from Auth
    }
    
    private void setupListeners() {
        tvStartDate.setOnClickListener(v -> showDatePickerDialog(true));
        tvEndDate.setOnClickListener(v -> showDatePickerDialog(false));
        
        btnSubmitLeave.setOnClickListener(v -> submitLeaveRequest());
        fabApplyLeave.setOnClickListener(v -> {
            // Show the leave request form that's already in the layout
            View formView = requireView().findViewById(R.id.cardLeaveForm);
            if (formView.getVisibility() == View.GONE) {
                formView.setVisibility(View.VISIBLE);
            } else {
                formView.setVisibility(View.GONE);
            }
        });
    }
    
    private void showDatePickerDialog(boolean isStartDate) {
        Calendar calendar = isStartDate ? startDateCalendar : endDateCalendar;
        
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                requireContext(),
                (view, year, month, dayOfMonth) -> {
                    calendar.set(Calendar.YEAR, year);
                    calendar.set(Calendar.MONTH, month);
                    calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    
                    // Update the displayed date
                    if (isStartDate) {
                        startDateCalendar = calendar;
                        // Make sure end date is not before start date
                        if (endDateCalendar.before(startDateCalendar)) {
                            endDateCalendar = (Calendar) startDateCalendar.clone();
                        }
                    } else {
                        endDateCalendar = calendar;
                    }
                    
                    updateDateTexts();
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        
        // Set min date to today for start date
        if (isStartDate) {
            datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        } else {
            // Set min date to start date for end date
            datePickerDialog.getDatePicker().setMinDate(startDateCalendar.getTimeInMillis());
        }
        
        datePickerDialog.show();
    }
    
    private void updateDateTexts() {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        tvStartDate.setText(dateFormat.format(startDateCalendar.getTime()));
        tvEndDate.setText(dateFormat.format(endDateCalendar.getTime()));
    }
    
    private void submitLeaveRequest() {
        // Get leave reason
        String reason = etReason.getText().toString().trim();
        if (reason.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter a reason for leave", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Get leave type
        String leaveType = spinnerLeaveType.getSelectedItem().toString();
        
        // Format dates
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String startDate = dateFormat.format(startDateCalendar.getTime());
        String endDate = dateFormat.format(endDateCalendar.getTime());
        
        // Calculate number of days
        long diffInMillis = endDateCalendar.getTimeInMillis() - startDateCalendar.getTimeInMillis();
        int days = (int) (diffInMillis / (1000 * 60 * 60 * 24)) + 1;
        
        // Create leave request model
        LeaveRequestModel leaveRequest = new LeaveRequestModel(
                staffId,
                staffName,
                leaveType,
                startDate,
                endDate,
                days,
                reason
        );
        
        // Submit leave request
        firebaseHelper.submitLeaveRequest(leaveRequest, new StaffFirebaseHelper.FirebaseCallback<String>() {
            @Override
            public void onSuccess(String leaveId) {
                Toast.makeText(requireContext(), "Leave request submitted successfully", Toast.LENGTH_SHORT).show();
                leaveRequest.setId(leaveId);
                
                // Clear form
                resetForm();
                
                // Refresh leave request list
                loadLeaveRequests();
            }
            
            @Override
            public void onError(Exception exception) {
                Toast.makeText(requireContext(), "Failed to submit leave request: " + exception.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void resetForm() {
        // Reset dates to current date
        startDateCalendar = Calendar.getInstance();
        endDateCalendar = Calendar.getInstance();
        updateDateTexts();
        
        // Clear reason field
        etReason.setText("");
        
        // Reset leave type spinner
        spinnerLeaveType.setSelection(0);
    }
    
    private void loadLeaveRequests() {
        firebaseHelper.getStaffLeaveRequests(staffId, new StaffFirebaseHelper.FirebaseCallback<List<LeaveRequestModel>>() {
            @Override
            public void onSuccess(List<LeaveRequestModel> result) {
                if (result.isEmpty()) {
                    showEmptyState();
                } else {
                    hideEmptyState();
                    adapter.updateData(result);
                }
            }
            
            @Override
            public void onError(Exception exception) {
                Toast.makeText(requireContext(), "Error: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
                showEmptyState();
            }
        });
    }
    
    private void showEmptyState() {
        tvEmptyState.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
    }
    
    private void hideEmptyState() {
        tvEmptyState.setVisibility(View.GONE);
        recyclerView.setVisibility(View.VISIBLE);
    }
    
    @Override
    public void onApproveLeave(LeaveRequestModel leaveRequest) {
        // For regular staff, they don't have permission to approve leaves
        // This is handled in the LeaveManagementFragment for admins
        Toast.makeText(requireContext(), "You don't have permission to approve leaves", Toast.LENGTH_SHORT).show();
    }
    
    @Override
    public void onRejectLeave(LeaveRequestModel leaveRequest) {
        // For regular staff, they don't have permission to reject leaves
        // This is handled in the LeaveManagementFragment for admins
        Toast.makeText(requireContext(), "You don't have permission to reject leaves", Toast.LENGTH_SHORT).show();
    }
} 