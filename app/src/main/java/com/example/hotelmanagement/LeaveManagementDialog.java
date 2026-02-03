package com.example.hotelmanagement;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import android.widget.ArrayAdapter;

import com.example.hotelmanagement.firebase.StaffFirebaseHelper;
import com.example.hotelmanagement.models.LeaveRequestModel;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;

public class LeaveManagementDialog extends Dialog {
    private Context context;
    private ListView listViewLeave;
    private ArrayAdapter<String> adapter;
    private List<String> leaveList;
    private List<LeaveRequestModel> leaveDataList;
    private StaffFirebaseHelper firebaseHelper;

    public LeaveManagementDialog(@NonNull Context context) {
        super(context);
        this.context = context;
        this.firebaseHelper = new StaffFirebaseHelper(context);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_leave_management);

        initializeViews();
        setupListView();
        setupClickListeners();
        loadLeaveData();
    }

    private void initializeViews() {
        listViewLeave = findViewById(R.id.listViewLeave);
        Button btnNewLeave = findViewById(R.id.btnNewLeave);
        Button btnClose = findViewById(R.id.btnClose);

        btnNewLeave.setOnClickListener(v -> showNewLeaveDialog());
        btnClose.setOnClickListener(v -> dismiss());
    }

    private void setupListView() {
        leaveList = new ArrayList<>();
        leaveDataList = new ArrayList<>();
        adapter = new ArrayAdapter<>(context, android.R.layout.simple_list_item_1, leaveList);
        listViewLeave.setAdapter(adapter);
    }

    private void setupClickListeners() {
        listViewLeave.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < leaveDataList.size()) {
                LeaveRequestModel leave = leaveDataList.get(position);
                showLeaveDetailsDialog(leave);
            }
        });
    }

    private void loadLeaveData() {
        firebaseHelper.getAllLeaveRequests(new StaffFirebaseHelper.FirebaseCallback<List<LeaveRequestModel>>() {
            @Override
            public void onSuccess(List<LeaveRequestModel> result) {
                leaveList.clear();
                leaveDataList = result;
                
                // Convert data to display strings
                for (LeaveRequestModel leave : leaveDataList) {
                    String staffName = leave.getStaffName();
                    String startDate = leave.getStartDate();
                    String status = leave.getStatus();
                    
                    // Format the display string
                    String displayText = staffName + " - " + startDate + " (" + status + ")";
                    leaveList.add(displayText);
                }
                
                adapter.notifyDataSetChanged();
            }
            
            @Override
            public void onError(Exception exception) {
                Toast.makeText(context, "Error loading leave data: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showNewLeaveDialog() {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_new_leave);

        EditText editReason = dialog.findViewById(R.id.editReason);
        TextView txtStartDate = dialog.findViewById(R.id.txtStartDate);
        TextView txtEndDate = dialog.findViewById(R.id.txtEndDate);
        Button btnStartDate = dialog.findViewById(R.id.btnStartDate);
        Button btnEndDate = dialog.findViewById(R.id.btnEndDate);
        Button btnSubmit = dialog.findViewById(R.id.btnSubmit);
        Button btnCancel = dialog.findViewById(R.id.btnCancel);

        final Calendar[] startDate = {Calendar.getInstance()};
        final Calendar[] endDate = {Calendar.getInstance()};

        btnStartDate.setOnClickListener(v -> {
            DatePickerDialog datePickerDialog = new DatePickerDialog(
                    context,
                    (view, year, month, dayOfMonth) -> {
                        startDate[0].set(year, month, dayOfMonth);
                        txtStartDate.setText(String.format("%d/%d/%d", dayOfMonth, month + 1, year));
                    },
                    startDate[0].get(Calendar.YEAR),
                    startDate[0].get(Calendar.MONTH),
                    startDate[0].get(Calendar.DAY_OF_MONTH)
            );
            datePickerDialog.show();
        });

        btnEndDate.setOnClickListener(v -> {
            DatePickerDialog datePickerDialog = new DatePickerDialog(
                    context,
                    (view, year, month, dayOfMonth) -> {
                        endDate[0].set(year, month, dayOfMonth);
                        txtEndDate.setText(String.format("%d/%d/%d", dayOfMonth, month + 1, year));
                    },
                    endDate[0].get(Calendar.YEAR),
                    endDate[0].get(Calendar.MONTH),
                    endDate[0].get(Calendar.DAY_OF_MONTH)
            );
            datePickerDialog.show();
        });

        btnSubmit.setOnClickListener(v -> {
            String reason = editReason.getText().toString().trim();
            String startDateStr = txtStartDate.getText().toString();
            String endDateStr = txtEndDate.getText().toString();

            if (reason.isEmpty() || startDateStr.equals("Select Date") || endDateStr.equals("Select Date")) {
                Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            if (endDate[0].before(startDate[0])) {
                Toast.makeText(context, "End date cannot be before start date", Toast.LENGTH_SHORT).show();
                return;
            }

            // Create leave request model
            LeaveRequestModel leaveRequest = new LeaveRequestModel();
            leaveRequest.setStaffId("STAFF001"); // Replace with actual staff ID
            leaveRequest.setStaffName("Staff Member"); // This should be retrieved based on ID
            leaveRequest.setStartDate(startDateStr);
            leaveRequest.setEndDate(endDateStr);
            leaveRequest.setReason(reason);
            leaveRequest.setStatus("PENDING");
            leaveRequest.setRequestTimestamp(System.currentTimeMillis());
            
            // Submit leave request
            firebaseHelper.submitLeaveRequest(leaveRequest, new StaffFirebaseHelper.FirebaseCallback<String>() {
                @Override
                public void onSuccess(String leaveId) {
                    Toast.makeText(context, "Leave request submitted successfully", Toast.LENGTH_SHORT).show();
                    loadLeaveData();
                    dialog.dismiss();
                }

                @Override
                public void onError(Exception exception) {
                    Toast.makeText(context, "Failed to submit leave request: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private void showLeaveDetailsDialog(LeaveRequestModel leave) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_leave_details);
        
        TextView tvStaffName = dialog.findViewById(R.id.tvStaffName);
        TextView tvStartDate = dialog.findViewById(R.id.tvStartDate);
        TextView tvEndDate = dialog.findViewById(R.id.tvEndDate);
        TextView tvReason = dialog.findViewById(R.id.tvReason);
        TextView tvStatus = dialog.findViewById(R.id.tvStatus);
        Button btnApprove = dialog.findViewById(R.id.btnApprove);
        Button btnReject = dialog.findViewById(R.id.btnReject);
        Button btnClose = dialog.findViewById(R.id.btnClose);
        
        tvStaffName.setText("Staff: " + leave.getStaffName());
        tvStartDate.setText("From: " + leave.getStartDate());
        tvEndDate.setText("To: " + leave.getEndDate());
        tvReason.setText("Reason: " + leave.getReason());
        tvStatus.setText("Status: " + leave.getStatus());
        
        // Hide approve/reject buttons if already processed
        String status = leave.getStatus();
        if ("APPROVED".equals(status) || "REJECTED".equals(status)) {
            btnApprove.setVisibility(View.GONE);
            btnReject.setVisibility(View.GONE);
        } else {
            btnApprove.setOnClickListener(v -> {
                updateLeaveStatus(leave.getId(), "APPROVED");
                dialog.dismiss();
            });
            
            btnReject.setOnClickListener(v -> {
                updateLeaveStatus(leave.getId(), "REJECTED");
                dialog.dismiss();
            });
        }
        
        btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }
    
    private void updateLeaveStatus(String leaveId, String status) {
        // Use admin ID or current user ID
        String reviewedBy = "ADMIN001";
        String reviewedByName = "Admin User";
        String comments = "Reviewed by admin";
        
        firebaseHelper.updateLeaveStatus(leaveId, status, reviewedBy, reviewedByName, comments, new StaffFirebaseHelper.FirebaseCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean result) {
                Toast.makeText(context, "Leave request " + status.toLowerCase(), Toast.LENGTH_SHORT).show();
                loadLeaveData(); // Reload the data to reflect changes
            }

            @Override
            public void onError(Exception exception) {
                Toast.makeText(context, "Failed to update leave status: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}