package com.example.hotelmanagement.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.SwitchCompat;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.StaffModel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

public class AddStaffDialog extends Dialog {
    private EditText edtName, edtEmail, edtPosition, edtDepartment, edtContact, edtAddress, edtSalary;
    private SwitchCompat switchActive;
    private Button btnSave, btnCancel;
    private TextView dialogTitle;
    
    private StaffModel staffToEdit;
    private StaffDialogListener listener;
    private boolean isEditMode = false;

    // Interface for callback
    public interface StaffDialogListener {
        void onStaffAdded(StaffModel staff);
    }
    
    // Constructor for adding new staff
    public AddStaffDialog(@NonNull Context context, StaffDialogListener listener) {
        super(context);
        this.listener = listener;
    }
    
    // Constructor for editing staff
    public AddStaffDialog(@NonNull Context context, StaffModel staffToEdit, StaffDialogListener listener) {
        super(context);
        this.staffToEdit = staffToEdit;
        this.listener = listener;
        this.isEditMode = true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_add_staff);

        initializeViews();
        setupListeners();
        
        // If editing, populate fields with staff data
        if (isEditMode && staffToEdit != null) {
            populateFieldsForEdit();
        }
    }

    private void initializeViews() {
        dialogTitle = findViewById(R.id.dialog_title);
        edtName = findViewById(R.id.edtName);
        edtEmail = findViewById(R.id.edtEmail);
        edtPosition = findViewById(R.id.edtPosition);
        edtDepartment = findViewById(R.id.edtDepartment);
        edtContact = findViewById(R.id.edtContact);
        edtAddress = findViewById(R.id.edtAddress);
        edtSalary = findViewById(R.id.edtSalary);
        switchActive = findViewById(R.id.switchActive);
        btnSave = findViewById(R.id.btnSave);
        btnCancel = findViewById(R.id.btnCancel);
        
        // Update title based on mode
        dialogTitle.setText(isEditMode ? "Edit Staff" : "Add New Staff");
        btnSave.setText(isEditMode ? "Update" : "Add");
    }

    private void setupListeners() {
        btnSave.setOnClickListener(v -> {
            if (validateInputs()) {
                saveStaff();
            }
        });
        btnCancel.setOnClickListener(v -> dismiss());
    }
    
    private void populateFieldsForEdit() {
        edtName.setText(staffToEdit.getName());
        edtEmail.setText(staffToEdit.getEmail());
        edtPosition.setText(staffToEdit.getPosition());
        edtDepartment.setText(staffToEdit.getDepartment());
        edtContact.setText(staffToEdit.getContact());
        edtAddress.setText(staffToEdit.getAddress());
        edtSalary.setText(String.valueOf(staffToEdit.getSalary()));
        switchActive.setChecked(staffToEdit.isActive());
    }
    
    private boolean validateInputs() {
        String name = edtName.getText().toString().trim();
        String email = edtEmail.getText().toString().trim();
        String position = edtPosition.getText().toString().trim();
        String department = edtDepartment.getText().toString().trim();
        
        if (name.isEmpty()) {
            edtName.setError("Name is required");
            return false;
        }
        
        if (email.isEmpty()) {
            edtEmail.setError("Email is required");
            return false;
        }
        
        if (position.isEmpty()) {
            edtPosition.setError("Position is required");
            return false;
        }
        
        if (department.isEmpty()) {
            edtDepartment.setError("Department is required");
            return false;
        }
        
        return true;
    }

    private void saveStaff() {
        String name = edtName.getText().toString().trim();
        String email = edtEmail.getText().toString().trim();
        String position = edtPosition.getText().toString().trim();
        String department = edtDepartment.getText().toString().trim();
        String contact = edtContact.getText().toString().trim();
        String address = edtAddress.getText().toString().trim();
        
        // Handle salary - default to 0 if empty or invalid
        double salary = 0.0;
        try {
            String salaryStr = edtSalary.getText().toString().trim();
            if (!salaryStr.isEmpty()) {
                salary = Double.parseDouble(salaryStr);
            }
        } catch (NumberFormatException e) {
            Toast.makeText(getContext(), "Invalid salary format. Using default value.", Toast.LENGTH_SHORT).show();
        }
        
        boolean isActive = switchActive.isChecked();
        
        // Get current date for join date if it's a new staff
        String joinDate = isEditMode ? staffToEdit.getJoinDate() : 
                new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        
        // Default values for other fields
        String shiftStart = "09:00";
        String shiftEnd = "17:00";
        int remainingLeaves = 12;
        
        StaffModel staff;
        if (isEditMode) {
            // Update existing staff
            staff = new StaffModel(
                staffToEdit.getId(),
                name,
                email,
                position,
                contact,
                staffToEdit.getRole(), // Keep the original role
                department,
                joinDate,
                salary,
                shiftStart,
                shiftEnd,
                address,
                remainingLeaves,
                isActive
            );
        } else {
            // Create new staff with generated ID
            staff = new StaffModel(
                UUID.randomUUID().toString(), // Generate a unique ID
                name,
                email,
                position,
                contact,
                "Staff", // Default role
                department,
                joinDate,
                salary,
                shiftStart,
                shiftEnd,
                address,
                remainingLeaves,
                isActive
            );
        }
        
        if (listener != null) {
            listener.onStaffAdded(staff);
        }
        
        dismiss();
    }
} 