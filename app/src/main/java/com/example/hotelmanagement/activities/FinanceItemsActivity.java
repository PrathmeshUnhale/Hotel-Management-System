package com.example.hotelmanagement.activities;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.appcompat.widget.Toolbar;
import android.view.Menu;
import android.view.MenuItem;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.TransactionAdapter;
import com.example.hotelmanagement.adapters.BillItemsAdapter;
import com.example.hotelmanagement.database.BillsManager;
import com.example.hotelmanagement.models.BillModel;
import com.example.hotelmanagement.utils.PdfHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.example.hotelmanagement.utils.BillManager;
import com.example.hotelmanagement.utils.InvoiceManager;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.text.NumberFormat;
import android.widget.LinearLayout;
import android.app.ProgressDialog;

public class FinanceItemsActivity extends AppCompatActivity implements TransactionAdapter.OnBillClickListener {

    private static final String TAG = "FinanceItemsActivity";
    private RecyclerView recyclerView;
    private TransactionAdapter adapter;
    private BillsManager billsManager;
    private TextView tvStartDate, tvEndDate, tvFilterTitle, tvEmptyState;
    private Button btnApplyFilter;
    private Spinner spinnerPaymentMethod;
    private FloatingActionButton fabPrevious, fabNext;
    private TextView tvPageInfo;
    
    private Date startDate = null;
    private Date endDate = null;
    private String selectedPaymentMethod = "All";
    private SimpleDateFormat displayFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
    
    // Bill category filter
    private boolean isRoomBill = false;
    private boolean filterByCategory = false;
    
