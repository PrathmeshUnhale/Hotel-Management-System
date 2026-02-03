package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.LeaveRequestModel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class LeaveRequestAdapter extends RecyclerView.Adapter<LeaveRequestAdapter.LeaveViewHolder> {
    
    private List<LeaveRequestModel> leaveRequests;
    private LeaveActionListener listener;
    
    public interface LeaveActionListener {
        void onApproveLeave(LeaveRequestModel leaveRequest);
        void onRejectLeave(LeaveRequestModel leaveRequest);
    }
    
    public LeaveRequestAdapter(List<LeaveRequestModel> leaveRequests, LeaveActionListener listener) {
        this.leaveRequests = leaveRequests;
        this.listener = listener;
    }
    
    public void updateData(List<LeaveRequestModel> newData) {
        this.leaveRequests = newData;
        notifyDataSetChanged();
    }
    
    @NonNull
    @Override
    public LeaveViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_leave_request, parent, false);
        return new LeaveViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull LeaveViewHolder holder, int position) {
        LeaveRequestModel leaveRequest = leaveRequests.get(position);
        Context context = holder.itemView.getContext();
        
        // Set basic leave information
        holder.tvStaffName.setText(leaveRequest.getStaffName());
        
        // Format leave type for display
        String displayLeaveType = formatLeaveType(leaveRequest.getLeaveType());
        holder.tvLeaveType.setText(displayLeaveType);
        
        // Format date range
        String dateRange = String.format("%s to %s (%d day%s)",
                leaveRequest.getStartDate(),
                leaveRequest.getEndDate(),
                leaveRequest.getDays(),
                leaveRequest.getDays() > 1 ? "s" : "");
        holder.tvDateRange.setText(dateRange);
        
        // Set reason
        holder.tvReason.setText(leaveRequest.getReason());
        
        // Handle status and background color
        holder.tvStatus.setText(leaveRequest.getStatus());
        
        switch (leaveRequest.getStatus()) {
            case "PENDING":
                holder.tvStatus.setBackgroundResource(R.drawable.bg_status_pending);
                holder.layoutActions.setVisibility(View.VISIBLE);
                break;
            case "APPROVED":
                holder.tvStatus.setBackgroundResource(R.drawable.bg_status_approved);
                holder.layoutActions.setVisibility(View.GONE);
                break;
            case "REJECTED":
                holder.tvStatus.setBackgroundResource(R.drawable.bg_status_rejected);
                holder.layoutActions.setVisibility(View.GONE);
                break;
        }
        
        // Handle review information
        if (leaveRequest.getStatus().equals("PENDING")) {
            holder.layoutReviewInfo.setVisibility(View.GONE);
        } else {
            holder.layoutReviewInfo.setVisibility(View.VISIBLE);
            holder.tvReviewedBy.setText("Reviewed by: " + leaveRequest.getReviewedByName());
            
            // Format review notes
            String reviewNotes = leaveRequest.getReviewNotes();
            if (reviewNotes == null || reviewNotes.isEmpty()) {
                reviewNotes = "No additional notes provided.";
            }
            holder.tvReviewNotes.setText(reviewNotes);
            
            // Format review date
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            String reviewDate = dateFormat.format(new Date(leaveRequest.getReviewTimestamp()));
            holder.tvReviewDate.setText(reviewDate);
        }
        
        // Set button click listeners
        holder.btnApprove.setOnClickListener(v -> {
            if (listener != null) {
                listener.onApproveLeave(leaveRequest);
            }
        });
        
        holder.btnReject.setOnClickListener(v -> {
            if (listener != null) {
                listener.onRejectLeave(leaveRequest);
            }
        });
    }
    
    private String formatLeaveType(String leaveType) {
        if (leaveType == null || leaveType.isEmpty()) {
            return "Unknown";
        }
        
        switch (leaveType) {
            case "SICK":
                return "Sick Leave";
            case "CASUAL":
                return "Casual Leave";
            case "ANNUAL":
                return "Annual Leave";
            case "UNPAID":
                return "Unpaid Leave";
            case "MATERNITY":
                return "Maternity/Paternity Leave";
            case "BEREAVEMENT":
                return "Bereavement Leave";
            case "COMPENSATORY":
                return "Compensatory Leave";
            default:
                return leaveType;
        }
    }
    
    @Override
    public int getItemCount() {
        return leaveRequests.size();
    }
    
    static class LeaveViewHolder extends RecyclerView.ViewHolder {
        TextView tvStaffName, tvLeaveType, tvDateRange, tvReason, tvStatus;
        TextView tvReviewedBy, tvReviewNotes, tvReviewDate;
        Button btnApprove, btnReject;
        LinearLayout layoutActions, layoutReviewInfo;
        
        LeaveViewHolder(@NonNull View itemView) {
            super(itemView);
            // Staff and leave details
            tvStaffName = itemView.findViewById(R.id.tvStaffName);
            tvLeaveType = itemView.findViewById(R.id.tvLeaveType);
            tvDateRange = itemView.findViewById(R.id.tvDateRange);
            tvReason = itemView.findViewById(R.id.tvReason);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            
            // Review information
            layoutReviewInfo = itemView.findViewById(R.id.layoutReviewInfo);
            tvReviewedBy = itemView.findViewById(R.id.tvReviewedBy);
            tvReviewNotes = itemView.findViewById(R.id.tvReviewNotes);
            tvReviewDate = itemView.findViewById(R.id.tvReviewDate);
            
            // Actions
            layoutActions = itemView.findViewById(R.id.layoutActions);
            btnApprove = itemView.findViewById(R.id.btnApprove);
            btnReject = itemView.findViewById(R.id.btnReject);
        }
    }
}
