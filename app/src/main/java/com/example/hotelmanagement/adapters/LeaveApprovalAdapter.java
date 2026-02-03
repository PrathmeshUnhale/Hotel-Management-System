package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.LeaveApplication;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class LeaveApprovalAdapter extends RecyclerView.Adapter<LeaveApprovalAdapter.ViewHolder> {
    private List<LeaveApplication> leaveApplications;
    private Context context;
    private SimpleDateFormat dateFormat;
    private LeaveActionListener actionListener;

    public interface LeaveActionListener {
        void onLeaveAction(String leaveId, String status, String comments);
    }

    public LeaveApprovalAdapter(Context context, List<LeaveApplication> leaveApplications, 
                              LeaveActionListener listener) {
        this.context = context;
        this.leaveApplications = leaveApplications;
        this.actionListener = listener;
        this.dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_leave_approval, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        LeaveApplication application = leaveApplications.get(position);

        holder.tvLeaveType.setText(application.getLeaveType());
        holder.tvDateRange.setText(String.format("%s - %s",
                dateFormat.format(application.getStartDate()),
                dateFormat.format(application.getEndDate())));
        holder.tvReason.setText(application.getReason());

        holder.btnApprove.setOnClickListener(v -> showCommentsDialog(application, "APPROVED"));
        holder.btnReject.setOnClickListener(v -> showCommentsDialog(application, "REJECTED"));
    }

    private void showCommentsDialog(LeaveApplication application, String status) {
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_leave_comments, null);
        EditText edtComments = dialogView.findViewById(R.id.edtComments);

        new MaterialAlertDialogBuilder(context)
                .setTitle(status.equals("APPROVED") ? "Approve Leave" : "Reject Leave")
                .setView(dialogView)
                .setPositiveButton("Confirm", (dialog, which) -> {
                    String comments = edtComments.getText().toString().trim();
                    actionListener.onLeaveAction(application.getId(), status, comments);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public int getItemCount() {
        return leaveApplications.size();
    }

    public void updateData(List<LeaveApplication> newLeaveApplications) {
        this.leaveApplications = newLeaveApplications;
        notifyDataSetChanged();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvLeaveType, tvDateRange, tvReason;
        Button btnApprove, btnReject;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvLeaveType = itemView.findViewById(R.id.tvLeaveType);
            tvDateRange = itemView.findViewById(R.id.tvDateRange);
            tvReason = itemView.findViewById(R.id.tvReason);
            btnApprove = itemView.findViewById(R.id.btnApprove);
            btnReject = itemView.findViewById(R.id.btnReject);
        }
    }
} 