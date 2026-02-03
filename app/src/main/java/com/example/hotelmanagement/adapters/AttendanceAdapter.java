package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.AttendanceModel;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AttendanceAdapter extends BaseAdapter {
    private Context context;
    private List<AttendanceModel> attendanceList;
    private LayoutInflater inflater;
    
    public AttendanceAdapter(Context context, List<AttendanceModel> attendanceList) {
        this.context = context;
        this.attendanceList = attendanceList;
        this.inflater = LayoutInflater.from(context);
    }
    
    @Override
    public int getCount() {
        return attendanceList.size();
    }
    
    @Override
    public Object getItem(int position) {
        return attendanceList.get(position);
    }
    
    @Override
    public long getItemId(int position) {
        return position;
    }
    
    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_attendance, parent, false);
            holder = new ViewHolder();
            holder.textDate = convertView.findViewById(R.id.textDate);
            holder.textStatus = convertView.findViewById(R.id.textStatus);
            holder.textCheckIn = convertView.findViewById(R.id.textCheckIn);
            holder.textCheckOut = convertView.findViewById(R.id.textCheckOut);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }
        
        AttendanceModel attendance = attendanceList.get(position);
        
        // Format date for display
        String formattedDate = formatDate(attendance.getDate());
        holder.textDate.setText(formattedDate);
        
        holder.textStatus.setText(attendance.getStatus());
        holder.textCheckIn.setText(attendance.getCheckInTime());
        holder.textCheckOut.setText(attendance.getCheckOutTime());
        
        return convertView;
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
    
    private static class ViewHolder {
        TextView textDate;
        TextView textStatus;
        TextView textCheckIn;
        TextView textCheckOut;
    }
} 
