package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.database.AttendanceDBHelper;
import com.example.hotelmanagement.models.AttendanceModel;
import com.example.hotelmanagement.models.StaffModel;

import java.util.List;

public class StaffAttendanceAdapter extends RecyclerView.Adapter<StaffAttendanceAdapter.ViewHolder> {
    private Context context;
    private List<StaffModel> staffList;
    private String currentDate;
    private AttendanceDBHelper dbHelper;
    private OnAttendanceActionListener listener;

    // Interface for attendance actions
    public interface OnAttendanceActionListener {
        void onAttendanceMarked(StaffModel staff, String action, boolean success);
        // Add a new method for staff detail click
        default void onStaffDetailClick(StaffModel staff) { }
    }

    public StaffAttendanceAdapter(Context context, List<StaffModel> staffList) {
        this.context = context;
        this.staffList = staffList;
        this.currentDate = AttendanceDBHelper.getCurrentDate();
        this.dbHelper = AttendanceDBHelper.getInstance(context);
    }

    public void setOnAttendanceActionListener(OnAttendanceActionListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_staff_attendance, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        StaffModel staff = staffList.get(position);
        
        // Set staff name
        holder.tvStaffName.setText(staff.getName());
        
        // Make staff name clickable to view detailed attendance
        holder.tvStaffName.setOnClickListener(v -> {
            if (listener != null) {
                listener.onStaffDetailClick(staff);
            }
        });
        
        // Get current attendance status for the staff member
        AttendanceModel attendance = dbHelper.getAttendance(staff.getId(), currentDate);
        
        updateButtonStates(holder, attendance);
        
        // Set click listeners for buttons
        holder.btnCheckIn.setOnClickListener(v -> markCheckIn(staff, holder));
        holder.btnCheckOut.setOnClickListener(v -> markCheckOut(staff, holder));
        holder.btnAbsent.setOnClickListener(v -> markAbsent(staff, holder));
    }
    
    private void updateButtonStates(ViewHolder holder, AttendanceModel attendance) {
        if (attendance != null) {
            String status = attendance.getStatus();
            String checkInTime = attendance.getCheckInTime();
            String checkOutTime = attendance.getCheckOutTime();
            
            if ("ABSENT".equals(status)) {
                // Staff is marked absent
                holder.btnCheckIn.setEnabled(true);
                holder.btnCheckOut.setEnabled(false);
                holder.btnAbsent.setEnabled(false);
                
                holder.btnCheckIn.setBackgroundResource(R.drawable.button_normal);
                holder.btnCheckOut.setBackgroundResource(R.drawable.button_disabled);
                holder.btnAbsent.setBackgroundResource(R.drawable.button_active);
                
                holder.tvStatus.setText("Absent");
                holder.tvStatus.setTextColor(context.getResources().getColor(android.R.color.holo_red_dark));
            } else if ("PRESENT".equals(status)) {
                if (checkInTime != null && !checkInTime.isEmpty()) {
                    // Staff has checked in
                    holder.btnCheckIn.setEnabled(false);
                    holder.btnAbsent.setEnabled(false);
                    
                    holder.btnCheckIn.setBackgroundResource(R.drawable.button_active);
                    holder.btnAbsent.setBackgroundResource(R.drawable.button_disabled);
                    
                    if (checkOutTime != null && !checkOutTime.isEmpty()) {
                        // Staff has checked out
                        holder.btnCheckOut.setEnabled(false);
                        holder.btnCheckOut.setBackgroundResource(R.drawable.button_active);
                        holder.tvStatus.setText("Present (Checked Out at " + checkOutTime + ")");
                    } else {
                        // Staff has not checked out yet
                        holder.btnCheckOut.setEnabled(true);
                        holder.btnCheckOut.setBackgroundResource(R.drawable.button_normal);
                        holder.tvStatus.setText("Present (Checked In at " + checkInTime + ")");
                    }
                    
                    holder.tvStatus.setTextColor(context.getResources().getColor(android.R.color.holo_green_dark));
                }
            }
        } else {
            // No attendance record for today
            holder.btnCheckIn.setEnabled(true);
            holder.btnCheckOut.setEnabled(false);
            holder.btnAbsent.setEnabled(true);
            
            holder.btnCheckIn.setBackgroundResource(R.drawable.button_normal);
            holder.btnCheckOut.setBackgroundResource(R.drawable.button_disabled);
            holder.btnAbsent.setBackgroundResource(R.drawable.button_normal);
            
            holder.tvStatus.setText("Not marked");
            holder.tvStatus.setTextColor(context.getResources().getColor(android.R.color.darker_gray));
        }
    }
    
