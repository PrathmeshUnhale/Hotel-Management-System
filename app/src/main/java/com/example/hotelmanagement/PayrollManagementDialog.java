package com.example.hotelmanagement;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.Window;
import android.widget.Button;
import android.widget.ListView;
import android.widget.SimpleAdapter;
import android.widget.Toast;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;

import com.example.hotelmanagement.firebase.StaffFirebaseHelper;
import com.example.hotelmanagement.models.AttendanceModel;
import com.example.hotelmanagement.models.LeaveRequestModel;
import com.example.hotelmanagement.models.PayrollModel;
import com.example.hotelmanagement.models.StaffModel;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;


public class PayrollManagementDialog extends Dialog {
    private static final String TAG = "PayrollManagementDialog";
    private Context context;
    private ListView listView;
    private ProgressBar progressBar;
    private StaffFirebaseHelper firebaseHelper;
    private List<PayrollModel> payrollList;

    public PayrollManagementDialog(Context context) {
        super(context);
        this.context = context;
        this.firebaseHelper = new StaffFirebaseHelper(context);
        this.payrollList = new ArrayList<>();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_payroll_management);

        listView = findViewById(R.id.listViewPayroll);
        Button btnGeneratePayroll = findViewById(R.id.btnGeneratePayroll);
        Button btnClose = findViewById(R.id.btnClose);
        progressBar = findViewById(R.id.progressBar);

        loadPayrollData();

