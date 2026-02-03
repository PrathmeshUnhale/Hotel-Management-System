package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;

import java.util.List;
import java.util.Map;

public class StaffUserAdapter extends RecyclerView.Adapter<StaffUserAdapter.StaffViewHolder> {

    private List<Map<String, String>> staffList;
    private Context context;
    private OnStaffActionListener listener;

    // Interface for handling staff actions
    public interface OnStaffActionListener {
        void onEditStaff(int position, Map<String, String> staffUser);
        void onDeleteStaff(int position, Map<String, String> staffUser);
    }

    public StaffUserAdapter(Context context, List<Map<String, String>> staffList, OnStaffActionListener listener) {
        this.context = context;
        this.staffList = staffList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public StaffViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_staff_user, parent, false);
        return new StaffViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StaffViewHolder holder, int position) {
        Map<String, String> staff = staffList.get(position);
        
        // Set staff information
        holder.tvStaffName.setText(staff.get("fullName"));
        holder.tvStaffUsername.setText("Username: " + staff.get("username"));
        holder.tvStaffEmail.setText("Email: " + staff.get("email"));
        
        // Set click listeners
        holder.btnEdit.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEditStaff(holder.getAdapterPosition(), staff);
            }
        });
        
        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDeleteStaff(holder.getAdapterPosition(), staff);
            }
        });
    }

    @Override
    public int getItemCount() {
        return staffList != null ? staffList.size() : 0;
    }

    public void updateData(List<Map<String, String>> newStaffList) {
        this.staffList = newStaffList;
        notifyDataSetChanged();
    }

    public void removeItem(int position) {
        if (position >= 0 && position < staffList.size()) {
            staffList.remove(position);
            notifyItemRemoved(position);
            notifyItemRangeChanged(position, staffList.size());
        }
    }

    static class StaffViewHolder extends RecyclerView.ViewHolder {
        TextView tvStaffName, tvStaffUsername, tvStaffEmail;
        ImageButton btnEdit, btnDelete;

        public StaffViewHolder(@NonNull View itemView) {
            super(itemView);
            tvStaffName = itemView.findViewById(R.id.tvStaffName);
            tvStaffUsername = itemView.findViewById(R.id.tvStaffUsername);
            tvStaffEmail = itemView.findViewById(R.id.tvStaffEmail);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
} 