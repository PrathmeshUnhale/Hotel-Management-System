package com.example.hotelmanagement.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.Employee;

import java.util.List;

public class EmployeeAdapter extends RecyclerView.Adapter<EmployeeAdapter.EmployeeViewHolder> {

    private final List<Employee> employeeList;

    public EmployeeAdapter(List<Employee> employeeList) {
        this.employeeList = employeeList;
    }

    @NonNull
    @Override
    public EmployeeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_employee, parent, false);
        return new EmployeeViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EmployeeViewHolder holder, int position) {
        Employee employee = employeeList.get(position);
        holder.bind(employee);
    }

    @Override
    public int getItemCount() {
        return employeeList.size();
    }

    class EmployeeViewHolder extends RecyclerView.ViewHolder {
        private final ImageView photoImageView;
        private final TextView nameTextView;
        private final TextView roleTextView;
        private final TextView emailTextView;
        private final ImageButton optionsButton;

        EmployeeViewHolder(@NonNull View itemView) {
            super(itemView);
            photoImageView = itemView.findViewById(R.id.ivEmployeePhoto);
            nameTextView = itemView.findViewById(R.id.tvEmployeeName);
            roleTextView = itemView.findViewById(R.id.tvEmployeeRole);
            emailTextView = itemView.findViewById(R.id.tvEmployeeEmail);
            optionsButton = itemView.findViewById(R.id.btnEmployeeOptions);
        }

        void bind(Employee employee) {
            nameTextView.setText(employee.getName());
            roleTextView.setText(employee.getRole());
            emailTextView.setText(employee.getEmail());

            // Load employee photo if available
            if (employee.getPhotoUrl() != null && !employee.getPhotoUrl().isEmpty()) {
                Glide.with(photoImageView.getContext())
                        .load(employee.getPhotoUrl())
                        .placeholder(R.drawable.ic_person)
                        .error(R.drawable.ic_person)
                        .circleCrop()
                        .into(photoImageView);
            } else {
                photoImageView.setImageResource(R.drawable.ic_person);
            }

            // Setup options menu
            optionsButton.setOnClickListener(v -> {
                PopupMenu popupMenu = new PopupMenu(v.getContext(), v);
                popupMenu.getMenuInflater().inflate(R.menu.employee_options_menu, popupMenu.getMenu());
                
                popupMenu.setOnMenuItemClickListener(item -> {
                    int itemId = item.getItemId();
                    if (itemId == R.id.action_edit) {
                        // TODO: Implement edit functionality
                        Toast.makeText(v.getContext(), "Edit " + employee.getName(), Toast.LENGTH_SHORT).show();
                        return true;
                    } else if (itemId == R.id.action_delete) {
                        // TODO: Implement delete functionality
                        Toast.makeText(v.getContext(), "Delete " + employee.getName(), Toast.LENGTH_SHORT).show();
                        return true;
                    } else if (itemId == R.id.action_view_details) {
                        // TODO: Implement view details functionality
                        Toast.makeText(v.getContext(), "View details for " + employee.getName(), Toast.LENGTH_SHORT).show();
                        return true;
                    }
                    return false;
                });
                
                popupMenu.show();
            });
        }
    }
} 