package com.example.hotelmanagement.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.PayrollAdapter;
import com.example.hotelmanagement.firebase.StaffFirebaseHelper;
import com.example.hotelmanagement.models.AttendanceModel;
import com.example.hotelmanagement.models.PayrollModel;
import com.example.hotelmanagement.models.StaffModel;
import com.google.android.material.card.MaterialCardView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class PayrollFragment extends Fragment {
    
    private RecyclerView recyclerView;
    private PayrollAdapter adapter;
    private TextView tvCurrentMonth, tvBaseSalary, tvAttendanceBonus, tvDeductions, tvTotalSalary;
    private Button btnViewPayslip;
    private MaterialCardView cardPayrollSummary;
    
    private StaffFirebaseHelper firebaseHelper;
    private String currentMonth;
    private String staffId;
    private double baseSalary = 0;
    private StaffModel currentStaff;
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, 
                            @Nullable ViewGroup container, 
                            @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_payroll, container, false);
        
        setupViews(view);
        getCurrentMonth();
        getCurrentStaff();
        loadPayrollHistory();
        
        return view;
    }
    
    private void setupViews(View view) {
        recyclerView = view.findViewById(R.id.recyclerViewPayroll);
        tvCurrentMonth = view.findViewById(R.id.tvCurrentMonth);
        tvBaseSalary = view.findViewById(R.id.tvBaseSalary);
        tvAttendanceBonus = view.findViewById(R.id.tvAttendanceBonus);
        tvDeductions = view.findViewById(R.id.tvDeductions);
        tvTotalSalary = view.findViewById(R.id.tvTotalSalary);
        btnViewPayslip = view.findViewById(R.id.btnViewPayslip);
        cardPayrollSummary = view.findViewById(R.id.cardPayrollSummary);
        
        // Initialize Firebase helper
        firebaseHelper = new StaffFirebaseHelper(requireContext());
        
        // Set up RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new PayrollAdapter(new ArrayList<>());
        recyclerView.setAdapter(adapter);
        
        // Setup button listener
        btnViewPayslip.setOnClickListener(v -> viewDetailedPayslip());
    }
    
    private void getCurrentMonth() {
        // Get current month in format YYYY-MM
        SimpleDateFormat monthFormat = new SimpleDateFormat("yyyy-MM", Locale.getDefault());
        Calendar calendar = Calendar.getInstance();
        currentMonth = monthFormat.format(calendar.getTime());
        
        // Set formatted month name (e.g., "June 2023")
        SimpleDateFormat displayFormat = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
        tvCurrentMonth.setText(displayFormat.format(calendar.getTime()));
    }
    
    private void getCurrentStaff() {
        // For demo purposes, using a fixed staff ID
        // In a real app, you would get the current user ID from Firebase Auth
        staffId = "staff_1";
        
        // Get staff details
        firebaseHelper.getStaffById(staffId, new StaffFirebaseHelper.FirebaseCallback<StaffModel>() {
            @Override
            public void onSuccess(StaffModel staff) {
                currentStaff = staff;
                baseSalary = staff.getSalary();
                
                // Show base salary
                tvBaseSalary.setText(String.format(Locale.getDefault(), "$%.2f", baseSalary));
                
                // Calculate payroll
                calculatePayroll();
            }
            
            @Override
            public void onError(Exception exception) {
                Toast.makeText(requireContext(), "Error loading staff details: " + exception.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void calculatePayroll() {
        // Get current month attendance
        String yearMonth = currentMonth; // YYYY-MM format
        
        firebaseHelper.getStaffAttendance(staffId, new StaffFirebaseHelper.FirebaseCallback<List<AttendanceModel>>() {
            @Override
            public void onSuccess(List<AttendanceModel> attendanceList) {
                // Filter attendance for current month
                List<AttendanceModel> monthAttendance = new ArrayList<>();
                for (AttendanceModel attendance : attendanceList) {
                    if (attendance.getDate().startsWith(yearMonth)) {
                        monthAttendance.add(attendance);
                    }
                }
                
                // Calculate attendance metrics
                int totalDays = monthAttendance.size();
                int presentDays = 0;
                int lateDays = 0;
                int absentDays = 0;
                
                for (AttendanceModel attendance : monthAttendance) {
                    if (attendance.getStatus().equals("PRESENT")) {
                        presentDays++;
                        
                        // Check if late (for example, check-in after 9:00 AM)
                        if (attendance.getCheckInTime() != null) {
                            String checkInTime = attendance.getCheckInTime();
                            if (checkInTime.compareTo("09:00:00") > 0) {
                                lateDays++;
                            }
                        }
                    } else if (attendance.getStatus().equals("ABSENT")) {
                        absentDays++;
                    }
                }
                
                // Calculate salary components
                double attendanceBonus = calculateAttendanceBonus(presentDays, lateDays);
                double deductions = calculateDeductions(absentDays, lateDays);
                double totalSalary = baseSalary + attendanceBonus - deductions;
                
                // Update UI
                tvAttendanceBonus.setText(String.format(Locale.getDefault(), "$%.2f", attendanceBonus));
                tvDeductions.setText(String.format(Locale.getDefault(), "$%.2f", deductions));
                tvTotalSalary.setText(String.format(Locale.getDefault(), "$%.2f", totalSalary));
                
                // Create or update payroll record in Firebase
                updatePayrollRecord(attendanceBonus, deductions, totalSalary, presentDays, lateDays, absentDays);
            }
            
            @Override
            public void onError(Exception exception) {
                Toast.makeText(requireContext(), "Error calculating payroll: " + exception.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private double calculateAttendanceBonus(int presentDays, int lateDays) {
        // Simple bonus calculation based on attendance
        // Perfect attendance (no late days) gets a 5% bonus
        if (presentDays >= 20 && lateDays == 0) {
            return baseSalary * 0.05;
        } 
        // Good attendance (1-2 late days) gets a 2% bonus
        else if (presentDays >= 18 && lateDays <= 2) {
            return baseSalary * 0.02;
        }
        return 0;
    }
    
    private double calculateDeductions(int absentDays, int lateDays) {
        // Calculate deductions for absences and late arrivals
        double absentDeduction = (baseSalary / 22) * absentDays; // Assuming 22 working days
        double lateDeduction = (baseSalary / 22 / 4) * lateDays; // 1/4 day's pay for being late
        
        return absentDeduction + lateDeduction;
    }
    
    private void updatePayrollRecord(double bonus, double deductions, double totalSalary,
                                    int presentDays, int lateDays, int absentDays) {
        // Build attendance summary
        Map<String, Integer> attendanceSummary = new HashMap<>();
        attendanceSummary.put("present", presentDays);
        attendanceSummary.put("late", lateDays);
        attendanceSummary.put("absent", absentDays);
        
        // Create payroll model
        PayrollModel payroll = new PayrollModel(
                staffId,
                currentStaff.getName(),
                currentMonth,
                baseSalary,
                bonus,
                deductions,
                totalSalary,
                attendanceSummary
        );
        
        // Check if payroll already exists for this month
        firebaseHelper.getStaffPayrolls(staffId, new StaffFirebaseHelper.FirebaseCallback<List<PayrollModel>>() {
            @Override
            public void onSuccess(List<PayrollModel> payrollList) {
                boolean exists = false;
                String payrollId = null;
                
                for (PayrollModel existingPayroll : payrollList) {
                    if (existingPayroll.getMonth().equals(currentMonth)) {
                        exists = true;
                        payrollId = existingPayroll.getId();
                        break;
                    }
                }
                
                if (exists && payrollId != null) {
                    // Update existing payroll
                    payroll.setId(payrollId);
                    firebaseHelper.updatePayroll(payroll, new StaffFirebaseHelper.FirebaseCallback<Boolean>() {
                        @Override
                        public void onSuccess(Boolean result) {
                            Toast.makeText(requireContext(), "Payroll updated", Toast.LENGTH_SHORT).show();
                            loadPayrollHistory();
                        }
                        
                        @Override
                        public void onError(Exception exception) {
                            Toast.makeText(requireContext(), "Error updating payroll: " + exception.getMessage(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                } else {
                    // Create new payroll
                    firebaseHelper.createPayroll(payroll, new StaffFirebaseHelper.FirebaseCallback<String>() {
                        @Override
                        public void onSuccess(String payrollId) {
                            Toast.makeText(requireContext(), "Payroll created", Toast.LENGTH_SHORT).show();
                            payroll.setId(payrollId);
                            loadPayrollHistory();
                        }
                        
                        @Override
                        public void onError(Exception exception) {
                            Toast.makeText(requireContext(), "Error creating payroll: " + exception.getMessage(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
            
            @Override
            public void onError(Exception exception) {
                Toast.makeText(requireContext(), "Error checking existing payroll: " + exception.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void loadPayrollHistory() {
        firebaseHelper.getStaffPayrolls(staffId, new StaffFirebaseHelper.FirebaseCallback<List<PayrollModel>>() {
            @Override
            public void onSuccess(List<PayrollModel> result) {
                adapter.updateData(result);
            }
            
            @Override
            public void onError(Exception exception) {
                Toast.makeText(requireContext(), "Error loading payroll history: " + exception.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void viewDetailedPayslip() {
        // In a real app, this would open a detailed payslip view or generate a PDF
        Toast.makeText(requireContext(), "Detailed payslip feature coming soon!", Toast.LENGTH_SHORT).show();
    }
}