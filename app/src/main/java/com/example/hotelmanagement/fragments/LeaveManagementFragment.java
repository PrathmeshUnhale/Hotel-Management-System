package com.example.hotelmanagement.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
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
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class LeaveManagementFragment extends Fragment implements LeaveRequestAdapter.LeaveActionListener {
    
    private RecyclerView recyclerView;
    private LeaveRequestAdapter adapter;
    private TextView tvEmptyState;
    private Button btnFilterPending, btnFilterApproved, btnFilterRejected, btnFilterAll;
    private TextView tvSummary;
    
    private StaffFirebaseHelper firebaseHelper;
    private List<LeaveRequestModel> allLeaveRequests;
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, 
                            @Nullable ViewGroup container, 
                            @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_leave_management, container, false);
        
        setupViews(view);
        loadLeaveRequests();
        setupListeners();
        
        return view;
    }
    
    private void setupViews(View view) {
        recyclerView = view.findViewById(R.id.recyclerViewLeaveRequests);
        tvEmptyState = view.findViewById(R.id.tvEmptyState);
        btnFilterPending = view.findViewById(R.id.btnFilterPending);
        btnFilterApproved = view.findViewById(R.id.btnFilterApproved);
        btnFilterRejected = view.findViewById(R.id.btnFilterRejected);
        btnFilterAll = view.findViewById(R.id.btnFilterAll);
        tvSummary = view.findViewById(R.id.tvSummary);
        
        // Initialize Firebase helper
        firebaseHelper = new StaffFirebaseHelper(requireContext());
        
        // Set up RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new LeaveRequestAdapter(new ArrayList<>(), this);
        recyclerView.setAdapter(adapter);
    }
    
    private void setupListeners() {
        btnFilterPending.setOnClickListener(v -> filterLeaveRequests("PENDING"));
        btnFilterApproved.setOnClickListener(v -> filterLeaveRequests("APPROVED"));
        btnFilterRejected.setOnClickListener(v -> filterLeaveRequests("REJECTED"));
        btnFilterAll.setOnClickListener(v -> adapter.updateData(allLeaveRequests));
    }
    
    private void loadLeaveRequests() {
        firebaseHelper.getAllLeaveRequests(new StaffFirebaseHelper.FirebaseCallback<List<LeaveRequestModel>>() {
            @Override
            public void onSuccess(List<LeaveRequestModel> result) {
                allLeaveRequests = result;
                
                if (result.isEmpty()) {
                    tvEmptyState.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                    tvSummary.setVisibility(View.GONE);
                } else {
                    tvEmptyState.setVisibility(View.GONE);
                    recyclerView.setVisibility(View.VISIBLE);
                    tvSummary.setVisibility(View.VISIBLE);
                    updateSummary(result);
                    adapter.updateData(result);
                }
            }
            
            @Override
            public void onError(Exception exception) {
                Toast.makeText(requireContext(), "Error loading leave requests: " + exception.getMessage(), 
                        Toast.LENGTH_SHORT).show();
                tvEmptyState.setVisibility(View.VISIBLE);
                recyclerView.setVisibility(View.GONE);
                tvSummary.setVisibility(View.GONE);
            }
        });
    }
    
    private void updateSummary(List<LeaveRequestModel> leaveRequests) {
        int pending = 0;
        int approved = 0;
        int rejected = 0;
        
        for (LeaveRequestModel leave : leaveRequests) {
            if (leave.getStatus().equals("PENDING")) {
                pending++;
            } else if (leave.getStatus().equals("APPROVED")) {
                approved++;
            } else if (leave.getStatus().equals("REJECTED")) {
                rejected++;
            }
        }
        
        tvSummary.setText(String.format(Locale.getDefault(), 
                "Total: %d | Pending: %d | Approved: %d | Rejected: %d", 
                leaveRequests.size(), pending, approved, rejected));
    }
    
    private void filterLeaveRequests(String status) {
        if (allLeaveRequests == null || allLeaveRequests.isEmpty()) {
            return;
        }
        
        List<LeaveRequestModel> filteredList = new ArrayList<>();
        for (LeaveRequestModel leave : allLeaveRequests) {
            if (leave.getStatus().equals(status)) {
                filteredList.add(leave);
            }
        }
        
        adapter.updateData(filteredList);
        
        if (filteredList.isEmpty()) {
            tvEmptyState.setText("No " + status.toLowerCase() + " leave requests found");
            tvEmptyState.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }
    
    @Override
    public void onApproveLeave(LeaveRequestModel leaveRequest) {
        showReviewDialog(leaveRequest, "APPROVED");
    }
    
    @Override
    public void onRejectLeave(LeaveRequestModel leaveRequest) {
        showReviewDialog(leaveRequest, "REJECTED");
    }
    
    private void showReviewDialog(LeaveRequestModel leaveRequest, String newStatus) {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_leave_review, null);
        TextInputEditText etReviewNotes = dialogView.findViewById(R.id.etReviewNotes);
        
        String actionText = newStatus.equals("APPROVED") ? "approve" : "reject";
        String title = "Confirm " + actionText + " leave request";
        
        // Build dialog
        new MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setView(dialogView)
            .setMessage("Leave request from " + leaveRequest.getStaffName() + 
                    " for " + leaveRequest.getDays() + " day(s) (" + 
                    leaveRequest.getLeaveType() + ")")
            .setPositiveButton("Confirm", (dialog, which) -> {
                String reviewNotes = etReviewNotes.getText().toString();
                leaveRequest.setStatus(newStatus);
                leaveRequest.setReviewNotes(reviewNotes);
                leaveRequest.setReviewedBy("admin_id"); // Replace with actual admin ID
                leaveRequest.setReviewedByName("Admin User"); // Replace with actual admin name
                leaveRequest.setReviewTimestamp(System.currentTimeMillis());
                
                updateLeaveRequestStatus(leaveRequest);
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
    
    private void updateLeaveRequestStatus(LeaveRequestModel leaveRequest) {
        firebaseHelper.updateLeaveStatus(
                leaveRequest.getId(), 
                leaveRequest.getStatus(), 
                leaveRequest.getReviewedBy(), 
                leaveRequest.getReviewedByName(), 
                leaveRequest.getReviewNotes(),
                new StaffFirebaseHelper.FirebaseCallback<Boolean>() {
                    @Override
                    public void onSuccess(Boolean result) {
                        String statusText = leaveRequest.getStatus().toLowerCase();
                        Toast.makeText(requireContext(), 
                                "Leave request " + statusText, 
                                Toast.LENGTH_SHORT).show();
                        
                        // Update the local list
                        for (int i = 0; i < allLeaveRequests.size(); i++) {
                            if (allLeaveRequests.get(i).getId().equals(leaveRequest.getId())) {
                                allLeaveRequests.set(i, leaveRequest);
                                break;
                            }
                        }
                        
                        // Refresh display
                        adapter.notifyDataSetChanged();
                        updateSummary(allLeaveRequests);
                    }
                    
                    @Override
                    public void onError(Exception exception) {
                        Toast.makeText(requireContext(), 
                                "Error updating leave request: " + exception.getMessage(), 
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }
} 