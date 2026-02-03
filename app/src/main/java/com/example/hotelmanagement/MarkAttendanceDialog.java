package com.example.hotelmanagement;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.os.Bundle;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;
import android.widget.ArrayAdapter;

import com.example.hotelmanagement.firebase.StaffFirebaseHelper;
import com.example.hotelmanagement.models.AttendanceModel;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class MarkAttendanceDialog extends Dialog {
    private Context context;
    private String staffId;
    private StaffFirebaseHelper firebaseHelper;
    private EditText editDate;
    private EditText editCheckIn;
    private EditText editCheckOut;
    private Spinner spinnerStatus;
    private Calendar selectedDate = Calendar.getInstance();
    private SimpleDateFormat dateFormatter = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    private SimpleDateFormat timeFormatter = new SimpleDateFormat("HH:mm", Locale.US);

    public MarkAttendanceDialog(Context context, String staffId) {
        super(context);
        this.context = context;
        this.staffId = staffId;
        this.firebaseHelper = new StaffFirebaseHelper(context);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_mark_attendance);

        // Initialize views
        editDate = findViewById(R.id.editDate);
        editCheckIn = findViewById(R.id.editCheckIn);
        editCheckOut = findViewById(R.id.editCheckOut);
        spinnerStatus = findViewById(R.id.spinnerStatus);
        Button btnSave = findViewById(R.id.btnSave);
        Button btnCancel = findViewById(R.id.btnCancel);

        // Set current date and time
        editDate.setText(dateFormatter.format(selectedDate.getTime()));
        editCheckIn.setText(timeFormatter.format(selectedDate.getTime()));
        editCheckOut.setText(timeFormatter.format(selectedDate.getTime()));

        // Setup date picker
        editDate.setOnClickListener(v -> showDatePicker());

        // Setup time pickers
        editCheckIn.setOnClickListener(v -> showTimePicker(true));
        editCheckOut.setOnClickListener(v -> showTimePicker(false));

        // Setup status spinner
        String[] statuses = {"Present", "Absent", "Late", "Half Day"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(context,
                android.R.layout.simple_spinner_item, statuses);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStatus.setAdapter(adapter);

        // Check for existing attendance record
        checkExistingAttendance();

        // Set click listeners
        btnSave.setOnClickListener(v -> saveAttendance());
        btnCancel.setOnClickListener(v -> dismiss());
    }

    private void checkExistingAttendance() {
        String date = dateFormatter.format(selectedDate.getTime());
        
        // Get staff attendance from Firebase
        firebaseHelper.getStaffAttendance(staffId, new StaffFirebaseHelper.FirebaseCallback<List<AttendanceModel>>() {
            @Override
            public void onSuccess(List<AttendanceModel> attendanceList) {
                for (AttendanceModel attendance : attendanceList) {
                    // Check if there's an attendance record for the selected date
                    if (attendance.getDate().equals(date)) {
                        String status = attendance.getStatus();
                        String checkIn = attendance.getCheckInTime();
                        String checkOut = attendance.getCheckOutTime();
                        
                        // Set existing values
                        String[] statuses = {"Present", "Absent", "Late", "Half Day"};
                        for (int i = 0; i < statuses.length; i++) {
                            if (statuses[i].equalsIgnoreCase(status)) {
                                spinnerStatus.setSelection(i);
                                break;
                            }
                        }
                        
                        if (checkIn != null && !checkIn.isEmpty()) {
                            editCheckIn.setText(checkIn);
                        }
                        if (checkOut != null && !checkOut.isEmpty()) {
                            editCheckOut.setText(checkOut);
                        }
                        
                        break;
                    }
                }
            }
            
            @Override
            public void onError(Exception exception) {
                Toast.makeText(context, "Error checking attendance: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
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
                    checkExistingAttendance();
                },
                selectedDate.get(Calendar.YEAR),
                selectedDate.get(Calendar.MONTH),
                selectedDate.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.show();
    }

    private void showTimePicker(final boolean isCheckIn) {
        Calendar time = Calendar.getInstance();
        TimePickerDialog timePickerDialog = new TimePickerDialog(
                context,
                (view, hourOfDay, minute) -> {
                    time.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    time.set(Calendar.MINUTE, minute);
                    if (isCheckIn) {
                        editCheckIn.setText(timeFormatter.format(time.getTime()));
                    } else {
                        editCheckOut.setText(timeFormatter.format(time.getTime()));
                    }
                },
                time.get(Calendar.HOUR_OF_DAY),
                time.get(Calendar.MINUTE),
                true
        );
        timePickerDialog.show();
    }

    private void saveAttendance() {
        String date = editDate.getText().toString();
        String checkIn = editCheckIn.getText().toString();
        String checkOut = editCheckOut.getText().toString();
        String status = spinnerStatus.getSelectedItem().toString();
        
        // Get staff name for the record
        firebaseHelper.getStaffById(staffId, new StaffFirebaseHelper.FirebaseCallback<com.example.hotelmanagement.models.StaffModel>() {
            @Override
            public void onSuccess(com.example.hotelmanagement.models.StaffModel staff) {
                String staffName = staff.getName();
                
                // Validate check-in and check-out times
                if (status.equals("Present") || status.equals("Late")) {
                    if (checkIn.isEmpty() || checkOut.isEmpty()) {
                        Toast.makeText(context, "Please enter check-in and check-out times", Toast.LENGTH_SHORT).show();
                        return;
                    }
                }
                
                // Mark attendance using Firebase
                firebaseHelper.markAttendance(staffId, staffName, status, checkIn, checkOut, 
                    aVoid -> {
                        Toast.makeText(context, "Attendance marked successfully", Toast.LENGTH_SHORT).show();
                        dismiss();
                    }, 
                    e -> {
                        Toast.makeText(context, "Failed to mark attendance: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                );
            }
            
            @Override
            public void onError(Exception exception) {
                Toast.makeText(context, "Error retrieving staff details: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
} 