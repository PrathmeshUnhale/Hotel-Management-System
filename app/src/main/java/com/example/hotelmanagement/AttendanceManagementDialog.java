package com.example.hotelmanagement;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.Toast;

import com.example.hotelmanagement.adapters.AttendanceAdapter;
import com.example.hotelmanagement.firebase.StaffFirebaseHelper;
import com.example.hotelmanagement.models.AttendanceModel;
import com.example.hotelmanagement.models.StaffModel;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AttendanceManagementDialog extends Dialog {
    private Context context;
    private ListView listView;
    private Spinner spinnerStaff;
    private Button btnMarkAttendance;
    private String selectedStaffId = "";
    private StaffFirebaseHelper firebaseHelper;

    public AttendanceManagementDialog(Context context) {
        super(context);
        this.context = context;
        this.firebaseHelper = new StaffFirebaseHelper(context);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_attendance_management);

        // Initialize views
        listView = findViewById(R.id.listViewAttendance);
        spinnerStaff = findViewById(R.id.spinnerStaff);
        btnMarkAttendance = findViewById(R.id.btnMarkAttendance);

        // Setup staff spinner
        setupStaffSpinner();

        // Setup attendance list
        spinnerStaff.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position > 0) { // Skip the first item if it's a prompt
                    String selected = parent.getItemAtPosition(position).toString();
                    selectedStaffId = selected.split(" - ")[0];
                    loadAttendanceRecords(selectedStaffId);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        // Setup mark attendance button
        btnMarkAttendance.setOnClickListener(v -> showMarkAttendanceDialog());
    }

    private void setupStaffSpinner() {
        firebaseHelper.getAllStaff(new StaffFirebaseHelper.FirebaseCallback<List<StaffModel>>() {
            @Override
            public void onSuccess(List<StaffModel> staffList) {
                ArrayAdapter<String> adapter = new ArrayAdapter<>(context, android.R.layout.simple_spinner_item);
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                
                // Add a prompt item
                adapter.add("Select Staff");
                
                for (StaffModel staff : staffList) {
                    adapter.add(staff.getId() + " - " + staff.getName());
                }
                
                spinnerStaff.setAdapter(adapter);
            }

            @Override
            public void onError(Exception exception) {
                Toast.makeText(context, "Error loading staff: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadAttendanceRecords(String staffId) {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM", Locale.getDefault());
        String currentMonth = dateFormat.format(new Date());
        
        firebaseHelper.getStaffAttendance(staffId, new StaffFirebaseHelper.FirebaseCallback<List<AttendanceModel>>() {
            @Override
            public void onSuccess(List<AttendanceModel> attendanceList) {
                // Filter for current month if needed
                List<AttendanceModel> currentMonthAttendance = new ArrayList<>();
                for (AttendanceModel attendance : attendanceList) {
                    if (attendance.getDate().startsWith(currentMonth)) {
                        currentMonthAttendance.add(attendance);
                    }
                }
                
                // Set up adapter
                AttendanceAdapter adapter = new AttendanceAdapter(context, currentMonthAttendance);
                listView.setAdapter(adapter);
            }

            @Override
            public void onError(Exception exception) {
                Toast.makeText(context, "Error loading attendance: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showMarkAttendanceDialog() {
        if (selectedStaffId.isEmpty() || selectedStaffId.equals("Select Staff")) {
            Toast.makeText(context, "Please select a staff member", Toast.LENGTH_SHORT).show();
            return;
        }

        MarkAttendanceDialog dialog = new MarkAttendanceDialog(context, selectedStaffId);
        dialog.setOnDismissListener(dialogInterface -> loadAttendanceRecords(selectedStaffId));
        dialog.show();
    }

    @Override
    public void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        // No need to close Firebase connection
    }
} 