    // Pagination variables
    private static final int BILLS_PER_PAGE = 10;
    private int currentPage = 1;
    private int totalBills = 0;
    private int totalPages = 0;
    private List<BillModel> allBills = new ArrayList<>();
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_finance_items);
        
        // Set up toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
        
        // Initialize views
        recyclerView = findViewById(R.id.recyclerViewItems);
        tvStartDate = findViewById(R.id.tvStartDate);
        tvEndDate = findViewById(R.id.tvEndDate);
        tvFilterTitle = findViewById(R.id.tvFilterTitle);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        btnApplyFilter = findViewById(R.id.btnApplyFilter);
        spinnerPaymentMethod = findViewById(R.id.spinnerPaymentMethod);
        fabPrevious = findViewById(R.id.fabPrevious);
        fabNext = findViewById(R.id.fabNext);
        tvPageInfo = findViewById(R.id.tvPageInfo);
        
        // Set title based on intent
        String itemType = getIntent().getStringExtra("item_type");
        if (itemType != null) {
            tvFilterTitle.setText(itemType + " Filter");
            setTitle(itemType);
        } else {
            tvFilterTitle.setText("Bills Filter");
            setTitle("All Bills");
        }
        
        // Check if category filter is specified
        if (getIntent().hasExtra("is_room_bill")) {
            filterByCategory = true;
            isRoomBill = getIntent().getBooleanExtra("is_room_bill", false);
            Log.d(TAG, "Filtering by category: " + (isRoomBill ? "Room Bills" : "Food Bills"));
        }
        
        // Initialize BillsManager
        billsManager = BillsManager.getInstance(this);
        
        // Set up RecyclerView
        setupRecyclerView();
        
        // Set up date selection
        setupDateSelectors();
        
        // Set up payment method spinner
        setupPaymentMethodSpinner();
        
        // Set up apply button
        btnApplyFilter.setOnClickListener(v -> applyFilters());
        
        // Set up pagination controls
        setupPaginationControls();
        
        // Check if date filters were passed in the intent
        if (getIntent().hasExtra("start_date") && getIntent().hasExtra("end_date")) {
            long startMillis = getIntent().getLongExtra("start_date", 0);
            long endMillis = getIntent().getLongExtra("end_date", 0);
            
            if (startMillis > 0 && endMillis > 0) {
                startDate = new Date(startMillis);
                endDate = new Date(endMillis);
                
                // Update the date display
                tvStartDate.setText(displayFormat.format(startDate));
                tvEndDate.setText(displayFormat.format(endDate));
                
                // Load bills with the provided date filters
                loadBills();
                return;
            }
        }
        
        // Set default dates (last 30 days) if no dates were provided
        setDefaultDateRange();
        
        // Load initial data
        loadBills();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_finance_items, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        
        if (id == android.R.id.home) {
            finish();
            return true;
        } else if (id == R.id.action_view_all) {
            // Load all bills without date filters
            loadAllBills();
            return true;
        }
        
        return super.onOptionsItemSelected(item);
    }
    
    private void setupPaginationControls() {
        // Set up pagination buttons
        fabPrevious.setOnClickListener(v -> {
            if (currentPage > 1) {
                currentPage--;
                updatePageInfo();
                displayCurrentPage();
            }
        });
        
        fabNext.setOnClickListener(v -> {
            if (currentPage < totalPages) {
                currentPage++;
                updatePageInfo();
                displayCurrentPage();
            }
        });
        
        // Hide pagination initially
        tvPageInfo.setVisibility(View.GONE);
        fabPrevious.setVisibility(View.GONE);
        fabNext.setVisibility(View.GONE);
    }
    
    private void updatePageInfo() {
        tvPageInfo.setText(String.format(Locale.getDefault(), "Page %d of %d", currentPage, totalPages));
        
        // Enable/disable buttons based on current page
        fabPrevious.setEnabled(currentPage > 1);
        fabNext.setEnabled(currentPage < totalPages);
        
        // Adjust button appearance based on enabled state
        fabPrevious.setAlpha(currentPage > 1 ? 1.0f : 0.5f);
        fabNext.setAlpha(currentPage < totalPages ? 1.0f : 0.5f);
    }
    
    private void displayCurrentPage() {
        int startIndex = (currentPage - 1) * BILLS_PER_PAGE;
        int endIndex = Math.min(startIndex + BILLS_PER_PAGE, allBills.size());
        
        if (startIndex < allBills.size()) {
            List<BillModel> currentPageBills = allBills.subList(startIndex, endIndex);
            adapter.updateData(currentPageBills);
            recyclerView.smoothScrollToPosition(0);
        }
    }
    
    private void setupDateSelectors() {
        tvStartDate.setOnClickListener(v -> showDatePicker(true));
        tvEndDate.setOnClickListener(v -> showDatePicker(false));
    }
    
    private void showDatePicker(boolean isStartDate) {
        Calendar calendar = Calendar.getInstance();
        if (isStartDate && startDate != null) {
            calendar.setTime(startDate);
        } else if (!isStartDate && endDate != null) {
            calendar.setTime(endDate);
        }
        
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);
        
        DatePickerDialog datePickerDialog = new DatePickerDialog(this, (view, selectedYear, selectedMonth, selectedDay) -> {
            Calendar selectedCalendar = Calendar.getInstance();
            selectedCalendar.set(selectedYear, selectedMonth, selectedDay);
            
            if (isStartDate) {
                startDate = selectedCalendar.getTime();
                tvStartDate.setText(displayFormat.format(startDate));
            } else {
                endDate = selectedCalendar.getTime();
                tvEndDate.setText(displayFormat.format(endDate));
            }
        }, year, month, day);
        
        datePickerDialog.show();
    }
    
    private void setupPaymentMethodSpinner() {
        // Payment methods
        String[] paymentMethods = {"All", "Cash", "Card", "PhonePay", "Google Pay"};
        
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, paymentMethods);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPaymentMethod.setAdapter(adapter);
        
        spinnerPaymentMethod.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedPaymentMethod = paymentMethods[position];
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedPaymentMethod = "All";
            }
        });
    }
    
    private void setDefaultDateRange() {
        Calendar calendar = Calendar.getInstance();
        endDate = calendar.getTime();
        
        calendar.add(Calendar.MONTH, -1);
        startDate = calendar.getTime();
        
        tvStartDate.setText(displayFormat.format(startDate));
        tvEndDate.setText(displayFormat.format(endDate));
    }
    
    private void applyFilters() {
        if (startDate != null && endDate != null) {
            if (startDate.after(endDate)) {
                Toast.makeText(this, "Start date cannot be after end date", Toast.LENGTH_SHORT).show();
                return;
            }
            loadBills();
        } else {
            Toast.makeText(this, "Please select both start and end dates", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void loadAllBills() {
        // Show loading state
        tvEmptyState.setText("Loading all bills...");
        tvEmptyState.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
        
        billsManager.getAllBills(new BillsManager.BillsListCallback() {
            @Override
            public void onSuccess(List<BillModel> bills) {
                processBills(bills);
            }

            @Override
            public void onError(Exception e) {
                showError("Error loading bills: " + e.getMessage());
                Log.e(TAG, "Error loading all bills", e);
            }
        });
    }
    
    private void loadBills() {
        // Show loading state
        tvEmptyState.setText("Loading...");
        tvEmptyState.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
        
        // First check if we need to filter by category
        if (filterByCategory) {
            if ("All".equals(selectedPaymentMethod)) {
                // Get bills by category and date range
                billsManager.getBillsByDateRange(startDate, endDate, isRoomBill, new BillsManager.BillsListCallback() {
                    @Override
                    public void onSuccess(List<BillModel> bills) {
                        processBills(bills);
                    }

                    @Override
                    public void onError(Exception e) {
                        showError("Error loading bills: " + e.getMessage());
                        Log.e(TAG, "Error loading bills by date range and category", e);
                    }
                });
            } else {
                // Get bills by category, date range, and payment method
                // Convert UI-friendly payment method to database value
                String paymentMethodCode = normalizePaymentMethod(selectedPaymentMethod);
                
                billsManager.getBillsByDateAndPaymentMethod(
                        startDate, endDate, paymentMethodCode, isRoomBill, 
                        new BillsManager.BillsListCallback() {
                    @Override
                    public void onSuccess(List<BillModel> bills) {
                        processBills(bills);
                    }

                    @Override
                    public void onError(Exception e) {
                        showError("Error loading bills: " + e.getMessage());
                        Log.e(TAG, "Error loading bills by date, payment method, and category", e);
                    }
                });
            }
            return;
        }
        
        // If no category filter, get bills from both databases
        if ("All".equals(selectedPaymentMethod)) {
            // Get all bills in date range
            billsManager.getBillsByDateRange(startDate, endDate, new BillsManager.BillsListCallback() {
                @Override
                public void onSuccess(List<BillModel> bills) {
                    processBills(bills);
                }

                @Override
                public void onError(Exception e) {
                    showError("Error loading bills: " + e.getMessage());
                    Log.e(TAG, "Error loading bills by date range", e);
                }
            });
        } else {
            // Convert UI-friendly payment method to database value
            String paymentMethodCode = normalizePaymentMethod(selectedPaymentMethod);
            
            // Get bills by payment method and date
            billsManager.getBillsByDateAndPaymentMethod(
                    startDate, endDate, paymentMethodCode, 
                    new BillsManager.BillsListCallback() {
                @Override
                public void onSuccess(List<BillModel> bills) {
                    processBills(bills);
                }

                @Override
                public void onError(Exception e) {
                    showError("Error loading bills: " + e.getMessage());
                    Log.e(TAG, "Error loading bills by date and payment method", e);
                }
            });
        }
    }
    
    /**
     * Convert UI-friendly payment method to database value
     */
    private String normalizePaymentMethod(String method) {
        if (method == null) return "";
        
        switch (method) {
            case "Cash":
                return "CASH";
            case "Card":
                return "CARD";
            case "PhonePay":
                return "PHONEPAY";
            case "Google Pay":
                return "GPAY";
            default:
                return method.toUpperCase();
        }
    }
    
    private void processBills(List<BillModel> bills) {
        // Prevent null pointer exceptions
        if (bills == null) {
            bills = new ArrayList<>();
        }
        
        // Store all fetched bills
        allBills = new ArrayList<>(bills);
        totalBills = allBills.size();
        
        // Calculate pagination
        totalPages = (int) Math.ceil((double) totalBills / BILLS_PER_PAGE);
        if (currentPage > totalPages && totalPages > 0) {
            currentPage = totalPages;
        } else if (totalPages == 0) {
            currentPage = 1;
        }
        
        // Show or hide pagination controls
        if (totalPages > 1) {
            tvPageInfo.setVisibility(View.VISIBLE);
            fabPrevious.setVisibility(View.VISIBLE);
            fabNext.setVisibility(View.VISIBLE);
            updatePageInfo();
        } else {
            tvPageInfo.setVisibility(View.GONE);
            fabPrevious.setVisibility(View.GONE);
            fabNext.setVisibility(View.GONE);
        }
        
        // Display current page or show empty state
        if (allBills.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            tvEmptyState.setVisibility(View.VISIBLE);
            tvEmptyState.setText("No bills found for the selected filters");
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            tvEmptyState.setVisibility(View.GONE);
            displayCurrentPage();
        }
    }
    
    private void updateBillsList(List<BillModel> bills) {
        processBills(bills);
    }
    
    private void showError(String message) {
        tvEmptyState.setText(message);
        tvEmptyState.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
    
    @Override
    public void onBillClick(BillModel bill) {
        if (bill == null) return;
        showBillDetailsDialog(bill);
    }
    
    private void showBillDetailsDialog(BillModel bill) {
        try {
            // Create dialog
            MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this);
            builder.setTitle("Bill Details");
            
            // Inflate custom view for receipt
            View receiptView = getLayoutInflater().inflate(R.layout.dialog_bill_details, null);
            
            // Set up receipt view with bill data
            setupReceiptView(receiptView, bill);
            
            // Set dialog content
            builder.setView(receiptView);
            
            // Add buttons
            builder.setNegativeButton("Close", (dialog, which) -> dialog.dismiss());
            builder.setPositiveButton("Print", (dialog, which) -> generateInvoiceForPrinting(bill));
            builder.setNeutralButton("Share", (dialog, which) -> shareInvoice(bill));
            
            // Show dialog
            builder.show();
        } catch (Exception e) {
            Log.e(TAG, "Error showing bill details: " + e.getMessage(), e);
            Toast.makeText(this, "Error showing bill details", Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * Generates an invoice for printing
     */
    private void generateInvoiceForPrinting(BillModel bill) {
        if (bill == null) {
            Toast.makeText(this, "Invalid bill data", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Show progress dialog
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setTitle("Preparing Invoice");
        progressDialog.setMessage("Please wait...");
        progressDialog.setCancelable(false);
        progressDialog.show();
        
        // Generate invoice for printing using InvoiceManager
        InvoiceManager.generateInvoiceForPrinting(this, bill, new InvoiceManager.OnInvoiceActionListener() {
            @Override
            public void onSuccess(BillModel bill, View invoiceView) {
                progressDialog.dismiss();
                try {
                    String documentName = "Invoice_" + bill.getBillId().substring(0, Math.min(8, bill.getBillId().length()));
                    InvoiceManager.printInvoice(FinanceItemsActivity.this, invoiceView, documentName);
                } catch (Exception e) {
                    Log.e(TAG, "Error printing invoice: " + e.getMessage(), e);
                    Toast.makeText(FinanceItemsActivity.this, 
                        "Failed to print invoice. " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
            
            @Override
            public void onError(Exception e) {
                progressDialog.dismiss();
                Log.e(TAG, "Invoice generation error: " + e.getMessage(), e);
                Toast.makeText(FinanceItemsActivity.this, 
                    "Error generating invoice: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    /**
     * Shares the invoice via text
     */
    private void shareInvoice(BillModel bill) {
        if (bill == null) {
            Toast.makeText(this, "Invalid bill data", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Show progress dialog
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setTitle("Preparing Invoice");
        progressDialog.setMessage("Getting ready to share...");
        progressDialog.setCancelable(false);
        progressDialog.show();
        
        try {
            // Share invoice using InvoiceManager
            InvoiceManager.shareInvoice(this, bill);
            progressDialog.dismiss();
        } catch (Exception e) {
            progressDialog.dismiss();
            Log.e(TAG, "Error sharing invoice: " + e.getMessage(), e);
            Toast.makeText(this, "Failed to share invoice. " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * Sets up the receipt view with bill data
     * @param receiptView The view to set up
     * @param bill The bill model containing the data
     */
    private void setupReceiptView(View receiptView, BillModel bill) {
        try {
            // Get references to views - Business information
            TextView tvPrintBusinessName = receiptView.findViewById(R.id.tvPrintBusinessName);
            TextView tvPrintBusinessAddress = receiptView.findViewById(R.id.tvPrintBusinessAddress);
            TextView tvPrintGSTIN = receiptView.findViewById(R.id.tvPrintGSTIN);
            TextView tvPrintBusinessPhone = receiptView.findViewById(R.id.tvPrintBusinessPhone);
            TextView tvPrintBusinessEmail = receiptView.findViewById(R.id.tvPrintBusinessEmail);
            
            // Get references to views - Bill details
            TextView tvPrintBillNumber = receiptView.findViewById(R.id.tvPrintBillNumber);
            TextView tvPrintDate = receiptView.findViewById(R.id.tvPrintDate);
            TextView tvPrintTable = receiptView.findViewById(R.id.tvPrintTable);
            TextView tvPrintRoom = receiptView.findViewById(R.id.tvPrintRoom);
            View layoutPrintRoom = receiptView.findViewById(R.id.layoutPrintRoom);
            TextView tvPrintServer = receiptView.findViewById(R.id.tvPrintServer);
            RecyclerView recyclerPrintItems = receiptView.findViewById(R.id.recyclerPrintItems);
            
            // Get references to views - Financials
            TextView tvPrintSubtotal = receiptView.findViewById(R.id.tvPrintSubtotal);
            TextView tvPrintDiscount = receiptView.findViewById(R.id.tvPrintDiscount);
            TextView tvPrintTax = receiptView.findViewById(R.id.tvPrintTax);
            TextView tvPrintTotal = receiptView.findViewById(R.id.tvPrintTotal);
            
            // Get references to views - Payment
            TextView tvPrintPaymentMethod = receiptView.findViewById(R.id.tvPrintPaymentMethod);
            TextView tvPrintStatus = receiptView.findViewById(R.id.tvPrintStatus);
            View buttonContainer = receiptView.findViewById(R.id.buttonContainer);
            
            // Hide button container if exists
            if (buttonContainer != null) {
                buttonContainer.setVisibility(View.GONE);
            }
            
            // Remove any close buttons for printing
            View btnClose = receiptView.findViewById(R.id.btnClose);
            if (btnClose != null) {
                btnClose.setVisibility(View.GONE);
            }
            
            // Format currency values
            NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(Locale.getDefault());
            currencyFormat.setMaximumFractionDigits(2);
            currencyFormat.setMinimumFractionDigits(2);
            
            // Set business information
            tvPrintBusinessName.setText(bill.getBusinessName());
            tvPrintBusinessAddress.setText(bill.getBusinessAddress());
            tvPrintGSTIN.setText("GSTIN: " + bill.getBusinessGSTIN());
            tvPrintBusinessPhone.setText("Phone: " + bill.getBusinessPhone());
            tvPrintBusinessEmail.setText("Email: " + bill.getBusinessEmail());
            
            // Set bill details
            tvPrintBillNumber.setText("#" + bill.getBillId().substring(0, Math.min(8, bill.getBillId().length())));
            
            // Format date nicely
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
            String formattedDate = dateFormat.format(new Date(bill.getTimestamp()));
            tvPrintDate.setText(formattedDate);
            
            // Set table number
            tvPrintTable.setText("Table: " + bill.getTableNumber());
            
            // Set room details if available
            if (bill.getRoomNumber() != null && !bill.getRoomNumber().isEmpty()) {
                tvPrintRoom.setText("Room: " + bill.getRoomNumber());
                layoutPrintRoom.setVisibility(View.VISIBLE);
            } else {
                layoutPrintRoom.setVisibility(View.GONE);
            }
            
            // Set server name if available
            if (bill.getStaffName() != null && !bill.getStaffName().isEmpty()) {
                tvPrintServer.setText("Server: " + bill.getStaffName());
            } else {
                tvPrintServer.setText("Server: Staff");
            }
            
            // Setup the bill items recycler view
            recyclerPrintItems.setLayoutManager(new LinearLayoutManager(this));
            
            // Create adapter for bill items
            BillItemsAdapter adapter = new BillItemsAdapter(this, bill.getItems());
            recyclerPrintItems.setAdapter(adapter);
            
            // Set financial values
            tvPrintSubtotal.setText(currencyFormat.format(bill.getSubtotal()));
            tvPrintDiscount.setText(String.format("-%s (%.1f%%)", 
                    currencyFormat.format(bill.getDiscountAmount()), 
                    bill.getDiscountPercentage()));
            tvPrintTax.setText(currencyFormat.format(bill.getTaxAmount()));
            tvPrintTotal.setText(currencyFormat.format(bill.getTotalAmount()));
            
            // Set payment method
            String paymentMethodDisplay;
            switch (bill.getPaymentMethod()) {
                case "CASH":
                    paymentMethodDisplay = "Cash Payment";
                    break;
                case "CARD":
                    paymentMethodDisplay = "Credit/Debit Card";
                    break;
                case "PHONEPAY":
                    paymentMethodDisplay = "PhonePay";
                    break;
                case "GPAY":
                    paymentMethodDisplay = "Google Pay";
                    break;
                default:
                    paymentMethodDisplay = bill.getPaymentMethod();
            }
            tvPrintPaymentMethod.setText(paymentMethodDisplay);
            
            // Set payment status with highlighting
            tvPrintStatus.setText(bill.getPaymentStatus());
            if ("COMPLETED".equals(bill.getPaymentStatus())) {
                tvPrintStatus.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
            } else {
                tvPrintStatus.setTextColor(getResources().getColor(android.R.color.holo_orange_dark));
            }
            
        } catch (Exception e) {
            Log.e(TAG, "Error setting up receipt view: " + e.getMessage(), e);
        }
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TransactionAdapter(this, new ArrayList<>(), this);
        recyclerView.setAdapter(adapter);
    }
} 