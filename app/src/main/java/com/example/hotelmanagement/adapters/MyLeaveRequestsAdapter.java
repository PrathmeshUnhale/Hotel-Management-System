package com.example.hotelmanagement.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.LeaveRequestModel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MyLeaveRequestsAdapter extends RecyclerView.Adapter<MyLeaveRequestsAdapter.LeaveViewHolder> {
    
    private List<LeaveRequestModel> leaveRequests;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
    
    public MyLeaveRequestsAdapter(List<LeaveRequestModel> leaveRequests) {
        this.leaveRequests = leaveRequests;
    }
    
    @NonNull
    @Override
    public LeaveViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_my_leave_request, parent, false);
        return new LeaveViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull LeaveViewHolder holder, int position) {
        LeaveRequestModel leave = leaveRequests.get(position);
        
        // Format dates
        String startDate = dateFormat.format(new Date(leave.getStartDate()));
        String endDate = dateFormat.format(new Date(leave.getEndDate()));
        
        // Set data to views
        holder.leaveTypeTextView.setText(leave.getLeaveType());
        holder.dateRangeTextView.setText(String.format("%s - %s", startDate, endDate));
        holder.daysTextView.setText(String.format("%d days", leave.getDays()));
        holder.reasonTextView.setText(leave.getReason());
        holder.statusTextView.setText(leave.getStatus());
        
        // Set status color based on status
        int statusColor;
        switch (leave.getStatus()) {
            case "APPROVED":
                statusColor = holder.itemView.getContext().getResources().getColor(R.color.colorApproved);
                break;
            case "REJECTED":
                statusColor = holder.itemView.getContext().getResources().getColor(R.color.colorRejected);
                break;
            default:
                statusColor = holder.itemView.getContext().getResources().getColor(R.color.colorPending);
                break;
        }
        holder.statusTextView.setTextColor(statusColor);
        
        // Show or hide review notes based on status
        if (leave.getStatus().equals("PENDING")) {
            holder.reviewNotesLabel.setVisibility(View.GONE);
            holder.reviewNotesTextView.setVisibility(View.GONE);
        } else {
            holder.reviewNotesLabel.setVisibility(View.VISIBLE);
            holder.reviewNotesTextView.setVisibility(View.VISIBLE);
            
            // Set review notes or default message if empty
            String reviewNotes = leave.getReviewNotes();
            if (reviewNotes != null && !reviewNotes.isEmpty()) {
                holder.reviewNotesTextView.setText(reviewNotes);
            } else {
                holder.reviewNotesTextView.setText("No additional notes");
            }
        }
    }
    
    @Override
    public int getItemCount() {
        return leaveRequests.size();
    }
    
    public void updateLeaveRequests(List<LeaveRequestModel> leaveRequests) {
        this.leaveRequests = leaveRequests;
        notifyDataSetChanged();
    }
    
    public static class LeaveViewHolder extends RecyclerView.ViewHolder {
        TextView leaveTypeTextView;
        TextView dateRangeTextView;
        TextView daysTextView;
        TextView reasonTextView;
        TextView statusTextView;
        TextView reviewNotesLabel;
        TextView reviewNotesTextView;
        
        public LeaveViewHolder(@NonNull View itemView) {
            super(itemView);
            leaveTypeTextView = itemView.findViewById(R.id.leaveTypeTextView);
            dateRangeTextView = itemView.findViewById(R.id.dateRangeTextView);
            daysTextView = itemView.findViewById(R.id.daysTextView);
            reasonTextView = itemView.findViewById(R.id.reasonTextView);
            statusTextView = itemView.findViewById(R.id.statusTextView);
            reviewNotesLabel = itemView.findViewById(R.id.reviewNotesLabel);
            reviewNotesTextView = itemView.findViewById(R.id.reviewNotesTextView);
        }
    }
} 