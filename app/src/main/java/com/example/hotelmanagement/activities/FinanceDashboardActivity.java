package com.example.hotelmanagement.activities;

import static com.example.hotelmanagement.utils.ExportUtils.exportToCSV;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.PopupMenu;
import android.app.ProgressDialog;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.view.Gravity;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.TransactionAdapter;
import com.example.hotelmanagement.firebase.BillFirebaseHelper;
import com.example.hotelmanagement.firebase.BillFirebaseHelper.OnBillFetchedListener;
import com.example.hotelmanagement.models.BillModel;
import com.example.hotelmanagement.utils.CurrencyUtils;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.PercentFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.utils.ColorTemplate;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.firebase.Timestamp;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import android.widget.ArrayAdapter;
import android.widget.NumberPicker;

import com.example.hotelmanagement.utils.ExportUtils;
import com.example.hotelmanagement.database.BillsManager;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;

public class FinanceDashboardActivity extends AppCompatActivity implements TransactionAdapter.OnBillClickListener {

    private static final String TAG = "FinanceDashboardActivity";
    
    // UI elements
    private TextView tvTotalRevenue, tvStartDate, tvEndDate, tvSelectedMonthYear;
    private TextView tvCashRevenue, tvCardRevenue, tvDigitalRevenue;
    private TextView tvTotalBills, tvAvgOrderValue;
    private CircularProgressIndicator progressIndicator, progressBarInsideScroll;
    private PieChart pieChartRevenue, pieChartPaymentMethods;
    private MaterialButton btnSelectStartDate, btnSelectEndDate, btnViewAllBills;
    private MaterialButton btnSelectMonth, btnCustomRange, btnPresetRange, btnOpenMonthYearPicker;
    private MaterialButton btnExportPDF, btnExportCSV, btnGenerateFullReport;
    private MaterialCardView cardDateRange;
    private RecyclerView recyclerViewRecentTransactions;
    private Spinner spinnerDatePresets;
    private LinearLayout layoutCustomDateRange, layoutMonthYearPicker;
    private com.github.mikephil.charting.charts.LineChart lineChartTransactionGrowth;
    private com.google.android.material.chip.ChipGroup chipGroupPaymentTypes;
    private com.google.android.material.chip.Chip chipAll, chipCash, chipCard, chipOnline;
    private TextView tvTransactionGrowthPeriod;
    private TextView tvSummaryPeriod, tvSummaryTotalRevenue, tvSummaryTransactionCount, tvSummaryAvgBillValue, tvSummaryGrowthRate;
    
    // ViewPager and TabLayout
    private androidx.viewpager2.widget.ViewPager2 viewPager;
    private com.google.android.material.tabs.TabLayout tabLayout;
    private com.example.hotelmanagement.adapters.FinanceViewPagerAdapter viewPagerAdapter;
    private MaterialCardView cardBillCategories;
    
    // Date selection mode
    private enum DateSelectionMode {
        PRESET, CUSTOM_RANGE, MONTH_YEAR
    }
    private DateSelectionMode currentDateSelectionMode = DateSelectionMode.CUSTOM_RANGE;
    
    // Payment filter
    private Set<String> selectedPaymentTypes = new HashSet<>();
    private boolean isAllPaymentTypesSelected = true;
    
    // Bill category filter
    /**
     * Bill category enum for filtering
     */
    public enum BillCategory {
        ALL, ROOM, FOOD
    }
    private BillCategory currentBillCategory = BillCategory.ALL;
    
    // Adapters
    private TransactionAdapter transactionAdapter;
    
    // Data
    private Calendar startDateCalendar, endDateCalendar;
    private List<BillModel> recentBills;
    private List<BillModel> filteredBills;
    private DatePickerDialog startDatePicker, endDatePicker;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
    private BillsManager billsManager;
    
    private Button btnExport;
    
