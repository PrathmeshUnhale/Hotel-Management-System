package com.example.hotelmanagement.dialogs;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.LeaveApplication;
import com.google.android.material.textfield.TextInputEditText;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class ApplyLeaveDialog extends Dialog {
    private TextInputEditText edtStartDate, edtEndDate, edtReason;
    private AutoCompleteTextView edtLeaveType;
    private Button btnCancel, btnApply;
    private Calendar startCalendar, endCalendar;
    private SimpleDateFormat dateFormat;
    private SQLiteDatabase database;

    public ApplyLeaveDialog(@NonNull Context context) {
        super(context);
        startCalendar = Calendar.getInstance();
        endCalendar = Calendar.getInstance();
        dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        database = new LeaveDatabaseHelper(context).getWritableDatabase();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.dialog_apply_leave);

        initializeViews();
        setupDatePickers();
        setupLeaveTypeDropdown();
        setupButtons();
    }

    private void initializeViews() {
        edtStartDate = findViewById(R.id.edtStartDate);
        edtEndDate = findViewById(R.id.edtEndDate);
        edtLeaveType = findViewById(R.id.edtLeaveType);
        edtReason = findViewById(R.id.edtReason);
        btnCancel = findViewById(R.id.btnCancel);
        btnApply = findViewById(R.id.btnApply);
    }

    private void setupDatePickers() {
        edtStartDate.setOnClickListener(v -> showDatePicker(startCalendar, edtStartDate));
        edtEndDate.setOnClickListener(v -> showDatePicker(endCalendar, edtEndDate));
    }

    private void setupLeaveTypeDropdown() {
        String[] leaveTypes = {"Annual Leave", "Sick Leave", "Personal Leave", "Unpaid Leave"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(),
                android.R.layout.simple_dropdown_item_1line, leaveTypes);
        edtLeaveType.setAdapter(adapter);
    }

    private void setupButtons() {
        btnCancel.setOnClickListener(v -> dismiss());
        btnApply.setOnClickListener(v -> submitLeaveApplication());
    }

    private void showDatePicker(Calendar calendar, TextInputEditText editText) {
        new DatePickerDialog(getContext(),
                (view, year, month, day) -> {
                    calendar.set(Calendar.YEAR, year);
                    calendar.set(Calendar.MONTH, month);
                    calendar.set(Calendar.DAY_OF_MONTH, day);
                    editText.setText(dateFormat.format(calendar.getTime()));
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    private void submitLeaveApplication() {
        try {
            String startDate = edtStartDate.getText().toString().trim();
            String endDate = edtEndDate.getText().toString().trim();
            String leaveType = edtLeaveType.getText().toString().trim();
            String reason = edtReason.getText().toString().trim();

            if (startDate.isEmpty() || endDate.isEmpty() || leaveType.isEmpty() || reason.isEmpty()) {
                Toast.makeText(getContext(), "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            // Parse date strings to Date objects
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            Date parsedStartDate = dateFormat.parse(startDate);
            Date parsedEndDate = dateFormat.parse(endDate);
            
            // Use a default staffId or get it from SharedPreferences
            String staffId = "staff_1"; // Replace with actual staff ID retrieval logic
            
            // Insert into SQLite database
            LeaveApplication leaveApplication = new LeaveApplication(staffId, parsedStartDate, parsedEndDate, leaveType, reason);
            insertLeaveApplication(leaveApplication);

            Toast.makeText(getContext(), "Leave application submitted successfully", Toast.LENGTH_SHORT).show();
            dismiss();

        } catch (ParseException e) {
            Toast.makeText(getContext(), "Invalid date format", Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        } catch (Exception e) {
            Toast.makeText(getContext(), "Error submitting leave application: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }
    }

    private void insertLeaveApplication(LeaveApplication leaveApplication) {
        String sql = "INSERT INTO leave_applications (start_date, end_date, leave_type, reason) VALUES (?, ?, ?, ?)";
        // Format dates back to strings for SQLite
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        String startDateStr = dateFormat.format(leaveApplication.getStartDate());
        String endDateStr = dateFormat.format(leaveApplication.getEndDate());
        
        database.execSQL(sql, new Object[]{startDateStr, endDateStr, leaveApplication.getLeaveType(), leaveApplication.getReason()});
    }

    private static class LeaveDatabaseHelper extends SQLiteOpenHelper {
        private static final String DATABASE_NAME = "leave_management.db";
        private static final int DATABASE_VERSION = 1;

        public LeaveDatabaseHelper(Context context) {
            super(context, DATABASE_NAME, null, DATABASE_VERSION);
        }

        @Override
        public void onCreate(SQLiteDatabase db) {
            String createTable = "CREATE TABLE leave_applications (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "start_date TEXT," +
                    "end_date TEXT," +
                    "leave_type TEXT," +
                    "reason TEXT)";
            db.execSQL(createTable);
        }

        @Override
        public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
            db.execSQL("DROP TABLE IF EXISTS leave_applications");
            onCreate(db);
        }
    }
} 