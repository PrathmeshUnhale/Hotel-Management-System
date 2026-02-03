package com.example.hotelmanagement.activities;

import android.app.ProgressDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.database.FoodOrderSQLiteHelper;
import com.example.hotelmanagement.firebase.RoomBookingFirebaseHelper;
import com.example.hotelmanagement.models.FoodOrderModel;
import com.example.hotelmanagement.models.RoomBookingModel;
import com.google.firebase.Timestamp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ProcessFoodOrderActivity extends AppCompatActivity {
    
    private static final String TAG = "ProcessFoodOrder";
    
    private RadioButton radioRoom;
    private RadioButton radioRestaurant;
    private Spinner spinnerTable;
    private EditText etRoomNumber;
    private EditText etNotes;
    private Button btnPlaceOrder;
    private View layoutRoom;
    private View layoutTable;
    private RecyclerView recyclerCartItems;
    
    private FoodOrderSQLiteHelper foodOrderHelper;
    private List<CartItem> cartItems = new ArrayList<>();
    private RoomBookingFirebaseHelper roomBookingHelper;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_process_food_order);
        
        // Initialize helper classes
        foodOrderHelper = new FoodOrderSQLiteHelper(this);
        roomBookingHelper = new RoomBookingFirebaseHelper(this);
        
        // Set up toolbar with back button
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Food Order");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        
        // Initialize views
        initializeViews();
        
        // Set up listeners
        setupListeners();
        
        // Initialize sample cart items (temporary for testing)
        initializeSampleCart();
        
        // Set up place order button
        btnPlaceOrder.setOnClickListener(v -> processOrder());
    }
    
    private void initializeViews() {
        radioRoom = findViewById(R.id.radioRoom);
        radioRestaurant = findViewById(R.id.radioRestaurant);
        layoutRoom = findViewById(R.id.layoutRoom);
        layoutTable = findViewById(R.id.layoutTable);
        spinnerTable = findViewById(R.id.spinnerTable);
        etRoomNumber = findViewById(R.id.etRoomNumber);
        etNotes = findViewById(R.id.etNotes);
        btnPlaceOrder = findViewById(R.id.btnPlaceOrder);
        recyclerCartItems = findViewById(R.id.recyclerCartItems);
        
        // Initialize spinner with table numbers
        List<String> tableNumbers = new ArrayList<>();
        tableNumbers.add("Select Table");
        for (int i = 1; i <= 15; i++) {
            tableNumbers.add(String.valueOf(i));
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, tableNumbers);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerTable.setAdapter(adapter);
    }
    
    private void setupListeners() {
        radioRoom.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                layoutRoom.setVisibility(View.VISIBLE);
                layoutTable.setVisibility(View.GONE);
            }
        });
        
        radioRestaurant.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                layoutRoom.setVisibility(View.GONE);
                layoutTable.setVisibility(View.VISIBLE);
            }
        });
    }
    
    /**
     * For testing - add sample items to cart
     */
    private void initializeSampleCart() {
        cartItems.add(new CartItem("Chicken Burger", 250.0, 2));
        cartItems.add(new CartItem("French Fries", 150.0, 1));
        cartItems.add(new CartItem("Coca Cola", 80.0, 3));
        
        // TODO: Replace with RecyclerView adapter to show cart items
    }
    
    /**
     * Validate room number to ensure it's currently occupied
     * @param roomNumber Room number to validate
     * @param callback Callback with validation result
     */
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
        roomBookingHelper.getBookingsForRoom(roomNumber, new RoomBookingFirebaseHelper.BookingCallback<List<RoomBookingModel>>() {
            @Override
            public void onSuccess(List<RoomBookingModel> bookings) {
                boolean isRoomOccupied = false;
                
                // Check for active bookings (CONFIRMED or CHECKED_IN)
                for (RoomBookingModel booking : bookings) {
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
    
    /**
     * Interface for validation callbacks
     */
    private interface ValidationCallback {
        void onValidationSuccess();
        void onValidationError(String errorMessage);
    }
    
    /**
     * Process the order with validation for room orders
     */
    private void processOrder() {
        if (cartItems.isEmpty()) {
            Toast.makeText(this, "Your cart is empty", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Get selected values
        final String location = radioRoom.isChecked() ? "Room" : "Restaurant";
        final String tableNumber = spinnerTable.getSelectedItem() != null ? spinnerTable.getSelectedItem().toString() : "";
        final String roomNumber = etRoomNumber.getText().toString().trim();
        final String notes = etNotes.getText().toString().trim();
        
        // Validation
        if (location.equals("Restaurant") && (tableNumber.isEmpty() || tableNumber.equals("Select Table"))) {
            Toast.makeText(this, "Please select a table number", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (location.equals("Room") && roomNumber.isEmpty()) {
            Toast.makeText(this, "Please enter a room number", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // If ordering for a room, validate that the room is occupied
        if (location.equals("Room")) {
            // Show loading dialog
            ProgressDialog progressDialog = new ProgressDialog(this);
            progressDialog.setMessage("Verifying room status...");
            progressDialog.setCancelable(false);
            progressDialog.show();
            
            validateRoomNumber(roomNumber, new ValidationCallback() {
                @Override
                public void onValidationSuccess() {
                    progressDialog.dismiss();
                    // Room is valid, proceed with order
                    createOrder(location, tableNumber, roomNumber, notes);
                }
                
                @Override
                public void onValidationError(String errorMessage) {
                    progressDialog.dismiss();
                    Toast.makeText(ProcessFoodOrderActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                }
            });
        } else {
            // Restaurant order, proceed directly
            createOrder(location, tableNumber, roomNumber, notes);
        }
    }
    
    /**
     * Create the food order after validation
     */
    private void createOrder(String location, String tableNumber, String roomNumber, String notes) {
        // Create the order
        FoodOrderModel order = new FoodOrderModel();
        
        // Set order details
        if (location.equals("Restaurant")) {
            order.setTableNumber(tableNumber);
        } else {
            order.setRoomNumber(roomNumber);
        }
        
        // Generate order items
        List<Map<String, Object>> items = new ArrayList<>();
        double totalAmount = 0;
        
        for (CartItem cartItem : cartItems) {
            Map<String, Object> item = new HashMap<>();
            item.put("name", cartItem.getName());
            item.put("price", cartItem.getPrice());
            item.put("quantity", cartItem.getQuantity());
            items.add(item);
            
            totalAmount += cartItem.getPrice() * cartItem.getQuantity();
        }
        
        // Capture the final amount to use in the callback
        final double finalTotalAmount = totalAmount;
        
        order.setItems(items);
        order.setStatus("PENDING");
        order.setNotes(notes);
        order.setOrderTime(Timestamp.now());
        order.setTotalAmount(totalAmount);
        
        // Set waiter details (should come from user auth in a real app)
        order.setWaiterName("Staff Member");
        order.setWaiterId("staff123");
        
        // Save the order
        foodOrderHelper.createOrder(order, new FoodOrderSQLiteHelper.FirebaseCallback<String>() {
            @Override
            public void onSuccess(String orderId) {
                // Order created successfully
                showOrderSuccessDialog(orderId, finalTotalAmount);
            }
            
            @Override
            public void onError(Exception exception) {
                Toast.makeText(ProcessFoodOrderActivity.this, 
                        "Error creating order: " + exception.getMessage(), 
                        Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    /**
     * Display a success dialog after order is created
     */
    private void showOrderSuccessDialog(String orderId, double totalAmount) {
        // Implementation will be added later
        Toast.makeText(this, "Order placed successfully: " + orderId, Toast.LENGTH_LONG).show();
        finish();
    }
    
    /**
     * Simple class to represent a cart item
     */
    private class CartItem {
        private String name;
        private double price;
        private int quantity;
        
        public CartItem(String name, double price, int quantity) {
            this.name = name;
            this.price = price;
            this.quantity = quantity;
        }
        
        public String getName() {
            return name;
        }
        
        public double getPrice() {
            return price;
        }
        
        public int getQuantity() {
            return quantity;
        }
    }
} 