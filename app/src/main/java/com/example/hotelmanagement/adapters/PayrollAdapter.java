package com.example.hotelmanagement.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.PayrollModel;
import com.google.android.material.card.MaterialCardView;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class PayrollAdapter extends RecyclerView.Adapter<PayrollAdapter.PayrollViewHolder> {
    
    private List<PayrollModel> payrollList;
    
    public PayrollAdapter(List<PayrollModel> payrollList) {
        this.payrollList = payrollList;
    }
    
    public void updateData(List<PayrollModel> newList) {
        this.payrollList = newList;
        notifyDataSetChanged();
    }
    
    @NonNull
    @Override
    public PayrollViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_payroll, parent, false);
        return new PayrollViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull PayrollViewHolder holder, int position) {
        PayrollModel payroll = payrollList.get(position);
        
        // Format month for display
        String monthDisplay = formatMonth(payroll.getMonth());
        holder.tvMonth.setText(monthDisplay);
        
        // Format salary amounts
        holder.tvSalary.setText(String.format(Locale.getDefault(), "$%.2f", payroll.getNetSalary()));
        
        // Format attendance summary
        Map<String, Integer> attendance = payroll.getAttendanceSummary();
        if (attendance != null) {
            int present = attendance.getOrDefault("present", 0);
            int absent = attendance.getOrDefault("absent", 0);
            int late = attendance.getOrDefault("late", 0);
            
            holder.tvAttendanceSummary.setText(
                    String.format(Locale.getDefault(), 
                            "Present: %d days | Late: %d days | Absent: %d days", 
                            present, late, absent));
        } else {
            holder.tvAttendanceSummary.setText("No attendance data");
        }
        
        // Set payroll details
        holder.tvBaseSalary.setText(String.format(Locale.getDefault(), "Base: $%.2f", payroll.getBaseSalary()));
        holder.tvBonus.setText(String.format(Locale.getDefault(), "Bonus: $%.2f", payroll.getBonus()));
        holder.tvDeductions.setText(String.format(Locale.getDefault(), "Deductions: $%.2f", payroll.getDeductions()));
    }
    
    private String formatMonth(String yearMonth) {
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM", Locale.getDefault());
            SimpleDateFormat outputFormat = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
            Date date = inputFormat.parse(yearMonth);
            return outputFormat.format(date);
        } catch (ParseException e) {
            return yearMonth;
        }
    }
    
    @Override
    public int getItemCount() {
        return payrollList.size();
    }
    
    static class PayrollViewHolder extends RecyclerView.ViewHolder {
        TextView tvMonth, tvSalary, tvAttendanceSummary, tvBaseSalary, tvBonus, tvDeductions;
        MaterialCardView cardPayroll;
        
        public PayrollViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMonth = itemView.findViewById(R.id.tvPayrollMonth);
            tvSalary = itemView.findViewById(R.id.tvNetSalary);
            tvAttendanceSummary = itemView.findViewById(R.id.tvAttendanceSummary);
            tvBaseSalary = itemView.findViewById(R.id.tvPayrollBase);
            tvBonus = itemView.findViewById(R.id.tvPayrollBonus);
            tvDeductions = itemView.findViewById(R.id.tvPayrollDeductions);
            cardPayroll = itemView.findViewById(R.id.cardPayroll);
        }
    }
} 