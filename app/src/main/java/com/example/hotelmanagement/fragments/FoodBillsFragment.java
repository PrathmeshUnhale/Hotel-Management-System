package com.example.hotelmanagement.fragments;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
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
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.utils.ColorTemplate;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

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

import com.example.hotelmanagement.utils.FoodTransactionHandler;

public class FoodBillsFragment extends Fragment {

    private static final String TAG = "FoodBillsFragment";
    
    private TextView tvTotalRevenue, tvTotalOrders, tvAvgOrderValue, tvTotalDiscounts;
    private LineChart lineChartRevenue;
    private PieChart pieChartPaymentMethods;
    private RecyclerView recyclerViewTransactions;
    private TextInputEditText etStartDate, etEndDate;
    private Button btnApplyDateFilter, btnViewAllTransactions;
    
    private BillsManager billsManager;
    private TransactionAdapter transactionAdapter;
    private List<BillModel> allFoodBills = new ArrayList<>();
    private List<BillModel> filteredBills = new ArrayList<>();
    
    private Date startDate = null;
    private Date endDate = null;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
    private NumberFormat currencyFormat = NumberFormat.getCurrencyInstance();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_food_bills, container, false);
        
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
        loadFoodBillsData();
        
        return view;
    }
    
    private void setupDatePickers() {
        Calendar calendar = Calendar.getInstance();
        
        // Set default dates (last 30 days)
        Calendar startCal = Calendar.getInstance();
        startCal.add(Calendar.DAY_OF_MONTH, -30);
        // Set start date to beginning of day
        startCal.set(Calendar.HOUR_OF_DAY, 0);
        startCal.set(Calendar.MINUTE, 0);
        startCal.set(Calendar.SECOND, 0);
        startCal.set(Calendar.MILLISECOND, 0);
        startDate = startCal.getTime();
        
        // Set end date to end of current day to include all of today's transactions
        Calendar endCal = Calendar.getInstance();
        endCal.set(Calendar.HOUR_OF_DAY, 23);
        endCal.set(Calendar.MINUTE, 59);
        endCal.set(Calendar.SECOND, 59);
        endCal.set(Calendar.MILLISECOND, 999);
        endDate = endCal.getTime();
        
        Log.d(TAG, "Initial date range set - Start: " + startDate + ", End: " + endDate);
        
        etStartDate.setText(dateFormat.format(startDate));
        etEndDate.setText(dateFormat.format(endDate));
        
        etStartDate.setOnClickListener(v -> {
            DatePickerDialog datePickerDialog = new DatePickerDialog(
                    getContext(),
                    (view, year, month, dayOfMonth) -> {
                        Calendar selectedCal = Calendar.getInstance();
                        selectedCal.set(year, month, dayOfMonth);
                        // Set to beginning of day
                        selectedCal.set(Calendar.HOUR_OF_DAY, 0);
                        selectedCal.set(Calendar.MINUTE, 0);
                        selectedCal.set(Calendar.SECOND, 0);
                        selectedCal.set(Calendar.MILLISECOND, 0);
                        startDate = selectedCal.getTime();
                        etStartDate.setText(dateFormat.format(startDate));
                        
                        // Validate dates
                        if (startDate.after(endDate)) {
                            Toast.makeText(getContext(), "Start date cannot be after end date. Please adjust end date.", Toast.LENGTH_SHORT).show();
                        }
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
                        // Set to end of day
                        selectedCal.set(Calendar.HOUR_OF_DAY, 23);
                        selectedCal.set(Calendar.MINUTE, 59);
                        selectedCal.set(Calendar.SECOND, 59);
                        selectedCal.set(Calendar.MILLISECOND, 999);
                        endDate = selectedCal.getTime();
                        etEndDate.setText(dateFormat.format(endDate));
                        
                        // Validate dates
                        if (endDate.before(startDate)) {
                            Toast.makeText(getContext(), "End date cannot be before start date. Please adjust start date.", Toast.LENGTH_SHORT).show();
                        }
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
            // Launch FinanceItemsActivity to view all food bills
            Intent intent = new Intent(getActivity(), FinanceItemsActivity.class);
            intent.putExtra("item_type", "Food Bills");
            intent.putExtra("is_room_bill", false);
            
            // Pass date filters if they are set
            if (startDate != null && endDate != null) {
                intent.putExtra("start_date", startDate.getTime());
                intent.putExtra("end_date", endDate.getTime());
            }
            
            startActivity(intent);
        });
    }
    
    private void loadFoodBillsData() {
        try {
            // Show loading state
            showLoadingState(true);
            
            // Get food bills using BillsManager
            if (billsManager == null) {
                billsManager = BillsManager.getInstance(getContext());
                Log.d(TAG, "Created new BillsManager instance");
            }
            
            Log.d(TAG, "Starting food bills data load from SQLite database");
            Toast.makeText(getContext(), "Loading food bills...", Toast.LENGTH_SHORT).show();
            
            // Get only food bills (isRoomBill = false)
            billsManager.getAllBills(false, new BillsManager.BillsListCallback() {
                @Override
                public void onSuccess(List<BillModel> bills) {
                    try {
                        showLoadingState(false);
                        
                        if (bills != null) {
                            // Log bill details for debugging
                            Log.d(TAG, "Retrieved " + bills.size() + " food bills from database");
                            
                            // Filter out any potential null bills
                            List<BillModel> validBills = new ArrayList<>();
                            for (BillModel bill : bills) {
                                if (bill != null) {
                                    // Log each bill for debugging
                                    Log.d(TAG, "Food bill found: ID=" + bill.getBillId() + 
                                          ", OrderID=" + bill.getOrderId() + 
                                          ", Amount=" + bill.getTotalAmount() +
                                          ", PaymentMethod=" + bill.getPaymentMethod() +
                                          ", Timestamp=" + bill.getTimestamp());
                                    
                                    // Ensure it's marked as food bill
                                    bill.setRoomBill(false);
                                    validBills.add(bill);
                                }
                            }
                            
                            Log.d(TAG, "Found " + validBills.size() + " valid food bills");
                            
                            if (validBills.isEmpty()) {
                                Log.w(TAG, "No valid food bills found in database");
                                showEmptyState();
                                Toast.makeText(getContext(), "No food bill data found", Toast.LENGTH_SHORT).show();
                                return;
                            }
                            
                            // Store all food bills
                            allFoodBills = new ArrayList<>(validBills);
                            
                            // Apply date filter if dates are set
                            if (startDate != null && endDate != null) {
                                filterBillsByDate(startDate, endDate);
                            } else {
                                // Update with all bills
                                updateData(allFoodBills);
                            }
                        } else {
                            Log.w(TAG, "No food bills found in database (null list)");
                            showEmptyState();
                            Toast.makeText(getContext(), "No food bill data found", Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error processing food bills data: " + e.getMessage(), e);
                        showEmptyState();
                        Toast.makeText(getContext(), "Error processing food bill data: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onError(Exception e) {
                    showLoadingState(false);
                    Log.e(TAG, "Error loading food bills from database: " + e.getMessage(), e);
                    if (getActivity() != null && !getActivity().isFinishing()) {
                        Toast.makeText(getActivity(), "Error loading food bills: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                    showEmptyState();
                }
            });
        } catch (Exception e) {
            showLoadingState(false);
            Log.e(TAG, "Exception in loadFoodBillsData: " + e.getMessage(), e);
            showEmptyState();
            if (getContext() != null) {
                Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    private void filterBillsByDate(Date start, Date end) {
        // Show loading state
        showLoadingState(true);
        
        // Ensure end date is set to end of day
        Calendar endCalendar = Calendar.getInstance();
        endCalendar.setTime(end);
        endCalendar.set(Calendar.HOUR_OF_DAY, 23);
        endCalendar.set(Calendar.MINUTE, 59);
        endCalendar.set(Calendar.SECOND, 59);
        endCalendar.set(Calendar.MILLISECOND, 999);
        Date adjustedEndDate = endCalendar.getTime();
        
        Log.d(TAG, "Filtering bills by date range: " + dateFormat.format(start) + " to " + 
              dateFormat.format(adjustedEndDate) + " (adjusted end time: " + adjustedEndDate + ")");
        
        // Check if today's date is included
        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);
        Date todayStart = today.getTime();
        
        boolean includesCurrentDay = !adjustedEndDate.before(todayStart);
        if (includesCurrentDay) {
            Log.d(TAG, "Date range includes TODAY - should show today's transactions");
        }
        
        // Use BillsManager to get bills by date range
        billsManager.getBillsByDateRange(start, adjustedEndDate, false, new BillsManager.BillsListCallback() {
            @Override
            public void onSuccess(List<BillModel> bills) {
                showLoadingState(false);
                Log.d(TAG, "Retrieved " + (bills != null ? bills.size() : 0) + " bills for date range");
                
                if (bills != null && !bills.isEmpty()) {
                    // Check for today's bills if the range includes today
                    if (includesCurrentDay) {
                        Calendar cal = Calendar.getInstance();
                        cal.set(Calendar.HOUR_OF_DAY, 0);
                        cal.set(Calendar.MINUTE, 0);
                        cal.set(Calendar.SECOND, 0);
                        long todayMillis = cal.getTimeInMillis();
                        
                        int todaysBills = 0;
                        for (BillModel bill : bills) {
                            if (bill.getTimestamp() >= todayMillis) {
                                todaysBills++;
                                Log.d(TAG, "Today's bill found: ID=" + bill.getBillId() + 
                                      ", Amount=" + bill.getTotalAmount() + 
                                      ", Time=" + new Date(bill.getTimestamp()));
                            }
                        }
                        Log.d(TAG, "Today's bills count: " + todaysBills);
                    }
                }
                
                filteredBills = bills != null ? new ArrayList<>(bills) : new ArrayList<>();
                updateData(filteredBills);
            }
            
            @Override
            public void onError(Exception e) {
                showLoadingState(false);
                Log.e(TAG, "Error filtering bills by date", e);
                Toast.makeText(getContext(), "Error filtering bills: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                
                // Fall back to local filtering if needed
                filteredBills.clear();
                for (BillModel bill : allFoodBills) {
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
        try {
            if (getActivity() == null || getActivity().isFinishing()) {
                Log.w(TAG, "Activity is null or finishing, cannot update data");
                return;
            }
            
        if (bills == null || bills.isEmpty()) {
                Log.d(TAG, "No bills to display, showing empty state");
            showEmptyState();
            return;
        }
        
            Log.d(TAG, "Updating UI with " + bills.size() + " food bills");
        
            // Calculate metrics
        double totalRevenue = 0;
        double totalDiscounts = 0;
            int orderCount = bills.size();
            Map<String, Double> paymentMethodRevenue = new HashMap<>();
            
            // Initialize standard payment methods
            paymentMethodRevenue.put("CASH", 0.0);
            paymentMethodRevenue.put("CARD", 0.0);
            paymentMethodRevenue.put("ONLINE", 0.0);
            
            // Process each bill
        for (BillModel bill : bills) {
                if (bill == null) continue;
                
                double amount = bill.getTotalAmount();
                totalRevenue += amount;
                
                // Add discount if available
                if (bill.getDiscountAmount() > 0) {
                    totalDiscounts += bill.getDiscountAmount();
                }
                
                // Categorize by payment method
                String paymentMethod = bill.getPaymentMethod();
                if (paymentMethod == null || paymentMethod.trim().isEmpty()) {
                    paymentMethod = "CASH"; // Default to cash if not specified
                }
                
                // Normalize payment method
                paymentMethod = normalizePaymentMethod(paymentMethod);
                
                // Update payment method revenue
                Double currentAmount = paymentMethodRevenue.getOrDefault(paymentMethod, 0.0);
                paymentMethodRevenue.put(paymentMethod, currentAmount + amount);
            }
            
            // Calculate average order value
            double avgOrderValue = orderCount > 0 ? totalRevenue / orderCount : 0;
            
            // Update UI
            if (tvTotalRevenue != null) tvTotalRevenue.setText(currencyFormat.format(totalRevenue));
            if (tvTotalOrders != null) tvTotalOrders.setText(String.valueOf(orderCount));
            if (tvAvgOrderValue != null) tvAvgOrderValue.setText(currencyFormat.format(avgOrderValue));
            if (tvTotalDiscounts != null) tvTotalDiscounts.setText(currencyFormat.format(totalDiscounts));
            
            // Update charts
            updatePaymentMethodsChart(paymentMethodRevenue);
            updateDailyRevenueChart(bills);
            
            // Update transactions in adapter
            if (bills.size() > 10) {
                // For performance, only show most recent 10 transactions in the main view
                List<BillModel> recentBills = new ArrayList<>(bills.subList(0, 10));
                updateAdapter(recentBills);
                
                // Enable "View All" button
                if (btnViewAllTransactions != null) {
                    btnViewAllTransactions.setVisibility(View.VISIBLE);
                }
            } else {
                updateAdapter(bills);
                
                // Hide "View All" button if 10 or fewer transactions
                if (btnViewAllTransactions != null) {
                    btnViewAllTransactions.setVisibility(bills.isEmpty() ? View.GONE : View.VISIBLE);
                }
            }
            
            // Log success
            Log.d(TAG, "Successfully updated food bills data: " + orderCount + " orders, " + 
                     currencyFormat.format(totalRevenue) + " revenue");
            
        } catch (Exception e) {
            Log.e(TAG, "Error updating data: " + e.getMessage(), e);
            
            // Try to set basic UI even on error
            if (tvTotalRevenue != null) tvTotalRevenue.setText(currencyFormat.format(0));
            if (tvTotalOrders != null) tvTotalOrders.setText("0");
            if (tvAvgOrderValue != null) tvAvgOrderValue.setText(currencyFormat.format(0));
            if (tvTotalDiscounts != null) tvTotalDiscounts.setText(currencyFormat.format(0));
        }
    }
    
    private void updateAdapter(List<BillModel> bills) {
        if (recyclerViewTransactions == null) return;
        
        if (transactionAdapter == null) {
            transactionAdapter = new TransactionAdapter(getContext(), bills);
            recyclerViewTransactions.setAdapter(transactionAdapter);
        } else {
            transactionAdapter.updateData(bills);
        }
    }
    
    private void updateRevenueChart(List<BillModel> bills) {
        try {
            Log.d(TAG, "Updating revenue chart with " + bills.size() + " bills");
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
                lineChartRevenue.setNoDataText("No food bill data for selected period");
                lineChartRevenue.invalidate();
                return;
            }
            
            Log.d(TAG, "Creating line chart with " + entries.size() + " entries");
            
            LineDataSet dataSet = new LineDataSet(entries, "Daily Food Revenue");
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
    
    private void updatePaymentMethodsChart(Map<String, Double> methodRevenue) {
        try {
            // Check if chart is initialized
            if (getView() == null) {
                Log.e(TAG, "View is null, cannot update payment methods chart");
                return;
            }
            
            PieChart pieChart = getView().findViewById(R.id.pieChartPaymentMethods);
            if (pieChart == null) {
                Log.e(TAG, "Payment methods chart not found");
                return;
            }
            
            // Clear existing data
            pieChart.clear();
            
            // Check if we have data to display
            if (methodRevenue == null || methodRevenue.isEmpty()) {
                Log.w(TAG, "No payment method data to display");
                pieChart.setNoDataText("No payment data available");
                pieChart.invalidate();
                return;
            }
            
            // Check if there are non-zero values
            boolean hasNonZeroValues = false;
            for (Double value : methodRevenue.values()) {
                if (value != null && value > 0) {
                    hasNonZeroValues = true;
                    break;
                }
            }
            
            if (!hasNonZeroValues) {
                Log.w(TAG, "All payment methods have zero values");
                pieChart.setNoDataText("No payment data available");
                pieChart.invalidate();
                return;
            }
            
            // Create dataset
            final boolean finalHasNonZeroValues = hasNonZeroValues;
            ArrayList<PieEntry> entries = new ArrayList<>();
            ArrayList<Integer> colors = new ArrayList<>();
            
            for (Map.Entry<String, Double> entry : methodRevenue.entrySet()) {
                if (entry.getValue() != null && entry.getValue() > 0) {
                    String methodKey = entry.getKey();
                    // Handle null payment method keys
                    if (methodKey == null) {
                        methodKey = "Cash"; // Default to cash for null keys
                    }
                    
                    String normalizedMethod = normalizePaymentMethod(methodKey);
                    entries.add(new PieEntry(entry.getValue().floatValue(), normalizedMethod));
                    
                    // Add colors based on payment method
                    if (normalizedMethod.equalsIgnoreCase("Cash")) {
                        colors.add(Color.rgb(76, 175, 80)); // Green
                    } else if (normalizedMethod.equalsIgnoreCase("Card")) {
                        colors.add(Color.rgb(33, 150, 243)); // Blue
                    } else if (normalizedMethod.equalsIgnoreCase("Online")) {
                        colors.add(Color.rgb(156, 39, 176)); // Purple
                    } else {
                        colors.add(Color.rgb(255, 152, 0)); // Orange
                    }
                }
            }
            
            // Configure chart
            pieChart.getDescription().setEnabled(false);
            pieChart.setExtraOffsets(5, 10, 5, 5);
            pieChart.setDragDecelerationFrictionCoef(0.95f);
            pieChart.setCenterText("Payment\nMethods");
            pieChart.setCenterTextSize(14f);
            pieChart.setDrawHoleEnabled(true);
            pieChart.setHoleColor(Color.WHITE);
            pieChart.setTransparentCircleColor(Color.WHITE);
            pieChart.setTransparentCircleAlpha(110);
            pieChart.setHoleRadius(58f);
            pieChart.setTransparentCircleRadius(61f);
            pieChart.setDrawCenterText(true);
            pieChart.setRotationAngle(0);
            pieChart.setRotationEnabled(true);
            pieChart.setHighlightPerTapEnabled(true);
            pieChart.setEntryLabelColor(Color.WHITE);
            pieChart.setEntryLabelTextSize(12f);
            
            // Create and configure dataset
            PieDataSet dataSet = new PieDataSet(entries, "Payment Methods");
            dataSet.setColors(colors);
            dataSet.setSliceSpace(3f);
            dataSet.setSelectionShift(5f);
            dataSet.setValueLinePart1OffsetPercentage(80f);
            dataSet.setValueLinePart1Length(0.2f);
            dataSet.setValueLinePart2Length(0.4f);
            dataSet.setYValuePosition(PieDataSet.ValuePosition.OUTSIDE_SLICE);
            dataSet.setValueTextColor(Color.BLACK);
            
            // Create and format data
            PieData data = new PieData(dataSet);
            data.setValueFormatter(new ValueFormatter() {
                @Override
                public String getFormattedValue(float value) {
                    if (!finalHasNonZeroValues) return "";
                    return String.format("%.1f%%", value);
                }
            });
            data.setValueTextSize(11f);
            
            // Set data and refresh chart
            pieChart.setData(data);
            pieChart.getLegend().setEnabled(true);
            pieChart.getLegend().setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
            pieChart.getLegend().setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
            pieChart.getLegend().setOrientation(Legend.LegendOrientation.HORIZONTAL);
            pieChart.getLegend().setDrawInside(false);
            pieChart.getLegend().setTextSize(12f);
            
            // Refresh chart
            pieChart.invalidate();
            pieChart.setVisibility(View.VISIBLE);
            
            Log.d(TAG, "Payment methods chart updated with " + entries.size() + " entries");
            
        } catch (Exception e) {
            Log.e(TAG, "Error updating payment methods chart: " + e.getMessage(), e);
        }
    }
    
    private void updateDailyRevenueChart(List<BillModel> bills) {
        try {
            // Check if view exists
            if (getView() == null) {
                Log.e(TAG, "View is null, cannot update daily revenue chart");
                return;
            }
            
            // Get chart from view
            LineChart lineChart = getView().findViewById(R.id.lineChartRevenue);
            if (lineChart == null) {
                Log.e(TAG, "Line chart view not found");
                return;
            }
            
            // Clear existing data
            lineChart.clear();
            
            // Check for data
            if (bills == null || bills.isEmpty()) {
                Log.w(TAG, "No bill data to display in chart");
                lineChart.setNoDataText("No revenue data available");
                lineChart.invalidate();
                return;
            }
            
            // Group bills by date
            Map<String, Double> dailyRevenue = new TreeMap<>();
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM", Locale.getDefault());
            
            // Process each bill
            for (BillModel bill : bills) {
                if (bill == null) continue;
                
                Date billDate;
                if (bill.getBillTime() != null) {
                    billDate = bill.getBillTime().toDate();
                } else if (bill.getTimestamp() > 0) {
                    billDate = new Date(bill.getTimestamp());
                } else {
                    continue; // Skip bills with no timestamp
                }
                
                String dateKey = dateFormat.format(billDate);
                Double currentAmount = dailyRevenue.getOrDefault(dateKey, 0.0);
                dailyRevenue.put(dateKey, currentAmount + bill.getTotalAmount());
            }
            
            // Create chart entries
            List<Entry> entries = new ArrayList<>();
            List<String> labels = new ArrayList<>();
            
            // Convert map to entries
            int index = 0;
            for (Map.Entry<String, Double> entry : dailyRevenue.entrySet()) {
                entries.add(new Entry(index, entry.getValue().floatValue()));
                labels.add(entry.getKey());
                index++;
            }
            
            // Configure chart if we have data
            if (!entries.isEmpty()) {
                // Create dataset
                LineDataSet dataSet = new LineDataSet(entries, "Daily Revenue");
                dataSet.setColor(Color.rgb(65, 105, 225)); // Royal blue
                dataSet.setLineWidth(2f);
                dataSet.setCircleColor(Color.rgb(65, 105, 225));
                dataSet.setCircleRadius(4f);
                dataSet.setDrawCircleHole(true);
                dataSet.setValueTextSize(10f);
                dataSet.setDrawFilled(true);
                dataSet.setFillColor(Color.rgb(135, 206, 250)); // Light sky blue
                dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
                dataSet.setDrawValues(true);
                dataSet.setValueFormatter(new ValueFormatter() {
                    @Override
                    public String getFormattedValue(float value) {
                        return currencyFormat.format(value);
                    }
                });
                
                // Create line data
                LineData lineData = new LineData(dataSet);
                
                // Configure chart
                lineChart.setData(lineData);
                lineChart.getDescription().setEnabled(false);
                lineChart.getLegend().setEnabled(true);
                lineChart.getAxisRight().setEnabled(false);
                
                // Configure X axis
                XAxis xAxis = lineChart.getXAxis();
                xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
                xAxis.setDrawGridLines(false);
                xAxis.setGranularity(1f);
                xAxis.setLabelCount(Math.min(5, labels.size()));
                xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
                
                // Configure Y axis
                YAxis leftAxis = lineChart.getAxisLeft();
                leftAxis.setDrawGridLines(true);
                leftAxis.setAxisMinimum(0f);
                
                // Animate and refresh
                lineChart.animateX(1000);
                lineChart.invalidate();
                lineChart.setVisibility(View.VISIBLE);
                
                Log.d(TAG, "Daily revenue chart updated with " + entries.size() + " data points");
            } else {
                lineChart.setNoDataText("No revenue data available");
                lineChart.invalidate();
            }
            
        } catch (Exception e) {
            Log.e(TAG, "Error updating daily revenue chart: " + e.getMessage(), e);
        }
    }
    
    private void showEmptyState() {
        tvTotalRevenue.setText(currencyFormat.format(0));
        tvTotalOrders.setText("0");
        tvAvgOrderValue.setText(currencyFormat.format(0));
        tvTotalDiscounts.setText(currencyFormat.format(0));
        
        transactionAdapter.updateData(new ArrayList<>());
        
        lineChartRevenue.setNoDataText("No food bill data available for the selected period");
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
        Log.d(TAG, "FoodBillsFragment onResume called");
        
        // Initialize BillsManager if needed
        if (billsManager == null) {
            billsManager = BillsManager.getInstance(getContext());
        }
        
        // Check if we have data, insert test data if empty
        insertTestFoodBillsIfEmpty();
        
        // Refresh data when fragment becomes visible again
        loadFoodBillsData();
    }

    /**
     * Convert different payment method names to standard categories
     */
    private String normalizePaymentMethod(String paymentMethod) {
        // Use the central payment method normalizer from BillsManager
        String normalized = BillsManager.normalizePaymentMethod(paymentMethod);
        
        // Convert to Title Case for display purposes
        if (normalized.equals("CASH")) {
            return "Cash";
        } else if (normalized.equals("CARD")) {
            return "Card";
        } else if (normalized.equals("ONLINE")) {
            return "Online";
        }
        
        return "Cash"; // Default
    }

    private void insertTestFoodBillsIfEmpty() {
        if (billsManager == null) {
            billsManager = BillsManager.getInstance(getContext());
        }
        
        Log.d(TAG, "Checking if food bills database is empty");
        
        billsManager.getAllBills(false, new BillsManager.BillsListCallback() {
            @Override
            public void onSuccess(List<BillModel> bills) {
                if (bills == null || bills.isEmpty()) {
                    Log.d(TAG, "No food bills found, inserting test data");
                    insertTestFoodBills();
                } else {
                    Log.d(TAG, "Food bills database already has " + bills.size() + " bills, not inserting test data");
                }
            }
            
            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error checking food bills database: " + e.getMessage(), e);
                // Try to insert test data anyway
                insertTestFoodBills();
            }
        });
    }

    private void insertTestFoodBills() {
        try {
            // Create sample food bills
            for (int i = 1; i <= 5; i++) {
                BillModel bill = new BillModel();
                bill.setBillId("F" + System.currentTimeMillis() + i);
                bill.setOrderId("ORDER-" + (1000 + i));
                bill.setTableNumber("Table " + i);
                bill.setSubtotal(i * 100.0);
                bill.setDiscountPercentage(5.0);
                bill.setDiscountAmount(i * 5.0);
                bill.setCgstRate(9.0);
                bill.setCgstAmount(i * 9.0);
                bill.setSgstRate(9.0);
                bill.setSgstAmount(i * 9.0);
                bill.setTaxAmount(i * 18.0);
                bill.setTotalAmount(i * 100.0 - i * 5.0 + i * 18.0);
                
                // Use different payment methods for variety
                switch (i % 3) {
                    case 0:
                        bill.setPaymentMethod("Cash");
                        break;
                    case 1:
                        bill.setPaymentMethod("Card");
                        break;
                    case 2:
                        bill.setPaymentMethod("Online");
                        break;
                }
                
                bill.setPaymentStatus("Paid");
                bill.setTimestamp(System.currentTimeMillis() - (i * 24 * 60 * 60 * 1000)); // Spread over days
                bill.setRoomBill(false); // It's a food bill
                
                // Add items to the bill
                List<Map<String, Object>> items = new ArrayList<>();
                for (int j = 1; j <= 3; j++) {
                    Map<String, Object> item = new HashMap<>();
                    item.put("name", "Food Item " + j);
                    item.put("price", j * 25.0);
                    item.put("quantity", 1.0);
                    items.add(item);
                }
                bill.setItems(items);
                
                // Save the bill
                billsManager.saveBill(bill, new BillsManager.BillCallback() {
                    @Override
                    public void onSuccess(String billId) {
                        Log.d(TAG, "Test food bill saved with ID: " + billId);
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        Log.e(TAG, "Error saving test food bill: " + e.getMessage(), e);
                    }
                });
            }
            
            // After inserting test data, reload the page
            new android.os.Handler().postDelayed(() -> {
                if (getActivity() != null && !getActivity().isFinishing() && isAdded()) {
                    loadFoodBillsData();
                    Toast.makeText(getContext(), "Test food bills created", Toast.LENGTH_SHORT).show();
                }
            }, 1000);
            
        } catch (Exception e) {
            Log.e(TAG, "Error inserting test food bills: " + e.getMessage(), e);
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setHasOptionsMenu(true); // Enable options menu in this fragment
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
        inflater.inflate(R.menu.menu_finance_items, menu);
        
        // Add a menu item to remove test transactions
        menu.add(Menu.NONE, R.id.action_remove_test_transactions, Menu.NONE, "Remove Test Transactions");
        
        super.onCreateOptionsMenu(menu, inflater);
    }
    
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_remove_test_transactions) {
            showRemoveTestTransactionsDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
    
    /**
     * Show confirmation dialog before removing test transactions
     */
    private void showRemoveTestTransactionsDialog() {
        new MaterialAlertDialogBuilder(requireContext())
            .setTitle("Remove Test Transactions")
            .setMessage("This will remove all test food bill transactions from the database. This action cannot be undone. Continue?")
            .setPositiveButton("Yes, Remove", (dialog, which) -> {
                removeTestTransactions();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
    
    /**
     * Remove test transactions using FoodTransactionHandler
     */
    private void removeTestTransactions() {
        // Show loading indicator
        View rootView = getView();
        if (rootView == null) return;
        
        // Show a snackbar with progress indicator
        Snackbar snackbar = Snackbar.make(rootView, "Removing test transactions...", Snackbar.LENGTH_INDEFINITE);
        snackbar.show();
        
        // Create FoodTransactionHandler and call removeTestTransactions
        FoodTransactionHandler handler = new FoodTransactionHandler(requireContext());
        handler.removeTestTransactions(new FoodTransactionHandler.TransactionCallback() {
            @Override
            public void onSuccess(String result) {
                if (getActivity() == null || !isAdded()) return;
                
                // Dismiss the snackbar
                snackbar.dismiss();
                
                // Show success message
                Snackbar.make(rootView, "Test transactions removed successfully", Snackbar.LENGTH_LONG).show();
                
                // Refresh data
                if (getActivity() instanceof com.example.hotelmanagement.activities.FinanceDashboardActivity) {
                    ((com.example.hotelmanagement.activities.FinanceDashboardActivity) getActivity()).syncBillData();
                } else {
                    // Manually reload data if needed
                    loadFoodBillsData();
                }
            }
            
            @Override
            public void onError(Exception e) {
                if (getActivity() == null || !isAdded()) return;
                
                // Dismiss the snackbar
                snackbar.dismiss();
                
                // Show error message
                Snackbar.make(rootView, "Error removing test transactions: " + e.getMessage(), Snackbar.LENGTH_LONG).show();
                Log.e(TAG, "Error removing test transactions", e);
            }
        });
    }
} 