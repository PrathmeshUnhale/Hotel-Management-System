package com.example.hotelmanagement;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;

import com.example.hotelmanagement.firebase.StaffFirebaseHelper;
import com.example.hotelmanagement.models.StaffModel;
import com.example.hotelmanagement.models.WorkAllocationModel;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class AddWorkDialog extends Dialog {
    private static final String TAG = "AddWorkDialog";
    private Context context;
    private EditText editTask;
    private EditText editDescription;
    private EditText editDate;
    private Spinner spinnerStaff;
    private Spinner spinnerStatus;
    private Spinner spinnerPriority;
    private ProgressBar progressBar;
    private Calendar selectedDate = Calendar.getInstance();
    private SimpleDateFormat dateFormatter = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    private StaffFirebaseHelper firebaseHelper;
    private List<StaffModel> staffList;

    public AddWorkDialog(Context context) {
        super(context);
        this.context = context;
        this.firebaseHelper = new StaffFirebaseHelper(context);
        this.staffList = new ArrayList<>();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_add_work);

        // Initialize views
        editTask = findViewById(R.id.editTask);
        editDescription = findViewById(R.id.editDescription);
        editDate = findViewById(R.id.editDate);
        spinnerStaff = findViewById(R.id.spinnerStaff);
        spinnerStatus = findViewById(R.id.spinnerStatus);
        spinnerPriority = findViewById(R.id.spinnerPriority);
        progressBar = findViewById(R.id.progressBar);
        Button btnSave = findViewById(R.id.btnSave);
        Button btnCancel = findViewById(R.id.btnCancel);

        // Set current date
        editDate.setText(dateFormatter.format(selectedDate.getTime()));

        // Setup date picker
        editDate.setOnClickListener(v -> showDatePicker());

        // Setup staff spinner
        setupStaffSpinner();

        // Setup status spinner
        ArrayAdapter<CharSequence> statusAdapter = ArrayAdapter.createFromResource(context,
                R.array.work_status_array, android.R.layout.simple_spinner_item);
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStatus.setAdapter(statusAdapter);

        // Setup priority spinner
        ArrayAdapter<CharSequence> priorityAdapter = ArrayAdapter.createFromResource(context,
                R.array.work_priority_array, android.R.layout.simple_spinner_item);
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPriority.setAdapter(priorityAdapter);

        // Set click listeners
        btnSave.setOnClickListener(v -> saveWork());
        btnCancel.setOnClickListener(v -> dismiss());
    }

    private void setupStaffSpinner() {
        showLoading(true);
        firebaseHelper.getAllStaff(new StaffFirebaseHelper.FirebaseCallback<List<StaffModel>>() {
            @Override
            public void onSuccess(List<StaffModel> result) {
                staffList = result;
                List<String> staffNames = new ArrayList<>();
                
                for (StaffModel staff : staffList) {
                    staffNames.add(staff.getId() + " - " + staff.getName());
                }

                ArrayAdapter<String> adapter = new ArrayAdapter<>(
                        context,
                        android.R.layout.simple_spinner_item,
                        staffNames
                );
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerStaff.setAdapter(adapter);
                showLoading(false);
            }

            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error loading staff list", e);
                Toast.makeText(context, "Failed to load staff list: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                showLoading(false);
            }
        });
    }

    private void showDatePicker() {
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                context,
                (view, year, month, dayOfMonth) -> {
                    selectedDate.set(Calendar.YEAR, year);
                    selectedDate.set(Calendar.MONTH, month);
                    selectedDate.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    editDate.setText(dateFormatter.format(selectedDate.getTime()));
                },
                selectedDate.get(Calendar.YEAR),
                selectedDate.get(Calendar.MONTH),
                selectedDate.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.show();
    }

    private void saveWork() {
        String task = editTask.getText().toString().trim();
        String description = editDescription != null ? editDescription.getText().toString().trim() : "";
        String date = editDate.getText().toString().trim();
        
        if (spinnerStaff.getSelectedItem() == null) {
            Toast.makeText(context, "Please select a staff member", Toast.LENGTH_SHORT).show();
            return;
        }
        
        String selectedStaff = spinnerStaff.getSelectedItem().toString();
        String status = spinnerStatus.getSelectedItem().toString();
        String priority = spinnerPriority != null ? spinnerPriority.getSelectedItem().toString() : "MEDIUM";

        if (task.isEmpty()) {
            Toast.makeText(context, "Please enter a task", Toast.LENGTH_SHORT).show();
            return;
        }

        showLoading(true);

        // Extract staff ID from the selected item (format: "ID - Name")
        String staffId = selectedStaff.split(" - ")[0];
        String staffName = selectedStaff.substring(selectedStaff.indexOf(" - ") + 3);
        
        // Create unique ID for work allocation
        String workId = UUID.randomUUID().toString();
        
        // Create work allocation model
        WorkAllocationModel workAllocation = new WorkAllocationModel(
            workId,
            staffId,
            staffName,
            task,
            description,
            date,
            priority,
            "Admin" // TODO: Replace with actual admin name or ID
        );
        workAllocation.setStatus(status);
        
        // Save to Firebase
        firebaseHelper.addWorkAllocation(staffId, task, date, status, new StaffFirebaseHelper.FirebaseCallback<String>() {
            @Override
            public void onSuccess(String result) {
                showLoading(false);
                Toast.makeText(context, "Work allocated successfully", Toast.LENGTH_SHORT).show();
                dismiss();
            }

            @Override
            public void onError(Exception e) {
                showLoading(false);
                Log.e(TAG, "Failed to allocate work", e);
                Toast.makeText(context, "Failed to allocate work: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void showLoading(boolean show) {
        if (progressBar != null) {
            progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        }
    }
} 