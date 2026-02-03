package com.example.hotelmanagement.fragments;

import android.content.Intent;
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
import com.example.hotelmanagement.activities.LeaveApplicationActivity;
import com.example.hotelmanagement.adapters.MyLeaveRequestsAdapter;
import com.example.hotelmanagement.firebase.StaffFirebaseHelper;
import com.example.hotelmanagement.models.LeaveRequestModel;
import com.example.hotelmanagement.models.StaffModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

public class MyLeavesFragment extends Fragment {

    private RecyclerView myLeavesRecyclerView;
    private MyLeaveRequestsAdapter adapter;
    private List<LeaveRequestModel> myLeaveRequests;
    private StaffFirebaseHelper firebaseHelper;
    private TextView emptyStateTextView;
    private SwipeRefreshLayout swipeRefreshLayout;
    private FloatingActionButton addLeaveRequestButton;
    
    // For now using a placeholder staff ID - in a real app this would come from login
    private String currentStaffId = "staff_1";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_my_leaves, container, false);

        // Initialize Firebase helper
        firebaseHelper = new StaffFirebaseHelper(requireContext());
        
        // Initialize views
        myLeavesRecyclerView = view.findViewById(R.id.myLeavesRecyclerView);
        emptyStateTextView = view.findViewById(R.id.emptyStateTextView);
        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayout);
        addLeaveRequestButton = view.findViewById(R.id.addLeaveRequestButton);
        
        // Set up recycler view
        myLeaveRequests = new ArrayList<>();
        adapter = new MyLeaveRequestsAdapter(myLeaveRequests);
        
        myLeavesRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        myLeavesRecyclerView.setAdapter(adapter);
        
        // Set up swipe refresh
        swipeRefreshLayout.setOnRefreshListener(this::loadMyLeaveRequests);
        
        // Set up add button
        addLeaveRequestButton.setOnClickListener(v -> {
            Intent intent = new Intent(requireActivity(), LeaveApplicationActivity.class);
            startActivity(intent);
        });
        
        // Load my leave requests
        loadMyLeaveRequests();
        
        return view;
    }
    
    private void loadMyLeaveRequests() {
        // Show loading indicator
        if (!swipeRefreshLayout.isRefreshing()) {
            swipeRefreshLayout.setRefreshing(true);
        }
        
        // Load leave requests for current staff
        firebaseHelper.getLeaveRequestsByStaffId(currentStaffId, new StaffFirebaseHelper.FirebaseCallback<List<LeaveRequestModel>>() {
            @Override
            public void onSuccess(List<LeaveRequestModel> requests) {
                // Hide loading indicator
                swipeRefreshLayout.setRefreshing(false);
                
                myLeaveRequests.clear();
                
                if (requests != null && !requests.isEmpty()) {
                    myLeaveRequests.addAll(requests);
                    emptyStateTextView.setVisibility(View.GONE);
                } else {
                    emptyStateTextView.setVisibility(View.VISIBLE);
                }
                
                adapter.notifyDataSetChanged();
            }
            
            @Override
            public void onError(Exception exception) {
                // Hide loading indicator
                swipeRefreshLayout.setRefreshing(false);
                
                // Show error message
                Toast.makeText(requireContext(), 
                    "Error loading leave requests: " + exception.getMessage(),
                    Toast.LENGTH_SHORT).show();
                
                // Show empty state
                emptyStateTextView.setVisibility(View.VISIBLE);
            }
        });
    }
    
    @Override
    public void onResume() {
        super.onResume();
        loadMyLeaveRequests(); // Reload when fragment resumes
    }
} 