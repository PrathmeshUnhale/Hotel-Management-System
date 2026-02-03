package com.example.hotelmanagement;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.Window;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.example.hotelmanagement.firebase.StaffFirebaseHelper;

import java.util.HashMap;

public class LeaveActionDialog extends Dialog {
    private Context context;
    private HashMap<String, String> leave;
    private StaffFirebaseHelper dbHelper;

    public LeaveActionDialog(Context context, HashMap<String, String> leave) {
        super(context);
        this.context = context;
        this.leave = leave;
        this.dbHelper = new StaffFirebaseHelper(context);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_leave_action);

        TextView textLeaveDetails = findViewById(R.id.textLeaveDetails);
        Button btnApprove = findViewById(R.id.btnApprove);
        Button btnReject = findViewById(R.id.btnReject);
        Button btnClose = findViewById(R.id.btnClose);

        // Display leave request details
        String details = String.format("Staff: %s\nStart Date: %s\nEnd Date: %s\nReason: %s\nStatus: %s",
            leave.get("staff_name"),
            leave.get("start_date"),
            leave.get("end_date"),
            leave.get("reason"),
            leave.get("status")
        );
        textLeaveDetails.setText(details);

        // Disable approve/reject buttons if already approved or rejected
        String status = leave.get("status");
        if ("Approved".equals(status) || "Rejected".equals(status)) {
            btnApprove.setEnabled(false);
            btnReject.setEnabled(false);
        }

        btnApprove.setOnClickListener(v -> {
            updateLeaveStatus("Approved");
        });

        btnReject.setOnClickListener(v -> {
            updateLeaveStatus("Rejected");
        });

        btnClose.setOnClickListener(v -> dismiss());
    }

    private void updateLeaveStatus(String status) {
        String leaveId = leave.get("id");
        if (leaveId != null) {
            // Use empty comments for simplicity
            String comments = "";
            
            dbHelper.updateLeaveStatus(leaveId, status, comments, new StaffFirebaseHelper.FirebaseCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    Toast.makeText(context, "Leave request " + status.toLowerCase(), Toast.LENGTH_SHORT).show();
                    dismiss();
                }
                
                @Override
                public void onError(Exception exception) {
                    Toast.makeText(context, "Failed to update leave status: " + exception.getMessage(), 
                            Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            Toast.makeText(context, "Invalid leave ID", Toast.LENGTH_SHORT).show();
        }
    }
} 