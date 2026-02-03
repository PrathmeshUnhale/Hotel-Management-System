package com.example.hotelmanagement.fragments;

import android.content.DialogInterface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.StaffUserAdapter;
import com.example.hotelmanagement.database.StaffAuthDBHelper;
import com.example.hotelmanagement.utils.UserAccessManager;
import com.google.android.material.textfield.TextInputEditText;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UserManagementFragment extends BaseFragment implements StaffUserAdapter.OnStaffActionListener {

    // UI components
    private EditText etAdminPassword, etAdminConfirmPassword;
    private Button btnUpdateAdminPassword, btnAddStaff;
    private RecyclerView rvStaffList;
    private TextView tvNoStaff;
    
    // Adapter
    private StaffUserAdapter staffAdapter;
    
    // Database helper
    private StaffAuthDBHelper dbHelper;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_user_management, container, false);
        
        // Initialize database helper
        dbHelper = StaffAuthDBHelper.getInstance(requireContext());
        
        // Check if user is admin
        if (!UserAccessManager.isAdmin(requireContext())) {
            // Not an admin, show error and return empty view
            Toast.makeText(requireContext(), "Only admin users can access this section", Toast.LENGTH_SHORT).show();
            return new View(requireContext());
        }
        
        // Initialize views
        initializeViews(view);
        
        // Set up listeners
        setupListeners();
        
        // Load staff users
        loadStaffUsers();
        
        return view;
    }
    
    private void initializeViews(View view) {
        // Admin password section
        etAdminPassword = view.findViewById(R.id.etAdminPassword);
        etAdminConfirmPassword = view.findViewById(R.id.etAdminConfirmPassword);
        btnUpdateAdminPassword = view.findViewById(R.id.btnUpdateAdminPassword);
        
        // Staff section
        btnAddStaff = view.findViewById(R.id.btnAddStaff);
        rvStaffList = view.findViewById(R.id.rvStaffList);
        tvNoStaff = view.findViewById(R.id.tvNoStaff);
        
        // Set up RecyclerView
        rvStaffList.setLayoutManager(new LinearLayoutManager(requireContext()));
    }
    
    private void setupListeners() {
        // Admin password update
        btnUpdateAdminPassword.setOnClickListener(v -> updateAdminPassword());
        
        // Add new staff
        btnAddStaff.setOnClickListener(v -> showAddEditStaffDialog(null));
    }
    
    private void loadStaffUsers() {
        // Get all staff users
        List<Map<String, String>> staffUsers = dbHelper.getAllStaffUsers();
        
        if (staffUsers.isEmpty()) {
            tvNoStaff.setVisibility(View.VISIBLE);
            rvStaffList.setVisibility(View.GONE);
        } else {
            tvNoStaff.setVisibility(View.GONE);
            rvStaffList.setVisibility(View.VISIBLE);
            
            // Set up adapter
            staffAdapter = new StaffUserAdapter(requireContext(), staffUsers, this);
            rvStaffList.setAdapter(staffAdapter);
        }
    }
    
    private void updateAdminPassword() {
        String newPassword = etAdminPassword.getText().toString().trim();
        String confirmPassword = etAdminConfirmPassword.getText().toString().trim();
        
        // Validate input
        if (TextUtils.isEmpty(newPassword)) {
            etAdminPassword.setError("Password is required");
            etAdminPassword.requestFocus();
            return;
        }
        
        if (newPassword.length() < 6) {
            etAdminPassword.setError("Password must be at least 6 characters");
            etAdminPassword.requestFocus();
            return;
        }
        
        if (!newPassword.equals(confirmPassword)) {
            etAdminConfirmPassword.setError("Passwords do not match");
            etAdminConfirmPassword.requestFocus();
            return;
        }
        
        // Update admin password
        boolean success = dbHelper.updateAdminPassword(newPassword);
        
        if (success) {
            Toast.makeText(requireContext(), "Admin password updated successfully", Toast.LENGTH_SHORT).show();
            etAdminPassword.setText("");
            etAdminConfirmPassword.setText("");
        } else {
            Toast.makeText(requireContext(), "Failed to update admin password", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void showAddEditStaffDialog(@Nullable Map<String, String> staffUser) {
        // Inflate the dialog layout
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_edit_staff, null);
        
        // Initialize dialog views
        TextView tvDialogTitle = dialogView.findViewById(R.id.tvDialogTitle);
        TextInputEditText etStaffUsername = dialogView.findViewById(R.id.etStaffUsername);
        TextInputEditText etStaffPassword = dialogView.findViewById(R.id.etStaffPassword);
        TextInputEditText etStaffFullName = dialogView.findViewById(R.id.etStaffFullName);
        TextInputEditText etStaffEmail = dialogView.findViewById(R.id.etStaffEmail);
        TextView tvErrorMessage = dialogView.findViewById(R.id.tvErrorMessage);
        
        // Set dialog title based on operation
        boolean isEdit = staffUser != null;
        tvDialogTitle.setText(isEdit ? "Edit Staff" : "Add New Staff");
        
        // Fill in existing data if editing
        if (isEdit) {
            etStaffUsername.setText(staffUser.get("username"));
            etStaffFullName.setText(staffUser.get("fullName"));
            etStaffEmail.setText(staffUser.get("email"));
            
            // Disable username editing when updating
            etStaffUsername.setEnabled(false);
        }
        
        // Build and show dialog
        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .setPositiveButton(isEdit ? "Update" : "Add", null) // Set later to prevent auto-dismiss
                .setNegativeButton("Cancel", null)
                .create();
        
        // Show the dialog
        dialog.show();
        
        // Set positive button click listener
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(v -> {
            // Get input values
            String username = etStaffUsername.getText().toString().trim();
            String password = etStaffPassword.getText().toString().trim();
            String fullName = etStaffFullName.getText().toString().trim();
            String email = etStaffEmail.getText().toString().trim();
            
            // Validate input
            if (TextUtils.isEmpty(username)) {
                etStaffUsername.setError("Username is required");
                etStaffUsername.requestFocus();
                return;
            }
            
            // When adding new staff, check if username exists
            if (!isEdit && dbHelper.usernameExists(username)) {
                tvErrorMessage.setText("Username already exists");
                tvErrorMessage.setVisibility(View.VISIBLE);
                return;
            }
            
            // Validate password for new staff or if changing password
            if (!isEdit || !TextUtils.isEmpty(password)) {
                if (TextUtils.isEmpty(password)) {
                    etStaffPassword.setError("Password is required");
                    etStaffPassword.requestFocus();
                    return;
                }
                
                if (password.length() < 6) {
                    etStaffPassword.setError("Password must be at least 6 characters");
                    etStaffPassword.requestFocus();
                    return;
                }
            }
            
            if (TextUtils.isEmpty(fullName)) {
                etStaffFullName.setError("Full name is required");
                etStaffFullName.requestFocus();
                return;
            }
            
            // Process the staff update or addition
            boolean success;
            if (isEdit) {
                // Update existing staff
                int userId = Integer.parseInt(staffUser.get("id"));
                success = dbHelper.updateUser(userId, null, password, fullName, email);
                
                // Update the list item if successful
                if (success) {
                    staffUser.put("fullName", fullName);
                    staffUser.put("email", email);
                    if (!TextUtils.isEmpty(password)) {
                        staffUser.put("password", password);
                    }
                    staffAdapter.notifyDataSetChanged();
                }
            } else {
                // Add new staff
                success = dbHelper.addUser(username, password, StaffAuthDBHelper.ROLE_STAFF, fullName, email);
                
                // Reload the list if successful
                if (success) {
                    loadStaffUsers();
                }
            }
            
            if (success) {
                Toast.makeText(requireContext(), 
                        isEdit ? "Staff updated successfully" : "Staff added successfully", 
                        Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            } else {
                tvErrorMessage.setText("Failed to " + (isEdit ? "update" : "add") + " staff");
                tvErrorMessage.setVisibility(View.VISIBLE);
            }
        });
    }
    
    @Override
    public void onEditStaff(int position, Map<String, String> staffUser) {
        showAddEditStaffDialog(staffUser);
    }
    
    @Override
    public void onDeleteStaff(int position, Map<String, String> staffUser) {
        // Show confirmation dialog
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Staff")
                .setMessage("Are you sure you want to delete " + staffUser.get("fullName") + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    // Delete the staff
                    int userId = Integer.parseInt(staffUser.get("id"));
                    boolean success = dbHelper.deleteUser(userId);
                    
                    if (success) {
                        Toast.makeText(requireContext(), "Staff deleted successfully", Toast.LENGTH_SHORT).show();
                        staffAdapter.removeItem(position);
                        
                        // Show no staff text if list is empty
                        if (staffAdapter.getItemCount() == 0) {
                            tvNoStaff.setVisibility(View.VISIBLE);
                            rvStaffList.setVisibility(View.GONE);
                        }
                    } else {
                        Toast.makeText(requireContext(), "Failed to delete staff", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void updateViewTexts(View rootView) {
        // Update any text that needs to be localized
    }
} 