    private void markCheckIn(StaffModel staff, ViewHolder holder) {
        String checkInTime = AttendanceDBHelper.getCurrentTime();
        long result = dbHelper.markAttendance(
                staff.getId(), 
                staff.getName(), 
                currentDate, 
                "PRESENT", 
                checkInTime, 
                null, 
                "");
        
        boolean success = result != -1;
        if (success) {
            // Update UI
            holder.btnCheckIn.setEnabled(false);
            holder.btnCheckOut.setEnabled(true);
            holder.btnAbsent.setEnabled(false);
            
            holder.btnCheckIn.setBackgroundResource(R.drawable.button_active);
            holder.btnCheckOut.setBackgroundResource(R.drawable.button_normal);
            holder.btnAbsent.setBackgroundResource(R.drawable.button_disabled);
            
            holder.tvStatus.setText("Present (Checked In at " + checkInTime + ")");
            holder.tvStatus.setTextColor(context.getResources().getColor(android.R.color.holo_green_dark));
            
            Toast.makeText(context, staff.getName() + " checked in successfully", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(context, "Failed to check in " + staff.getName(), Toast.LENGTH_SHORT).show();
        }
        
        // Notify listener
        if (listener != null) {
            listener.onAttendanceMarked(staff, "CHECK_IN", success);
        }
    }
    
    private void markCheckOut(StaffModel staff, ViewHolder holder) {
        String checkOutTime = AttendanceDBHelper.getCurrentTime();
        
        // Get current attendance to preserve check-in time
        AttendanceModel attendance = dbHelper.getAttendance(staff.getId(), currentDate);
        String checkInTime = (attendance != null) ? attendance.getCheckInTime() : null;
        
        long result = dbHelper.markAttendance(
                staff.getId(), 
                staff.getName(), 
                currentDate, 
                "PRESENT", 
                checkInTime, 
                checkOutTime, 
                "");
        
        boolean success = result != -1;
        if (success) {
            // Update UI
            holder.btnCheckIn.setEnabled(false);
            holder.btnCheckOut.setEnabled(false);
            holder.btnAbsent.setEnabled(false);
            
            holder.btnCheckIn.setBackgroundResource(R.drawable.button_active);
            holder.btnCheckOut.setBackgroundResource(R.drawable.button_active);
            holder.btnAbsent.setBackgroundResource(R.drawable.button_disabled);
            
            holder.tvStatus.setText("Present (Checked Out at " + checkOutTime + ")");
            holder.tvStatus.setTextColor(context.getResources().getColor(android.R.color.holo_green_dark));
            
            Toast.makeText(context, staff.getName() + " checked out successfully", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(context, "Failed to check out " + staff.getName(), Toast.LENGTH_SHORT).show();
        }
        
        // Notify listener
        if (listener != null) {
            listener.onAttendanceMarked(staff, "CHECK_OUT", success);
        }
    }
    
    private void markAbsent(StaffModel staff, ViewHolder holder) {
        long result = dbHelper.markAttendance(
                staff.getId(), 
                staff.getName(), 
                currentDate, 
                "ABSENT", 
                null, 
                null, 
                "");
        
        boolean success = result != -1;
        if (success) {
            // Update UI
            holder.btnCheckIn.setEnabled(true);
            holder.btnCheckOut.setEnabled(false);
            holder.btnAbsent.setEnabled(false);
            
            holder.btnCheckIn.setBackgroundResource(R.drawable.button_normal);
            holder.btnCheckOut.setBackgroundResource(R.drawable.button_disabled);
            holder.btnAbsent.setBackgroundResource(R.drawable.button_active);
            
            holder.tvStatus.setText("Absent");
            holder.tvStatus.setTextColor(context.getResources().getColor(android.R.color.holo_red_dark));
            
            Toast.makeText(context, staff.getName() + " marked as absent", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(context, "Failed to mark " + staff.getName() + " as absent", Toast.LENGTH_SHORT).show();
        }
        
        // Notify listener
        if (listener != null) {
            listener.onAttendanceMarked(staff, "ABSENT", success);
        }
    }
    
    public void setCurrentDate(String date) {
        this.currentDate = date;
        notifyDataSetChanged();
    }
    
    public void updateData(List<StaffModel> newList) {
        this.staffList = newList;
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return staffList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvStaffName, tvStatus;
        Button btnCheckIn, btnCheckOut, btnAbsent;
        CardView cardView;

        public ViewHolder(View itemView) {
            super(itemView);
            tvStaffName = itemView.findViewById(R.id.tvStaffName);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            btnCheckIn = itemView.findViewById(R.id.btnCheckIn);
            btnCheckOut = itemView.findViewById(R.id.btnCheckOut);
            btnAbsent = itemView.findViewById(R.id.btnAbsent);
            cardView = itemView.findViewById(R.id.cardView);
        }
    }
} 