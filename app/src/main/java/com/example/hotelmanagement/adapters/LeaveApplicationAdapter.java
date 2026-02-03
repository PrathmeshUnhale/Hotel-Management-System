package com.example.hotelmanagement.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.LeaveApplication;

import java.util.List;

public class LeaveApplicationAdapter extends RecyclerView.Adapter<LeaveApplicationAdapter.LeaveViewHolder> {
    private final List<LeaveApplication> leaveApplications;
    
    public LeaveApplicationAdapter(List<LeaveApplication> leaveApplications) {
        this.leaveApplications = leaveApplications;
    }
    
    @NonNull
    @Override
    public LeaveViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_leave_application, parent, false);
        return new LeaveViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull LeaveViewHolder holder, int position) {
        LeaveApplication application = leaveApplications.get(position);
        holder.bind(application);
    }
    
    @Override
    public int getItemCount() {
        return leaveApplications.size();
    }
    
    static class LeaveViewHolder extends RecyclerView.ViewHolder {
        private final TextView textViewLeaveType;
        private final TextView textViewDates;
        private final TextView textViewStatus;
        private final TextView textViewReason;
        private final TextView textViewDays;
        private final TextView textViewAppliedDate;
        private final TextView textViewComments;
        private final View viewStatusIndicator;
        
        public LeaveViewHolder(@NonNull View itemView) {
            super(itemView);
            textViewLeaveType = itemView.findViewById(R.id.textViewLeaveType);
            textViewDates = itemView.findViewById(R.id.textViewDates);
            textViewStatus = itemView.findViewById(R.id.textViewStatus);
            textViewReason = itemView.findViewById(R.id.textViewReason);
            textViewDays = itemView.findViewById(R.id.textViewDays);
            textViewAppliedDate = itemView.findViewById(R.id.textViewAppliedDate);
            textViewComments = itemView.findViewById(R.id.textViewComments);
            viewStatusIndicator = itemView.findViewById(R.id.viewStatusIndicator);
        }
        
        public void bind(LeaveApplication application) {
            textViewLeaveType.setText(application.getLeaveType());
            
            String dateRange = application.getStartDateString() + " to " + application.getEndDateString();
            textViewDates.setText(dateRange);
            
            textViewStatus.setText(application.getStatus());
            textViewReason.setText(application.getReason());
            
            int days = application.getDays();
            textViewDays.setText(days + (days == 1 ? " day" : " days"));
            
            String appliedOn = "Applied on: " + application.getAppliedDateString();
            textViewAppliedDate.setText(appliedOn);
            
            // Handle approver comments
            String comments = application.getApproverComments();
            if (comments != null && !comments.isEmpty()) {
                textViewComments.setVisibility(View.VISIBLE);
                textViewComments.setText("Comments: " + comments);
            } else {
                textViewComments.setVisibility(View.GONE);
            }
            
            // Set status color
            int statusColor;
            switch (application.getStatus()) {
                case "APPROVED":
                    statusColor = R.color.green;
                    break;
                case "REJECTED":
                    statusColor = R.color.red;
                    break;
                case "PENDING":
                default:
                    statusColor = R.color.orange;
                    break;
            }
            
            viewStatusIndicator.setBackgroundColor(
                    ContextCompat.getColor(itemView.getContext(), statusColor));
            textViewStatus.setTextColor(
                    ContextCompat.getColor(itemView.getContext(), statusColor));
        }
    }
} 