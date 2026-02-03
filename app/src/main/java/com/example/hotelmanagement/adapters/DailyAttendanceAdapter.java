package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.AttendanceModel;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Adapter for displaying daily attendance records for a specific staff member
 */
public class DailyAttendanceAdapter extends RecyclerView.Adapter<DailyAttendanceAdapter.ViewHolder> {
    private final Context context;
    private final List<AttendanceModel> attendanceList;
    private final SimpleDateFormat dateFormat;
    private final SimpleDateFormat displayFormat;

    public DailyAttendanceAdapter(Context context, List<AttendanceModel> attendanceList) {
        this.context = context;
        this.attendanceList = attendanceList;
        this.dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        this.displayFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(
                R.layout.item_daily_attendance, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AttendanceModel attendance = attendanceList.get(position);
        
        // Format the date for display
        String displayDate = attendance.getDate();
        try {
            Date date = dateFormat.parse(attendance.getDate());
            if (date != null) {
                displayDate = displayFormat.format(date);
            }
        } catch (ParseException e) {
            // Use original format if parsing fails
        }
        
        // Set attendance date
        holder.tvDate.setText(displayDate);
        
        // Set attendance status and color
        String status = attendance.getStatus();
        holder.tvStatus.setText(status);
        
        if ("PRESENT".equals(status)) {
            holder.tvStatus.setTextColor(ContextCompat.getColor(context, android.R.color.holo_green_dark));
            
            // Set check-in and check-out times
            String checkInTime = attendance.getCheckInTime();
            String checkOutTime = attendance.getCheckOutTime();
            
            holder.tvCheckIn.setText(checkInTime != null && !checkInTime.isEmpty() 
                    ? "Check In: " + checkInTime 
                    : "Check In: N/A");
            
            holder.tvCheckOut.setText(checkOutTime != null && !checkOutTime.isEmpty() 
                    ? "Check Out: " + checkOutTime 
                    : "Check Out: N/A");
            
            holder.tvCheckIn.setVisibility(View.VISIBLE);
            holder.tvCheckOut.setVisibility(View.VISIBLE);
        } else {
            holder.tvStatus.setTextColor(ContextCompat.getColor(context, android.R.color.holo_red_dark));
            holder.tvCheckIn.setVisibility(View.GONE);
            holder.tvCheckOut.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return attendanceList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvDate;
        TextView tvStatus;
        TextView tvCheckIn;
        TextView tvCheckOut;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvCheckIn = itemView.findViewById(R.id.tvCheckIn);
            tvCheckOut = itemView.findViewById(R.id.tvCheckOut);
        }
    }
} 