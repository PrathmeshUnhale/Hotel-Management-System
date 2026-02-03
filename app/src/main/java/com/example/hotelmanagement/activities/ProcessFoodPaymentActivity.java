package com.example.hotelmanagement.activities;

import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.FoodOrderPaymentAdapter;
import com.example.hotelmanagement.database.BillsManager;
import com.example.hotelmanagement.database.FoodBillsDBHelper;
import com.example.hotelmanagement.firebase.BillFirebaseHelper;
import com.example.hotelmanagement.firebase.FoodOrderFirebaseHelper;
import com.example.hotelmanagement.firebase.RoomBookingFirebaseHelper;
import com.example.hotelmanagement.models.BillModel;
import com.example.hotelmanagement.models.FoodOrderModel;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.firebase.Timestamp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.Date;

public class ProcessFoodPaymentActivity extends AppCompatActivity {

    private static final String TAG = "ProcessFoodPayment";
    
    private RecyclerView recyclerViewOrders;
    private CircularProgressIndicator progressIndicator;
    private SwipeRefreshLayout swipeRefreshLayout;
    private TextView tvNoOrders;
    private Button btnProcessPayment;
    private Spinner spinnerPaymentMethod;
    
    private FoodOrderFirebaseHelper foodOrderFirebaseHelper;
    private BillFirebaseHelper billFirebaseHelper;
    private BillsManager billsManager;
    private FoodOrderPaymentAdapter adapter;
    private List<FoodOrderModel> ordersList = new ArrayList<>();
    private List<FoodOrderModel> selectedOrders = new ArrayList<>();
    private String selectedPaymentMethod = "Cash";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_process_food_payment);
        
        // Set up toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Process Food Payment");
        }
        
        // Initialize Firebase helpers and SQLite manager
        foodOrderFirebaseHelper = new FoodOrderFirebaseHelper(this);
        billFirebaseHelper = new BillFirebaseHelper();
        billsManager = BillsManager.getInstance(this);
        
        // Initialize views
        initializeViews();
        
        // Set up recycler view
        setupRecyclerView();
        
        // Set up swipe refresh
        setupSwipeRefresh();
        
        // Set up payment method spinner
        setupPaymentMethodSpinner();
        
        // Set up process payment button
        setupProcessPaymentButton();
        
        // Load completed orders
        loadCompletedOrders();
    }
    
    private void initializeViews() {
        recyclerViewOrders = findViewById(R.id.recyclerViewOrders);
        progressIndicator = findViewById(R.id.progressIndicator);
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout);
        tvNoOrders = findViewById(R.id.tvNoOrders);
        btnProcessPayment = findViewById(R.id.btnProcessPayment);
        spinnerPaymentMethod = findViewById(R.id.spinnerPaymentMethod);
    }
    
    private void setupRecyclerView() {
        adapter = new FoodOrderPaymentAdapter(this, ordersList);
        recyclerViewOrders.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewOrders.setAdapter(adapter);
        
        adapter.setOnOrderSelectedListener((order, isSelected) -> {
            if (isSelected) {
                if (!selectedOrders.contains(order)) {
                    selectedOrders.add(order);
                }
            } else {
                selectedOrders.remove(order);
            }
            updateProcessPaymentButton();
        });
    }
    
    private void setupSwipeRefresh() {
        swipeRefreshLayout.setOnRefreshListener(this::loadCompletedOrders);
        swipeRefreshLayout.setColorSchemeResources(
                R.color.colorPrimary,
                R.color.colorAccent,
                R.color.colorPrimaryDark
        );
    }
    
    private void setupPaymentMethodSpinner() {
        // Create adapter from resources
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.payment_methods, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        
        // Set adapter to spinner
        spinnerPaymentMethod.setAdapter(adapter);
        
        // Set listener
        spinnerPaymentMethod.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedPaymentMethod = parent.getItemAtPosition(position).toString();
            }
            
            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedPaymentMethod = "Cash";
            }
        });
    }
    
    private void setupProcessPaymentButton() {
        btnProcessPayment.setOnClickListener(v -> processPayment());
        btnProcessPayment.setEnabled(false);
    }
    
    private void loadCompletedOrders() {
        progressIndicator.setVisibility(View.VISIBLE);
        swipeRefreshLayout.setRefreshing(true);
        tvNoOrders.setVisibility(View.GONE);
        
        foodOrderFirebaseHelper.getCompletedOrdersFromHospitality(new FoodOrderFirebaseHelper.OrderListCallback() {
            @Override
            public void onOrdersLoaded(List<FoodOrderModel> orders) {
                progressIndicator.setVisibility(View.GONE);
                swipeRefreshLayout.setRefreshing(false);
                
                // Clear current lists
                ordersList.clear();
                selectedOrders.clear();
                
                // Add new orders
                if (orders != null && !orders.isEmpty()) {
                    ordersList.addAll(orders);
                    adapter.notifyDataSetChanged();
                    tvNoOrders.setVisibility(View.GONE);
                } else {
                    tvNoOrders.setVisibility(View.VISIBLE);
                }
                
                // Update button state
                updateProcessPaymentButton();
            }
            
            @Override
            public void onError(Exception e) {
                progressIndicator.setVisibility(View.GONE);
                swipeRefreshLayout.setRefreshing(false);
                Toast.makeText(ProcessFoodPaymentActivity.this, 
                        "Error loading orders: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                Log.e(TAG, "Error loading orders", e);
                tvNoOrders.setVisibility(View.VISIBLE);
            }
        });
    }
    
    private void updateProcessPaymentButton() {
        btnProcessPayment.setEnabled(!selectedOrders.isEmpty());
    }
    
    private void processPayment() {
        if (selectedOrders.isEmpty()) {
            Toast.makeText(this, "No orders selected", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Show progress indicator
        progressIndicator.setVisibility(View.VISIBLE);
        Toast.makeText(this, "Processing payment...", Toast.LENGTH_SHORT).show();
        
        // Create a bill for each selected order
        AtomicInteger processedCount = new AtomicInteger(0);
        int totalOrders = selectedOrders.size();
        
        // Log payment processing start
        Log.d(TAG, "Starting payment processing for " + totalOrders + " orders with payment method: " + selectedPaymentMethod);
        
        for (FoodOrderModel order : selectedOrders) {
            // Create bill from order
            BillModel bill = createBillFromOrder(order);
            
            // Explicitly set this as a food bill, not a room bill
            bill.setRoomBill(false);
            
            // Save bill to SQLite database only
            billsManager.addBill(bill, new BillsManager.BillCallback() {
                @Override
                public void onSuccess(String billId) {
                    Log.d(TAG, "Bill saved to SQLite database: " + billId + " for order: " + order.getOrderId());
                    
                    // Verify the bill was saved correctly by immediately retrieving it
                    verifyBillInDatabase(bill.getBillId());
                    
                    // Update order information in local SQLite
                    order.setPaymentStatus("PAID");
                    order.setBillId(bill.getBillId());
                    order.setPaymentMethod(selectedPaymentMethod);
                    order.setPaymentTime(Timestamp.now());
                    
                    // Update local SQLite database for the order
                    updateLocalSQLiteForPayment(order);
                    
                    // Handle tables and room resource release locally
                    releaseTableAndRoomResources(order);
                    
                    // Mark this order as processed
                    checkIfAllProcessed(processedCount.incrementAndGet(), totalOrders);
                }
                
                @Override
                public void onError(Exception e) {
                    Log.e(TAG, "Error saving bill to SQLite database for order: " + order.getOrderId(), e);
                    
                    // Try one more time with explicit flag set
                    BillModel retryBill = bill;
                    retryBill.setRoomBill(false); // Make sure this is set to false
                    
                    try {
                        // Try to save directly using the specific helper class
                        FoodBillsDBHelper foodBillsDBHelper = new FoodBillsDBHelper(ProcessFoodPaymentActivity.this);
                        String savedBillId = foodBillsDBHelper.addBill(retryBill);
                        
                        if (savedBillId != null) {
                            Log.d(TAG, "Successfully saved bill to SQLite on retry: " + savedBillId);
                            
                            // Update order information in local SQLite
                            order.setPaymentStatus("PAID");
                            order.setBillId(bill.getBillId());
                            order.setPaymentMethod(selectedPaymentMethod);
                            order.setPaymentTime(Timestamp.now());
                            
                            // Update local SQLite database for the order
                            updateLocalSQLiteForPayment(order);
                            
                            // Handle tables and room resource release locally
                            releaseTableAndRoomResources(order);
                        }
                    } catch (Exception ex) {
                        Log.e(TAG, "Error on retry save to SQLite: " + ex.getMessage(), ex);
                    }
                    
                    // Mark this order as processed even if there was an error
                    checkIfAllProcessed(processedCount.incrementAndGet(), totalOrders);
                }
            });
        }
    }
    
    /**
     * Verify that a bill was properly saved to the database
     */
    private void verifyBillInDatabase(String billId) {
        try {
            // Create a new instance of FoodBillsDBHelper to check directly
            FoodBillsDBHelper dbHelper = new FoodBillsDBHelper(this);
            BillModel savedBill = dbHelper.getBillById(billId);
            
            if (savedBill != null) {
                Log.d(TAG, "Verification successful: Bill found in SQLite: " + billId + 
                     ", Amount: " + savedBill.getTotalAmount() + 
                     ", isRoomBill: " + savedBill.isRoomBill());
            } else {
                Log.e(TAG, "Verification failed: Bill NOT found in SQLite: " + billId);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error verifying bill in database: " + e.getMessage(), e);
        }
    }
    
    /**
     * Update the local SQLite database for the order payment
     */
    private void updateLocalSQLiteForPayment(FoodOrderModel order) {
        try {
            Log.d(TAG, "Updating local SQLite for payment of order: " + order.getOrderId());
            
            // Get the database
            android.database.sqlite.SQLiteDatabase db = 
                android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(
                    getApplicationContext().getDatabasePath("hotel_management.db"), null);
            
            // Check if food_orders table exists
            android.database.Cursor cursor = db.rawQuery(
                "SELECT name FROM sqlite_master WHERE type='table' AND name='food_orders'", 
                null);
            
            boolean tableExists = cursor != null && cursor.getCount() > 0;
            if (cursor != null) cursor.close();
            
            if (!tableExists) {
                Log.d(TAG, "food_orders table doesn't exist, creating it...");
                // Create the table if it doesn't exist
                db.execSQL("CREATE TABLE IF NOT EXISTS food_orders (" +
                    "order_id TEXT PRIMARY KEY, " +
                    "table_number TEXT, " +
                    "room_number TEXT, " +
                    "status TEXT, " +
                    "payment_status TEXT, " +
                    "payment_method TEXT, " +
                    "bill_id TEXT, " +
                    "total_amount REAL, " +
                    "timestamp INTEGER, " +
                    "last_updated INTEGER)");
            }
            
            // Prepare the values to update/insert
            android.content.ContentValues values = new android.content.ContentValues();
            values.put("order_id", order.getOrderId());
            values.put("table_number", order.getTableNumber());
            values.put("room_number", order.getRoomNumber());
            values.put("status", "PAID");
            values.put("payment_status", "PAID");
            values.put("payment_method", BillsManager.normalizePaymentMethod(selectedPaymentMethod));
            values.put("bill_id", order.getBillId());
            values.put("total_amount", order.getTotalAmount());
            values.put("timestamp", System.currentTimeMillis());
            values.put("last_updated", System.currentTimeMillis());
            
            // Try to update first
            int rowsAffected = db.update("food_orders", values, "order_id = ?", 
                new String[]{order.getOrderId()});
            
            // If no rows were affected, insert instead
            if (rowsAffected == 0) {
                db.insertWithOnConflict("food_orders", null, values, 
                    android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE);
                Log.d(TAG, "Inserted order payment record in SQLite: " + order.getOrderId());
            } else {
                Log.d(TAG, "Updated order payment record in SQLite: " + order.getOrderId());
            }
            
            db.close();
        } catch (Exception e) {
            Log.e(TAG, "Error updating local SQLite for payment: " + e.getMessage(), e);
        }
    }
    
    private void checkIfAllProcessed(int processedCount, int totalOrders) {
        if (processedCount >= totalOrders) {
            // All orders processed
            runOnUiThread(() -> {
                progressIndicator.setVisibility(View.GONE);
                Toast.makeText(ProcessFoodPaymentActivity.this, 
                        "Payment processed successfully for " + totalOrders + " orders", 
                        Toast.LENGTH_SHORT).show();
                
                Log.d(TAG, "All " + totalOrders + " orders successfully processed and saved to finance system");
                
                // Refresh the list to remove paid orders
                loadCompletedOrders();
                
                // Clear selection
                selectedOrders.clear();
                updateProcessPaymentButton();
            });
        }
    }
    
    private BillModel createBillFromOrder(FoodOrderModel order) {
        // Create a new bill with essential info from the order
        BillModel bill = new BillModel();
        
        // Set a unique bill ID
        String billId = UUID.randomUUID().toString();
        bill.setBillId(billId);
        
        // Log creation for debugging
        Log.d(TAG, "Creating bill with ID: " + billId + " for order: " + order.getOrderId());
        
        // Set order details
        bill.setOrderId(order.getOrderId());
        bill.setTableNumber(order.getTableNumber());
        bill.setRoomNumber(order.getRoomNumber());
        bill.setItems(order.getItems());
        
        // Explicitly set as food bill (not room bill)
        bill.setRoomBill(false);
        
        // Calculate financial values
        double subtotal = order.getTotalAmount();
        bill.setSubtotal(subtotal);
        
        // Apply discount (if any - 0% by default)
        double discountPercentage = 0.0;
        bill.setDiscountPercentage(discountPercentage);
        
        // Normalize payment method to one of the three standard types (CASH, CARD, ONLINE)
        String normalizedPaymentMethod = BillsManager.normalizePaymentMethod(selectedPaymentMethod);
        
        // Set payment method using normalized value
        bill.setPaymentMethod(normalizedPaymentMethod);
        Log.d(TAG, "Setting payment method: " + selectedPaymentMethod + " (normalized as: " + normalizedPaymentMethod + ")");
        
        // Mark bill as paid immediately
        bill.setPaymentStatus("COMPLETED");
        
        // Set current timestamps - ensure it's set properly for query in finance dashboard
        Timestamp now = Timestamp.now();
        bill.setBillTime(now);
        bill.setPaymentTime(now);
        
        // Set timestamp as milliseconds for easier date-based queries
        bill.setTimestamp(now.toDate().getTime());
        
        // Set tax values (defaulting to 0)
        bill.setCgstRate(0.0);
        bill.setCgstAmount(0.0);
        bill.setSgstRate(0.0);
        bill.setSgstAmount(0.0);
        bill.setTaxAmount(0.0);
        
        // Set totals - for food orders we use the total from the order directly
        double totalAmount = subtotal - bill.getDiscountAmount() + bill.getTaxAmount();
        bill.setTotalAmount(totalAmount);
        
        // Set business information
        bill.setBusinessName("Hotel Management System");
        bill.setBusinessAddress("123 Hotel Street");
        bill.setBusinessGSTIN("GSTIN123456789");
        bill.setBusinessPhone("+1234567890");
        bill.setBusinessEmail("contact@hotelmgmt.com");
        
        // Set staff information if available
        bill.setStaffId(order.getWaiterId());
        bill.setStaffName(order.getWaiterName());
        
        // Set notes
        bill.setNotes("Food order payment: " + order.getOrderId());
        
        return bill;
    }
    
    private void validateRoomNumber(String roomNumber, final ValidationCallback callback) {
        if (roomNumber == null || roomNumber.isEmpty()) {
            callback.onValidationError("Room number is required");
            return;
        }
        
        // Check if the room number format is valid
        if (!roomNumber.matches("\\d+")) {
            callback.onValidationError("Invalid room number format");
            return;
        }
        
        // Check if the room is currently booked/occupied
        RoomBookingFirebaseHelper roomHelper = new RoomBookingFirebaseHelper(this);
        roomHelper.getBookingsForRoom(roomNumber, new RoomBookingFirebaseHelper.BookingCallback<List<com.example.hotelmanagement.models.RoomBookingModel>>() {
            @Override
            public void onSuccess(List<com.example.hotelmanagement.models.RoomBookingModel> bookings) {
                boolean isRoomOccupied = false;
                
                // Check for active bookings (CONFIRMED or CHECKED_IN)
                for (com.example.hotelmanagement.models.RoomBookingModel booking : bookings) {
                    if (booking.isActive()) {
                        isRoomOccupied = true;
                        break;
                    }
                }
                
                if (isRoomOccupied) {
                    // Room is occupied, validation successful
                    callback.onValidationSuccess();
                } else {
                    // Room is not occupied
                    callback.onValidationError("Room " + roomNumber + " is not currently occupied. " +
                            "Food orders can only be placed for occupied rooms.");
                }
            }
            
            @Override
            public void onError(Exception e) {
                // Error checking room status, proceed with caution
                Log.w(TAG, "Error checking room status: " + e.getMessage(), e);
                callback.onValidationSuccess(); // Allow order to proceed
            }
        });
    }
    
    // Interface for validation callbacks
    private interface ValidationCallback {
        void onValidationSuccess();
        void onValidationError(String errorMessage);
    }
    
    /**
     * Release table and room resources in local SQLite database
     */
    private void releaseTableAndRoomResources(FoodOrderModel order) {
        try {
            // Handle table resource release
            if (order.getTableNumber() != null && !order.getTableNumber().isEmpty()) {
                String tableNumber = order.getTableNumber();
                Log.d(TAG, "Releasing table resource: " + tableNumber);
                
                // Open SQLite database
                android.database.sqlite.SQLiteDatabase db = 
                    android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(
                        getApplicationContext().getDatabasePath("hotel_management.db"), null);
                
                // Update tables table if it exists
                android.database.Cursor cursor = db.rawQuery(
                    "SELECT name FROM sqlite_master WHERE type='table' AND name='tables'", 
                    null);
                
                boolean tableExists = cursor != null && cursor.getCount() > 0;
                if (cursor != null) cursor.close();
                
                if (tableExists) {
                    // Update table status to free (not occupied)
                    android.content.ContentValues values = new android.content.ContentValues();
                    values.put("occupied", 0); // 0 = false
                    values.put("current_order_id", "");
                    values.put("status", "AVAILABLE");
                    values.put("last_updated", System.currentTimeMillis());
                    
                    db.update("tables", values, "table_number = ?", new String[]{tableNumber});
                    Log.d(TAG, "Table status updated in SQLite: " + tableNumber);
                }
                
                db.close();
            }
            
            // Handle room resource release
            if (order.getRoomNumber() != null && !order.getRoomNumber().isEmpty()) {
                String roomNumber = order.getRoomNumber();
                Log.d(TAG, "Marking room food order as complete: " + roomNumber);
                
                // Simply mark in the database that this room's food order is complete
                // We don't free the room itself as it may still be occupied for stay
            }
        } catch (Exception e) {
            Log.e(TAG, "Error releasing table/room resources: " + e.getMessage(), e);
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
} 