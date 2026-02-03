package com.example.hotelmanagement.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.LeaveStatusAdapter;
import com.example.hotelmanagement.firebase.StaffFirebaseHelper;
import com.example.hotelmanagement.models.LeaveRequestModel;

import java.util.ArrayList;
import java.util.List;

/**
 * Fragment to display leave status for staff members in read-only mode
 * This fragment is used in the MainNavigationActivity for staff to view their leave status
 */
public class LeaveStatusFragment extends Fragment {

    private RecyclerView recyclerView;
    private SwipeRefreshLayout swipeRefreshLayout;
    private TextView emptyStateTextView;
    private StaffFirebaseHelper firebaseHelper;
    private LeaveStatusAdapter adapter;
    private String staffId;
    private boolean readOnly = true;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_leave_status, container, false);
        
        // Get arguments if any
        if (getArguments() != null) {
            staffId = getArguments().getString("staffId", "staff_1"); // Default to staff_1 if not provided
            readOnly = getArguments().getBoolean("readOnly", true);
        }
        
        // Initialize Firebase helper
        firebaseHelper = new StaffFirebaseHelper(requireContext());
        
        // Initialize views
        recyclerView = view.findViewById(R.id.leaveStatusRecyclerView);
        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayout);
        emptyStateTextView = view.findViewById(R.id.emptyStateTextView);
        
        // Setup RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new LeaveStatusAdapter(new ArrayList<>(), readOnly);
        recyclerView.setAdapter(adapter);
        
        // Setup SwipeRefreshLayout
        swipeRefreshLayout.setOnRefreshListener(this::loadLeaveRequests);
        
        // Load leave requests
        loadLeaveRequests();
        
        return view;
    }
    
    private void loadLeaveRequests() {
        // Show loading indicator
        if (!swipeRefreshLayout.isRefreshing()) {
            swipeRefreshLayout.setRefreshing(true);
        }
        
        // Load leave requests from Firebase
        firebaseHelper.getLeaveRequestsByStaffId(staffId, new StaffFirebaseHelper.FirebaseCallback<List<LeaveRequestModel>>() {
            @Override
            public void onSuccess(List<LeaveRequestModel> leaveRequests) {
                // Hide loading indicator
                swipeRefreshLayout.setRefreshing(false);
                
                if (leaveRequests != null && !leaveRequests.isEmpty()) {
                    // Update adapter with data
                    adapter.updateData(leaveRequests);
                    
                    // Show RecyclerView, hide empty state
                    recyclerView.setVisibility(View.VISIBLE);
                    emptyStateTextView.setVisibility(View.GONE);
                } else {
                    // No leave requests, show empty state
                    recyclerView.setVisibility(View.GONE);
                    emptyStateTextView.setVisibility(View.VISIBLE);
                }
            }
            
            @Override
            public void onError(Exception exception) {
                // Hide loading indicator
                swipeRefreshLayout.setRefreshing(false);
                
                // Show error
                Toast.makeText(requireContext(), 
                        "Error loading leave requests: " + exception.getMessage(), 
                        Toast.LENGTH_SHORT).show();
                
                // Show empty state
                recyclerView.setVisibility(View.GONE);
                emptyStateTextView.setVisibility(View.VISIBLE);
            }
        });
    }
    
    @Override
    public void onResume() {
        super.onResume();
        loadLeaveRequests(); // Reload when fragment resumes
    }
} 