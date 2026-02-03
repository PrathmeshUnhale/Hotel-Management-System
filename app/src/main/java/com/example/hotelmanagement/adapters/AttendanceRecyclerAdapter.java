package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.AttendanceModel;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AttendanceRecyclerAdapter extends RecyclerView.Adapter<AttendanceRecyclerAdapter.ViewHolder> {
    private Context context;
    private List<AttendanceModel> attendanceList;
    
    public AttendanceRecyclerAdapter(Context context, List<AttendanceModel> attendanceList) {
        this.context = context;
        this.attendanceList = attendanceList;
    }
    
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_attendance, parent, false);
        return new ViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AttendanceModel attendance = attendanceList.get(position);
        
        // Format date for display
        String formattedDate = formatDate(attendance.getDate());
        holder.textDate.setText(formattedDate);
        
        holder.textStatus.setText(attendance.getStatus());
        holder.textCheckIn.setText(attendance.getCheckInTime());
        holder.textCheckOut.setText(attendance.getCheckOutTime());
    }
    
    @Override
    public int getItemCount() {
        return attendanceList.size();
    }
    
    public void updateData(List<AttendanceModel> newData) {
        attendanceList.clear();
        if (newData != null) {
            attendanceList.addAll(newData);
        }
        notifyDataSetChanged();
    }
    
    private String formatDate(String dateString) {
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            SimpleDateFormat outputFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.US);
            Date date = inputFormat.parse(dateString);
            return outputFormat.format(date);
        } catch (ParseException e) {
            e.printStackTrace();
            return dateString; // Return original if parsing fails
        }
    }
    
    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView textDate;
        TextView textStatus;
        TextView textCheckIn;
        TextView textCheckOut;
        
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            textDate = itemView.findViewById(R.id.textDate);
            textStatus = itemView.findViewById(R.id.textStatus);
            textCheckIn = itemView.findViewById(R.id.textCheckIn);
            textCheckOut = itemView.findViewById(R.id.textCheckOut);
        }
    }
} 