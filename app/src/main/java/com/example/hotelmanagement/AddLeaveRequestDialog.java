package com.example.hotelmanagement;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.Context;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import com.example.hotelmanagement.firebase.StaffFirebaseHelper;
import com.example.hotelmanagement.models.StaffModel;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import androidx.annotation.NonNull;

public class AddLeaveRequestDialog extends Dialog {
    private Context context;
    private Spinner spinnerStaff;
    private EditText editStartDate, editEndDate, editReason;
    private SimpleDateFormat dateFormat;
    private EditText edtStaffId, edtStartDate, edtEndDate, edtReason;
    private Button btnSubmit;
    private StaffFirebaseHelper dbHelper;

    public AddLeaveRequestDialog(@NonNull Context context) {
        super(context);
        this.context = context;
        this.dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        this.dbHelper = new StaffFirebaseHelper(context);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_add_leave_request);

        // Initialize views
        spinnerStaff = findViewById(R.id.spinnerStaff);
        editStartDate = findViewById(R.id.editStartDate);
        editEndDate = findViewById(R.id.editEndDate);
        editReason = findViewById(R.id.editReason);
        btnSubmit = findViewById(R.id.btnSubmit);

        // Load staff names into spinner
        loadStaffNames();

        // Set date picker dialogs
        editStartDate.setOnClickListener(v -> showDatePicker(editStartDate));
        editEndDate.setOnClickListener(v -> showDatePicker(editEndDate));

        btnSubmit.setOnClickListener(v -> submitLeaveRequest());
    }

    private void loadStaffNames() {
        dbHelper.getAllStaff(new StaffFirebaseHelper.FirebaseCallback<List<StaffModel>>() {
            @Override
            public void onSuccess(List<StaffModel> staffList) {
                ArrayAdapter<StaffModel> adapter = new ArrayAdapter<>(
                        context, 
                        android.R.layout.simple_spinner_item, 
                        staffList);
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerStaff.setAdapter(adapter);
            }
            
            @Override
            public void onError(Exception exception) {
                Toast.makeText(context, "Error loading staff: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showDatePicker(final EditText dateField) {
        Calendar calendar = Calendar.getInstance();
        try {
            if (!dateField.getText().toString().isEmpty()) {
                Date date = dateFormat.parse(dateField.getText().toString());
                calendar.setTime(date);
            }
        } catch (ParseException e) {
            e.printStackTrace();
        }

        DatePickerDialog picker = new DatePickerDialog(context,
            (view, year, month, dayOfMonth) -> {
                Calendar selectedDate = Calendar.getInstance();
                selectedDate.set(year, month, dayOfMonth);
                dateField.setText(dateFormat.format(selectedDate.getTime()));
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        );
        picker.show();
    }

    private boolean validateInput() {
        if (spinnerStaff.getSelectedItem() == null) {
            Toast.makeText(context, "Please select a staff member", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (editStartDate.getText().toString().trim().isEmpty()) {
            Toast.makeText(context, "Please enter start date", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (editEndDate.getText().toString().trim().isEmpty()) {
            Toast.makeText(context, "Please enter end date", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (editReason.getText().toString().trim().isEmpty()) {
            Toast.makeText(context, "Please enter a reason", Toast.LENGTH_SHORT).show();
            return false;
        }
        
        try {
            Date startDate = dateFormat.parse(editStartDate.getText().toString());
            Date endDate = dateFormat.parse(editEndDate.getText().toString());
            if (endDate.before(startDate)) {
                Toast.makeText(context, "End date cannot be before start date", 
                        Toast.LENGTH_SHORT).show();
                return false;
            }
        } catch (ParseException e) {
            Toast.makeText(context, "Please enter valid dates", Toast.LENGTH_SHORT).show();
            return false;
        }
        
        return true;
    }

    private void submitLeaveRequest() {
        if (validateInput()) {
            applyForLeave();
        }
    }

    private void applyForLeave() {
        StaffModel selectedStaff = (StaffModel) spinnerStaff.getSelectedItem();
        String staffId = selectedStaff.getId();
        String startDate = editStartDate.getText().toString();
        String endDate = editEndDate.getText().toString();
        String reason = editReason.getText().toString();

        // Use the StaffFirebaseHelper to apply for leave
        dbHelper.submitLeaveApplication(staffId, startDate, endDate, "General", reason,
                new StaffFirebaseHelper.FirebaseCallback<String>() {
                    @Override
                    public void onSuccess(String leaveId) {
                        Toast.makeText(context, "Leave request submitted successfully",
                                Toast.LENGTH_SHORT).show();
                        dismiss();
                    }

                    @Override
                    public void onError(Exception exception) {
                        Toast.makeText(context, "Failed to submit leave request: " + exception.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }
} 