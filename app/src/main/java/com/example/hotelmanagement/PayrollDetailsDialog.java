package com.example.hotelmanagement;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.Window;
import android.widget.Button;
import android.widget.TextView;
import java.util.HashMap;

public class PayrollDetailsDialog extends Dialog {
    private Context context;
    private HashMap<String, String> payroll;

    public PayrollDetailsDialog(Context context, HashMap<String, String> payroll) {
        super(context);
        this.context = context;
        this.payroll = payroll;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_payroll_details);

        TextView textTitle = findViewById(R.id.textTitle);
        TextView textPayrollDetails = findViewById(R.id.textPayrollDetails);
        Button btnClose = findViewById(R.id.btnClose);

        // Set title
        textTitle.setText("Payroll for " + payroll.get("month"));

        // Format the payroll details
        String details = String.format(
            "Staff: %s\n\n" +
            "Base Salary: ₹%.2f\n" +
            "Deductions: ₹%.2f\n" +
            "Net Salary: ₹%.2f\n\n" +
            "Generated on: %s",
            payroll.get("staff_name"),
            Double.parseDouble(payroll.get("base_salary")),
            Double.parseDouble(payroll.get("deductions")),
            Double.parseDouble(payroll.get("net_salary")),
            payroll.get("date")
        );
        textPayrollDetails.setText(details);

        btnClose.setOnClickListener(v -> dismiss());
    }
} 