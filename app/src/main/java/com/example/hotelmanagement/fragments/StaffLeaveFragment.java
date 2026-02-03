package com.example.hotelmanagement.fragments;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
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
import com.example.hotelmanagement.adapters.LeaveApplicationAdapter;
import com.example.hotelmanagement.firebase.StaffFirebaseHelper;
import com.example.hotelmanagement.models.LeaveApplication;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class StaffLeaveFragment extends Fragment {
    private static final String TAG = "StaffLeaveFragment";
    private StaffFirebaseHelper staffFirebaseHelper;
    private RecyclerView recyclerViewLeaves;
    private LeaveApplicationAdapter leaveAdapter;
    private List<LeaveApplication> leaveApplicationList;
    
    // Apply for leave form views
    private MaterialCardView cardApplyLeave;
    private EditText editTextStartDate, editTextEndDate, editTextReason;
    private Spinner spinnerLeaveType;
    private Button buttonApplyLeave;
    
    // Current staff info
    private String currentUserId;
    
    public StaffLeaveFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        staffFirebaseHelper = new StaffFirebaseHelper(requireContext());
        
        // Get current user ID
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            currentUserId = currentUser.getUid();
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_staff_leave, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        // Initialize views
        recyclerViewLeaves = view.findViewById(R.id.recyclerViewLeaves);
        cardApplyLeave = view.findViewById(R.id.cardApplyLeave);
        editTextStartDate = view.findViewById(R.id.editTextStartDate);
        editTextEndDate = view.findViewById(R.id.editTextEndDate);
        editTextReason = view.findViewById(R.id.editTextReason);
        spinnerLeaveType = view.findViewById(R.id.spinnerLeaveType);
        buttonApplyLeave = view.findViewById(R.id.buttonApplyLeave);
        
        // Set up leave type spinner
        setupLeaveTypeSpinner();
        
        // Set up date pickers
        setupDatePickers();
        
        // Set up recycler view
        leaveApplicationList = new ArrayList<>();
        leaveAdapter = new LeaveApplicationAdapter(leaveApplicationList);
        recyclerViewLeaves.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerViewLeaves.setAdapter(leaveAdapter);
        
        // Apply leave button click listener
        buttonApplyLeave.setOnClickListener(v -> applyForLeave());
        
        // Load leave applications
        loadLeaveApplications();
    }
    
    private void setupLeaveTypeSpinner() {
        String[] leaveTypes = {"Annual Leave", "Sick Leave", "Personal Leave", "Unpaid Leave"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), 
                android.R.layout.simple_spinner_item, leaveTypes);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerLeaveType.setAdapter(adapter);
    }
    
    private void setupDatePickers() {
        Calendar calendar = Calendar.getInstance();
        DatePickerDialog.OnDateSetListener startDateListener = (view, year, month, dayOfMonth) -> {
            calendar.set(Calendar.YEAR, year);
            calendar.set(Calendar.MONTH, month);
            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
            updateDateLabel(editTextStartDate, calendar);
        };
        
        DatePickerDialog.OnDateSetListener endDateListener = (view, year, month, dayOfMonth) -> {
            calendar.set(Calendar.YEAR, year);
            calendar.set(Calendar.MONTH, month);
            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
            updateDateLabel(editTextEndDate, calendar);
        };
        
        editTextStartDate.setOnClickListener(v -> showDatePicker(startDateListener, calendar));
        editTextEndDate.setOnClickListener(v -> showDatePicker(endDateListener, calendar));
    }
    
    private void showDatePicker(DatePickerDialog.OnDateSetListener listener, Calendar calendar) {
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                requireContext(),
                listener,
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        datePickerDialog.show();
    }
    
    private void updateDateLabel(EditText editText, Calendar calendar) {
        String format = "yyyy-MM-dd";
        SimpleDateFormat sdf = new SimpleDateFormat(format, Locale.US);
        editText.setText(sdf.format(calendar.getTime()));
    }
    
    private void applyForLeave() {
        String startDate = editTextStartDate.getText().toString().trim();
        String endDate = editTextEndDate.getText().toString().trim();
        String reason = editTextReason.getText().toString().trim();
        String leaveType = spinnerLeaveType.getSelectedItem().toString();
        
        // Validate input
        if (startDate.isEmpty() || endDate.isEmpty() || reason.isEmpty()) {
            Toast.makeText(requireContext(), "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Check if current user ID is available
        if (currentUserId == null || currentUserId.isEmpty()) {
            Toast.makeText(requireContext(), "User information not available", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Show loading
        buttonApplyLeave.setEnabled(false);
        buttonApplyLeave.setText(R.string.submitting);
        
        // Submit leave application
        staffFirebaseHelper.submitLeaveApplication(currentUserId, startDate, endDate, leaveType, reason,
                new StaffFirebaseHelper.FirebaseCallback<String>() {
                    @Override
                    public void onSuccess(String leaveId) {
                        requireActivity().runOnUiThread(() -> {
                            Toast.makeText(requireContext(), "Leave application submitted successfully", 
                                    Toast.LENGTH_SHORT).show();
                            // Reset form
                            editTextStartDate.setText("");
                            editTextEndDate.setText("");
                            editTextReason.setText("");
                            spinnerLeaveType.setSelection(0);
                            buttonApplyLeave.setEnabled(true);
                            buttonApplyLeave.setText(R.string.apply);
                            
                            // Refresh leave applications
                            loadLeaveApplications();
                        });
                    }

                    @Override
                    public void onError(Exception e) {
                        requireActivity().runOnUiThread(() -> {
                            Log.e(TAG, "Error submitting leave application: " + e.getMessage());
                            Toast.makeText(requireContext(), "Failed to submit leave application: " + 
                                    e.getMessage(), Toast.LENGTH_SHORT).show();
                            buttonApplyLeave.setEnabled(true);
                            buttonApplyLeave.setText(R.string.apply);
                        });
                    }
                });
    }
    
    private void loadLeaveApplications() {
        if (currentUserId == null || currentUserId.isEmpty()) {
            return;
        }
        
        staffFirebaseHelper.getLeaveApplicationsByStaff(currentUserId, 
                new StaffFirebaseHelper.FirebaseCallback<List<LeaveApplication>>() {
                    @Override
                    public void onSuccess(List<LeaveApplication> applications) {
                        requireActivity().runOnUiThread(() -> {
                            leaveApplicationList.clear();
                            leaveApplicationList.addAll(applications);
                            leaveAdapter.notifyDataSetChanged();
                            
                            // Show empty view if no applications
                            if (applications.isEmpty()) {
                                TextView emptyView = getView().findViewById(R.id.textViewEmpty);
                                if (emptyView != null) {
                                    emptyView.setVisibility(View.VISIBLE);
                                    recyclerViewLeaves.setVisibility(View.GONE);
                                }
                            } else {
                                TextView emptyView = getView().findViewById(R.id.textViewEmpty);
                                if (emptyView != null) {
                                    emptyView.setVisibility(View.GONE);
                                    recyclerViewLeaves.setVisibility(View.VISIBLE);
                                }
                            }
                        });
                    }

                    @Override
                    public void onError(Exception e) {
                        requireActivity().runOnUiThread(() -> {
                            Log.e(TAG, "Error loading leave applications: " + e.getMessage());
                            Toast.makeText(requireContext(), "Failed to load leave applications: " + 
                                    e.getMessage(), Toast.LENGTH_SHORT).show();
                        });
                    }
                });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadLeaveApplications();
    }
} 