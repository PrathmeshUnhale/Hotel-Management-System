package com.example.hotelmanagement.fragments;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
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
import com.example.hotelmanagement.adapters.TransactionAdapter;
import com.example.hotelmanagement.firebase.BillFirebaseHelper;
import com.example.hotelmanagement.models.Bill;
import com.example.hotelmanagement.models.BillModel;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.utils.ColorTemplate;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.NumberFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public class FinanceFragment extends Fragment {

    private TextView tvTotalRevenue, tvTotalOrders, tvAvgOrderValue, tvTotalDiscounts;
    private LineChart lineChartRevenue;
    private PieChart pieChartPaymentMethods;
    private RecyclerView recyclerViewTransactions;
    private TextInputEditText etStartDate, etEndDate;
    private Button btnApplyDateFilter, btnViewAllTransactions;
    
    private BillFirebaseHelper billFirebaseHelper;
    private TransactionAdapter transactionAdapter;
    private List<BillModel> allBills = new ArrayList<>();
    private List<BillModel> filteredBills = new ArrayList<>();
    
    private Date startDate = null;
    private Date endDate = null;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
    private NumberFormat currencyFormat = NumberFormat.getCurrencyInstance();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_finance, container, false);
        
        // Initialize views
        tvTotalRevenue = view.findViewById(R.id.tvTotalRevenue);
        tvTotalOrders = view.findViewById(R.id.tvTotalOrders);
        tvAvgOrderValue = view.findViewById(R.id.tvAvgOrderValue);
        tvTotalDiscounts = view.findViewById(R.id.tvTotalDiscounts);
        lineChartRevenue = view.findViewById(R.id.lineChartRevenue);
        pieChartPaymentMethods = view.findViewById(R.id.pieChartPaymentMethods);
        recyclerViewTransactions = view.findViewById(R.id.recyclerViewTransactions);
        etStartDate = view.findViewById(R.id.etStartDate);
        etEndDate = view.findViewById(R.id.etEndDate);
        btnApplyDateFilter = view.findViewById(R.id.btnApplyDateFilter);
        btnViewAllTransactions = view.findViewById(R.id.btnViewAllTransactions);
        
        // Initialize Firebase helper
        billFirebaseHelper = new BillFirebaseHelper();
        
        // Set up RecyclerView for transactions
        recyclerViewTransactions.setLayoutManager(new LinearLayoutManager(getContext()));
        transactionAdapter = new TransactionAdapter(getContext(), filteredBills);
        recyclerViewTransactions.setAdapter(transactionAdapter);
        
        // Set up date pickers
        setupDatePickers();
        
        // Set up button listeners
        setupButtonListeners();
        
        // Load initial data
        loadFinancialData();
        
        return view;
    }
    
    private void setupDatePickers() {
        Calendar calendar = Calendar.getInstance();
        
        // Set default dates (last 30 days)
        Calendar startCal = Calendar.getInstance();
        startCal.add(Calendar.DAY_OF_MONTH, -30);
        startDate = startCal.getTime();
        endDate = calendar.getTime();
        
        etStartDate.setText(dateFormat.format(startDate));
        etEndDate.setText(dateFormat.format(endDate));
        
        etStartDate.setOnClickListener(v -> {
            DatePickerDialog datePickerDialog = new DatePickerDialog(
                    getContext(),
                    (view, year, month, dayOfMonth) -> {
                        Calendar selectedCal = Calendar.getInstance();
                        selectedCal.set(year, month, dayOfMonth);
                        startDate = selectedCal.getTime();
                        etStartDate.setText(dateFormat.format(startDate));
                    },
                    startCal.get(Calendar.YEAR),
                    startCal.get(Calendar.MONTH),
                    startCal.get(Calendar.DAY_OF_MONTH)
            );
            datePickerDialog.show();
        });
        
        etEndDate.setOnClickListener(v -> {
            DatePickerDialog datePickerDialog = new DatePickerDialog(
                    getContext(),
                    (view, year, month, dayOfMonth) -> {
                        Calendar selectedCal = Calendar.getInstance();
                        selectedCal.set(year, month, dayOfMonth);
                        endDate = selectedCal.getTime();
                        etEndDate.setText(dateFormat.format(endDate));
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
            );
            datePickerDialog.show();
        });
    }
    
    private void setupButtonListeners() {
        btnApplyDateFilter.setOnClickListener(v -> {
            if (startDate != null && endDate != null) {
                if (startDate.after(endDate)) {
                    Toast.makeText(getContext(), "Start date cannot be after end date", Toast.LENGTH_SHORT).show();
                    return;
                }
                filterBillsByDate(startDate, endDate);
            }
        });
        
        btnViewAllTransactions.setOnClickListener(v -> {
            // Launch FinanceItemsActivity to view all bills
            Intent intent = new Intent(getActivity(), com.example.hotelmanagement.activities.FinanceItemsActivity.class);
            intent.putExtra("item_type", "Bills");
            
            // Pass date filters if they are set
            if (startDate != null && endDate != null) {
                intent.putExtra("start_date", startDate.getTime());
                intent.putExtra("end_date", endDate.getTime());
            }
            
            startActivity(intent);
        });
    }
    
    private void loadFinancialData() {
        billFirebaseHelper.getAllBills(new BillFirebaseHelper.BillsListCallback() {
            @Override
            public void onSuccess(List<Bill> bills) {
                if (bills != null && !bills.isEmpty()) {
                    // Convert Bill objects to BillModel objects if needed
                    List<BillModel> billModels = new ArrayList<>();
                    for (Bill bill : bills) {
                        // Create a BillModel from Bill (implement conversion as needed)
                        BillModel model = convertBillToBillModel(bill);
                        if (model != null) {
                            billModels.add(model);
                        }
                    }
                    
                    allBills = new ArrayList<>(billModels);
                    if (startDate != null && endDate != null) {
                        filterBillsByDate(startDate, endDate);
                    } else {
                        updateData(allBills);
                    }
                } else {
                    // Handle empty data
                    showEmptyState();
                }
            }

            @Override
            public void onError(Exception e) {
                if (getActivity() != null) {
                    Toast.makeText(getActivity(), "Error loading financial data: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
                showEmptyState();
            }
        });
    }
    
    // Helper method to convert Bill to BillModel
    private BillModel convertBillToBillModel(Bill bill) {
        BillModel model = new BillModel();
        
        // Set fields from Bill to BillModel
        model.setBillId(bill.getId());
        model.setTotalAmount(bill.getAmount());
        
        // Set date as Timestamp if available
        if (bill.getDate() != null) {
            try {
                SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
                Date date = dateFormat.parse(bill.getDate());
                if (date != null) {
                    model.setBillTime(new com.google.firebase.Timestamp(date));
                }
            } catch (ParseException e) {
                Log.e("FinanceFragment", "Error parsing date: " + e.getMessage());
            }
        }
        
        // Set other fields as needed
        model.setPaymentMethod(bill.getType() != null ? bill.getType() : "CASH");
        model.setPaymentStatus(bill.getStatus());
        model.setGuestName(bill.getCustomerName());
        
        return model;
    }
    
    private void filterBillsByDate(Date start, Date end) {
        Calendar endCalendar = Calendar.getInstance();
        endCalendar.setTime(end);
        endCalendar.set(Calendar.HOUR_OF_DAY, 23);
        endCalendar.set(Calendar.MINUTE, 59);
        endCalendar.set(Calendar.SECOND, 59);
        Date adjustedEndDate = endCalendar.getTime();
        
        filteredBills.clear();
        for (BillModel bill : allBills) {
            if (bill.getBillTime() != null) {
                Date billDate = bill.getBillTime().toDate();
                if (!billDate.before(start) && !billDate.after(adjustedEndDate)) {
                    filteredBills.add(bill);
                }
            }
        }
        
        updateData(filteredBills);
    }
    
    private void updateData(List<BillModel> bills) {
        if (bills == null || bills.isEmpty()) {
            showEmptyState();
            return;
        }
        
        // Calculate summary metrics
        double totalRevenue = 0;
        double totalDiscounts = 0;
        Map<String, Double> revenueByMethod = new HashMap<>();
        
        // Initialize common payment methods
        revenueByMethod.put("CASH", 0.0);
        revenueByMethod.put("CARD", 0.0);
        revenueByMethod.put("PHONEPAY", 0.0);
        revenueByMethod.put("GPAY", 0.0);
        
        for (BillModel bill : bills) {
            if (bill == null) continue;
            
            totalRevenue += bill.getTotalAmount();
            totalDiscounts += bill.getDiscountAmount();
            
            // Calculate revenue by payment method
            String method = bill.getPaymentMethod();
            if (method == null || method.isEmpty()) {
                method = "CASH"; // Default to CASH if payment method is not set
            }
            double amount = bill.getTotalAmount();
            
            // Update revenue for this payment method
            if (revenueByMethod.containsKey(method)) {
                revenueByMethod.put(method, revenueByMethod.get(method) + amount);
            } else {
                revenueByMethod.put(method, amount);
            }
        }
        
        // Update UI with calculated metrics
        tvTotalRevenue.setText(currencyFormat.format(totalRevenue));
        tvTotalOrders.setText(String.valueOf(bills.size()));
        
        // Calculate average order value
        double avgOrderValue = bills.size() > 0 ? totalRevenue / bills.size() : 0;
        tvAvgOrderValue.setText(currencyFormat.format(avgOrderValue));
        
        tvTotalDiscounts.setText(currencyFormat.format(totalDiscounts));
        
        // Update charts with the current data
        try {
            updateRevenueChart(bills);
            updatePaymentMethodsChart(revenueByMethod);
        } catch (Exception e) {
            Log.e("FinanceFragment", "Error updating charts: " + e.getMessage(), e);
            // Don't let chart errors crash the app
        }
        
        // Update transactions list (show most recent 5)
        int transactionsToShow = Math.min(bills.size(), 5);
        List<BillModel> recentTransactions = bills.subList(0, transactionsToShow);
        transactionAdapter.updateData(recentTransactions);
        
        // Show main UI, hide empty state
        if (getView() != null) {
            getView().findViewById(R.id.contentLayout).setVisibility(View.VISIBLE);
            getView().findViewById(R.id.emptyStateLayout).setVisibility(View.GONE);
        }
    }
    
    private void updateRevenueChart(List<BillModel> bills) {
        // Group bills by date
        Map<String, Double> revenueByDate = new TreeMap<>();
        SimpleDateFormat dateFormatKey = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat dateFormatDisplay = new SimpleDateFormat("dd MMM", Locale.getDefault());
        
        for (BillModel bill : bills) {
            if (bill.getBillTime() != null) {
                Date billDate = bill.getBillTime().toDate();
                String dateStr = dateFormatKey.format(billDate);
                
                if (!revenueByDate.containsKey(dateStr)) {
                    revenueByDate.put(dateStr, bill.getTotalAmount());
                } else {
                    revenueByDate.put(dateStr, revenueByDate.get(dateStr) + bill.getTotalAmount());
                }
            }
        }
        
        // Prepare chart data
        ArrayList<Entry> entries = new ArrayList<>();
        ArrayList<String> xLabels = new ArrayList<>();
        int index = 0;
        
        for (Map.Entry<String, Double> entry : revenueByDate.entrySet()) {
            try {
                Date date = dateFormatKey.parse(entry.getKey());
                String displayDate = dateFormatDisplay.format(date);
                xLabels.add(displayDate);
                entries.add(new Entry(index, entry.getValue().floatValue()));
                index++;
            } catch (ParseException e) {
                e.printStackTrace();
            }
        }
        
        // Create a dataset from the entries
        LineDataSet dataSet = new LineDataSet(entries, "Revenue");
        dataSet.setColor(Color.rgb(33, 150, 243));
        dataSet.setLineWidth(2f);
        dataSet.setCircleColor(Color.rgb(33, 150, 243));
        dataSet.setCircleRadius(4f);
        dataSet.setDrawFilled(true);
        dataSet.setFillColor(Color.rgb(33, 150, 243));
        dataSet.setFillAlpha(50);
        dataSet.setValueTextColor(Color.BLACK);
        dataSet.setValueTextSize(10f);
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        
        // Create the line data object
        LineData lineData = new LineData(dataSet);
        
        // Format axes
        XAxis xAxis = lineChartRevenue.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(xLabels));
        
        YAxis leftAxis = lineChartRevenue.getAxisLeft();
        leftAxis.setDrawGridLines(false);
        
        YAxis rightAxis = lineChartRevenue.getAxisRight();
        rightAxis.setEnabled(false);
        
        // Set the data and styling
        lineChartRevenue.setData(lineData);
        lineChartRevenue.getDescription().setEnabled(false);
        lineChartRevenue.animateX(1000);
        lineChartRevenue.invalidate();
    }
    
    /**
     * Updates the payment methods pie chart
     */
    private void updatePaymentMethodsChart(Map<String, Double> revenueByMethod) {
        // Create entries for the pie chart
        ArrayList<PieEntry> entries = new ArrayList<>();
        
        // Clean up the data to only include methods with values
        for (Map.Entry<String, Double> entry : revenueByMethod.entrySet()) {
            if (entry.getValue() > 0) {
                // Format the payment method name for display
                String methodName;
                switch (entry.getKey()) {
                    case "CASH":
                        methodName = "Cash";
                        break;
                    case "CARD":
                        methodName = "Card";
                        break;
                    case "PHONEPAY":
                        methodName = "PhonePay";
                        break;
                    case "GPAY":
                        methodName = "Google Pay";
                        break;
                    default:
                        methodName = entry.getKey();
                }
                
                entries.add(new PieEntry(entry.getValue().floatValue(), methodName));
            }
        }
        
        // Create and style the dataset
        PieDataSet dataSet = new PieDataSet(entries, "Payment Methods");
        dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueTextSize(12f);
        
        // Set data to chart
        PieData data = new PieData(dataSet);
        
        // Use a proper ValueFormatter implementation
        data.setValueFormatter(new com.github.mikephil.charting.formatter.ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return currencyFormat.format(value);
            }
        });
        
        pieChartPaymentMethods.setData(data);
        pieChartPaymentMethods.getDescription().setEnabled(false);
        pieChartPaymentMethods.setHoleRadius(40f);
        pieChartPaymentMethods.setTransparentCircleRadius(45f);
        pieChartPaymentMethods.setEntryLabelColor(Color.WHITE);
        pieChartPaymentMethods.setEntryLabelTextSize(12f);
        pieChartPaymentMethods.animateY(1000);
        pieChartPaymentMethods.invalidate();
    }
    
    private void showEmptyState() {
        tvTotalRevenue.setText(currencyFormat.format(0));
        tvTotalOrders.setText("0");
        tvAvgOrderValue.setText(currencyFormat.format(0));
        tvTotalDiscounts.setText(currencyFormat.format(0));
        
        lineChartRevenue.clear();
        pieChartPaymentMethods.clear();
        
        transactionAdapter.updateData(new ArrayList<>());
    }
    
    private void showAllBills() {
        // Create date parameters for filter
        Date startDate = this.startDate;
        Date endDate = this.endDate;
        
        // If no dates are selected, use a default range (last 30 days)
        if (startDate == null || endDate == null) {
            Calendar calendar = Calendar.getInstance();
            endDate = calendar.getTime();
            
            calendar.add(Calendar.MONTH, -1);
            startDate = calendar.getTime();
        }
        
        // Use getBillsByDateRange instead with the correct interface
        billFirebaseHelper.getBillsByDateRange(startDate, endDate, new BillFirebaseHelper.OnBillsFetchedListener() {
            @Override
            public void onBillsFetched(List<BillModel> bills) {
                if (!bills.isEmpty()) {
                    // Show a dialog with all bills
                    showBillsListDialog(bills);
                } else {
                    Toast.makeText(getContext(), "No bills found for the selected period", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(Exception e) {
                Toast.makeText(getContext(), "Error fetching bills: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void showBillsListDialog(List<BillModel> bills) {
        // Inflate layout for dialog
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_all_bills, null);
        RecyclerView recyclerView = dialogView.findViewById(R.id.recyclerViewAllBills);
        
        // Set up RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        TransactionAdapter adapter = new TransactionAdapter(getContext(), bills);
        recyclerView.setAdapter(adapter);
        
        // Create and show dialog
        new MaterialAlertDialogBuilder(getContext())
                .setTitle("All Bills")
                .setView(dialogView)
                .setPositiveButton("Close", null)
                .show();
    }
} 