    // Constants
    private static final String EXTRA_BILL_ID = "extra_bill_id";
    private static final String EXTRA_DATE_START = "extra_date_start";
    private static final String EXTRA_DATE_END = "extra_date_end";
    private static final String EXTRA_IS_ROOM_BILL = "is_room_bill";
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        try {
            super.onCreate(savedInstanceState);
            setContentView(R.layout.activity_finance_dashboard);
            
            // Initialize BillsManager
            billsManager = BillsManager.getInstance(this);
            
            // Initialize calendar objects for date filtering
            startDateCalendar = Calendar.getInstance();
            startDateCalendar.add(Calendar.MONTH, -1); // Default to last month
            endDateCalendar = Calendar.getInstance();   // Today
            
            // Initialize collections
            recentBills = new ArrayList<>();
            filteredBills = new ArrayList<>();
            selectedPaymentTypes = new HashSet<>();
            
            // Set up date range selectors first
            setupDateRangeSelectors();
            
            // Set up basic views 
            setupBasicViews();
            
            // Set up the bill category tabs
            setupBillCategoryTabs();
            
            // Setup empty charts to prevent crashes during data loading
            checkChartsInitialization();
            
            // Check if specific bill ID was passed
            String billId = getIntent().getStringExtra(EXTRA_BILL_ID);
            if (billId != null && !billId.isEmpty()) {
                // Load specific bill
                Log.d(TAG, "Bill ID passed: " + billId);
                fetchFinancialData();
            } else {
                // Check for date range parameters from intent
                long startDateMillis = getIntent().getLongExtra(EXTRA_DATE_START, -1);
                long endDateMillis = getIntent().getLongExtra(EXTRA_DATE_END, -1);
                
                if (startDateMillis != -1 && endDateMillis != -1) {
                    // Use specified date range
                    startDateCalendar.setTimeInMillis(startDateMillis);
                    endDateCalendar.setTimeInMillis(endDateMillis);
                    
                    // Update date displays
                    tvStartDate.setText(dateFormat.format(startDateCalendar.getTime()));
                    tvEndDate.setText(dateFormat.format(endDateCalendar.getTime()));
                }
                
                // Normal loading of all financial data
                loadAllFinancialData();
            }
            
            // Set up notification for low stock items
            setupLowStockNotifications();
        } catch (Exception e) {
            Log.e(TAG, "Error in onCreate: " + e.getMessage(), e);
            Toast.makeText(this, "Error initializing Finance Dashboard: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * Setup date range selectors with proper validation
     */
    private void setupDateRangeSelectors() {
        try {
            // Initialize date selection views if not already done
            if (tvStartDate == null) tvStartDate = findViewById(R.id.tvStartDate);
            if (tvEndDate == null) tvEndDate = findViewById(R.id.tvEndDate);
            if (btnSelectStartDate == null) btnSelectStartDate = findViewById(R.id.btnSelectStartDate);
            if (btnSelectEndDate == null) btnSelectEndDate = findViewById(R.id.btnSelectEndDate);
            
            // Initialize date range layouts
            layoutCustomDateRange = findViewById(R.id.layoutCustomDateRange);
            
            // Initialize date calendars with correct values
            // Start date: 1 month ago from today (beginning of day)
            Calendar today = Calendar.getInstance();
            startDateCalendar = Calendar.getInstance();
            startDateCalendar.add(Calendar.MONTH, -1); // Default to 1 month ago
            startDateCalendar.set(Calendar.HOUR_OF_DAY, 0);
            startDateCalendar.set(Calendar.MINUTE, 0);
            startDateCalendar.set(Calendar.SECOND, 0);
            startDateCalendar.set(Calendar.MILLISECOND, 0);
            
            // End date: today (end of day)
            endDateCalendar = Calendar.getInstance();
            endDateCalendar.set(Calendar.HOUR_OF_DAY, 23);
            endDateCalendar.set(Calendar.MINUTE, 59);
            endDateCalendar.set(Calendar.SECOND, 59);
            endDateCalendar.set(Calendar.MILLISECOND, 999);
            
            // Ensure dates are in correct order
            if (startDateCalendar.after(endDateCalendar)) {
                Log.w(TAG, "Start date is after end date during initialization, fixing...");
                startDateCalendar.setTime(endDateCalendar.getTime());
                startDateCalendar.add(Calendar.MONTH, -1);
                startDateCalendar.set(Calendar.HOUR_OF_DAY, 0);
                startDateCalendar.set(Calendar.MINUTE, 0);
                startDateCalendar.set(Calendar.SECOND, 0);
                startDateCalendar.set(Calendar.MILLISECOND, 0);
            }
            
            // Debug log the initial date range
            Log.d(TAG, "Initial date range: " + 
                  dateFormat.format(startDateCalendar.getTime()) + " to " + 
                  dateFormat.format(endDateCalendar.getTime()));
            
            // Update UI with correct dates
            if (tvStartDate != null) {
                tvStartDate.setText(dateFormat.format(startDateCalendar.getTime()));
            }
            
            if (tvEndDate != null) {
                tvEndDate.setText(dateFormat.format(endDateCalendar.getTime()));
            }
            
            // Set click listeners for date selection buttons
            if (btnSelectStartDate != null) {
                btnSelectStartDate.setOnClickListener(v -> showDatePickerDialog(true));
            }
            
            if (btnSelectEndDate != null) {
                btnSelectEndDate.setOnClickListener(v -> showDatePickerDialog(false));
            }
            
            // Make sure date range card is visible
            cardDateRange = findViewById(R.id.cardDateRange);
            if (cardDateRange != null) {
                cardDateRange.setVisibility(View.VISIBLE);
            }
            
        } catch (Exception e) {
            Log.e(TAG, "Error setting up date range selectors: " + e.getMessage(), e);
        }
    }
    
    /**
     * Setup only essential views needed for basic functionality
     * This ensures at least the UI will load even if data fails
     */
    private void setupBasicViews() {
        try {
            // Set up toolbar - Fix action bar/toolbar conflict
            Toolbar toolbar = findViewById(R.id.toolbar);
            if (toolbar != null) {
                try {
                    // Check if there's already an action bar
                    if (getSupportActionBar() == null) {
                        setSupportActionBar(toolbar);
                    }
                    
                    // Configure action bar
                    if (getSupportActionBar() != null) {
                        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
                        getSupportActionBar().setDisplayShowHomeEnabled(true);
                        getSupportActionBar().setTitle("Finance Dashboard");
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error setting up toolbar: " + e.getMessage(), e);
                    // Continue with setup even if toolbar fails
                }
            }
            
            // Initialize the progress indicators
            progressIndicator = findViewById(R.id.progressBar);
            progressBarInsideScroll = findViewById(R.id.progressBarInsideScroll);
            
            // Initialize all charts
            pieChartRevenue = findViewById(R.id.pieChartRevenue);
            pieChartPaymentMethods = findViewById(R.id.pieChartPaymentMethods);
            lineChartTransactionGrowth = findViewById(R.id.lineChartTransactionGrowth);
            
            // Setup empty charts to prevent crashes
            setupEmptyCharts();
            
            // Initialize transaction views
            recyclerViewRecentTransactions = findViewById(R.id.recyclerViewRecentTransactions);
            if (recyclerViewRecentTransactions != null) {
                recyclerViewRecentTransactions.setLayoutManager(new LinearLayoutManager(this));
                transactionAdapter = new TransactionAdapter(this, new ArrayList<>(), this);
                recyclerViewRecentTransactions.setAdapter(transactionAdapter);
            }
            
            // Initialize all text views
            tvTotalRevenue = findViewById(R.id.tvTotalRevenue);
            tvTotalBills = findViewById(R.id.tvTotalBills);
            tvAvgOrderValue = findViewById(R.id.tvAvgOrderValue);
            tvCashRevenue = findViewById(R.id.tvCashRevenue);
            tvCardRevenue = findViewById(R.id.tvCardRevenue);
            tvDigitalRevenue = findViewById(R.id.tvOnlineRevenue);
            
            // Initialize date selection views
            // NOTE: These are already initialized in setupDateRangeSelectors() method
            // Removing duplicate initialization to fix the issue
            
            // Initialize payment type filters
            chipGroupPaymentTypes = findViewById(R.id.chipGroupPaymentTypes);
            chipAll = findViewById(R.id.chipAll);
            chipCash = findViewById(R.id.chipCash);
            chipCard = findViewById(R.id.chipCard);
            chipOnline = findViewById(R.id.chipOnline);
            
            // Initialize summary views
            tvSummaryPeriod = findViewById(R.id.tvSummaryPeriod);
            tvSummaryTotalRevenue = findViewById(R.id.tvSummaryTotalRevenue);
            tvSummaryTransactionCount = findViewById(R.id.tvSummaryTransactionCount);
            tvSummaryAvgBillValue = findViewById(R.id.tvSummaryAvgBillValue);
            tvSummaryGrowthRate = findViewById(R.id.tvSummaryGrowthRate);
            
            // Initialize export buttons
            btnExportPDF = findViewById(R.id.btnExportPDF);
            btnExportCSV = findViewById(R.id.btnExportCSV);
            btnGenerateFullReport = findViewById(R.id.btnGenerateFullReport);
            
            // Setup click listeners for export buttons
            if (btnExportPDF != null) {
                btnExportPDF.setOnClickListener(v -> exportAsPDF());
            }
            
            if (btnExportCSV != null) {
                btnExportCSV.setOnClickListener(v -> exportToCSV());
            }
            
            if (btnGenerateFullReport != null) {
                btnGenerateFullReport.setOnClickListener(v -> generateComprehensiveReport());
            }
            
            // Setup payment type filters
            setupPaymentTypeFilter();
            
            // Setup bill category filter
            setupBillCategoryFilter();
            
            // Make sure all components are visible
            ensureAllComponentsVisible();
            
        } catch (Exception e) {
            Log.e(TAG, "Error in setupBasicViews: " + e.getMessage(), e);
            Toast.makeText(this, "Error initializing dashboard: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    
    private void showDatePickerDialog(boolean isStartDate) {
        try {
            // Get the calendar instance for the current date selection
            final Calendar calendar = isStartDate ? startDateCalendar : endDateCalendar;
            
            // Create a debug format for detailed timestamps
            final SimpleDateFormat debugFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault());
            
            Log.d(TAG, "Showing date picker for " + (isStartDate ? "start" : "end") + " date");
            Log.d(TAG, "Current date range: Start=" + debugFormat.format(startDateCalendar.getTime()) + 
                  ", End=" + debugFormat.format(endDateCalendar.getTime()));
            
            // Create DatePickerDialog with proper date setup
            DatePickerDialog datePickerDialog = new DatePickerDialog(
                    this,
                    (view, year, month, dayOfMonth) -> {
                        try {
                            // Log the date picked by user
                            Log.d(TAG, "Date picked: year=" + year + ", month=" + month + ", day=" + dayOfMonth);
                            
                            // Create a new Calendar instance to avoid reference issues
                            Calendar selectedCalendar = Calendar.getInstance();
                            selectedCalendar.set(Calendar.YEAR, year);
                            selectedCalendar.set(Calendar.MONTH, month);
                            selectedCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                            
                            // Handle start date selection
                            if (isStartDate) {
                                // Set to beginning of day
                                selectedCalendar.set(Calendar.HOUR_OF_DAY, 0);
                                selectedCalendar.set(Calendar.MINUTE, 0);
                                selectedCalendar.set(Calendar.SECOND, 0);
                                selectedCalendar.set(Calendar.MILLISECOND, 0);
                                
                                // Check if selected date is after end date
                                if (selectedCalendar.after(endDateCalendar)) {
                                    Toast.makeText(FinanceDashboardActivity.this,
                                            "Start date cannot be after end date. Adjusting end date.",
                                            Toast.LENGTH_SHORT).show();
                                    
                                    // Set end date to selected date (end of day)
                                    endDateCalendar = (Calendar) selectedCalendar.clone();
                                    endDateCalendar.set(Calendar.HOUR_OF_DAY, 23);
                                    endDateCalendar.set(Calendar.MINUTE, 59);
                                    endDateCalendar.set(Calendar.SECOND, 59);
                                    endDateCalendar.set(Calendar.MILLISECOND, 999);
                                    
                                    // Update end date display
                                    if (tvEndDate != null) {
                                        tvEndDate.setText(dateFormat.format(endDateCalendar.getTime()));
                                    }
                                }
                                
                                // Update start date
                                startDateCalendar = selectedCalendar;
                                
                                // Update display
                                if (tvStartDate != null) {
                                    tvStartDate.setText(dateFormat.format(startDateCalendar.getTime()));
                                }
                            } 
                            // Handle end date selection
                            else {
                                // Set to end of day
                                selectedCalendar.set(Calendar.HOUR_OF_DAY, 23);
                                selectedCalendar.set(Calendar.MINUTE, 59);
                                selectedCalendar.set(Calendar.SECOND, 59);
                                selectedCalendar.set(Calendar.MILLISECOND, 999);
                                
                                // Check if selected date is before start date
                                if (selectedCalendar.before(startDateCalendar)) {
                                    Toast.makeText(FinanceDashboardActivity.this,
                                            "End date cannot be before start date. Adjusting start date.",
                                            Toast.LENGTH_SHORT).show();
                                    
                                    // Set start date to selected date (beginning of day)
                                    startDateCalendar = (Calendar) selectedCalendar.clone();
                                    startDateCalendar.set(Calendar.HOUR_OF_DAY, 0);
                                    startDateCalendar.set(Calendar.MINUTE, 0);
                                    startDateCalendar.set(Calendar.SECOND, 0);
                                    startDateCalendar.set(Calendar.MILLISECOND, 0);
                                
                                    // Update start date display
                                    if (tvStartDate != null) {
                                        tvStartDate.setText(dateFormat.format(startDateCalendar.getTime()));
                                    }
                                }
                                
                                // Update end date
                                endDateCalendar = selectedCalendar;
                                
                                // Update display
                                if (tvEndDate != null) {
                                    tvEndDate.setText(dateFormat.format(endDateCalendar.getTime()));
                                }
                            }
                            
                            // Validate date range again to ensure they're consistent
                            if (startDateCalendar.after(endDateCalendar)) {
                                Log.e(TAG, "CRITICAL ERROR: Start date is still after end date after adjustment! Fixing...");
                                // Force correct the dates as a failsafe
                                Calendar tempCal = (Calendar) endDateCalendar.clone();
                                tempCal.set(Calendar.HOUR_OF_DAY, 0);
                                tempCal.set(Calendar.MINUTE, 0);
                                tempCal.set(Calendar.SECOND, 0);
                                tempCal.set(Calendar.MILLISECOND, 0);
                                startDateCalendar = tempCal;
                                
                                if (tvStartDate != null) {
                                    tvStartDate.setText(dateFormat.format(startDateCalendar.getTime()));
                                }
                                
                                Toast.makeText(FinanceDashboardActivity.this,
                                        "Date range corrected to ensure valid selection",
                                        Toast.LENGTH_SHORT).show();
                            }
                            
                            // Log final date range
                            Log.d(TAG, "Final date range: " + 
                              dateFormat.format(startDateCalendar.getTime()) + " to " + 
                              dateFormat.format(endDateCalendar.getTime()));
                        
                            // Update summary period text
                            if (tvSummaryPeriod != null) {
                                tvSummaryPeriod.setText(String.format("Period: %s to %s", 
                                                     dateFormat.format(startDateCalendar.getTime()), 
                                                     dateFormat.format(endDateCalendar.getTime())));
                            }
                            
                            // Fetch data with new date range
                            fetchFinancialData();
                        } catch (Exception e) {
                            Log.e(TAG, "Error processing date selection: " + e.getMessage(), e);
                            Toast.makeText(FinanceDashboardActivity.this, 
                                    "Error setting date: " + e.getMessage(), 
                                    Toast.LENGTH_SHORT).show();
                        }
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
            );
            
            // Show the dialog
            datePickerDialog.show();
            
        } catch (Exception e) {
            Log.e(TAG, "Error showing date picker: " + e.getMessage(), e);
            Toast.makeText(this, "Error showing date picker", Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * Main method to fetch financial data
     */
    private void fetchFinancialData() {
        try {
            Log.d(TAG, "Fetching financial data");
            
            // Show progress indicator
            showProgressIndicator();
            
            // Check for a specific bill ID passed to the activity
            String billId = getIntent().getStringExtra(EXTRA_BILL_ID);
            if (billId != null && !billId.isEmpty()) {
                Log.d(TAG, "Looking up specific bill: " + billId);
                
                // Is it a room bill or food bill?
                boolean isRoomBill = getIntent().getBooleanExtra(EXTRA_IS_ROOM_BILL, false);
                
                // Get the bill by ID
                billsManager.getBillById(billId, isRoomBill, new BillsManager.BillsListCallback() {
                    @Override
                    public void onSuccess(List<BillModel> bills) {
                        if (bills != null && !bills.isEmpty()) {
                            BillModel bill = bills.get(0);
                            Log.d(TAG, "Found bill: " + bill.getBillId());
                            
                            // Update UI for single bill view
                            processFetchedBills(bills);
                        } else {
                            Log.e(TAG, "Bill with ID " + billId + " not found");
                            Toast.makeText(FinanceDashboardActivity.this, 
                                         "Bill not found: " + billId, 
                                         Toast.LENGTH_SHORT).show();
                            
                            // Load all financial data as fallback
                            loadAllFinancialData();
                        }
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        Log.e(TAG, "Error getting bill by ID: " + e.getMessage(), e);
                        Toast.makeText(FinanceDashboardActivity.this, 
                                     "Error loading bill: " + e.getMessage(), 
                                     Toast.LENGTH_SHORT).show();
                        
                        // Load all financial data as fallback
                        loadAllFinancialData();
                    }
                });
            } else {
                // Load all financial data for the dashboard
                loadAllFinancialData();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in fetchFinancialData: " + e.getMessage(), e);
            hideProgressIndicator();
            showErrorMessage("Error loading financial data: " + e.getMessage());
        }
    }

    private String normalizePaymentType(String paymentType) {
        return BillsManager.normalizePaymentMethod(paymentType);
    }
    
    /**
     * Loads all financial data for the dashboard
     */
    private void loadAllFinancialData() {
        try {
            Log.d(TAG, "Loading all financial data...");
            
            // Show progress indicator
            if (progressIndicator != null) {
                progressIndicator.setVisibility(View.VISIBLE);
            }
            
            Date startDate = startDateCalendar.getTime();
            Date endDate = endDateCalendar.getTime();
            
            // Log the date range for debugging
            SimpleDateFormat logFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            Log.d(TAG, "Date range for financial data: " + logFormat.format(startDate) + " to " + logFormat.format(endDate));
            
            if (currentBillCategory == BillCategory.ALL) {
                // Get all bills within date range
                Log.d(TAG, "Loading ALL bill categories from date range");
                billsManager.getBillsByDateRange(startDate, endDate, new BillsManager.BillsListCallback() {
                    @Override
                    public void onSuccess(List<BillModel> bills) {
                        Log.d(TAG, "Successfully loaded " + (bills != null ? bills.size() : 0) + " bills (all categories)");
                        if (bills != null && bills.size() > 0) {
                            // Log some details of the first few bills for debugging
                            for (int i = 0; i < Math.min(bills.size(), 3); i++) {
                                BillModel bill = bills.get(i);
                                Log.d(TAG, "Bill " + i + ": ID=" + bill.getBillId() + 
                                      ", isRoomBill=" + bill.isRoomBill() + 
                                      ", Amount=" + bill.getTotalAmount() + 
                                      ", Date=" + (bill.getBillTime() != null ? bill.getBillTime().toDate() : "null") +
                                      ", Method=" + bill.getPaymentMethod());
                            }
                        }
                        processFinancialData(bills);
                    }
                    
                @Override
                    public void onError(Exception e) {
                        Log.e(TAG, "Error loading all bills: " + e.getMessage(), e);
                        handleDataLoadError(e);
                    }
                });
            } else if (currentBillCategory == BillCategory.ROOM) {
                // Get only room bills
                Log.d(TAG, "Loading ROOM bills from date range");
                billsManager.getBillsByDateRange(startDate, endDate, true, new BillsManager.BillsListCallback() {
                    @Override
                    public void onSuccess(List<BillModel> bills) {
                        Log.d(TAG, "Successfully loaded " + (bills != null ? bills.size() : 0) + " room bills");
                        processFinancialData(bills);
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        Log.e(TAG, "Error loading room bills: " + e.getMessage(), e);
                        handleDataLoadError(e);
                    }
                });
            } else {
                // Get only food bills
                Log.d(TAG, "Loading FOOD bills from date range");
                billsManager.getBillsByDateRange(startDate, endDate, false, new BillsManager.BillsListCallback() {
                    @Override
                    public void onSuccess(List<BillModel> bills) {
                        Log.d(TAG, "Successfully loaded " + (bills != null ? bills.size() : 0) + " food bills");
                        if (bills != null && bills.size() > 0) {
                            // Log some details of the first few bills for debugging
                            for (int i = 0; i < Math.min(bills.size(), 3); i++) {
                                BillModel bill = bills.get(i);
                                Log.d(TAG, "Food Bill " + i + ": ID=" + bill.getBillId() + 
                                      ", Amount=" + bill.getTotalAmount() + 
                                      ", Date=" + (bill.getBillTime() != null ? bill.getBillTime().toDate() : "null") +
                                      ", Method=" + bill.getPaymentMethod());
                            }
                        } else {
                            Log.w(TAG, "No food bills found in date range");
                            // As a fallback, try to get all food bills without date filter
                            billsManager.getAllBills(false, new BillsManager.BillsListCallback() {
                                @Override
                                public void onSuccess(List<BillModel> allFoodBills) {
                                    Log.d(TAG, "Fallback - found " + (allFoodBills != null ? allFoodBills.size() : 0) + " total food bills without date filter");
                                    if (allFoodBills != null && allFoodBills.size() > 0) {
                                        processFinancialData(allFoodBills);
                                    } else {
                                        processFinancialData(bills); // Process the original empty list
                                    }
                                }
                                
                                @Override
                                public void onError(Exception e) {
                                    Log.e(TAG, "Error in fallback food bills load: " + e.getMessage(), e);
                                    processFinancialData(bills); // Process the original list
                                }
                            });
                        }
                        processFinancialData(bills);
                    }
                
                @Override
                public void onError(Exception e) {
                        Log.e(TAG, "Error loading food bills: " + e.getMessage(), e);
                        handleDataLoadError(e);
                }
            });
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in loadAllFinancialData: " + e.getMessage(), e);
            showErrorState("Failed to load financial data: " + e.getMessage());
            
            // Hide progress indicator
            if (progressIndicator != null) {
                progressIndicator.setVisibility(View.GONE);
            }
        }
    }
    
    /**
     * Process the fetched financial data
     */
    private void processFinancialData(List<BillModel> bills) {
        try {
            if (bills != null && !bills.isEmpty()) {
                Log.d(TAG, "Processing " + bills.size() + " bills");
                
                // Update data structures
                recentBills.clear();
                recentBills.addAll(bills);
                filteredBills.clear();
                filteredBills.addAll(bills);
                
                // Process bills for financial metrics and charts
                processBills(bills);
                
                // Update transaction growth chart
                updateTransactionGrowthChart(bills);
                
                // Load recent transactions
                loadRecentTransactions(bills);
                
                // Show data
                if (progressIndicator != null) {
                    progressIndicator.setVisibility(View.GONE);
                }
                } else {
                Log.d(TAG, "No bills found for the selected date range and filters");
                showEmptyState();
                }
                } catch (Exception e) {
            Log.e(TAG, "Error processing financial data: " + e.getMessage(), e);
            showErrorState("Error processing financial data: " + e.getMessage());
        }
    }
    
    /**
     * Handle error loading data
     */
    private void handleDataLoadError(Exception e) {
        Log.e(TAG, "Error loading financial data: " + e.getMessage(), e);
        showErrorState("Failed to load data: " + e.getMessage());
                
                // Hide progress indicator
                if (progressIndicator != null) {
                    progressIndicator.setVisibility(View.GONE);
        }
        
        // Try to load cached data as a fallback
        loadCachedData();
    }
    
    /**
     * Load recent transactions for display in the RecyclerView
     * @param bills List of bills to display
     */
    private void loadRecentTransactions(List<BillModel> bills) {
        try {
            // Check if RecyclerView exists
            if (recyclerViewRecentTransactions == null) {
                recyclerViewRecentTransactions = findViewById(R.id.recyclerViewRecentTransactions);
                if (recyclerViewRecentTransactions == null) {
                    Log.e(TAG, "RecyclerView for transactions is null");
                return;
                }
            }
            
            // Check if we have bills
            if (bills == null || bills.isEmpty()) {
                Log.d(TAG, "No bills available for transactions view");
                // Show empty state for transactions
                TextView tvNoTransactions = findViewById(R.id.tvNoTransactionsMessage);
                if (tvNoTransactions != null) {
                    tvNoTransactions.setVisibility(View.VISIBLE);
                }
                
                // Empty adapter
                TransactionAdapter emptyAdapter = new TransactionAdapter(this, new ArrayList<>(), this);
                recyclerViewRecentTransactions.setAdapter(emptyAdapter);
                recyclerViewRecentTransactions.setVisibility(View.GONE);
                return;
            }
            
            // Hide no transactions message
            TextView tvNoTransactions = findViewById(R.id.tvNoTransactionsMessage);
            if (tvNoTransactions != null) {
                tvNoTransactions.setVisibility(View.GONE);
            }
            
            // Sort bills by timestamp (newest first)
            List<BillModel> sortedBills = new ArrayList<>(bills);
            sortedBills.sort((a, b) -> {
                long timestampA = a.getTimestamp();
                long timestampB = b.getTimestamp();
                
                if (timestampA == 0 && a.getBillTime() != null) {
                    timestampA = a.getBillTime().toDate().getTime();
                }
                
                if (timestampB == 0 && b.getBillTime() != null) {
                    timestampB = b.getBillTime().toDate().getTime();
                }
                
                return Long.compare(timestampB, timestampA);
            });
            
            // Initialize "View All" button
            Button btnViewAllTransactions = findViewById(R.id.btnViewAllBills);
            if (btnViewAllTransactions != null) {
                // Initially show limited transactions
                List<BillModel> displayBills;
                if (sortedBills.size() > 5 && btnViewAllTransactions.getText().toString().contains("View All")) {
                    displayBills = new ArrayList<>(sortedBills.subList(0, 5));
                    btnViewAllTransactions.setVisibility(View.VISIBLE);
                    btnViewAllTransactions.setOnClickListener(v -> {
                        // Show all transactions
                        TransactionAdapter fullAdapter = new TransactionAdapter(this, sortedBills, this);
                        recyclerViewRecentTransactions.setAdapter(fullAdapter);
                        btnViewAllTransactions.setText("Show Less");
                        fullAdapter.notifyDataSetChanged();
                    });
                } else if (btnViewAllTransactions.getText().toString().contains("Show Less")) {
                    // User clicked "Show Less" - display only 5 transactions
                    displayBills = new ArrayList<>(sortedBills.subList(0, Math.min(5, sortedBills.size())));
                    btnViewAllTransactions.setText("View All");
            } else {
                    // Display all transactions if there are 5 or fewer
                    displayBills = sortedBills;
                    btnViewAllTransactions.setVisibility(sortedBills.size() > 5 ? View.VISIBLE : View.GONE);
                }
                
                // Create adapter with appropriate bills list
                TransactionAdapter adapter = new TransactionAdapter(this, displayBills, this);
                recyclerViewRecentTransactions.setAdapter(adapter);
            } else {
                // Button not found, display all transactions
                TransactionAdapter adapter = new TransactionAdapter(this, sortedBills, this);
                recyclerViewRecentTransactions.setAdapter(adapter);
            }
            
            // Set layout manager if not already set
            if (recyclerViewRecentTransactions.getLayoutManager() == null) {
                recyclerViewRecentTransactions.setLayoutManager(new LinearLayoutManager(this));
            }
            
            // Ensure view is visible
                    recyclerViewRecentTransactions.setVisibility(View.VISIBLE);
            
        } catch (Exception e) {
            Log.e(TAG, "Error loading transactions: " + e.getMessage(), e);
        }
    }
    
    /**
     * Calculate financial trends based on all bills
     */
    private void calculateFinancialTrends(List<BillModel> allBills) {
        try {
            Log.d(TAG, "calculateFinancialTrends started with " + (allBills != null ? allBills.size() : 0) + " bills");
            
            // Find views
            TextView tvTrend = findViewById(R.id.tvRevenueTrend);
            TextView tvTrendValue = findViewById(R.id.tvRevenueTrendValue);
            TextView tvAvgBillValue = findViewById(R.id.tvAvgBillValue);
            TextView tvAvgBillValueChange = findViewById(R.id.tvAvgBillValueChange);
            
            // If views not found, return
            if (tvTrend == null || tvTrendValue == null) {
                Log.e(TAG, "Financial trend views not found in layout");
                return;
            }
            
            // Need at least 2 bills to calculate trends
            if (allBills == null || allBills.size() < 2) {
                tvTrend.setText("Not enough data for trend analysis");
                tvTrendValue.setText("N/A");
                if (tvAvgBillValue != null) tvAvgBillValue.setText(CurrencyUtils.formatToRupees(0));
                if (tvAvgBillValueChange != null) tvAvgBillValueChange.setText("N/A");
                Log.d(TAG, "Not enough bills for trend analysis");
                return;
            }
            
            // Make a copy of bills to avoid modifying the original list
            List<BillModel> billsForTrend = new ArrayList<>();
            
            // Only add bills with valid timestamps and positive amounts
            for (BillModel bill : allBills) {
                if (bill.getBillTime() != null && bill.getTotalAmount() > 0) {
                    billsForTrend.add(bill);
                } else {
                    Log.w(TAG, "Skipping bill with null timestamp or zero amount: " + bill.getBillId());
                }
            }
            
            // Need at least 2 bills with valid timestamps
            if (billsForTrend.size() < 2) {
                tvTrend.setText("Not enough data for trend analysis");
                tvTrendValue.setText("N/A");
                if (tvAvgBillValue != null) tvAvgBillValue.setText(CurrencyUtils.formatToRupees(0));
                if (tvAvgBillValueChange != null) tvAvgBillValueChange.setText("N/A");
                Log.d(TAG, "Not enough bills with valid timestamps for trend analysis");
                return;
            }
            
            // Sort bills by date (oldest first)
            billsForTrend.sort((b1, b2) -> {
                if (b1.getBillTime() == null && b2.getBillTime() == null) return 0;
                if (b1.getBillTime() == null) return -1;
                if (b2.getBillTime() == null) return 1;
                return b1.getBillTime().compareTo(b2.getBillTime());
            });
            
            Log.d(TAG, "Sorted " + billsForTrend.size() + " bills by date for trend analysis");
            
            // Create time periods for analysis
            int totalBills = billsForTrend.size();
            int halfPoint = totalBills / 2;
            
            List<BillModel> olderBills = billsForTrend.subList(0, halfPoint);
            List<BillModel> newerBills = billsForTrend.subList(halfPoint, totalBills);
            
            Log.d(TAG, "Split bills into " + olderBills.size() + " older bills and " + newerBills.size() + " newer bills");
            
            // Calculate total revenue for each period
            double olderRevenue = 0;
            for (BillModel bill : olderBills) {
                olderRevenue += bill.getTotalAmount();
            }
            
            double newerRevenue = 0;
            for (BillModel bill : newerBills) {
                newerRevenue += bill.getTotalAmount();
            }
            
            Log.d(TAG, "Calculated revenue: older period = " + olderRevenue + ", newer period = " + newerRevenue);
            
            // Calculate average bill value for each period
            double olderAvgBill = olderBills.isEmpty() ? 0 : olderRevenue / olderBills.size();
            double newerAvgBill = newerBills.isEmpty() ? 0 : newerRevenue / newerBills.size();
            
            Log.d(TAG, "Calculated average bill: older period = " + olderAvgBill + ", newer period = " + newerAvgBill);
            
            // Calculate percentage changes
            double revenueChange = 0;
            if (olderRevenue > 0) {
                revenueChange = ((newerRevenue - olderRevenue) / olderRevenue) * 100;
            }
            
            double avgBillChange = 0;
            if (olderAvgBill > 0) {
                avgBillChange = ((newerAvgBill - olderAvgBill) / olderAvgBill) * 100;
            }
            
            Log.d(TAG, "Calculated changes: revenue change = " + revenueChange + "%, average bill change = " + avgBillChange + "%");
            
            // Update UI with trend information
            final String trendDirection = revenueChange >= 0 ? "↑" : "↓";
            final int textColor = revenueChange >= 0 ? Color.rgb(76, 175, 80) : Color.rgb(244, 67, 54);
            final double absRevenueChange = Math.abs(revenueChange);
            
            tvTrend.setText("Revenue Trend:");
            tvTrend.setVisibility(View.VISIBLE);
            
            tvTrendValue.setText(String.format(Locale.getDefault(), "%s %.1f%%", trendDirection, absRevenueChange));
            tvTrendValue.setTextColor(textColor);
            tvTrendValue.setVisibility(View.VISIBLE);
            
            Log.d(TAG, "Set revenue trend: " + String.format(Locale.getDefault(), "%s %.1f%%", trendDirection, absRevenueChange));
            
            // Update average bill value trend if view exists
            if (tvAvgBillValue != null && tvAvgBillValueChange != null) {
                tvAvgBillValue.setText(CurrencyUtils.formatToRupees(newerAvgBill));
                tvAvgBillValue.setVisibility(View.VISIBLE);
                
                String avgTrendDirection = avgBillChange >= 0 ? "↑" : "↓";
                int avgTextColor = avgBillChange >= 0 ? Color.rgb(76, 175, 80) : Color.rgb(244, 67, 54);
                
                tvAvgBillValueChange.setText(String.format(Locale.getDefault(), "%s %.1f%%", avgTrendDirection, Math.abs(avgBillChange)));
                tvAvgBillValueChange.setTextColor(avgTextColor);
                tvAvgBillValueChange.setVisibility(View.VISIBLE);
                
                Log.d(TAG, "Set average bill trend: " + String.format(Locale.getDefault(), "%s %.1f%%", avgTrendDirection, Math.abs(avgBillChange)));
            }
            
            Log.d(TAG, "Financial trends calculation completed successfully");
            
        } catch (Exception e) {
            Log.e(TAG, "Error calculating financial trends: " + e.getMessage(), e);
            // Set default values in case of error
            TextView tvTrend = findViewById(R.id.tvRevenueTrend);
            TextView tvTrendValue = findViewById(R.id.tvRevenueTrendValue);
            TextView tvAvgBillValue = findViewById(R.id.tvAvgBillValue);
            TextView tvAvgBillValueChange = findViewById(R.id.tvAvgBillValueChange);
            
            if (tvTrend != null) tvTrend.setText("Revenue Trend:");
            if (tvTrendValue != null) tvTrendValue.setText("N/A");
            if (tvAvgBillValue != null) tvAvgBillValue.setText(CurrencyUtils.formatToRupees(0));
            if (tvAvgBillValueChange != null) tvAvgBillValueChange.setText("N/A");
        }
    }
    
    private void showEmptyState() {
        try {
            runOnUiThread(() -> {
                // Hide loading indicator
                if (progressIndicator != null) {
                    progressIndicator.setVisibility(View.GONE);
                }
                
                // Show the "No transactions" message
                TextView tvNoTransactionsMessage = findViewById(R.id.tvNoTransactionsMessage);
                if (tvNoTransactionsMessage != null) {
                    tvNoTransactionsMessage.setVisibility(View.VISIBLE);
                    tvNoTransactionsMessage.setText("No transactions found for the selected date range. Try selecting a different date range or process some payments to see financial data.");
                }
                
                // Set empty state for all charts
                setupEmptyCharts();
                
                // Show toast message
                Toast.makeText(this, "No financial data found for the selected period", Toast.LENGTH_SHORT).show();
                
                // Hide transaction recycler view if empty
                if (recyclerViewRecentTransactions != null) {
                    recyclerViewRecentTransactions.setVisibility(View.GONE);
                }
                
                // Disable export buttons if no data
                if (btnExportPDF != null) btnExportPDF.setEnabled(false);
                if (btnExportCSV != null) btnExportCSV.setEnabled(false);
                if (btnGenerateFullReport != null) btnGenerateFullReport.setEnabled(false);
                
                // Clear any existing data
                if (recentBills != null) recentBills.clear();
                if (filteredBills != null) filteredBills.clear();
                if (transactionAdapter != null) transactionAdapter.updateData(new ArrayList<>());
                
                // Hide any error messages that might be showing
                TextView tvFallbackMessage = findViewById(R.id.tvFallbackMessage);
                if (tvFallbackMessage != null) {
                    tvFallbackMessage.setVisibility(View.GONE);
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error showing empty state: " + e.getMessage(), e);
        }
    }
    
    private void showErrorState(String errorMessage) {
        try {
            runOnUiThread(() -> {
                try {
                    // Hide progress indicator
                    if (progressIndicator != null) {
                        progressIndicator.setVisibility(View.GONE);
                    }
                    
                    // Display error message
                    TextView tvFallbackMessage = findViewById(R.id.tvFallbackMessage);
                    if (tvFallbackMessage != null) {
                        tvFallbackMessage.setVisibility(View.VISIBLE);
                        tvFallbackMessage.setText("Error: " + errorMessage + "\n\nTry again or select a different date range.");
                        tvFallbackMessage.setBackgroundColor(Color.parseColor("#FFCDD2")); // Light red background
                    }
                    
                    // Also show a toast for immediate feedback
                    Toast.makeText(this, "Error loading financial data", Toast.LENGTH_SHORT).show();
                    
                    // Set default values but keep charts visible in case some data loaded
                    setDefaultMetrics();
                    
                    // Make sure Apply Filter button is visible
                    MaterialButton btnApplyFilter = findViewById(R.id.btnApplyFilter);
                    if (btnApplyFilter != null) {
                        btnApplyFilter.setVisibility(View.VISIBLE);
                    }
                    
                } catch (Exception e) {
                    Log.e(TAG, "Error displaying error state", e);
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error in showErrorState", e);
        }
    }
    
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
    
    @Override
    public void onBillClick(BillModel bill) {
        // Show bill details dialog or navigate to detail screen
        Intent intent = new Intent(this, BillDetailsActivity.class);
        intent.putExtra("bill_id", bill.getBillId());
        startActivity(intent);
    }
    
    // Override onBackPressed to ensure proper navigation
    @Override
    public void onBackPressed() {
        super.onBackPressed();
        // No need to do anything special, just let the normal back stack navigation happen
    }

    /**
     * Setup charts with minimum configuration to prevent crashes
     * This initializes the charts safely even without data
     */
    private void setupEmptyCharts() {
        try {
            // Setup empty revenue chart
            if (pieChartRevenue != null) {
                pieChartRevenue.setNoDataText("No revenue data available");
                pieChartRevenue.setNoDataTextColor(Color.GRAY);
                pieChartRevenue.getDescription().setEnabled(false);
                pieChartRevenue.invalidate();
            }
            
            // Setup empty payment methods chart
            if (pieChartPaymentMethods != null) {
                pieChartPaymentMethods.setNoDataText("No payment data available");
                pieChartPaymentMethods.setNoDataTextColor(Color.GRAY);
                pieChartPaymentMethods.getDescription().setEnabled(false);
                pieChartPaymentMethods.invalidate();
            }
            
            // Setup empty transaction growth chart
            if (lineChartTransactionGrowth != null) {
                lineChartTransactionGrowth.setNoDataText("No transaction data available");
                lineChartTransactionGrowth.setNoDataTextColor(Color.GRAY);
                lineChartTransactionGrowth.getDescription().setEnabled(false);
                lineChartTransactionGrowth.invalidate();
            }
            
            // Set default values for text views
            if (tvTotalRevenue != null) tvTotalRevenue.setText(CurrencyUtils.formatToRupees(0));
            if (tvCashRevenue != null) tvCashRevenue.setText(CurrencyUtils.formatToRupees(0));
            if (tvCardRevenue != null) tvCardRevenue.setText(CurrencyUtils.formatToRupees(0));
            if (tvDigitalRevenue != null) tvDigitalRevenue.setText(CurrencyUtils.formatToRupees(0));
            if (tvTotalBills != null) tvTotalBills.setText("0");
            if (tvAvgOrderValue != null) tvAvgOrderValue.setText(CurrencyUtils.formatToRupees(0));
        } catch (Exception e) {
            Log.e(TAG, "Error setting up empty charts: " + e.getMessage(), e);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Sync payment and transaction data whenever the dashboard is resumed
        syncBillData();
    }
    
    /**
     * Synchronizes the latest bill data from both room checkouts and food orders
     * to ensure Finance Dashboard shows up-to-date information
     */
    public void syncBillData() {
        try {
            Log.d(TAG, "Starting bill data synchronization from SQLite databases");
            
            // Check if billsManager is initialized
            if (billsManager == null) {
                billsManager = BillsManager.getInstance(this);
            }
            
            // Show loading indicator
            showLoadingIndicator(true);
            
            // Load all bills from SQLite databases (both room and food bills)
            billsManager.getAllBills(new BillsManager.BillsListCallback() {
                @Override
                public void onSuccess(List<BillModel> bills) {
                    // Store the bills
                    recentBills.clear();
                    recentBills.addAll(bills);
                    filteredBills.clear();
                    filteredBills.addAll(bills);
                    
                    // Sort by timestamp (newest first)
                    recentBills.sort((a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
                    filteredBills.sort((a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
                    
                    Log.d(TAG, "Loaded " + bills.size() + " bills from local SQLite databases");
                    Log.d(TAG, "Room Bills: " + bills.stream().filter(BillModel::isRoomBill).count());
                    Log.d(TAG, "Food Bills: " + bills.stream().filter(bill -> !bill.isRoomBill()).count());
                    
                    // Process bills to update the dashboard
                    processBills(bills);
                    loadRecentTransactions(bills);
                    
                    // Hide loading indicator
                    showLoadingIndicator(false);
                }
                
                @Override
                public void onError(Exception e) {
                    Log.e(TAG, "Error loading bills from SQLite databases: " + e.getMessage(), e);
                    
                    // Hide loading indicator
                    showLoadingIndicator(false);
                    
                    // Show error toast
                    Toast.makeText(FinanceDashboardActivity.this, 
                            "Error loading financial data: " + e.getMessage(), 
                            Toast.LENGTH_SHORT).show();
                    
                    // Try to load any cached data as a fallback
                    loadCachedFinancialData();
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error synchronizing bill data: " + e.getMessage(), e);
            
            // Hide loading indicator
            showLoadingIndicator(false);
            
            // Show error toast
            Toast.makeText(this, 
                    "Error synchronizing financial data: " + e.getMessage(), 
                    Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * Load cached financial data as a fallback when SQLite queries fail
     */
    private void loadCachedFinancialData() {
        Log.d(TAG, "Attempting to load cached financial data");
        
        // Set default values for financial metrics
        tvTotalRevenue.setText(CurrencyUtils.formatToRupees(0));
        tvTotalBills.setText("0");
        tvAvgOrderValue.setText(CurrencyUtils.formatToRupees(0));
        tvCashRevenue.setText(CurrencyUtils.formatToRupees(0));
        tvCardRevenue.setText(CurrencyUtils.formatToRupees(0));
        tvDigitalRevenue.setText(CurrencyUtils.formatToRupees(0));
        
        // Show empty state for recent transactions
        if (recyclerViewRecentTransactions != null) {
            recyclerViewRecentTransactions.setAdapter(
                new TransactionAdapter(this, new ArrayList<>()));
        }
        
        Toast.makeText(this, "Using default financial metrics", Toast.LENGTH_SHORT).show();
    }
    
    /**
     * Show or hide the loading indicator
     */
    private void showLoadingIndicator(boolean show) {
        if (progressIndicator != null) {
            progressIndicator.setVisibility(show ? View.VISIBLE : View.GONE);
        }
    }
    
    /**
     * Loads bills for the specified date range
     */
    private void loadBillsForDateRange(Date startDate, Date endDate) {
        try {
            Log.d(TAG, "Loading bills for date range: " + dateFormat.format(startDate) + " to " + dateFormat.format(endDate));
            
            // Initialize BillsManager if needed
            if (billsManager == null) {
                billsManager = BillsManager.getInstance(this);
            }
            
            // Get bills for specific payment types if filters are applied
            if (selectedPaymentTypes != null && !selectedPaymentTypes.isEmpty() && !selectedPaymentTypes.contains("ALL")) {
                // Handle multiple payment types
                final List<BillModel> filteredBills = new ArrayList<>();
                final int[] completedRequests = {0};
                final int totalRequests = selectedPaymentTypes.size();
                
                // For each selected payment type, get corresponding bills
                for (String paymentType : selectedPaymentTypes) {
                    // Skip if null
                    if (paymentType == null) continue;
                    
                    // Safe string comparison
                    String normalizedType = normalizePaymentType(paymentType);
                    
                    billsManager.getBillsByDateAndPaymentMethod(startDate, endDate, normalizedType, 
                        new BillsManager.BillsListCallback() {
                            @Override
                            public void onSuccess(List<BillModel> bills) {
                                synchronized (filteredBills) {
                                    if (bills != null) {
                                        filteredBills.addAll(bills);
                                    }
                                    completedRequests[0]++;
                                    
                                    // When all requests complete, process combined results
                                    if (completedRequests[0] >= totalRequests) {
                                        // Remove potential duplicates
                                        Set<String> billIds = new HashSet<>();
                                        List<BillModel> uniqueBills = new ArrayList<>();
                                        
                                        for (BillModel bill : filteredBills) {
                                            if (bill != null && bill.getBillId() != null && !billIds.contains(bill.getBillId())) {
                                                billIds.add(bill.getBillId());
                                                uniqueBills.add(bill);
                                            }
                                        }
                                        
                                        // Sort by timestamp (newest first)
                                        uniqueBills.sort((a, b) -> {
                                            if (a == null || b == null) return 0;
                                            return Long.compare(b.getTimestamp(), a.getTimestamp());
                                        });
                                        
                                        // Process the filtered bills
                                        processFetchedBills(uniqueBills);
                                    }
                                }
                            }
                            
                            @Override
                            public void onError(Exception e) {
                                Log.e(TAG, "Error getting bills for payment type " + paymentType + ": " + e.getMessage(), e);
                                completedRequests[0]++;
                                
                                // Continue with partial results if all requests completed
                                if (completedRequests[0] >= totalRequests && !filteredBills.isEmpty()) {
                                    processFetchedBills(filteredBills);
                                } else if (completedRequests[0] >= totalRequests) {
                                    hideProgressIndicator();
                                    showErrorMessage("No transactions found for the selected payment methods");
                                }
                            }
                        });
                }
            } else {
                // Get all bills for date range if no specific payment types selected
                billsManager.getBillsByDateRange(startDate, endDate, new BillsManager.BillsListCallback() {
                    @Override
                    public void onSuccess(List<BillModel> bills) {
                        // Process bills only if we have valid data
                        if (bills != null && !bills.isEmpty()) {
                            // Sort by timestamp (newest first)
                            bills.sort((a, b) -> {
                                if (a == null || b == null) return 0;
                                return Long.compare(b.getTimestamp(), a.getTimestamp());
                            });
                            
                            Log.d(TAG, "Got " + bills.size() + " bills for date range");
                            filteredBills = new ArrayList<>(bills);
                            processFetchedBills(bills);
                        } else {
                            hideProgressIndicator();
                            showErrorMessage("No transactions found for the selected date range");
                        }
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        Log.e(TAG, "Error getting bills for date range: " + e.getMessage(), e);
                        hideProgressIndicator();
                        showErrorMessage("Error loading financial data: " + e.getMessage());
                    }
                });
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in loadBillsForDateRange: " + e.getMessage(), e);
            hideProgressIndicator();
            showErrorMessage("Error loading financial data: " + e.getMessage());
        }
    }
    
    /**
     * Loads cached bill data from the local database
     */
    private void loadCachedData() {
        try {
            Log.d(TAG, "Loading all transaction data from local database");
            
            // Show progress indicator
            if (progressIndicator != null) {
                progressIndicator.setVisibility(View.VISIBLE);
            }
            
            // Use BillsManager to get all bills (both food and room)
            BillsManager billsManager = BillsManager.getInstance(this);
            billsManager.getAllBills(new BillsManager.BillsListCallback() {
                    @Override
                public void onSuccess(List<BillModel> bills) {
                    if (bills != null && !bills.isEmpty()) {
                        Log.d(TAG, "Successfully loaded " + bills.size() + " bills from local database");
                        
                        // Sort by timestamp (newest first)
                        bills.sort((a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
                        
                        // Store the bills
                        recentBills.clear();
                        recentBills.addAll(bills);
                        filteredBills.clear();
                        filteredBills.addAll(bills);
                        
                        // Process the bills to update UI
                        processBills(bills);
                        updateTransactionGrowthChart(bills);
                        loadRecentTransactions(bills);
                        
                        // Hide progress indicator
                        if (progressIndicator != null) {
                            progressIndicator.setVisibility(View.GONE);
                        }
                    } else {
                        Log.d(TAG, "No bills found in local database");
                        showEmptyState();
                        
                        // Hide progress indicator
                        if (progressIndicator != null) {
                            progressIndicator.setVisibility(View.GONE);
                        }
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    Log.e(TAG, "Error loading cached data: " + e.getMessage(), e);
                    showEmptyState();
                    
                    // Hide progress indicator
                    if (progressIndicator != null) {
                        progressIndicator.setVisibility(View.GONE);
                    }
                    
                    // Show error toast
                    Toast.makeText(FinanceDashboardActivity.this, 
                            "Error loading financial data: " + e.getMessage(), 
                            Toast.LENGTH_SHORT).show();
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error in loadCachedData: " + e.getMessage(), e);
            showEmptyState();
            
            // Hide progress indicator
            if (progressIndicator != null) {
                progressIndicator.setVisibility(View.GONE);
            }
        }
    }

    /**
     * Ensures all dashboard components are visible once data is loaded
     */
    private void ensureAllComponentsVisible() {
        try {
            // Make all UI components visible
            if (pieChartRevenue != null) {
                pieChartRevenue.setVisibility(View.VISIBLE);
                pieChartRevenue.invalidate();
            }
            
            if (pieChartPaymentMethods != null) {
                pieChartPaymentMethods.setVisibility(View.VISIBLE);
                pieChartPaymentMethods.invalidate();
            }
            
            if (lineChartTransactionGrowth != null) {
                lineChartTransactionGrowth.setVisibility(View.VISIBLE);
                lineChartTransactionGrowth.invalidate();
            }
            
            // Make all text views visible
            if (tvTotalRevenue != null) tvTotalRevenue.setVisibility(View.VISIBLE);
            if (tvCashRevenue != null) tvCashRevenue.setVisibility(View.VISIBLE);
            if (tvCardRevenue != null) tvCardRevenue.setVisibility(View.VISIBLE);
            if (tvDigitalRevenue != null) tvDigitalRevenue.setVisibility(View.VISIBLE);
            if (tvTotalBills != null) tvTotalBills.setVisibility(View.VISIBLE);
            if (tvAvgOrderValue != null) tvAvgOrderValue.setVisibility(View.VISIBLE);
            
            // Show recycler view
            if (recyclerViewRecentTransactions != null) {
                recyclerViewRecentTransactions.setVisibility(View.VISIBLE);
            }
            
            // Show summary views
            if (tvSummaryPeriod != null) tvSummaryPeriod.setVisibility(View.VISIBLE);
            if (tvSummaryTotalRevenue != null) tvSummaryTotalRevenue.setVisibility(View.VISIBLE);
            if (tvSummaryTransactionCount != null) tvSummaryTransactionCount.setVisibility(View.VISIBLE);
            if (tvSummaryAvgBillValue != null) tvSummaryAvgBillValue.setVisibility(View.VISIBLE);
            if (tvSummaryGrowthRate != null) tvSummaryGrowthRate.setVisibility(View.VISIBLE);
            
            // Show date range selectors
            if (tvStartDate != null) tvStartDate.setVisibility(View.VISIBLE);
            if (tvEndDate != null) tvEndDate.setVisibility(View.VISIBLE);
            if (btnSelectStartDate != null) btnSelectStartDate.setVisibility(View.VISIBLE);
            if (btnSelectEndDate != null) btnSelectEndDate.setVisibility(View.VISIBLE);
            
            // Show payment type filters
            if (chipGroupPaymentTypes != null) chipGroupPaymentTypes.setVisibility(View.VISIBLE);
            if (chipAll != null) chipAll.setVisibility(View.VISIBLE);
            if (chipCash != null) chipCash.setVisibility(View.VISIBLE);
            if (chipCard != null) chipCard.setVisibility(View.VISIBLE);
            if (chipOnline != null) chipOnline.setVisibility(View.VISIBLE);
            
            // Show export buttons
            if (btnExportPDF != null) btnExportPDF.setVisibility(View.VISIBLE);
            if (btnExportCSV != null) btnExportCSV.setVisibility(View.VISIBLE);
            if (btnGenerateFullReport != null) btnGenerateFullReport.setVisibility(View.VISIBLE);
            
        } catch (Exception e) {
            Log.e(TAG, "Error ensuring components visibility: " + e.getMessage(), e);
        }
    }

    /**
     * Generate a comprehensive report with detailed financial analysis
     */
    private void generateComprehensiveReport() {
        try {
            Log.d(TAG, "Generating comprehensive financial report");
            
            // First check if we have bills
            if (recentBills == null || recentBills.isEmpty()) {
                Toast.makeText(this, "No data to generate report - please select a valid date range", Toast.LENGTH_LONG).show();
                return;
            }
            
            Log.d(TAG, "Using " + recentBills.size() + " bills for comprehensive report");
            
            // Calculate revenue by payment method
            Map<String, Double> paymentSummary = calculatePaymentMethodSummary();
            
            // Show progress dialog
            ProgressDialog progressDialog = new ProgressDialog(this);
            progressDialog.setMessage("Generating comprehensive report...");
            progressDialog.setCancelable(false);
            progressDialog.show();
            
            Log.d(TAG, "Starting comprehensive report generation in background thread");
            
            // Run export in background thread
            new Thread(() -> {
                boolean success = false;
                boolean csvSuccess = false;
                
                try {
                    success = ExportUtils.exportToPDF(this, recentBills, 
                                                     startDateCalendar.getTime(), endDateCalendar.getTime(),
                                                     paymentSummary);
                    
                    Log.d(TAG, "Comprehensive report PDF result: " + success);
                    
                    // Call ExportUtils.exportToCSV directly with all required parameters
                    csvSuccess = ExportUtils.exportToCSV(this, recentBills, 
                                                        startDateCalendar.getTime(), endDateCalendar.getTime());
                    
                    Log.d(TAG, "Comprehensive report CSV result: " + csvSuccess);
                } catch (Exception e) {
                    Log.e(TAG, "Error generating comprehensive report: " + e.getMessage(), e);
                    success = false;
                    csvSuccess = false;
                }
                
                final boolean finalSuccess = success;
                final boolean finalCsvSuccess = csvSuccess;
                
                // Update UI on main thread
                runOnUiThread(() -> {
                    try {
                        if (progressDialog.isShowing()) {
                            progressDialog.dismiss();
                        }
                        
                        if (finalSuccess && finalCsvSuccess) {
                            Toast.makeText(this, "Full report generated successfully", Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(this, "Error generating full report", Toast.LENGTH_LONG).show();
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error updating UI after report generation: " + e.getMessage(), e);
                    }
                });
            }).start();
        } catch (Exception e) {
            Log.e(TAG, "Error generating report: " + e.getMessage(), e);
            Toast.makeText(this, "Error generating report: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Export the current filtered data to PDF format
     */
    private void exportAsPDF() {
        try {
            Log.d(TAG, "exportAsPDF method started");
            
            if (filteredBills == null || filteredBills.isEmpty()) {
                Toast.makeText(this, "No data to export", Toast.LENGTH_LONG).show();
                return;
            }
            
            Log.d(TAG, "Exporting " + filteredBills.size() + " bills to PDF");
            
            // Show progress dialog
            ProgressDialog progressDialog = new ProgressDialog(this);
            progressDialog.setMessage("Generating PDF report...");
            progressDialog.setCancelable(false);
            progressDialog.show();
            
            Log.d(TAG, "Starting PDF export in background thread");
            
            // Run export in background thread
            new Thread(() -> {
                boolean success = false;
                try {
                    // Create a map of payment methods for the PDF report
                    Map<String, Double> paymentMethodRevenue = new HashMap<>();
                    
                    // Process each bill to categorize payment methods
                    for (BillModel bill : filteredBills) {
                        if (bill == null || bill.getTotalAmount() <= 0) continue;
                        
                        double amount = bill.getTotalAmount();
                        
                        String paymentMethod = bill.getPaymentMethod();
                        if (paymentMethod == null) {
                            paymentMethod = "CASH"; // Default to cash
                        }
                        
                        // Normalize payment method to standard categories
                        paymentMethod = paymentMethod.toUpperCase().trim();
                        
                        if (paymentMethod.contains("CASH")) {
                            paymentMethod = "CASH";
                        } else if (paymentMethod.contains("CARD") || paymentMethod.contains("CREDIT") || 
                                 paymentMethod.contains("DEBIT")) {
                            paymentMethod = "CARD";
                        } else if (paymentMethod.contains("GPAY") || paymentMethod.contains("PHONEPAY") || 
                                paymentMethod.contains("PAYTM") || paymentMethod.contains("ONLINE") || 
                                paymentMethod.contains("UPI")) {
                            paymentMethod = "ONLINE";
                        } else {
                            paymentMethod = "OTHER";
                        }
                        
                        // Add to the map
                        double current = paymentMethodRevenue.getOrDefault(paymentMethod, 0.0);
                        paymentMethodRevenue.put(paymentMethod, current + amount);
                    }
                    
                    // Call ExportUtils.exportToPDF with the required parameters
                    success = ExportUtils.exportToPDF(this, filteredBills, 
                                                   startDateCalendar.getTime(), endDateCalendar.getTime(),
                                                   paymentMethodRevenue);
                    Log.d(TAG, "PDF export result: " + success);
                } catch (Exception e) {
                    Log.e(TAG, "Error in PDF export thread: " + e.getMessage(), e);
                    success = false;
                }
                
                final boolean finalSuccess = success;
                
                // Update UI on main thread
                runOnUiThread(() -> {
                    try {
                        if (progressDialog.isShowing()) {
                            progressDialog.dismiss();
                        }
                        
                        if (finalSuccess) {
                            Toast.makeText(this, "PDF exported successfully", Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(this, "Error exporting to PDF", Toast.LENGTH_LONG).show();
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error updating UI after PDF export: " + e.getMessage(), e);
                    }
                });
            }).start();
        } catch (Exception e) {
            Log.e(TAG, "Error exporting to PDF: " + e.getMessage(), e);
            Toast.makeText(this, "Error exporting to PDF: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Export the current filtered data to CSV format
     */
    private void exportToCSV() {
        try {
            Log.d(TAG, "exportToCSV method started");
            
            if (filteredBills == null || filteredBills.isEmpty()) {
                Toast.makeText(this, "No data to export", Toast.LENGTH_LONG).show();
                return;
            }
            
            Log.d(TAG, "Exporting " + filteredBills.size() + " bills to CSV");
            
            // Show progress dialog
            ProgressDialog progressDialog = new ProgressDialog(this);
            progressDialog.setMessage("Generating CSV report...");
            progressDialog.setCancelable(false);
            progressDialog.show();
            
            Log.d(TAG, "Starting CSV export in background thread");
            
            // Run export in background thread
            new Thread(() -> {
                boolean success = false;
                try {
                    // Call ExportUtils.exportToCSV with the required parameters
                    success = ExportUtils.exportToCSV(this, filteredBills, 
                                                     startDateCalendar.getTime(), endDateCalendar.getTime());
                    Log.d(TAG, "CSV export result: " + success);
                } catch (Exception e) {
                    Log.e(TAG, "Error in CSV export thread: " + e.getMessage(), e);
                    success = false;
                }
                
                final boolean finalSuccess = success;
                
                // Update UI on main thread
                runOnUiThread(() -> {
                    try {
                        if (progressDialog.isShowing()) {
                            progressDialog.dismiss();
                        }
                        
                        if (finalSuccess) {
                            Toast.makeText(this, "CSV exported successfully", Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(this, "Error exporting to CSV", Toast.LENGTH_LONG).show();
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error updating UI after CSV export: " + e.getMessage(), e);
                    }
                });
            }).start();
        } catch (Exception e) {
            Log.e(TAG, "Error exporting to CSV: " + e.getMessage(), e);
            Toast.makeText(this, "Error exporting to CSV: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Setup bill category filter UI and listeners
     */
    private void setupBillCategoryFilter() {
        try {
            // First try to find the payment types chip group which already exists in layout
            ViewGroup paymentTypeContainer = (ViewGroup) findViewById(R.id.chipGroupPaymentTypes).getParent();
            if (paymentTypeContainer != null) {
                Log.d(TAG, "Found payment type container to add category filter");
                
                // Create a new linear layout for our category filter
                LinearLayout categoryFilterContainer = new LinearLayout(this);
                categoryFilterContainer.setId(View.generateViewId());
                categoryFilterContainer.setOrientation(LinearLayout.VERTICAL);
                categoryFilterContainer.setPadding(16, 16, 16, 16);
                
                // Add a label for the filter
                TextView labelTextView = new TextView(this);
                labelTextView.setText("Bill Category");
                labelTextView.setTextSize(14);
                labelTextView.setPadding(0, 16, 0, 8);
                categoryFilterContainer.addView(labelTextView);
                
                // Create the chip group
                com.google.android.material.chip.ChipGroup chipGroupCategories = new com.google.android.material.chip.ChipGroup(this);
                chipGroupCategories.setId(View.generateViewId());
                chipGroupCategories.setSingleSelection(true);
                
                // Add chips for ALL, ROOM, FOOD
                com.google.android.material.chip.Chip chipCategoryAll = new com.google.android.material.chip.Chip(this);
                chipCategoryAll.setText("All Bills");
                chipCategoryAll.setCheckable(true);
                chipCategoryAll.setChecked(true);
                chipCategoryAll.setTag(BillCategory.ALL);
                
                com.google.android.material.chip.Chip chipCategoryRoom = new com.google.android.material.chip.Chip(this);
                chipCategoryRoom.setText("Room Bills");
                chipCategoryRoom.setCheckable(true);
                chipCategoryRoom.setTag(BillCategory.ROOM);
                
                com.google.android.material.chip.Chip chipCategoryFood = new com.google.android.material.chip.Chip(this);
                chipCategoryFood.setText("Food Bills");
                chipCategoryFood.setCheckable(true);
                chipCategoryFood.setTag(BillCategory.FOOD);
                
                // Add chips to chip group
                chipGroupCategories.addView(chipCategoryAll);
                chipGroupCategories.addView(chipCategoryRoom);
                chipGroupCategories.addView(chipCategoryFood);
                
                // Add chip group to container
                categoryFilterContainer.addView(chipGroupCategories);
                
                // Add category filter container to parent, right after payment type filter
                if (paymentTypeContainer instanceof ViewGroup) {
                    int index = 0;
                    // Find the index of the payment type chip group
                    for (int i = 0; i < ((ViewGroup) paymentTypeContainer).getChildCount(); i++) {
                        if (((ViewGroup) paymentTypeContainer).getChildAt(i).getId() == R.id.chipGroupPaymentTypes) {
                            index = i + 1; // Insert right after the payment chip group
                            break;
                        }
                    }
                    ((ViewGroup) paymentTypeContainer).addView(categoryFilterContainer, index);
                }
                
                // Set listeners for category selection
                chipGroupCategories.setOnCheckedChangeListener((group, checkedId) -> {
                    // Find the checked chip
                    if (checkedId == View.NO_ID) {
                        // No chip selected, default to ALL
                        currentBillCategory = BillCategory.ALL;
                    } else {
                        com.google.android.material.chip.Chip selectedChip = group.findViewById(checkedId);
                        if (selectedChip != null && selectedChip.getTag() instanceof BillCategory) {
                            currentBillCategory = (BillCategory) selectedChip.getTag();
                            Log.d(TAG, "Selected bill category: " + currentBillCategory);
                        }
                    }
                    
                    // Reload data with the new filter
                    loadAllFinancialData();
                });
                
                // Test food bills specifically by clicking the food chip programmatically 
                if (currentBillCategory == BillCategory.FOOD) {
                    chipCategoryFood.setChecked(true);
                }
                
                Log.d(TAG, "Successfully added bill category filter");
            } else {
                Log.w(TAG, "Could not find payment type container to add bill category filter");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error setting up bill category filter: " + e.getMessage(), e);
        }
    }

    /**
     * Shows a popup menu with export options
     */
    private void showExportOptionsMenu(View anchorView) {
        PopupMenu popupMenu = new PopupMenu(this, anchorView);
        popupMenu.getMenuInflater().inflate(R.menu.menu_export_options, popupMenu.getMenu());
        
        popupMenu.setOnMenuItemClickListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.menu_export_pdf) {
                exportAsPDF();
                return true;
            } else if (itemId == R.id.menu_export_csv) {
                exportToCSV();
                return true;
            } else if (itemId == R.id.menu_generate_report) {
                generateComprehensiveReport();
                return true;
            }
            return false;
        });
        
        popupMenu.show();
    }

    /**
     * Setup bill category tabs with ViewPager and TabLayout
     */
    private void setupBillCategoryTabs() {
        try {
            // Initialize views
            viewPager = findViewById(R.id.viewPager);
            tabLayout = findViewById(R.id.tabLayout);
            cardBillCategories = findViewById(R.id.cardBillCategories);
            
            // Create and set adapter
            viewPagerAdapter = new com.example.hotelmanagement.adapters.FinanceViewPagerAdapter(this);
            viewPager.setAdapter(viewPagerAdapter);
            
            // Connect TabLayout with ViewPager2
            new com.google.android.material.tabs.TabLayoutMediator(tabLayout, viewPager,
                    (tab, position) -> {
                        switch (position) {
                            case com.example.hotelmanagement.adapters.FinanceViewPagerAdapter.TAB_OVERALL:
                                tab.setText("Overall");
                                break;
                            case com.example.hotelmanagement.adapters.FinanceViewPagerAdapter.TAB_FOOD_BILLS:
                                tab.setText("Food Bills");
                                break;
                            case com.example.hotelmanagement.adapters.FinanceViewPagerAdapter.TAB_ROOM_BILLS:
                                tab.setText("Room Bills");
                                break;
                        }
                    }).attach();
            
            // Set page change listener to handle any necessary updates when tabs change
            viewPager.registerOnPageChangeCallback(new androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
                @Override
                public void onPageSelected(int position) {
                    super.onPageSelected(position);
                    // Handle tab selection if needed
                    Log.d(TAG, "Tab selected: " + position);
                }
            });
            
            // Show card if setup successful
            cardBillCategories.setVisibility(View.VISIBLE);
            
        } catch (Exception e) {
            Log.e(TAG, "Error setting up bill category tabs: " + e.getMessage(), e);
            // Hide card if setup failed
            if (cardBillCategories != null) {
                cardBillCategories.setVisibility(View.GONE);
            }
        }
    }

    /**
     * Helper method to log bill details for debugging
     */
    private void logBillDetails(List<BillModel> bills, String source) {
        if (bills == null || bills.isEmpty()) {
            Log.d(TAG, source + ": No bills found");
            return;
        }
        
        Log.d(TAG, source + ": Found " + bills.size() + " bills");
        
        for (int i = 0; i < Math.min(5, bills.size()); i++) {
            BillModel bill = bills.get(i);
            Log.d(TAG, source + " Bill #" + (i+1) + ": " +
                  "ID=" + bill.getBillId() + ", " +
                  "Amount=" + bill.getTotalAmount() + ", " +
                  "IsRoom=" + bill.isRoomBill() + ", " +
                  "Payment=" + bill.getPaymentMethod() + ", " +
                  "Time=" + (bill.getBillTime() != null ? bill.getBillTime().toDate() : "null"));
        }
    }

    private void processFetchedBills(List<BillModel> bills) {
        try {
            Log.d(TAG, "Processing " + (bills != null ? bills.size() : 0) + " fetched bills");
            
            // Store the fetched bills
            filteredBills.clear();
            if (bills != null) {
                filteredBills.addAll(bills);
                
                // Log some details for debugging
                logBillDetails(bills, "FILTERED");
                
                // Process financial metrics and update UI
                processBills(filteredBills);
                
                // Update the recent transactions list
            loadRecentTransactions(filteredBills);
            }
            
            // Hide loading indicator if visible
            if (progressIndicator != null) {
                progressIndicator.setVisibility(View.GONE);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error processing fetched bills: " + e.getMessage(), e);
            
            // Show error state
            showErrorState("Error processing financial data");
            
            // Hide loading indicator
            if (progressIndicator != null) {
                progressIndicator.setVisibility(View.GONE);
            }
        }
    }

    /**
     * Check if all charts are properly initialized and initialize them if needed
     */
    private void checkChartsInitialization() {
        try {
            // Initialize pie charts if not already done
            if (pieChartRevenue == null) {
                pieChartRevenue = findViewById(R.id.pieChartRevenue);
                Log.d(TAG, "Pie chart revenue initialized in checkChartsInitialization");
            }
            
            if (pieChartPaymentMethods == null) {
                pieChartPaymentMethods = findViewById(R.id.pieChartPaymentMethods);
                Log.d(TAG, "Pie chart payment methods initialized in checkChartsInitialization");
            }
            
            if (lineChartTransactionGrowth == null) {
                lineChartTransactionGrowth = findViewById(R.id.lineChartTransactionGrowth);
                Log.d(TAG, "Line chart transaction growth initialized in checkChartsInitialization");
            }
            
            // Configure pie charts if they exist
            if (pieChartRevenue != null) {
                configureRevenueChart(pieChartRevenue);
                pieChartRevenue.setVisibility(View.VISIBLE);
                pieChartRevenue.invalidate(); // Force redraw
                } else {
                Log.e(TAG, "pieChartRevenue is null after attempted initialization");
            }
            
            if (pieChartPaymentMethods != null) {
                configurePaymentMethodsChart(pieChartPaymentMethods);
                pieChartPaymentMethods.setVisibility(View.VISIBLE);
                pieChartPaymentMethods.invalidate(); // Force redraw
            } else {
                Log.e(TAG, "pieChartPaymentMethods is null after attempted initialization");
            }
            
            if (lineChartTransactionGrowth != null) {
                configureTransactionGrowthChart(lineChartTransactionGrowth);
                lineChartTransactionGrowth.setVisibility(View.VISIBLE);
                lineChartTransactionGrowth.invalidate(); // Force redraw
            } else {
                Log.e(TAG, "lineChartTransactionGrowth is null after attempted initialization");
            }
            
            // Set up empty charts to ensure they're visible even without data
            setupEmptyCharts();
        } catch (Exception e) {
            Log.e(TAG, "Error initializing charts: " + e.getMessage(), e);
            Toast.makeText(this, "Error initializing financial charts. Please restart the app.", Toast.LENGTH_SHORT).show();
        }
    }

    private void configureRevenueChart(PieChart chart) {
        chart.setUsePercentValues(true);
        chart.getDescription().setEnabled(false);
        chart.setExtraOffsets(5, 10, 5, 5);
        chart.setDragDecelerationFrictionCoef(0.95f);
        chart.setCenterText("Revenue\nBreakdown");
        chart.setCenterTextSize(14f);
        chart.setDrawHoleEnabled(true);
        chart.setHoleColor(Color.WHITE);
        chart.setTransparentCircleColor(Color.WHITE);
        chart.setTransparentCircleAlpha(110);
        chart.setHoleRadius(58f);
        chart.setTransparentCircleRadius(61f);
        chart.setDrawCenterText(true);
        chart.setRotationAngle(0);
        chart.setRotationEnabled(true);
        chart.setHighlightPerTapEnabled(true);
        chart.setEntryLabelColor(Color.WHITE);
        chart.setEntryLabelTextSize(12f);
        chart.setDrawEntryLabels(true);
        
        Legend l = chart.getLegend();
        l.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
        l.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        l.setOrientation(Legend.LegendOrientation.HORIZONTAL);
        l.setDrawInside(false);
        l.setTextSize(11f);
        l.setXEntrySpace(7f);
        l.setYEntrySpace(0f);
        l.setYOffset(0f);
    }

    private void configurePaymentMethodsChart(PieChart chart) {
        chart.setUsePercentValues(true);
        chart.getDescription().setEnabled(false);
        chart.setExtraOffsets(5, 10, 5, 5);
        chart.setDragDecelerationFrictionCoef(0.95f);
        chart.setCenterText("Payment\nMethods");
        chart.setCenterTextSize(14f);
        chart.setDrawHoleEnabled(true);
        chart.setHoleColor(Color.WHITE);
        chart.setTransparentCircleColor(Color.WHITE);
        chart.setTransparentCircleAlpha(110);
        chart.setHoleRadius(58f);
        chart.setTransparentCircleRadius(61f);
        chart.setDrawCenterText(true);
        chart.setRotationAngle(0);
        chart.setRotationEnabled(true);
        chart.setHighlightPerTapEnabled(true);
        chart.setEntryLabelColor(Color.WHITE);
        chart.setEntryLabelTextSize(12f);
        chart.setDrawEntryLabels(true);
        
        Legend l = chart.getLegend();
        l.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
        l.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        l.setOrientation(Legend.LegendOrientation.HORIZONTAL);
        l.setDrawInside(false);
        l.setTextSize(11f);
        l.setXEntrySpace(7f);
        l.setYEntrySpace(0f);
        l.setYOffset(0f);
    }

    private void configureTransactionGrowthChart(LineChart chart) {
        chart.getDescription().setEnabled(false);
        chart.setTouchEnabled(true);
        chart.setDragEnabled(true);
        chart.setScaleEnabled(true);
        chart.setPinchZoom(true);
        chart.setDrawGridBackground(false);
        chart.setHighlightPerDragEnabled(true);
        chart.setBackgroundColor(Color.WHITE);
        chart.setViewPortOffsets(0f, 0f, 0f, 0f);
        
        Legend l = chart.getLegend();
        l.setForm(Legend.LegendForm.LINE);
        l.setTextSize(11f);
        l.setTextColor(Color.BLACK);
        l.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
        l.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        l.setOrientation(Legend.LegendOrientation.HORIZONTAL);
        l.setDrawInside(false);
        
        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setTextSize(11f);
        xAxis.setTextColor(Color.BLACK);
        xAxis.setDrawGridLines(false);
        xAxis.setDrawAxisLine(true);
        
        YAxis leftAxis = chart.getAxisLeft();
        leftAxis.setTextColor(Color.BLACK);
        leftAxis.setAxisLineColor(Color.BLACK);
        leftAxis.setDrawGridLines(true);
        leftAxis.setGranularityEnabled(true);
        
        chart.getAxisRight().setEnabled(false);
        chart.animateX(1500);
    }

    /**
     * Setup the payment type filter chips
     */
    private void setupPaymentTypeFilter() {
        try {
            Log.d(TAG, "Setting up payment type filter");
            
            // Find the chip group
            chipGroupPaymentTypes = findViewById(R.id.chipGroupPaymentTypes);
            if (chipGroupPaymentTypes == null) {
                Log.e(TAG, "Payment type chip group not found");
                return;
            }
            
            // Find all payment type chips
            chipAll = findViewById(R.id.chipAll);
            chipCash = findViewById(R.id.chipCash);
            chipCard = findViewById(R.id.chipCard);
            chipOnline = findViewById(R.id.chipOnline);
            
            // Initialize the filter with all payment types selected
            selectedPaymentTypes.clear();
            selectedPaymentTypes.add("CASH");
            selectedPaymentTypes.add("CARD");
            selectedPaymentTypes.add("ONLINE");
            isAllPaymentTypesSelected = true;
            
            // Set the "All" chip as checked by default
            if (chipAll != null) {
                chipAll.setChecked(true);
            }
            
            // Setup click listeners for payment type chips
            setupPaymentChipListeners();
            
            Log.d(TAG, "Payment type filter setup completed");
        } catch (Exception e) {
            Log.e(TAG, "Error setting up payment type filter: " + e.getMessage(), e);
        }
    }
    
    /**
     * Set up click listeners for payment type filter chips
     */
    private void setupPaymentChipListeners() {
        try {
            if (chipAll != null) {
                chipAll.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    if (isChecked) {
                        // When "All" is selected, select all payment types
                        isAllPaymentTypesSelected = true;
                        selectedPaymentTypes.clear();
                        selectedPaymentTypes.add("CASH");
                        selectedPaymentTypes.add("CARD");
                        selectedPaymentTypes.add("ONLINE");
                        
                        // Uncheck other chips to avoid confusion
                        if (chipCash != null) chipCash.setChecked(false);
                        if (chipCard != null) chipCard.setChecked(false);
                        if (chipOnline != null) chipOnline.setChecked(false);
                        
                        // Apply the filter
                        applyPaymentFilter();
                    } else if (!chipCash.isChecked() && !chipCard.isChecked() && !chipOnline.isChecked()) {
                        // If no other chips are checked, keep "All" checked
                        chipAll.setChecked(true);
                    }
                });
            }
            
            if (chipCash != null) {
                chipCash.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    handlePaymentTypeSelection("CASH", isChecked);
                });
            }
            
            if (chipCard != null) {
                chipCard.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    handlePaymentTypeSelection("CARD", isChecked);
                });
            }
            
            if (chipOnline != null) {
                chipOnline.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    handlePaymentTypeSelection("ONLINE", isChecked);
                });
            }
        } catch (Exception e) {
            Log.e(TAG, "Error setting up payment chip listeners: " + e.getMessage(), e);
        }
    }
    
    /**
     * Handle selection/deselection of a payment type
     */
    private void handlePaymentTypeSelection(String paymentType, boolean isChecked) {
        try {
            // Update the all payment types flag
            isAllPaymentTypesSelected = false;
            
            // Update the selected payment types set
            if (isChecked) {
                selectedPaymentTypes.add(paymentType);
            } else {
                selectedPaymentTypes.remove(paymentType);
            }
            
            // If no payment types are selected, select "All"
            if (selectedPaymentTypes.isEmpty()) {
                isAllPaymentTypesSelected = true;
                selectedPaymentTypes.add("CASH");
                selectedPaymentTypes.add("CARD");
                selectedPaymentTypes.add("ONLINE");
                
                if (chipAll != null) {
                    chipAll.setChecked(true);
                }
            } else if (selectedPaymentTypes.size() == 3) {
                // If all specific payment types are selected, also check "All"
                isAllPaymentTypesSelected = true;
                if (chipAll != null) {
                    chipAll.setChecked(true);
                }
            } else {
                // Otherwise uncheck "All"
                if (chipAll != null) {
                    chipAll.setChecked(false);
                }
            }
            
            // Apply the filter to update the UI
            applyPaymentFilter();
        } catch (Exception e) {
            Log.e(TAG, "Error handling payment type selection: " + e.getMessage(), e);
        }
    }
    
    /**
     * Apply payment filter to bills
     */
    private void applyPaymentFilter() {
        try {
            // Skip if no bills
            if (recentBills == null || recentBills.isEmpty()) {
                Log.d(TAG, "No bills to filter by payment type");
                filteredBills = new ArrayList<>();
                return;
            }
            
            Log.d(TAG, "Filtering bills by payment type: isAllSelected=" + isAllPaymentTypesSelected + 
                  ", selectedTypes=" + selectedPaymentTypes.toString());
            
            // All payment types selected (or none selected), show all bills
            if (isAllPaymentTypesSelected || selectedPaymentTypes.isEmpty()) {
                filteredBills = new ArrayList<>(recentBills);
                Log.d(TAG, "All payment types selected, using all " + filteredBills.size() + " bills");
            } else {
                // Filter by selected payment types
                filteredBills = new ArrayList<>();
                
                for (BillModel bill : recentBills) {
                    if (bill == null) continue;
                    
                    // Get payment method from bill
                    String paymentMethod = bill.getPaymentMethod();
                    if (paymentMethod == null || paymentMethod.trim().isEmpty()) {
                        paymentMethod = "CASH"; // Default to cash
                    }
                    
                    // Normalize payment method
                    paymentMethod = paymentMethod.toUpperCase().trim();
                    
                    // Check if payment method is in selected types
                    boolean isSelected = false;
                    if (selectedPaymentTypes.contains("CASH") && 
                        paymentMethod.contains("CASH")) {
                        isSelected = true;
                    } else if (selectedPaymentTypes.contains("CARD") && 
                             (paymentMethod.contains("CARD") || 
                              paymentMethod.contains("CREDIT") || 
                              paymentMethod.contains("DEBIT"))) {
                        isSelected = true;
                    } else if (selectedPaymentTypes.contains("ONLINE") && 
                             (paymentMethod.contains("ONLINE") || 
                              paymentMethod.contains("UPI") || 
                              paymentMethod.contains("GPAY") || 
                               paymentMethod.contains("PHONEPAY") || 
                               paymentMethod.contains("PAYTM"))) {
                        isSelected = true;
                    }
                    
                    // Add bill if its payment type is selected
                    if (isSelected) {
                        filteredBills.add(bill);
                    }
                }
                
                Log.d(TAG, "Filtered down to " + filteredBills.size() + " bills with selected payment types");
            }
            
            // If we have bills after filtering, update metrics and charts
            if (!filteredBills.isEmpty()) {
                processBills(filteredBills);
                loadRecentTransactions(filteredBills);
                updateTransactionGrowthChart(filteredBills);
            } else {
                // No bills match the filter
                showEmptyState();
            }
            
        } catch (Exception e) {
            Log.e(TAG, "Error applying payment filter: " + e.getMessage(), e);
            // Revert to all bills to prevent a bad filter state
            filteredBills = new ArrayList<>(recentBills);
        }
    }

    /**
     * Setup views for financial trends section
     */
    private void setupFinanceTrendViews() {
        try {
            Log.d(TAG, "Setting up finance trend views");
            
            // Find the transaction growth chart
            lineChartTransactionGrowth = findViewById(R.id.lineChartTransactionGrowth);
            if (lineChartTransactionGrowth != null) {
                // Set up empty chart initially
                lineChartTransactionGrowth.setNoDataText("No transaction data available");
                lineChartTransactionGrowth.setNoDataTextColor(Color.GRAY);
                lineChartTransactionGrowth.getDescription().setEnabled(false);
                lineChartTransactionGrowth.invalidate();
            }
            
            // Find period label for transaction growth
            tvTransactionGrowthPeriod = findViewById(R.id.tvTransactionGrowthPeriod);
            if (tvTransactionGrowthPeriod != null) {
                // Set default text
                tvTransactionGrowthPeriod.setText("Transaction Growth (All Time)");
            }
            
            // Find and set up summary views
            tvSummaryPeriod = findViewById(R.id.tvSummaryPeriod);
            tvSummaryTotalRevenue = findViewById(R.id.tvSummaryTotalRevenue);
            tvSummaryTransactionCount = findViewById(R.id.tvSummaryTransactionCount);
            tvSummaryAvgBillValue = findViewById(R.id.tvSummaryAvgBillValue);
            tvSummaryGrowthRate = findViewById(R.id.tvSummaryGrowthRate);
            
            // Set default values
            if (tvSummaryPeriod != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
                String periodText = sdf.format(startDateCalendar.getTime()) + " to " + 
                                    sdf.format(endDateCalendar.getTime());
                tvSummaryPeriod.setText(periodText);
            }
            
            if (tvSummaryTotalRevenue != null) {
                tvSummaryTotalRevenue.setText(CurrencyUtils.formatToRupees(0));
            }
            
            if (tvSummaryTransactionCount != null) {
                tvSummaryTransactionCount.setText("0");
            }
            
            if (tvSummaryAvgBillValue != null) {
                tvSummaryAvgBillValue.setText(CurrencyUtils.formatToRupees(0));
            }
            
            if (tvSummaryGrowthRate != null) {
                tvSummaryGrowthRate.setText("0%");
            }
            
            Log.d(TAG, "Finance trend views setup completed");
        } catch (Exception e) {
            Log.e(TAG, "Error setting up finance trend views: " + e.getMessage(), e);
        }
    }
    
    /**
     * Update transaction growth chart with bill data
     */
    private void updateTransactionGrowthChart(List<BillModel> bills) {
        try {
            if (bills == null || bills.isEmpty() || lineChartTransactionGrowth == null) {
                return;
            }
            
            // Sort bills by date (oldest first)
            List<BillModel> sortedBills = new ArrayList<>(bills);
            sortedBills.sort((b1, b2) -> {
                if (b1.getBillTime() == null && b2.getBillTime() == null) return 0;
                if (b1.getBillTime() == null) return -1;
                if (b2.getBillTime() == null) return 1;
                return b1.getBillTime().compareTo(b2.getBillTime());
            });
            
            // Group bills by day
            Map<String, Double> dailyRevenue = new HashMap<>();
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            
            for (BillModel bill : sortedBills) {
                if (bill.getBillTime() == null) continue;
                
                String dateKey = dateFormat.format(bill.getBillTime().toDate());
                Double currentAmount = dailyRevenue.getOrDefault(dateKey, 0.0);
                dailyRevenue.put(dateKey, currentAmount + bill.getTotalAmount());
            }
            
            // Convert to entries for chart
            List<com.github.mikephil.charting.data.Entry> entries = new ArrayList<>();
            List<String> dateLabels = new ArrayList<>(dailyRevenue.keySet());
            Collections.sort(dateLabels);
            
            for (int i = 0; i < dateLabels.size(); i++) {
                String dateKey = dateLabels.get(i);
                entries.add(new com.github.mikephil.charting.data.Entry(i, dailyRevenue.get(dateKey).floatValue()));
            }
            
            // Create dataset
            com.github.mikephil.charting.data.LineDataSet dataSet = new com.github.mikephil.charting.data.LineDataSet(entries, "Daily Revenue");
            dataSet.setColor(Color.BLUE);
            dataSet.setLineWidth(2f);
            dataSet.setCircleColor(Color.BLUE);
            dataSet.setCircleRadius(3f);
            dataSet.setDrawValues(false);
            
            // Create data and set to chart
            com.github.mikephil.charting.data.LineData lineData = new com.github.mikephil.charting.data.LineData(dataSet);
            lineChartTransactionGrowth.setData(lineData);
            
            // Format X axis (dates)
            com.github.mikephil.charting.components.XAxis xAxis = lineChartTransactionGrowth.getXAxis();
            xAxis.setValueFormatter(new com.github.mikephil.charting.formatter.ValueFormatter() {
                @Override
                public String getFormattedValue(float value) {
                    int index = (int) value;
                    if (index >= 0 && index < dateLabels.size()) {
                        String dateKey = dateLabels.get(index);
                        try {
                            Date date = dateFormat.parse(dateKey);
                            return new SimpleDateFormat("dd/MM", Locale.getDefault()).format(date);
                        } catch (Exception e) {
                            return dateKey;
                        }
                    }
                    return "";
                }
            });
            
            // Update chart
            lineChartTransactionGrowth.getDescription().setEnabled(false);
            lineChartTransactionGrowth.invalidate();
            
            // Update period label
            if (tvTransactionGrowthPeriod != null && !sortedBills.isEmpty()) {
                BillModel firstBill = sortedBills.get(0);
                BillModel lastBill = sortedBills.get(sortedBills.size() - 1);
                
                if (firstBill.getBillTime() != null && lastBill.getBillTime() != null) {
                    SimpleDateFormat displayFormat = new SimpleDateFormat("dd MMM", Locale.getDefault());
                    String periodText = "Transaction Growth (" +
                                        displayFormat.format(firstBill.getBillTime().toDate()) + " to " +
                                        displayFormat.format(lastBill.getBillTime().toDate()) + ")";
                    tvTransactionGrowthPeriod.setText(periodText);
                }
            }
            
            // Update summary with this data
            updateFinancialSummary(bills);
            
        } catch (Exception e) {
            Log.e(TAG, "Error updating transaction growth chart: " + e.getMessage(), e);
        }
    }
    
    /**
     * Update financial summary information
     */
    private void updateFinancialSummary(List<BillModel> bills) {
        try {
            if (bills == null || bills.isEmpty()) return;
            
            // Calculate total revenue
            double totalRevenue = 0;
            for (BillModel bill : bills) {
                totalRevenue += bill.getTotalAmount();
            }
            
            // Calculate average bill value
            double avgBillValue = totalRevenue / bills.size();
            
            // Calculate growth rate (compare first and second half of period)
            double growthRate = 0;
            
            if (bills.size() >= 4) { // Need at least a few bills to calculate growth
                List<BillModel> sortedBills = new ArrayList<>(bills);
                sortedBills.sort((b1, b2) -> {
                    if (b1.getBillTime() == null && b2.getBillTime() == null) return 0;
                    if (b1.getBillTime() == null) return -1;
                    if (b2.getBillTime() == null) return 1;
                    return b1.getBillTime().compareTo(b2.getBillTime());
                });
                
                int midPoint = sortedBills.size() / 2;
                List<BillModel> firstHalf = sortedBills.subList(0, midPoint);
                List<BillModel> secondHalf = sortedBills.subList(midPoint, sortedBills.size());
                
                double firstHalfRevenue = 0;
                for (BillModel bill : firstHalf) {
                    firstHalfRevenue += bill.getTotalAmount();
                }
                
                double secondHalfRevenue = 0;
                for (BillModel bill : secondHalf) {
                    secondHalfRevenue += bill.getTotalAmount();
                }
                
                if (firstHalfRevenue > 0) {
                    growthRate = ((secondHalfRevenue - firstHalfRevenue) / firstHalfRevenue) * 100;
                }
            }
            
            // Update UI
            if (tvSummaryPeriod != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
                String periodText = sdf.format(startDateCalendar.getTime()) + " to " + 
                                    sdf.format(endDateCalendar.getTime());
                tvSummaryPeriod.setText(periodText);
            }
            
            if (tvSummaryTotalRevenue != null) {
                tvSummaryTotalRevenue.setText(CurrencyUtils.formatToRupees(totalRevenue));
            }
            
            if (tvSummaryTransactionCount != null) {
                tvSummaryTransactionCount.setText(String.valueOf(bills.size()));
            }
            
            if (tvSummaryAvgBillValue != null) {
                tvSummaryAvgBillValue.setText(CurrencyUtils.formatToRupees(avgBillValue));
            }
            
            if (tvSummaryGrowthRate != null) {
                String prefix = growthRate >= 0 ? "+" : "";
                tvSummaryGrowthRate.setText(prefix + String.format(Locale.getDefault(), "%.1f%%", growthRate));
                tvSummaryGrowthRate.setTextColor(growthRate >= 0 ? Color.rgb(76, 175, 80) : Color.rgb(244, 67, 54));
            }
            
        } catch (Exception e) {
            Log.e(TAG, "Error updating financial summary: " + e.getMessage(), e);
        }
    }

    /**
     * Calculate a summary of revenue by payment method
     * @return Map with payment method names as keys and revenue amounts as values
     */
    private Map<String, Double> calculatePaymentMethodSummary() {
        Map<String, Double> paymentMethodRevenue = new HashMap<>();
        
        try {
            if (filteredBills == null || filteredBills.isEmpty()) {
                Log.d(TAG, "No bills available for payment method summary");
                return paymentMethodRevenue;
            }
            
            Log.d(TAG, "Calculating payment method summary for " + filteredBills.size() + " bills");
            
            // Process each bill to categorize payment methods
            for (BillModel bill : filteredBills) {
                if (bill == null || bill.getTotalAmount() <= 0) continue;
                
                double amount = bill.getTotalAmount();
                
                String paymentMethod = bill.getPaymentMethod();
                if (paymentMethod == null) {
                    paymentMethod = "CASH"; // Default to cash
                }
                
                // Normalize payment method to standard categories
                paymentMethod = paymentMethod.toUpperCase().trim();
                
                if (paymentMethod.contains("CASH")) {
                    paymentMethod = "CASH";
                } else if (paymentMethod.contains("CARD") || paymentMethod.contains("CREDIT") || 
                         paymentMethod.contains("DEBIT")) {
                    paymentMethod = "CARD";
                } else if (paymentMethod.contains("GPAY") || paymentMethod.contains("PHONEPAY") || 
                        paymentMethod.contains("PAYTM") || paymentMethod.contains("ONLINE") || 
                        paymentMethod.contains("UPI")) {
                    paymentMethod = "ONLINE";
                } else {
                    paymentMethod = "OTHER";
                }
                
                // Add to the map
                Double current = paymentMethodRevenue.getOrDefault(paymentMethod, 0.0);
                paymentMethodRevenue.put(paymentMethod, current + amount);
            }
            
            Log.d(TAG, "Payment method summary completed: " + paymentMethodRevenue.size() + " methods found");
            
            // Format the payment method names for display
            Map<String, Double> formattedMap = new HashMap<>();
            for (Map.Entry<String, Double> entry : paymentMethodRevenue.entrySet()) {
                String formattedName = formatPaymentMethodName(entry.getKey());
                formattedMap.put(formattedName, entry.getValue());
            }
            
            return formattedMap;
            
        } catch (Exception e) {
            Log.e(TAG, "Error calculating payment method summary: " + e.getMessage(), e);
            return paymentMethodRevenue;
        }
    }
    
    /**
     * Process bills to calculate financial metrics and update charts
     * @param bills List of bills to process
     */
    private void processBills(List<BillModel> bills) {
        try {
            if (bills == null || bills.isEmpty()) {
                Log.d(TAG, "No bills to process");
                setDefaultMetrics();
                return;
            }
            
            Log.d(TAG, "Processing " + bills.size() + " bills for financial dashboard");
            
            // Calculate metrics
            double totalRevenue = 0;
            double roomRevenue = 0;
            double foodRevenue = 0;
            int totalBills = bills.size();
            double cashRevenue = 0;
            double cardRevenue = 0;
            double onlineRevenue = 0;
            
            // Map for payment methods 
            Map<String, Double> paymentMethodRevenue = new HashMap<>();
            
            // Process each bill
            for (BillModel bill : bills) {
                if (bill == null) continue;
                
                // Get the normalized payment method
                String paymentMethod = BillsManager.normalizePaymentMethod(bill.getPaymentMethod());
                
                // Add to total revenue
                double amount = bill.getTotalAmount();
                totalRevenue += amount;
                
                // Categorize by bill type
                if (bill.isRoomBill()) {
                    roomRevenue += amount;
                } else {
                    foodRevenue += amount;
                }
                
                // Categorize by payment method
                if (paymentMethod.equals("CASH")) {
                    cashRevenue += amount;
                } else if (paymentMethod.equals("CARD")) {
                    cardRevenue += amount;
                } else if (paymentMethod.equals("ONLINE")) {
                    onlineRevenue += amount;
                }
                
                // Add to payment method map
                Double current = paymentMethodRevenue.getOrDefault(paymentMethod, 0.0);
                paymentMethodRevenue.put(paymentMethod, current + amount);
            }
            
            // Calculate average bill amount
            double avgOrderValue = totalRevenue / Math.max(1, totalBills);
            
            // Update UI with metrics
            updateUIWithMetrics(totalRevenue, totalBills, avgOrderValue, roomRevenue, foodRevenue,
                    cashRevenue, cardRevenue, onlineRevenue, paymentMethodRevenue);
            
            // Update charts
            updateCharts(bills, paymentMethodRevenue);
            
            Log.d(TAG, "Financial dashboard metrics updated: Total Revenue: " + totalRevenue + 
                        ", Total Bills: " + totalBills);
        } catch (Exception e) {
            Log.e(TAG, "Error processing bills: " + e.getMessage(), e);
            setDefaultMetrics();
        }
    }
    
    /**
     * Update UI elements with the calculated financial metrics
     */
    private void updateUIWithMetrics(double totalRevenue, int totalBills, double avgOrderValue, 
                                    double roomRevenue, double foodRevenue,
                                    double cashRevenue, double cardRevenue, double onlineRevenue,
                                    Map<String, Double> paymentMethodRevenue) {
        // Format revenue as currency
        String totalRevenueFormatted = CurrencyUtils.formatToRupees(totalRevenue);
        String avgOrderValueFormatted = CurrencyUtils.formatToRupees(avgOrderValue);
        
        // Update text views with available variables
        tvTotalRevenue.setText(totalRevenueFormatted);
        tvTotalBills.setText(String.valueOf(totalBills));
        tvAvgOrderValue.setText(avgOrderValueFormatted);
        
        // Update payment method breakdown
        tvCashRevenue.setText(CurrencyUtils.formatToRupees(cashRevenue));
        tvCardRevenue.setText(CurrencyUtils.formatToRupees(cardRevenue));
        tvDigitalRevenue.setText(CurrencyUtils.formatToRupees(onlineRevenue));
        
        // Log payment breakdown for debugging
        Log.d(TAG, "Payment breakdown - Cash: " + cashRevenue + ", Card: " + cardRevenue + ", Digital: " + onlineRevenue);
    }
    
    /**
     * Update charts with transaction data
     */
    private void updateCharts(List<BillModel> bills, Map<String, Double> paymentMethodRevenue) {
        // Update payment methods chart
        updatePaymentMethodsChart(paymentMethodRevenue);
        
        // Update transaction growth chart
        updateTransactionGrowthChart(bills);
        
        // Calculate revenue values
        double cashRevenue = 0, cardRevenue = 0, onlineRevenue = 0, totalRevenue = 0;
        
        for (BillModel bill : bills) {
            double amount = bill.getTotalAmount();
            totalRevenue += amount;
            
            String paymentMethod = BillsManager.normalizePaymentMethod(bill.getPaymentMethod());
            if ("CASH".equals(paymentMethod)) {
                cashRevenue += amount;
            } else if ("CARD".equals(paymentMethod)) {
                cardRevenue += amount;
            } else if ("ONLINE".equals(paymentMethod)) {
                onlineRevenue += amount;
            }
        }
        
        // Update revenue chart
        updateRevenueChart(cashRevenue, cardRevenue, onlineRevenue, totalRevenue);
    }
    
    /**
     * Set default values for metrics when no data is available
     */
    private void setDefaultMetrics() {
        try {
            // Set default values for all metrics
            if (tvTotalRevenue != null) tvTotalRevenue.setText(CurrencyUtils.formatToRupees(0));
            if (tvTotalBills != null) tvTotalBills.setText("0");
            if (tvAvgOrderValue != null) tvAvgOrderValue.setText(CurrencyUtils.formatToRupees(0));
            if (tvCashRevenue != null) tvCashRevenue.setText(CurrencyUtils.formatToRupees(0));
            if (tvCardRevenue != null) tvCardRevenue.setText(CurrencyUtils.formatToRupees(0));
            if (tvDigitalRevenue != null) tvDigitalRevenue.setText(CurrencyUtils.formatToRupees(0));
            
            // Set up empty charts
            Map<String, Double> emptyMap = new HashMap<>();
            emptyMap.put("CASH", 0.0);
            emptyMap.put("CARD", 0.0);
            emptyMap.put("ONLINE", 0.0);
            
            updateRevenueChart(0, 0, 0, 0);
            updatePaymentMethodsChart(emptyMap);
            
        } catch (Exception e) {
            Log.e(TAG, "Error setting default metrics: " + e.getMessage(), e);
        }
    }
    
    /**
     * Update the revenue pie chart with the calculated values
     */
    private void updateRevenueChart(double cashRevenue, double cardRevenue, double onlineRevenue, double totalRevenue) {
        try {
            // Find the pie chart
            PieChart pieChart = findViewById(R.id.pieChartRevenue);
            if (pieChart == null) {
                Log.e(TAG, "Revenue pie chart not found");
                return;
            }
            
            // Check if all values are zero
            boolean hasData = (cashRevenue > 0 || cardRevenue > 0 || onlineRevenue > 0);
            
            // Create entries for the chart
            List<PieEntry> entries = new ArrayList<>();
            
            if (hasData) {
                // Add entries for each payment type with non-zero value
                if (cashRevenue > 0) {
                    entries.add(new PieEntry((float) cashRevenue, "Cash"));
                }
                
                if (cardRevenue > 0) {
                    entries.add(new PieEntry((float) cardRevenue, "Card"));
                }
                
                if (onlineRevenue > 0) {
                    entries.add(new PieEntry((float) onlineRevenue, "Digital"));
                }
            } else {
                // Add placeholder entry if no data
                entries.add(new PieEntry(1f, "No Revenue Data"));
            }
            
            // Create dataset
            PieDataSet dataSet = new PieDataSet(entries, "Revenue by Payment Type");
            dataSet.setSliceSpace(3f);
            dataSet.setSelectionShift(5f);
            
            // Set colors
            ArrayList<Integer> colors = new ArrayList<>();
            
            if (hasData) {
                for (PieEntry entry : entries) {
                    String label = entry.getLabel();
                    if ("Cash".equals(label)) {
                        colors.add(Color.rgb(76, 175, 80));  // GREEN
                    } else if ("Card".equals(label)) {
                        colors.add(Color.rgb(33, 150, 243)); // BLUE
                    } else if ("Digital".equals(label)) {
                        colors.add(Color.rgb(156, 39, 176)); // PURPLE
                    } else {
                        colors.add(Color.rgb(255, 152, 0));  // ORANGE
                    }
                }
            } else {
                colors.add(Color.LTGRAY); // Gray for placeholder
            }
            
            dataSet.setColors(colors);
            
            // Format dataset
            dataSet.setValueLinePart1OffsetPercentage(80f);
            dataSet.setValueLinePart1Length(0.3f);
            dataSet.setValueLinePart2Length(0.4f);
            dataSet.setYValuePosition(PieDataSet.ValuePosition.OUTSIDE_SLICE);
            
            // Create pie data
            PieData data = new PieData(dataSet);
            
            // Format values
            final boolean finalHasData = hasData;
            data.setValueFormatter(new com.github.mikephil.charting.formatter.ValueFormatter() {
                @Override
                public String getFormattedValue(float value) {
                    if (!finalHasData) return "";
                    return CurrencyUtils.formatToRupees(value);
                }
            });
            
            data.setValueTextSize(11f);
            data.setValueTextColor(Color.BLACK);
            
            // Set data to chart
            pieChart.setData(data);
            
            // Configure chart
            pieChart.getDescription().setEnabled(false);
            pieChart.setExtraOffsets(20, 10, 20, 10);
            pieChart.setDrawHoleEnabled(true);
            pieChart.setHoleColor(Color.WHITE);
            pieChart.setTransparentCircleColor(Color.WHITE);
            pieChart.setTransparentCircleAlpha(110);
            pieChart.setHoleRadius(58f);
            pieChart.setTransparentCircleRadius(61f);
            pieChart.setDrawCenterText(true);
            
            // Set center text
            if (hasData) {
                pieChart.setCenterText(CurrencyUtils.formatToRupees(totalRevenue));
            } else {
                pieChart.setCenterText("No Revenue Data");
            }
            
            pieChart.setCenterTextSize(16f);
            pieChart.setCenterTextColor(Color.DKGRAY);
            
            // Configure legend
            Legend legend = pieChart.getLegend();
            legend.setEnabled(true);
            legend.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
            legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
            legend.setOrientation(Legend.LegendOrientation.HORIZONTAL);
            legend.setDrawInside(false);
            
            // Refresh chart
            pieChart.invalidate();
            
        } catch (Exception e) {
            Log.e(TAG, "Error updating revenue chart: " + e.getMessage(), e);
        }
    }
    
    /**
     * Update the payment methods distribution pie chart
     */
    private void updatePaymentMethodsChart(Map<String, Double> paymentMethodRevenue) {
        try {
            // Ensure chart is initialized
            if (pieChartPaymentMethods == null) {
                pieChartPaymentMethods = findViewById(R.id.pieChartPaymentMethods);
                if (pieChartPaymentMethods == null) {
                    Log.e(TAG, "Payment methods chart is null, cannot update");
                    return;
                }
                configurePaymentMethodsChart(pieChartPaymentMethods);
            }
            
            // Ensure we have data to display
            if (paymentMethodRevenue == null || paymentMethodRevenue.isEmpty()) {
                Log.w(TAG, "No payment method data to display");
                pieChartPaymentMethods.setData(null);
                pieChartPaymentMethods.invalidate();
                return;
            }
            
            // Check if there are non-zero values
            boolean hasNonZeroValues = false;
            for (Double value : paymentMethodRevenue.values()) {
                if (value != null && value > 0) {
                    hasNonZeroValues = true;
                    break;
                }
            }
            
            if (!hasNonZeroValues) {
                Log.w(TAG, "All payment methods have zero values");
                pieChartPaymentMethods.setData(null);
                pieChartPaymentMethods.invalidate();
                return;
            }
            
            // Create dataset entries
            final boolean finalHasNonZeroValues = hasNonZeroValues;
            ArrayList<PieEntry> entries = new ArrayList<>();
            ArrayList<Integer> colors = new ArrayList<>();
            
            // Add entries for each payment method with non-zero value
            for (Map.Entry<String, Double> entry : paymentMethodRevenue.entrySet()) {
                if (entry.getValue() != null && entry.getValue() > 0) {
                    String methodName = formatPaymentMethodName(entry.getKey());
                    entries.add(new PieEntry(entry.getValue().floatValue(), methodName));
                    
                    // Add colors based on payment method
                    if (entry.getKey().contains("CASH")) {
                        colors.add(Color.rgb(67, 160, 71)); // Green
                    } else if (entry.getKey().contains("CARD")) {
                        colors.add(Color.rgb(33, 150, 243)); // Blue
                    } else if (entry.getKey().contains("ONLINE")) {
                        colors.add(Color.rgb(156, 39, 176)); // Purple
                    } else {
                        colors.add(Color.rgb(255, 193, 7)); // Amber
                    }
                }
            }
            
            // Create dataset
            PieDataSet dataSet = new PieDataSet(entries, "Payment Methods");
            dataSet.setSliceSpace(3f);
            dataSet.setSelectionShift(5f);
            dataSet.setColors(colors);
            dataSet.setValueLinePart1OffsetPercentage(80.f);
            dataSet.setValueLinePart1Length(0.2f);
            dataSet.setValueLinePart2Length(0.4f);
            dataSet.setYValuePosition(PieDataSet.ValuePosition.OUTSIDE_SLICE);
            
            // Create and format the data
            PieData data = new PieData(dataSet);
            data.setValueFormatter(new ValueFormatter() {
                @Override
                public String getFormattedValue(float value) {
                    if (!finalHasNonZeroValues) return "";
                    return String.format("%.1f%%", value);
                }
            });
            data.setValueTextSize(11f);
            data.setValueTextColor(Color.BLACK);
            
            // Set data to chart and refresh
            pieChartPaymentMethods.setData(data);
            pieChartPaymentMethods.highlightValues(null);
            pieChartPaymentMethods.invalidate();
            pieChartPaymentMethods.setVisibility(View.VISIBLE);
            
        } catch (Exception e) {
            Log.e(TAG, "Error updating payment methods chart: " + e.getMessage(), e);
        }
    }

    /**
     * Format payment method names for display
     * @param method The payment method to format
     * @return Formatted payment method name
     */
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
            case "PAYTM":
            case "UPI":
                return "Digital";
            default:
                // Capitalize first letter of each word
                String[] words = method.split("\\s+");
                StringBuilder result = new StringBuilder();
                for (String word : words) {
                    if (!word.isEmpty()) {
                        result.append(Character.toUpperCase(word.charAt(0)))
                              .append(word.substring(1).toLowerCase())
                              .append(" ");
                    }
                }
                return result.toString().trim();
        }
    }

    private void setupLowStockNotifications() {
        // This method checks for any inventory items that are low in stock
        // and displays a notification if needed.
        try {
            // This is a placeholder for actual low stock notification logic
            // In a real app, we would check inventory levels and notify accordingly
            Log.d(TAG, "Setting up low stock notifications");
            
            // Implementation would typically:
            // 1. Query inventory database for items below threshold
            // 2. Create notifications for important items
            // 3. Display count of low stock items in a badge
            
        } catch (Exception e) {
            Log.e(TAG, "Error setting up low stock notifications: " + e.getMessage(), e);
        }
    }

    /**
     * Shows the progress indicator
     */
    private void showProgressIndicator() {
        if (progressIndicator != null) {
            progressIndicator.setVisibility(View.VISIBLE);
        }
        if (progressBarInsideScroll != null) {
            progressBarInsideScroll.setVisibility(View.VISIBLE);
        }
    }

    /**
     * Hides the progress indicator
     */
    private void hideProgressIndicator() {
        if (progressIndicator != null) {
            progressIndicator.setVisibility(View.GONE);
        }
        if (progressBarInsideScroll != null) {
            progressBarInsideScroll.setVisibility(View.GONE);
        }
    }

    private void showErrorMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        Log.e(TAG, "Error: " + message);
        
        // Show a fallback empty state
        TextView tvFallbackMessage = findViewById(R.id.tvFallbackMessage);
        if (tvFallbackMessage != null) {
            tvFallbackMessage.setText(message);
            tvFallbackMessage.setVisibility(View.VISIBLE);
        }
    }
} 