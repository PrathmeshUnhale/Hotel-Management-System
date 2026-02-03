package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.MonthlyAttendanceSummary;

import java.util.ArrayList;
import java.util.List;

public class MonthlyAttendanceAdapter extends RecyclerView.Adapter<MonthlyAttendanceAdapter.ViewHolder> {
    
    private Context context;
    private List<MonthlyAttendanceSummary> summaryList;
    private OnItemClickListener listener;
    
    // Interface for handling item clicks
    public interface OnItemClickListener {
        void onItemClick(MonthlyAttendanceSummary summary);
    }
    
    public MonthlyAttendanceAdapter(Context context, List<MonthlyAttendanceSummary> summaryList) {
        this.context = context;
        this.summaryList = new ArrayList<>(summaryList);
    }
    
    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }
    
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_monthly_attendance, parent, false);
        return new ViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MonthlyAttendanceSummary summary = summaryList.get(position);
        
        holder.tvStaffName.setText(summary.getStaffName());
        holder.tvPresentDays.setText("Present: " + summary.getPresentDays() + " days");
        holder.tvAbsentDays.setText("Absent: " + summary.getAbsentDays() + " days");
        holder.tvWorkingHours.setText("Working Hours: " + summary.getTotalWorkingHours());
        
        float percentage = summary.getAttendancePercentage();
        holder.tvAttendancePercentage.setText(String.format("%.1f%%", percentage));
        holder.progressBar.setProgress((int) percentage);
        
        // Set item click listener
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(summary);
            }
        });
    }
    
    @Override
    public int getItemCount() {
        return summaryList.size();
    }
    
    public void updateData(List<MonthlyAttendanceSummary> newList) {
        this.summaryList = newList;
        notifyDataSetChanged();
    }
    
    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvStaffName;
        TextView tvPresentDays;
        TextView tvAbsentDays;
        TextView tvWorkingHours;
        TextView tvAttendancePercentage;
        ProgressBar progressBar;
        
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvStaffName = itemView.findViewById(R.id.tvStaffName);
            tvPresentDays = itemView.findViewById(R.id.tvPresentDays);
            tvAbsentDays = itemView.findViewById(R.id.tvAbsentDays);
            tvWorkingHours = itemView.findViewById(R.id.tvWorkingHours);
            tvAttendancePercentage = itemView.findViewById(R.id.tvAttendancePercentage);
            progressBar = itemView.findViewById(R.id.progressBar);
        }
    }
} 