        btnGeneratePayroll.setOnClickListener(v -> generateMonthlyPayroll());
        btnClose.setOnClickListener(v -> dismiss());
    }

    private void loadPayrollData() {
        showLoading(true);
        firebaseHelper.getAllPayrolls(new StaffFirebaseHelper.FirebaseCallback<List<PayrollModel>>() {
            @Override
            public void onSuccess(List<PayrollModel> result) {
                payrollList = result;
                List<HashMap<String, String>> adapterList = new ArrayList<>();
                
                for (PayrollModel payroll : payrollList) {
                    HashMap<String, String> item = new HashMap<>();
                    item.put("staff_name", payroll.getStaffName());
                    item.put("month", payroll.getMonth());
                    item.put("base_salary", String.valueOf(payroll.getBaseSalary()));
                    item.put("deductions", String.valueOf(payroll.getDeductions()));
                    item.put("net_salary", String.valueOf(payroll.getNetSalary()));
                    adapterList.add(item);
                }

                SimpleAdapter adapter = new SimpleAdapter(
                    context,
                    adapterList,
                    R.layout.item_payroll,
                    new String[]{"staff_name", "month", "base_salary", "deductions", "net_salary"},
                    new int[]{R.id.tvAttendanceSummary, R.id.tvPayrollMonth, R.id.tvPayrollBase, 
                             R.id.tvPayrollDeductions, R.id.tvNetSalary}
                );
                listView.setAdapter(adapter);

                // Handle payroll details view
                listView.setOnItemClickListener((parent, view, position, id) -> {
                    PayrollModel selectedPayroll = payrollList.get(position);
                    HashMap<String, String> payrollMap = new HashMap<>();
                    payrollMap.put("staff_name", selectedPayroll.getStaffName());
                    payrollMap.put("month", selectedPayroll.getMonth());
                    payrollMap.put("base_salary", String.valueOf(selectedPayroll.getBaseSalary()));
                    payrollMap.put("deductions", String.valueOf(selectedPayroll.getDeductions()));
                    payrollMap.put("net_salary", String.valueOf(selectedPayroll.getNetSalary()));
                    payrollMap.put("date", String.valueOf(selectedPayroll.getGeneratedTimestamp()));
                    
                    showPayrollDetailsDialog(payrollMap);
                });
                showLoading(false);
            }

            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error loading payroll data", e);
                Toast.makeText(context, "Failed to load payroll data: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                showLoading(false);
            }
        });
    }

    private void generateMonthlyPayroll() {
        showLoading(true);
        Calendar calendar = Calendar.getInstance();
        SimpleDateFormat monthFormat = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
        final String currentMonth = monthFormat.format(calendar.getTime());

        // Get all staff members
        firebaseHelper.getAllStaff(new StaffFirebaseHelper.FirebaseCallback<List<StaffModel>>() {
            @Override
            public void onSuccess(List<StaffModel> staffList) {
                // Process each staff member
                processStaffPayrolls(staffList, currentMonth);
            }

            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error fetching staff list", e);
                Toast.makeText(context, "Failed to generate payroll: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                showLoading(false);
            }
        });
    }

    private void processStaffPayrolls(List<StaffModel> staffList, String currentMonth) {
        if (staffList.isEmpty()) {
            Toast.makeText(context, "No staff members found to generate payroll", Toast.LENGTH_SHORT).show();
            showLoading(false);
            return;
        }

        final int[] processedCount = {0};
        for (StaffModel staff : staffList) {
            calculateDeductions(staff.getId(), staff.getName(), currentMonth, staff.getSalary(), new DeductionCallback() {
                @Override
                public void onDeductionCalculated(double deductions, Map<String, Integer> attendanceSummary) {
                    double baseSalary = staff.getSalary();
                    double netSalary = baseSalary - deductions;
                    
                    // Create payroll model
                    PayrollModel payroll = new PayrollModel(
                        staff.getId(),
                        staff.getName(),
                        currentMonth,
                        baseSalary,
                        0, // bonus
                        deductions,
                        netSalary,
                        attendanceSummary
                    );
                    
                    // Save to Firebase
                    firebaseHelper.createPayroll(payroll, new StaffFirebaseHelper.FirebaseCallback<String>() {
                        @Override
                        public void onSuccess(String payrollId) {
                            processedCount[0]++;
                            if (processedCount[0] >= staffList.size()) {
                                // All staff processed
                                loadPayrollData();
                                Toast.makeText(context, "Payroll generated for " + currentMonth, Toast.LENGTH_SHORT).show();
                            }
                        }

                        @Override
                        public void onError(Exception e) {
                            Log.e(TAG, "Error saving payroll for " + staff.getName(), e);
                            processedCount[0]++;
                            if (processedCount[0] >= staffList.size()) {
                                loadPayrollData();
                                showLoading(false);
                            }
                        }
                    });
                }
            });
        }
    }

    interface DeductionCallback {
        void onDeductionCalculated(double deductions, Map<String, Integer> attendanceSummary);
    }

    private void calculateDeductions(String staffId, String staffName, String month, double baseSalary, DeductionCallback callback) {
        final double[] deductions = {0.0};
        final int[] unauthorizedLeavesCount = {0}; // Use an array to make it "effectively final"
        final Map<String, Integer> attendanceSummary = new HashMap<>();
        attendanceSummary.put("present", 0);
        attendanceSummary.put("absent", 0);
        attendanceSummary.put("late", 0);
        
        // Get unauthorized leaves
        firebaseHelper.getLeaveRequestsByStaffId(staffId, new StaffFirebaseHelper.FirebaseCallback<List<LeaveRequestModel>>() {
            @Override
            public void onSuccess(List<LeaveRequestModel> leaveRequests) {
                for (LeaveRequestModel leave : leaveRequests) {
                    // Extract month from startDate (format YYYY-MM-DD)
                    String leaveMonth = leave.getStartDate().split("-")[1];
                    // Remove leading zero if present (e.g., "01" -> "1")
                    if (leaveMonth.startsWith("0")) {
                        leaveMonth = leaveMonth.substring(1);
                    }
                    
                    if (leave.getStatus().equals("REJECTED") && leaveMonth.equals(month)) {
                        unauthorizedLeavesCount[0]++;
                    }
                }
                
                // Get attendance data
                firebaseHelper.getStaffAttendance(staffId, new StaffFirebaseHelper.FirebaseCallback<List<AttendanceModel>>() {
                    @Override
                    public void onSuccess(List<AttendanceModel> allAttendanceList) {
                        // Filter by month manually (date format is YYYY-MM-DD)
                        List<AttendanceModel> attendanceList = new ArrayList<>();
                        for (AttendanceModel attendance : allAttendanceList) {
                            // Extract month from attendance date
                            String[] dateParts = attendance.getDate().split("-");
                            if (dateParts.length >= 2) {
                                String attendanceMonth = dateParts[1];
                                // Remove leading zero if present
                                if (attendanceMonth.startsWith("0")) {
                                    attendanceMonth = attendanceMonth.substring(1);
                                }
                                
                                // If month matches, add to filtered list
                                if (attendanceMonth.equals(month)) {
                                    attendanceList.add(attendance);
                                }
                            }
                        }
                        
                        int workingDays = 22; // Assuming 22 working days in a month
                        int presentDays = 0;
                        int lateDays = 0;
                        
                        for (AttendanceModel attendance : attendanceList) {
                            if (attendance.getStatus().equals("PRESENT")) {
                                presentDays++;
                            } else if (attendance.getStatus().equals("LATE")) {
                                presentDays++; // Count late as present but also track it separately
                                lateDays++;
                            }
                        }
                        
                        int absentDays = workingDays - presentDays - unauthorizedLeavesCount[0];
                        if (absentDays < 0) absentDays = 0;
                        
                        // Update attendance summary
                        attendanceSummary.put("present", presentDays);
                        attendanceSummary.put("absent", absentDays);
                        attendanceSummary.put("late", lateDays);
                        
                        // Calculate deductions
                        double lateDeduction = lateDays * 100; // Rs. 100 per late day
                        double absentDeduction = absentDays * 500; // Rs. 500 per absent day
                        double leaveDeduction = unauthorizedLeavesCount[0] * 500; // Rs. 500 per unauthorized leave
                        
                        deductions[0] = lateDeduction + absentDeduction + leaveDeduction;
                        callback.onDeductionCalculated(deductions[0], attendanceSummary);
                    }

                    @Override
                    public void onError(Exception e) {
                        Log.e(TAG, "Error fetching attendance data", e);
                        callback.onDeductionCalculated(deductions[0], attendanceSummary);
                    }
                });
            }

            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error fetching leave requests", e);
                callback.onDeductionCalculated(deductions[0], attendanceSummary);
            }
        });
    }

    private void showPayrollDetailsDialog(HashMap<String, String> payroll) {
        PayrollDetailsDialog dialog = new PayrollDetailsDialog(context, payroll);
        dialog.show();
    }
    
    private void showLoading(boolean show) {
        if (progressBar != null) {
            progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        }
    }
} 