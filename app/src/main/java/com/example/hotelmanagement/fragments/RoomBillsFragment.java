package com.example.hotelmanagement.fragments;

import android.app.DatePickerDialog;
import android.content.Intent;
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
import com.example.hotelmanagement.activities.FinanceItemsActivity;
import com.example.hotelmanagement.adapters.TransactionAdapter;
import com.example.hotelmanagement.database.BillsManager;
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

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public class RoomBillsFragment extends Fragment {

    private static final String TAG = "RoomBillsFragment";
    
    private TextView tvTotalRevenue, tvTotalOrders, tvAvgOrderValue, tvTotalDiscounts;
    private LineChart lineChartRevenue;
    private PieChart pieChartPaymentMethods;
    private RecyclerView recyclerViewTransactions;
    private TextInputEditText etStartDate, etEndDate;
    private Button btnApplyDateFilter, btnViewAllTransactions;
    
    private BillsManager billsManager;
    private TransactionAdapter transactionAdapter;
    private List<BillModel> allRoomBills = new ArrayList<>();
    private List<BillModel> filteredBills = new ArrayList<>();
    
    private Date startDate = null;
    private Date endDate = null;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
    private NumberFormat currencyFormat = NumberFormat.getCurrencyInstance();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_room_bills, container, false);
        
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
        
        // Initialize BillsManager
        billsManager = BillsManager.getInstance(getContext());
        
        // Set up RecyclerView for transactions
        recyclerViewTransactions.setLayoutManager(new LinearLayoutManager(getContext()));
        transactionAdapter = new TransactionAdapter(getContext(), filteredBills);
        recyclerViewTransactions.setAdapter(transactionAdapter);
        
        // Set up date pickers
        setupDatePickers();
        
        // Set up button listeners
        setupButtonListeners();
        
        // Load initial data
        loadRoomBillsData();
        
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
            // Launch FinanceItemsActivity to view all room bills
            Intent intent = new Intent(getActivity(), FinanceItemsActivity.class);
            intent.putExtra("item_type", "Room Bills");
            intent.putExtra("is_room_bill", true);
            
            // Pass date filters if they are set
            if (startDate != null && endDate != null) {
                intent.putExtra("start_date", startDate.getTime());
                intent.putExtra("end_date", endDate.getTime());
            }
            
            startActivity(intent);
        });
    }
    
    private void loadRoomBillsData() {
        // Show loading state
        showLoadingState(true);
        
        // Get only room bills using BillsManager
        billsManager.getAllBills(true, new BillsManager.BillsListCallback() {
            @Override
            public void onSuccess(List<BillModel> bills) {
                showLoadingState(false);
                if (bills != null && !bills.isEmpty()) {
                    allRoomBills = new ArrayList<>(bills);
                    if (startDate != null && endDate != null) {
                        filterBillsByDate(startDate, endDate);
                    } else {
                        updateData(allRoomBills);
                    }
                } else {
                    // Handle empty data
                    showEmptyState();
                }
            }

            @Override
            public void onError(Exception e) {
                showLoadingState(false);
                if (getActivity() != null) {
                    Toast.makeText(getActivity(), "Error loading room bill data: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
                Log.e(TAG, "Error loading room bills", e);
                showEmptyState();
            }
        });
    }
    
    private void filterBillsByDate(Date start, Date end) {
        // Show loading state
        showLoadingState(true);
        
        // Use BillsManager to get bills by date range
        billsManager.getBillsByDateRange(start, end, true, new BillsManager.BillsListCallback() {
            @Override
            public void onSuccess(List<BillModel> bills) {
                showLoadingState(false);
                filteredBills = new ArrayList<>(bills);
                updateData(filteredBills);
            }
            
            @Override
            public void onError(Exception e) {
                showLoadingState(false);
                Log.e(TAG, "Error filtering bills by date", e);
                Toast.makeText(getContext(), "Error filtering bills: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                
                // Fall back to local filtering if needed
                Calendar endCalendar = Calendar.getInstance();
                endCalendar.setTime(end);
                endCalendar.set(Calendar.HOUR_OF_DAY, 23);
                endCalendar.set(Calendar.MINUTE, 59);
                endCalendar.set(Calendar.SECOND, 59);
                Date adjustedEndDate = endCalendar.getTime();
                
                filteredBills.clear();
                for (BillModel bill : allRoomBills) {
                    Date billDate = new Date(bill.getTimestamp());
                    if (!billDate.before(start) && !billDate.after(adjustedEndDate)) {
                        filteredBills.add(bill);
                    }
                }
                
                updateData(filteredBills);
            }
        });
    }
    
    private void updateData(List<BillModel> bills) {
        if (bills == null || bills.isEmpty()) {
            Log.d(TAG, "No room bills to display, showing empty state");
            showEmptyState();
            return;
        }
        
        Log.d(TAG, "Updating RoomBillsFragment with " + bills.size() + " bills");
        
        // Calculate summary metrics
        double totalRevenue = 0;
        double totalDiscounts = 0;
        Map<String, Double> revenueByMethod = new HashMap<>();
        Map<String, Double> revenueByRoomType = new HashMap<>();
        
        // Initialize common payment methods
        revenueByMethod.put("CASH", 0.0);
        revenueByMethod.put("CARD", 0.0);
        revenueByMethod.put("PHONEPAY", 0.0);
        revenueByMethod.put("GPAY", 0.0);
        revenueByMethod.put("ONLINE", 0.0);
        
        for (BillModel bill : bills) {
            if (bill == null) {
                Log.w(TAG, "Skipping null bill in updateData");
                continue;
            }
            
            totalRevenue += bill.getTotalAmount();
            totalDiscounts += bill.getDiscountAmount();
            
            // Track revenue by payment method
            String paymentMethod = bill.getPaymentMethod();
            if (paymentMethod != null && !paymentMethod.isEmpty()) {
                // Normalize payment method names
                paymentMethod = paymentMethod.toUpperCase();
                
                // Group digital payment methods
                if (paymentMethod.contains("PAY") || paymentMethod.contains("UPI") || 
                    paymentMethod.equals("ONLINE")) {
                    paymentMethod = "ONLINE";
                }
                
                Double methodTotal = revenueByMethod.get(paymentMethod);
                if (methodTotal == null) {
                    methodTotal = 0.0;
                }
                revenueByMethod.put(paymentMethod, methodTotal + bill.getTotalAmount());
            }
            
            // Track revenue by room type
            String roomType = bill.getRoomType();
            if (roomType != null && !roomType.isEmpty()) {
                Double typeTotal = revenueByRoomType.get(roomType);
                if (typeTotal == null) {
                    typeTotal = 0.0;
                }
                revenueByRoomType.put(roomType, typeTotal + bill.getTotalAmount());
            }
            
            // Log each bill for debugging
            Log.d(TAG, "Bill: ID=" + bill.getBillId() + 
                ", isRoomBill=" + bill.isRoomBill() + 
                ", Amount=" + bill.getTotalAmount() + 
                ", PaymentMethod=" + bill.getPaymentMethod() + 
                ", RoomType=" + bill.getRoomType() +
                ", Timestamp=" + bill.getTimestamp());
        }
        
        Log.d(TAG, "Room bills summary - Total Revenue: " + totalRevenue + 
             ", Total Orders: " + bills.size() + 
             ", Payment Methods: " + revenueByMethod + 
             ", Room Types: " + revenueByRoomType);
        
        // Update summary metrics
        String formattedRevenue = currencyFormat.format(totalRevenue);
        tvTotalRevenue.setText(formattedRevenue);
        tvTotalOrders.setText(String.valueOf(bills.size()));
        
        double avgOrderValue = bills.size() > 0 ? totalRevenue / bills.size() : 0;
        tvAvgOrderValue.setText(currencyFormat.format(avgOrderValue));
        
        tvTotalDiscounts.setText(currencyFormat.format(totalDiscounts));
        
        // Update charts
        updateRevenueChart(bills);
        updatePaymentMethodsChart(revenueByMethod);
        
        // Update transactions list
        List<BillModel> recentBills = new ArrayList<>(bills);
        // Sort by time, most recent first
        recentBills.sort((b1, b2) -> Long.compare(b2.getTimestamp(), b1.getTimestamp()));
        
        // Take only the 5 most recent bills for display
        List<BillModel> topBills = recentBills.size() > 5 ? 
                                  recentBills.subList(0, 5) : recentBills;
                                  
        transactionAdapter.updateData(topBills);
    }
    
    private void updateRevenueChart(List<BillModel> bills) {
        try {
            Log.d(TAG, "Updating room revenue chart with " + bills.size() + " bills");
            TreeMap<String, Double> dailyRevenue = new TreeMap<>();
            
            // Group bills by day
            SimpleDateFormat dayFormat = new SimpleDateFormat("dd MMM", Locale.getDefault());
            
            for (BillModel bill : bills) {
                try {
                    if (bill == null || bill.getTimestamp() <= 0) {
                        Log.w(TAG, "Skipping bill with invalid timestamp: " + 
                              (bill != null ? bill.getBillId() + ", timestamp: " + bill.getTimestamp() : "null"));
                        continue;
                    }
                    
                    Date billDate = new Date(bill.getTimestamp());
                    String day = dayFormat.format(billDate);
                    
                    Double dayTotal = dailyRevenue.get(day);
                    if (dayTotal == null) {
                        dayTotal = 0.0;
                    }
                    dailyRevenue.put(day, dayTotal + bill.getTotalAmount());
                } catch (Exception e) {
                    Log.e(TAG, "Error processing bill for chart: " + e.getMessage(), e);
                }
            }
            
            Log.d(TAG, "Daily revenue data points: " + dailyRevenue.size());
            
            // Prepare chart data
            List<Entry> entries = new ArrayList<>();
            final List<String> labels = new ArrayList<>();
            
            int index = 0;
            for (Map.Entry<String, Double> entry : dailyRevenue.entrySet()) {
                entries.add(new Entry(index, entry.getValue().floatValue()));
                labels.add(entry.getKey());
                Log.d(TAG, "Chart data: " + entry.getKey() + " = " + entry.getValue());
                index++;
            }
            
            // If no data, show empty chart with message
            if (entries.isEmpty()) {
                Log.w(TAG, "No entries for revenue chart");
                lineChartRevenue.setNoDataText("No room bill data for selected period");
                lineChartRevenue.invalidate();
                return;
            }
            
            Log.d(TAG, "Creating line chart with " + entries.size() + " entries");
            
            LineDataSet dataSet = new LineDataSet(entries, "Daily Room Revenue");
            dataSet.setColor(getResources().getColor(R.color.colorPrimary));
            dataSet.setValueTextColor(getResources().getColor(R.color.colorPrimaryDark));
            dataSet.setLineWidth(2f);
            dataSet.setCircleColor(getResources().getColor(R.color.colorAccent));
            dataSet.setCircleRadius(4f);
            dataSet.setDrawValues(true);
            dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
            dataSet.setValueTextSize(10f);
            
            LineData lineData = new LineData(dataSet);
            
            // Format X axis to show dates
            XAxis xAxis = lineChartRevenue.getXAxis();
            xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
            xAxis.setGranularity(1f);
            xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
            xAxis.setLabelRotationAngle(45f);
            
            YAxis leftAxis = lineChartRevenue.getAxisLeft();
            leftAxis.setDrawGridLines(false);
            
            lineChartRevenue.getAxisRight().setEnabled(false);
            lineChartRevenue.setData(lineData);
            lineChartRevenue.getDescription().setEnabled(false);
            lineChartRevenue.getLegend().setEnabled(false);
            lineChartRevenue.setDrawGridBackground(false);
            lineChartRevenue.setTouchEnabled(true);
            lineChartRevenue.setDragEnabled(true);
            lineChartRevenue.setScaleEnabled(true);
            
            // Adjust viewport if needed
            if (entries.size() > 7) {
                lineChartRevenue.setVisibleXRangeMaximum(7);
                lineChartRevenue.moveViewToX(entries.size() - 7);
            }
            
            lineChartRevenue.animateX(1000);
            lineChartRevenue.invalidate();
            
            Log.d(TAG, "Revenue chart updated successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error updating revenue chart: " + e.getMessage(), e);
            lineChartRevenue.setNoDataText("Error creating chart");
            lineChartRevenue.invalidate();
        }
    }
    
    private void updatePaymentMethodsChart(Map<String, Double> revenueByMethod) {
        try {
            Log.d(TAG, "Updating payment methods chart with data: " + revenueByMethod);
            List<PieEntry> entries = new ArrayList<>();
            
            for (Map.Entry<String, Double> entry : revenueByMethod.entrySet()) {
                if (entry.getValue() > 0) {
                    String label = formatPaymentMethodName(entry.getKey());
                    entries.add(new PieEntry(entry.getValue().floatValue(), label));
                    Log.d(TAG, "Pie chart entry: " + label + " = " + entry.getValue());
                }
            }
            
            // If no data, show empty chart with message
            if (entries.isEmpty()) {
                Log.w(TAG, "No entries for payment methods chart");
                pieChartPaymentMethods.setNoDataText("No payment method data available");
                pieChartPaymentMethods.invalidate();
                return;
            }
            
            Log.d(TAG, "Creating pie chart with " + entries.size() + " entries");
            
            PieDataSet dataSet = new PieDataSet(entries, "Payment Methods");
            dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
            dataSet.setValueTextSize(12f);
            dataSet.setValueTextColor(getResources().getColor(android.R.color.white));
            
            PieData pieData = new PieData(dataSet);
            pieData.setValueFormatter(new com.github.mikephil.charting.formatter.ValueFormatter() {
                @Override
                public String getFormattedValue(float value) {
                    return currencyFormat.format(value);
                }
            });
            
            pieChartPaymentMethods.setData(pieData);
            pieChartPaymentMethods.getDescription().setEnabled(false);
            pieChartPaymentMethods.setCenterText("Payment Methods");
            pieChartPaymentMethods.setCenterTextSize(14f);
            pieChartPaymentMethods.setHoleRadius(50f);
            pieChartPaymentMethods.setTransparentCircleRadius(55f);
            pieChartPaymentMethods.setUsePercentValues(false);
            pieChartPaymentMethods.setEntryLabelColor(getResources().getColor(android.R.color.white));
            pieChartPaymentMethods.setEntryLabelTextSize(10f);
            
            pieChartPaymentMethods.animateY(1000);
            pieChartPaymentMethods.invalidate();
            
            Log.d(TAG, "Payment methods chart updated successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error updating payment methods chart: " + e.getMessage(), e);
            pieChartPaymentMethods.setNoDataText("Error creating chart");
            pieChartPaymentMethods.invalidate();
        }
    }
    
    private String formatPaymentMethodName(String method) {
        if (method == null || method.isEmpty()) {
            return "Unknown";
        }
        
        switch (method.toUpperCase()) {
            case "CASH":
                return "Cash";
            case "CARD":
                return "Card";
            case "ONLINE":
            case "GPAY":
            case "PHONEPAY":
            case "UPI":
                return "Digital";
            default:
                return method.substring(0, 1).toUpperCase() + method.substring(1).toLowerCase();
        }
    }
    
    private void showEmptyState() {
        tvTotalRevenue.setText(currencyFormat.format(0));
        tvTotalOrders.setText("0");
        tvAvgOrderValue.setText(currencyFormat.format(0));
        tvTotalDiscounts.setText(currencyFormat.format(0));
        
        transactionAdapter.updateData(new ArrayList<>());
        
        lineChartRevenue.setNoDataText("No room bill data available for the selected period");
        lineChartRevenue.invalidate();
        
        pieChartPaymentMethods.setNoDataText("No payment method data available");
        pieChartPaymentMethods.invalidate();
    }
    
    private void showLoadingState(boolean isLoading) {
        // Add debug logging to track loading state
        Log.d(TAG, "Setting loading state: " + isLoading);
        
        // Implement loading state UI updates
        if (isLoading) {
            // Could add a progress bar or loading indicator here
            if (lineChartRevenue != null) {
                lineChartRevenue.setNoDataText("Loading chart data...");
                lineChartRevenue.invalidate();
            }
            if (pieChartPaymentMethods != null) {
                pieChartPaymentMethods.setNoDataText("Loading payment data...");
                pieChartPaymentMethods.invalidate();
            }
        }
    }
    
    @Override
    public void onResume() {
        super.onResume();
        // Refresh data when fragment becomes visible again
        if (billsManager != null) {
            loadRoomBillsData();
        }
    }
} 