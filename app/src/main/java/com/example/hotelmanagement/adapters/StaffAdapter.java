package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.StaffModel;

import java.util.List;

/**
 * Adapter for displaying staff members in a RecyclerView
 */
public class StaffAdapter extends RecyclerView.Adapter<StaffAdapter.StaffViewHolder> {
    private final Context context;
    private List<StaffModel> staffList;
    private OnStaffItemClickListener listener;

    // Interface for click events
    public interface OnStaffItemClickListener {
        void onStaffItemClick(StaffModel staff);
        void onDeleteClick(StaffModel staff);
        void onEditClick(StaffModel staff);
    }

    // Constructor
    public StaffAdapter(Context context, List<StaffModel> staffList) {
        this.context = context;
        this.staffList = staffList;
    }

    // Set click listener
    public void setOnStaffItemClickListener(OnStaffItemClickListener listener) {
        this.listener = listener;
    }

    // Update data
    public void updateData(List<StaffModel> newStaffList) {
        this.staffList = newStaffList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public StaffViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_staff, parent, false);
        return new StaffViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StaffViewHolder holder, int position) {
        StaffModel staff = staffList.get(position);
        
        // Set text fields
        holder.tvName.setText(staff.getName());
        holder.tvPosition.setText(staff.getPosition());
        holder.tvDepartment.setText(staff.getDepartment());
        holder.tvContact.setText(staff.getContact());
        
        // Status indicator
        if (staff.isActive()) {
            holder.tvStatus.setText("Active");
            holder.tvStatus.setBackgroundResource(R.drawable.status_active_bg);
        } else {
            holder.tvStatus.setText("Inactive");
            holder.tvStatus.setBackgroundResource(R.drawable.status_inactive_bg);
        }
        
        // Load profile image if available
        if (staff.getProfileImageUrl() != null && !staff.getProfileImageUrl().isEmpty()) {
            Glide.with(context)
                .load(staff.getProfileImageUrl())
                .placeholder(R.drawable.default_user_icon)
                .error(R.drawable.default_user_icon)
                .circleCrop()
                .into(holder.ivProfile);
        } else {
            holder.ivProfile.setImageResource(R.drawable.default_user_icon);
        }
        
        // Click listeners
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onStaffItemClick(staff);
            }
        });
        
        holder.btnEdit.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEditClick(staff);
            }
        });
        
        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDeleteClick(staff);
            }
        });
    }

    @Override
    public int getItemCount() {
        return staffList.size();
    }

    // ViewHolder class
    public static class StaffViewHolder extends RecyclerView.ViewHolder {
        ImageView ivProfile;
        TextView tvName, tvPosition, tvDepartment, tvContact, tvStatus;
        ImageView btnEdit, btnDelete;

        public StaffViewHolder(@NonNull View itemView) {
            super(itemView);
            
            ivProfile = itemView.findViewById(R.id.iv_profile);
            tvName = itemView.findViewById(R.id.tv_staff_name);
            tvPosition = itemView.findViewById(R.id.tv_staff_position);
            tvDepartment = itemView.findViewById(R.id.tv_staff_department);
            tvContact = itemView.findViewById(R.id.tv_staff_contact);
            tvStatus = itemView.findViewById(R.id.tv_staff_status);
            btnEdit = itemView.findViewById(R.id.btn_edit);
            btnDelete = itemView.findViewById(R.id.btn_delete);
        }
    }
} 