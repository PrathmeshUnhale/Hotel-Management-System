package com.example.hotelmanagement.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.LeaveApprovalAdapter;
import com.example.hotelmanagement.firebase.StaffFirebaseHelper;
import com.example.hotelmanagement.models.LeaveApplication;

import java.util.ArrayList;
import java.util.List;

public class LeaveApprovalFragment extends Fragment {
    private RecyclerView recyclerView;
    private SwipeRefreshLayout swipeRefreshLayout;
    private LeaveApprovalAdapter adapter;
    private StaffFirebaseHelper dbHelper;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_leave_approval, container, false);

        // Initialize StaffFirebaseHelper
        dbHelper = new StaffFirebaseHelper(requireContext());
        
        initializeViews(view);
        setupRecyclerView();
        setupListeners();
        loadPendingLeaveApplications();

        return view;
    }

    private void initializeViews(View view) {
        recyclerView = view.findViewById(R.id.recyclerView);
        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayout);
    }

    private void setupRecyclerView() {
        adapter = new LeaveApprovalAdapter(requireContext(), new ArrayList<>(), this::handleLeaveAction);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);
    }

    private void setupListeners() {
        swipeRefreshLayout.setOnRefreshListener(this::loadPendingLeaveApplications);
    }

    private void loadPendingLeaveApplications() {
        swipeRefreshLayout.setRefreshing(true);
        dbHelper.getPendingLeaveApplications(new StaffFirebaseHelper.FirebaseCallback<List<LeaveApplication>>() {
            @Override
            public void onSuccess(List<LeaveApplication> leaveApplications) {
                adapter.updateData(leaveApplications);
                swipeRefreshLayout.setRefreshing(false);
            }

            @Override
            public void onError(Exception exception) {
                Toast.makeText(requireContext(), "Error loading leave applications: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
                swipeRefreshLayout.setRefreshing(false);
            }
        });
    }

    private void handleLeaveAction(String leaveId, String status, String comments) {
        dbHelper.updateLeaveStatus(leaveId, status, comments, new StaffFirebaseHelper.FirebaseCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                Toast.makeText(requireContext(), "Leave application " + status.toLowerCase(), Toast.LENGTH_SHORT).show();
                loadPendingLeaveApplications();
            }

            @Override
            public void onError(Exception exception) {
                Toast.makeText(requireContext(), "Error updating leave application: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
} 