package com.example.hotelmanagement.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.LeaveRequestModel;
import com.google.android.material.card.MaterialCardView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Adapter for displaying leave statuses
 * This adapter is used in the LeaveStatusFragment for staff to view their leave status in read-only mode
 */
public class LeaveStatusAdapter extends RecyclerView.Adapter<LeaveStatusAdapter.LeaveStatusViewHolder> {

    private List<LeaveRequestModel> leaveRequests;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
    private final boolean readOnly; // Flag to determine if the view is read-only

    public LeaveStatusAdapter(List<LeaveRequestModel> leaveRequests, boolean readOnly) {
        this.leaveRequests = leaveRequests;
        this.readOnly = readOnly;
    }

    @NonNull
    @Override
    public LeaveStatusViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_leave_status, parent, false);
        return new LeaveStatusViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LeaveStatusViewHolder holder, int position) {
        LeaveRequestModel leaveRequest = leaveRequests.get(position);
        
        // Format dates
        String startDate = formatDate(leaveRequest.getStartDate());
        String endDate = formatDate(leaveRequest.getEndDate());
        
        // Set data to views
        holder.typeTextView.setText(leaveRequest.getLeaveType());
        holder.dateRangeTextView.setText(String.format("%s - %s", startDate, endDate));
        holder.daysTextView.setText(String.format(Locale.getDefault(), "%d days", leaveRequest.getDays()));
        holder.reasonTextView.setText(leaveRequest.getReason());
        holder.statusTextView.setText(leaveRequest.getStatus());
        
        // Show review notes if available and not in PENDING state
        if (leaveRequest.getReviewNotes() != null && !leaveRequest.getReviewNotes().isEmpty() 
                && !leaveRequest.getStatus().equals("PENDING")) {
            holder.reviewNotesLayout.setVisibility(View.VISIBLE);
            holder.reviewedByTextView.setText(leaveRequest.getReviewedByName());
            holder.reviewNotesTextView.setText(leaveRequest.getReviewNotes());
            
            // Format review date if available
            if (leaveRequest.getReviewTimestamp() > 0) {
                String reviewDate = dateFormat.format(new Date(leaveRequest.getReviewTimestamp()));
                holder.reviewDateTextView.setText(reviewDate);
                holder.reviewDateTextView.setVisibility(View.VISIBLE);
            } else {
                holder.reviewDateTextView.setVisibility(View.GONE);
            }
        } else {
            holder.reviewNotesLayout.setVisibility(View.GONE);
        }
        
        // Set status color and background based on status
        int statusColor;
        int backgroundColor;
        
        switch (leaveRequest.getStatus()) {
            case "APPROVED":
                statusColor = holder.itemView.getContext().getResources().getColor(R.color.colorApproved);
                backgroundColor = holder.itemView.getContext().getResources().getColor(R.color.colorApprovedBg);
                break;
            case "REJECTED":
                statusColor = holder.itemView.getContext().getResources().getColor(R.color.colorRejected);
                backgroundColor = holder.itemView.getContext().getResources().getColor(R.color.colorRejectedBg);
                break;
            default: // PENDING
                statusColor = holder.itemView.getContext().getResources().getColor(R.color.colorPending);
                backgroundColor = holder.itemView.getContext().getResources().getColor(R.color.colorPendingBg);
                break;
        }
        
        holder.statusTextView.setTextColor(statusColor);
        holder.cardView.setCardBackgroundColor(backgroundColor);
        
        // Make sure the action buttons are hidden in read-only mode
        if (holder.actionButtonsLayout != null) {
            holder.actionButtonsLayout.setVisibility(readOnly ? View.GONE : View.VISIBLE);
        }
    }
    
    private String formatDate(String dateString) {
        try {
            // If the date is in milliseconds format
            if (dateString.matches("\\d+")) {
                long dateMillis = Long.parseLong(dateString);
                return dateFormat.format(new Date(dateMillis));
            }
            // If already in readable format, return as is
            return dateString;
        } catch (Exception e) {
            return dateString; // Return original if parsing fails
        }
    }

    @Override
    public int getItemCount() {
        return leaveRequests != null ? leaveRequests.size() : 0;
    }
    
    public void updateData(List<LeaveRequestModel> newLeaveRequests) {
        this.leaveRequests = newLeaveRequests;
        notifyDataSetChanged();
    }

    static class LeaveStatusViewHolder extends RecyclerView.ViewHolder {
        TextView typeTextView;
        TextView dateRangeTextView;
        TextView daysTextView;
        TextView reasonTextView;
        TextView statusTextView;
        View reviewNotesLayout;
        TextView reviewedByTextView;
        TextView reviewNotesTextView;
        TextView reviewDateTextView;
        MaterialCardView cardView;
        View actionButtonsLayout;

        LeaveStatusViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = (MaterialCardView) itemView;
            typeTextView = itemView.findViewById(R.id.typeTextView);
            dateRangeTextView = itemView.findViewById(R.id.dateRangeTextView);
            daysTextView = itemView.findViewById(R.id.daysTextView);
            reasonTextView = itemView.findViewById(R.id.reasonTextView);
            statusTextView = itemView.findViewById(R.id.statusTextView);
            reviewNotesLayout = itemView.findViewById(R.id.reviewNotesLayout);
            reviewedByTextView = itemView.findViewById(R.id.reviewedByTextView);
            reviewNotesTextView = itemView.findViewById(R.id.reviewNotesTextView);
            reviewDateTextView = itemView.findViewById(R.id.reviewDateTextView);
            actionButtonsLayout = itemView.findViewById(R.id.actionButtonsLayout);
        }
    }
} 