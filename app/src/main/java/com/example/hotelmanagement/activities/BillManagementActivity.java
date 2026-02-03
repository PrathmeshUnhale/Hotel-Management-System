package com.example.hotelmanagement.activities;

import android.annotation.SuppressLint;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.core.content.res.ResourcesCompat;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.BillAdapter;
import com.example.hotelmanagement.adapters.BillItemsAdapter;
import com.example.hotelmanagement.firebase.BillFirebaseHelper;
import com.example.hotelmanagement.firebase.BillFirebaseHelper.OnBillFetchedListener;
import com.example.hotelmanagement.models.BillModel;
import com.example.hotelmanagement.models.RoomBookingModel;
import com.example.hotelmanagement.utils.CurrencyUtils;
import com.example.hotelmanagement.utils.InvoiceManager;
import com.example.hotelmanagement.utils.PDFInvoiceGenerator;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class BillManagementActivity extends AppCompatActivity implements BillAdapter.BillClickListener {

    private static final String TAG = "BillManagementActivity";
    
    // UI Components
    private RecyclerView recyclerViewBills;
    private TextInputEditText etSearch;
    private MaterialButton btnApplyFilter;
    private TextView tvStartDate, tvEndDate, tvNoData;
    private CircularProgressIndicator progressBar;
    private SwipeRefreshLayout swipeRefresh;
    private Spinner spinnerPaymentMethod;
    private MaterialCardView cardDateFilter;
    private MaterialButton btnRoomBilling;
    
    // Data
    private BillFirebaseHelper billFirebaseHelper;
    private BillAdapter billAdapter;
    private List<BillModel> allBills = new ArrayList<>();
    private List<BillModel> filteredBills = new ArrayList<>();
    
    // Filters
    private Calendar startDateCalendar = Calendar.getInstance();
    private Calendar endDateCalendar = Calendar.getInstance();
    private String currentPaymentMethod = "All";
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bill_management);
        
        // Initialize Firebase helper
        billFirebaseHelper = new BillFirebaseHelper();
        
        // Set up toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setTitle("Bill Management");
        }
        
        // Initialize UI components
        initializeViews();
        setupRecyclerView();
        setupFilters();
        setupListeners();
        
        // Check if we have date filters from the intent
        if (getIntent() != null) {
            long startMillis = getIntent().getLongExtra("start_date", -1);
            long endMillis = getIntent().getLongExtra("end_date", -1);
            
            if (startMillis != -1 && endMillis != -1) {
                startDateCalendar.setTimeInMillis(startMillis);
                endDateCalendar.setTimeInMillis(endMillis);
                
                // Update UI
                tvStartDate.setText(dateFormat.format(startDateCalendar.getTime()));
                tvEndDate.setText(dateFormat.format(endDateCalendar.getTime()));
            } else {
                // Default to last 30 days
                endDateCalendar = Calendar.getInstance();
                startDateCalendar = Calendar.getInstance();
                startDateCalendar.add(Calendar.DAY_OF_MONTH, -30);
                
                tvStartDate.setText(dateFormat.format(startDateCalendar.getTime()));
                tvEndDate.setText(dateFormat.format(endDateCalendar.getTime()));
            }
            
            // Check if we have a specific bill to show (from checkout)
            String billId = getIntent().getStringExtra("billId");
            if (billId != null && !billId.isEmpty()) {
                loadSpecificBill(billId);
                return;
            }
        }
        
        // Check if we should show room bills
        if (getIntent().getBooleanExtra("show_room_bills", false)) {
            showRoomBilling();
        } else {
            // Load regular food bills by default
            loadBills();
        }
    }
    
    private void initializeViews() {
        recyclerViewBills = findViewById(R.id.recyclerViewBills);
        etSearch = findViewById(R.id.etSearch);
        btnApplyFilter = findViewById(R.id.btnApplyFilter);
        tvStartDate = findViewById(R.id.tvStartDate);
        tvEndDate = findViewById(R.id.tvEndDate);
        tvNoData = findViewById(R.id.tvNoData);
        progressBar = findViewById(R.id.progressBar);
        swipeRefresh = findViewById(R.id.swipeRefresh);
        spinnerPaymentMethod = findViewById(R.id.spinnerPaymentMethod);
        cardDateFilter = findViewById(R.id.cardDateFilter);
        
        // Setup Room Billing button
        addRoomBillingButton();
    }
    
    private void setupRecyclerView() {
        recyclerViewBills.setLayoutManager(new LinearLayoutManager(this));
        billAdapter = new BillAdapter(this, filteredBills, this);
        recyclerViewBills.setAdapter(billAdapter);
    }
    
    private void setupFilters() {
        // Set up payment method spinner
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.payment_methods, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPaymentMethod.setAdapter(adapter);
    }
    
    private void setupListeners() {
        // Set up swipe to refresh
        swipeRefresh.setOnRefreshListener(this::loadBills);
        
        // Set up search
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            
            @Override
            public void afterTextChanged(Editable s) {
                filterBills(s.toString());
            }
        });
        
        // Set up date pickers
        tvStartDate.setOnClickListener(v -> showDatePicker(true));
        tvEndDate.setOnClickListener(v -> showDatePicker(false));
        
        // Set up filter button
        btnApplyFilter.setOnClickListener(v -> applyFilters());
    }
    
    private void showDatePicker(boolean isStartDate) {
        Calendar calendar = isStartDate ? startDateCalendar : endDateCalendar;
        
        DatePickerDialog datePicker = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    calendar.set(Calendar.YEAR, year);
                    calendar.set(Calendar.MONTH, month);
                    calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    
                    // Set time
                    if (isStartDate) {
                        calendar.set(Calendar.HOUR_OF_DAY, 0);
                        calendar.set(Calendar.MINUTE, 0);
                        calendar.set(Calendar.SECOND, 0);
                        tvStartDate.setText(dateFormat.format(calendar.getTime()));
                    } else {
                        calendar.set(Calendar.HOUR_OF_DAY, 23);
                        calendar.set(Calendar.MINUTE, 59);
                        calendar.set(Calendar.SECOND, 59);
                        tvEndDate.setText(dateFormat.format(calendar.getTime()));
                    }
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        
        datePicker.show();
    }
    
    private void applyFilters() {
        // Get payment method
        currentPaymentMethod = spinnerPaymentMethod.getSelectedItem().toString();
        
        // Reload bills with new filters
        loadBills();
    }
    
    /**
     * Room billing functionality - shows a list of room bookings with pending payment status
     */
    private void showRoomBilling() {
        progressBar.setVisibility(View.VISIBLE);
        tvNoData.setVisibility(View.GONE);
        swipeRefresh.setRefreshing(true);
        
        // Query room bookings with pending payment status
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("room_bookings")
            .whereEqualTo("paymentStatus", RoomBookingModel.PAYMENT_PENDING)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                
                List<RoomBookingModel> pendingBookings = new ArrayList<>();
                for (DocumentSnapshot doc : queryDocumentSnapshots) {
                    try {
                        RoomBookingModel booking = RoomBookingModel.fromMap(doc.getData());
                        pendingBookings.add(booking);
                        Log.d(TAG, "Found pending room booking: " + booking.getBookingId() + 
                              ", Room: " + booking.getRoomNumber());
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing room booking: " + e.getMessage(), e);
                    }
                }
                
                if (pendingBookings.isEmpty()) {
                    tvNoData.setVisibility(View.VISIBLE);
                    tvNoData.setText("No pending room bills found");
                    return;
                }
                
                // Convert to bill models for display
                List<BillModel> roomBills = new ArrayList<>();
                for (RoomBookingModel booking : pendingBookings) {
                    BillModel bill = convertBookingToBill(booking);
                    roomBills.add(bill);
                }
                
                // Update adapter with room bills
                allBills.clear();
                allBills.addAll(roomBills);
                filteredBills.clear();
                filteredBills.addAll(roomBills);
                billAdapter.notifyDataSetChanged();
                
                // Update UI
                getSupportActionBar().setTitle("Room Billing");
                tvNoData.setVisibility(View.GONE);
                
                // Add floating action button to create manual room bill
                addCreateRoomBillButton();
            })
            .addOnFailureListener(e -> {
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                tvNoData.setVisibility(View.VISIBLE);
                tvNoData.setText("Error loading room bills: " + e.getMessage());
                Log.e(TAG, "Error loading room bills", e);
            });
    }
    
    private void addCreateRoomBillButton() {
        // This would ideally add a FAB to create a room bill manually
        // For now we'll just show a toast message indicating this is possible
        Toast.makeText(this, "Showing " + filteredBills.size() + " pending room bills", Toast.LENGTH_SHORT).show();
    }
    
    /**
     * Convert a room booking to a bill model
     */
    private BillModel convertBookingToBill(RoomBookingModel booking) {
        BillModel bill = new BillModel();
        bill.setBillId(booking.getBookingId()); // Use booking ID as bill ID
        bill.setRoomNumber(booking.getRoomNumber());
        bill.setRoomBill(true); // Mark as room bill
        bill.setGuestName(booking.getGuestName());
        bill.setBookingId(booking.getBookingId());
        bill.setRoomType(booking.getRoomType());
        bill.setDaysStayed(booking.getNumNights());
        bill.setTotalAmount(booking.getTotalAmount());
        bill.setPaymentStatus("PENDING");
        bill.setSubtotal(booking.getTotalAmount()); // Room rate * nights
        bill.setTimestamp(booking.getBookingDate().toDate().getTime());
        
        // Create items list for room bill (similar to food items)
        List<Map<String, Object>> items = new ArrayList<>();
        Map<String, Object> roomItem = new HashMap<>();
        roomItem.put("name", booking.getRoomType() + " Room: " + booking.getRoomNumber());
        roomItem.put("quantity", booking.getNumNights());
        roomItem.put("price", booking.getRoomRate());
        items.add(roomItem);
        bill.setItems(items);
        
        // Business details
        bill.setBusinessName("HOTEL MANAGEMENT");
        bill.setBusinessAddress("123 Main Street, City, India");
        bill.setGstNumber("22AAAAA0000A1Z5");
        bill.setBusinessPhone("+91-234-567-8901");
        
        // Configure bill for proper display
        bill.setDiscountPercentage(0);
        bill.setCgstRate(6.0);
        bill.setSgstRate(6.0);
        
        return bill;
    }
    
    private void loadBills() {
        progressBar.setVisibility(View.VISIBLE);
        tvNoData.setVisibility(View.GONE);
        
        // Get date range
        Date startDate = startDateCalendar.getTime();
        Date endDate = endDateCalendar.getTime();
        
        // Determine which type of query to run based on payment method selection
        if (currentPaymentMethod.equals("All")) {
            // Load all bills in date range
            billFirebaseHelper.getBillsByDate(startDate, endDate, new BillFirebaseHelper.OnBillsFetchedListener() {
                @Override
                public void onBillsFetched(List<BillModel> bills) {
                    processBills(bills);
                }
                
                @Override
                public void onError(Exception e) {
                    showError(e.getMessage());
                }
            });
        } else {
            // Load bills filtered by payment method and date
            billFirebaseHelper.getBillsByDateAndPaymentMethod(startDate, endDate, currentPaymentMethod, 
                    new BillFirebaseHelper.OnBillsFetchedListener() {
                @Override
                public void onBillsFetched(List<BillModel> bills) {
                    processBills(bills);
                }
                
                @Override
                public void onError(Exception e) {
                    showError(e.getMessage());
                }
            });
        }
    }
    
    private void processBills(List<BillModel> bills) {
        progressBar.setVisibility(View.GONE);
        
        if (bills == null || bills.isEmpty()) {
            tvNoData.setVisibility(View.VISIBLE);
            return;
        }
        
        allBills.clear();
        allBills.addAll(bills);
        
        // Apply search filter if needed
        filterBills(etSearch.getText().toString());
    }
    
    private void filterBills(String query) {
        filteredBills.clear();
        
        if (query.isEmpty()) {
            filteredBills.addAll(allBills);
        } else {
            query = query.toLowerCase();
            
            for (BillModel bill : allBills) {
                // Search by bill ID, table number, room number, or staff name
                if ((bill.getBillId() != null && bill.getBillId().toLowerCase().contains(query)) ||
                    (bill.getTableNumber() != null && bill.getTableNumber().toLowerCase().contains(query)) ||
                    (bill.getRoomNumber() != null && bill.getRoomNumber().toLowerCase().contains(query)) ||
                    (bill.getStaffName() != null && bill.getStaffName().toLowerCase().contains(query))) {
                    filteredBills.add(bill);
                }
            }
        }
        
        billAdapter.notifyDataSetChanged();
        
        // Show or hide empty state
        if (filteredBills.isEmpty()) {
            tvNoData.setVisibility(View.VISIBLE);
            tvNoData.setText("No bills matching search criteria");
        } else {
            tvNoData.setVisibility(View.GONE);
        }
    }
    
    private void showError(String message) {
        progressBar.setVisibility(View.GONE);
        tvNoData.setVisibility(View.VISIBLE);
        tvNoData.setText(message);
    }
    
    @Override
    public void onViewDetailsClick(BillModel bill) {
        Intent intent = new Intent(this, BillDetailsActivity.class);
        intent.putExtra("bill_id", bill.getBillId());
        startActivity(intent);
    }
    
    @Override
    public void onShareClick(BillModel bill) {
        try {
            PDFInvoiceGenerator pdfGenerator = new PDFInvoiceGenerator(this);
            pdfGenerator.generatePdfInvoice(bill, false);
        } catch (Exception e) {
            Log.e(TAG, "Error sharing bill", e);
            Toast.makeText(this, "Error sharing bill: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    @Override
    public void onPrintClick(BillModel bill) {
        try {
            PDFInvoiceGenerator pdfGenerator = new PDFInvoiceGenerator(this);
            pdfGenerator.generatePdfInvoice(bill, true);
        } catch (Exception e) {
            Log.e(TAG, "Error printing bill", e);
            Toast.makeText(this, "Error printing bill: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    private void showBillPrintDialog(BillModel bill) {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_bill_details, null);
        
        // Set up RecyclerView for bill items
        RecyclerView recyclerViewItems = dialogView.findViewById(R.id.recyclerViewBillItems);
        recyclerViewItems.setLayoutManager(new LinearLayoutManager(this));
        
        // Set bill details
        TextView tvBillId = dialogView.findViewById(R.id.tvBillId);
        TextView tvBillDate = dialogView.findViewById(R.id.tvBillDate);
        TextView tvTableNumber = dialogView.findViewById(R.id.tvTableNumber);
        TextView tvRoomNumber = dialogView.findViewById(R.id.tvRoomNumber);
        @SuppressLint("MissingInflatedId") TextView tvWaiterName = dialogView.findViewById(R.id.tvWaiterName);
        TextView tvSubtotal = dialogView.findViewById(R.id.tvSubtotal);
        TextView tvDiscount = dialogView.findViewById(R.id.tvDiscount);
        TextView tvTaxAmount = dialogView.findViewById(R.id.tvTaxAmount);
        TextView tvTotal = dialogView.findViewById(R.id.tvTotal);
        TextView tvPaymentMethod = dialogView.findViewById(R.id.tvPaymentMethod);
        
        // Format date
        String billDate = "N/A";
        if (bill.getBillTime() != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
            billDate = sdf.format(bill.getBillTime().toDate());
        }
        
        tvBillId.setText(bill.getBillId());
        tvBillDate.setText(billDate);
        tvTableNumber.setText(bill.getTableNumber() != null ? bill.getTableNumber() : "N/A");
        tvRoomNumber.setText(bill.getRoomNumber() != null ? bill.getRoomNumber() : "N/A");
        tvWaiterName.setText(bill.getStaffName() != null ? bill.getStaffName() : "N/A");
        tvSubtotal.setText(CurrencyUtils.formatToRupees(bill.getSubtotal()));
        tvDiscount.setText(CurrencyUtils.formatToRupees(bill.getDiscountAmount()));
        tvTaxAmount.setText(CurrencyUtils.formatToRupees(bill.getTaxAmount()));
        tvTotal.setText(CurrencyUtils.formatToRupees(bill.getTotalAmount()));
        tvPaymentMethod.setText(bill.getPaymentMethod() != null ? bill.getPaymentMethod() : "N/A");
        
        // Set up items adapter
        BillItemsAdapter adapter = new BillItemsAdapter(this, bill.getItems());
        recyclerViewItems.setAdapter(adapter);
        
        // Add custom buttons at the bottom of the dialog
        LinearLayout buttonLayout = new LinearLayout(this);
        buttonLayout.setOrientation(LinearLayout.HORIZONTAL);
        buttonLayout.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        buttonLayout.setPadding(32, 32, 32, 16);
        
        // Create Print button
        MaterialButton btnPrint = new MaterialButton(this);
        btnPrint.setText("Print Invoice");
        btnPrint.setIcon(ResourcesCompat.getDrawable(getResources(), android.R.drawable.ic_menu_save, null));
        btnPrint.setIconGravity(MaterialButton.ICON_GRAVITY_START);
        
        // Create Share button
        MaterialButton btnShare = new MaterialButton(this);
        btnShare.setText("Share PDF");
        btnShare.setIcon(ResourcesCompat.getDrawable(getResources(), android.R.drawable.ic_menu_share, null));
        btnShare.setIconGravity(MaterialButton.ICON_GRAVITY_START);
        
        // Set layout parameters with equal weight
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        buttonParams.setMargins(8, 0, 8, 0);
        btnPrint.setLayoutParams(buttonParams);
        btnShare.setLayoutParams(buttonParams);
        
        // Add buttons to layout
        buttonLayout.addView(btnPrint);
        buttonLayout.addView(btnShare);
        
        // Add button layout to the dialog view
        // The main container in dialog_bill_details.xml is a LinearLayout inside a ScrollView
        // Get the root ScrollView first, then find its first child which is the main LinearLayout
        View rootScrollView = dialogView;
        if (rootScrollView instanceof ScrollView) {
            ViewGroup contentContainer = (ViewGroup) ((ScrollView) rootScrollView).getChildAt(0);
            if (contentContainer != null) {
                contentContainer.addView(buttonLayout);
            }
        }
        
        // Create and show dialog
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Invoice Details")
                .setView(dialogView)
                .setPositiveButton("Close", null)
                .create();
        
        dialog.show();
        
        // Set button click listeners
        btnPrint.setOnClickListener(v -> {
            try {
                // Generate PDF and print
                PDFInvoiceGenerator generator = new PDFInvoiceGenerator(this);
                generator.generatePdfInvoice(bill, true);
            } catch (Exception e) {
                Toast.makeText(this, "Error generating invoice: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
        
        btnShare.setOnClickListener(v -> {
            try {
                // Generate PDF and share
                PDFInvoiceGenerator generator = new PDFInvoiceGenerator(this);
                generator.generatePdfInvoice(bill, false);
            } catch (Exception e) {
                Toast.makeText(this, "Error sharing invoice: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        
        if (id == android.R.id.home) {
            // Go back to previous activity
            onBackPressed();
            return true;
        } else if (id == R.id.menu_food_bills) {
            // Load food bills
            getSupportActionBar().setTitle("Bill Management");
            loadBills();
            return true;
        } else if (id == R.id.menu_room_bills) {
            // Load room bills
            showRoomBilling();
            return true;
        }
        
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_bill_management, menu);
        return true;
    }
    
    /**
     * Adds a Room Billing button to the UI
     */
    private void addRoomBillingButton() {
        try {
            // Find a suitable container for the button
            View rootView = findViewById(android.R.id.content);
            if (rootView instanceof ViewGroup) {
                ViewGroup parent = (ViewGroup) rootView;
                
                // Create the button
                btnRoomBilling = new MaterialButton(this);
                btnRoomBilling.setId(View.generateViewId());
                btnRoomBilling.setText("Room Billing");
                btnRoomBilling.setTextColor(Color.WHITE);
                btnRoomBilling.setBackgroundTintList(getColorStateList(R.color.colorPrimary));
                
                // Set layout parameters - as a floating action button at the bottom right
                FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT);
                params.gravity = Gravity.BOTTOM | Gravity.END;
                params.setMargins(0, 0, 32, 32); // right & bottom margins
                btnRoomBilling.setLayoutParams(params);
                
                // Make it look like a FAB
                btnRoomBilling.setCornerRadius(56);
                btnRoomBilling.setPadding(16, 16, 16, 16);
                
                // Set click listener
                btnRoomBilling.setOnClickListener(v -> {
                    showRoomBilling();
                });
                
                // Add the button to the layout
                addContentView(btnRoomBilling, params);
                
                Log.d(TAG, "Room Billing button added successfully");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error adding Room Billing button: " + e.getMessage(), e);
            // Add fallback in menu item if button creation fails
        }
    }
    
    /**
     * Load a specific bill by ID (used when redirected from checkout)
     */
    private void loadSpecificBill(String billId) {
        progressBar.setVisibility(View.VISIBLE);
        tvNoData.setVisibility(View.GONE);
        swipeRefresh.setRefreshing(true);
        
        billFirebaseHelper.getBillById(billId, new BillFirebaseHelper.OnBillFetchedListener() {
            @Override
            public void onBillFetched(BillModel bill) {
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                
                if (bill == null) {
                    tvNoData.setVisibility(View.VISIBLE);
                    tvNoData.setText("Bill not found. ID: " + billId);
                    return;
                }
                
                // Add to list and display
                allBills.clear();
                allBills.add(bill);
                filteredBills.clear();
                filteredBills.add(bill);
                billAdapter.notifyDataSetChanged();
                
                // Update UI
                if (bill.isRoomBill()) {
                    getSupportActionBar().setTitle("Room Billing - Invoice");
                } else {
                    getSupportActionBar().setTitle("Food Billing - Invoice");
                }
                tvNoData.setVisibility(View.GONE);
                
                // Show invoice details automatically (for better UX)
                showBillPrintDialog(bill);
            }
            
            @Override
            public void onError(Exception e) {
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                tvNoData.setVisibility(View.VISIBLE);
                tvNoData.setText("Error loading bill: " + e.getMessage());
                Log.e(TAG, "Error loading specific bill", e);
            }
        });
    }
} 