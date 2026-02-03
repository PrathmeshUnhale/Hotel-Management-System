package com.example.hotelmanagement.fragments;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.HospitalityOrdersAdapter;
import com.example.hotelmanagement.adapters.OrderItemsAdapter;
import com.example.hotelmanagement.adapters.ReadyOrdersAdapter;
import com.example.hotelmanagement.database.AdminRoomDBHelper;
import com.example.hotelmanagement.database.TableStatusDBHelper;
import com.example.hotelmanagement.firebase.FoodOrderFirebaseHelper;
import com.example.hotelmanagement.firebase.RoomsFirebaseHelper;
import com.example.hotelmanagement.firebase.TablesFirebaseHelper;
import com.example.hotelmanagement.managers.TableRoomManager;
import com.example.hotelmanagement.models.FoodOrderModel;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.Timestamp;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class HospitalityStaffFragment extends Fragment {
    private static final String TAG = "HospitalityStaffFragment";
    private RecyclerView recyclerViewReadyOrders;
    private SwipeRefreshLayout swipeRefreshLayout;
    private ReadyOrdersAdapter readyOrdersAdapter;
    private FoodOrderFirebaseHelper foodOrderFirebaseHelper;
    private TablesFirebaseHelper tablesFirebaseHelper;
    private TableStatusDBHelper tableStatusDBHelper;
    private List<FoodOrderModel> readyOrdersList;
    private HospitalityOrdersAdapter hospitalityAdapter;
    private RecyclerView rvHospitalityOrders;
    private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
    private final SimpleDateFormat dateTimeFormat = new SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.getDefault());
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
    
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Initialize Firebase helpers
        foodOrderFirebaseHelper = new FoodOrderFirebaseHelper();
        tablesFirebaseHelper = new TablesFirebaseHelper();
        
        // Initialize SQLite helper
        tableStatusDBHelper = TableStatusDBHelper.getInstance(requireContext());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_hospitality_staff, container, false);

        try {
            // Initialize views
            recyclerViewReadyOrders = view.findViewById(R.id.ordersRecyclerView);
            swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayout);
            rvHospitalityOrders = view.findViewById(R.id.ordersRecyclerView);

            // Setup RecyclerView for hospitality orders
            recyclerViewReadyOrders.setLayoutManager(new LinearLayoutManager(requireContext()));
            
            // Initialize orders list
            readyOrdersList = new ArrayList<>();
            
            // Setup swipe refresh
            swipeRefreshLayout.setOnRefreshListener(this::refreshOrders);
            
            return view;
        } catch (Exception e) {
            Log.e(TAG, "Error in onCreateView", e);
            Toast.makeText(requireContext(), "Error initializing UI: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            return view;
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        try {
            // Initialize adapter for hospitality orders
            hospitalityAdapter = new HospitalityOrdersAdapter(requireContext(), new ArrayList<>());
            
            // Set up click listeners
            hospitalityAdapter.setOnDeliverOrderClickListener(order -> updateOrderStatus(order, "DELIVERED"));
            hospitalityAdapter.setOnStatusChangeListener((order, newStatus) -> {
                if ("COMPLETED".equals(newStatus)) {
                    updateOrderStatus(order, "COMPLETED");
                }
            });
            
            // Set up view details listener
            hospitalityAdapter.setOnViewDetailsClickListener(this::showOrderDetails);
            
            // Set adapter to RecyclerView
            if (rvHospitalityOrders != null) {
                rvHospitalityOrders.setAdapter(hospitalityAdapter);
            } else {
                Log.e(TAG, "RecyclerView not found");
            }
            
            // Setup order listener to populate the adapter
            setupHospitalityOrdersListener();
        } catch (Exception e) {
            Log.e(TAG, "Error in onViewCreated", e);
            Toast.makeText(requireContext(), "Error setting up orders: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        
        try {
            // Set up real-time listener for hospitality orders
            setupHospitalityOrdersListener();
            // Fix table status for tables 1-4
            fixTableStatus();
        } catch (Exception e) {
            Log.e(TAG, "Error in onResume", e);
            Toast.makeText(requireContext(), "Error loading orders: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        try {
            // Stop listening when fragment is paused
            if (foodOrderFirebaseHelper != null) {
                foodOrderFirebaseHelper.stopListening();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in onPause", e);
        }
    }
    
    private void setupHospitalityOrdersListener() {
        try {
            if (swipeRefreshLayout != null) {
                swipeRefreshLayout.setRefreshing(true);
            }
            
            foodOrderFirebaseHelper.getAllOrders(new FoodOrderFirebaseHelper.OnOrdersLoadedListener() {
                @Override
                public void onOrdersLoaded(List<FoodOrderModel> orders) {
                    try {
                        if (orders == null) {
                            Log.e(TAG, "Orders list is null");
                            if (swipeRefreshLayout != null) {
                                swipeRefreshLayout.setRefreshing(false);
                            }
                            return;
                        }

                        List<FoodOrderModel> hospitalityOrders = new ArrayList<>();
                        Set<String> occupiedRooms = new HashSet<>();
                        
                        for (FoodOrderModel order : orders) {
                            if (order != null && order.getStatus() != null) {
                                // Include ONLY orders that are READY or DELIVERED
                                if ("READY".equals(order.getStatus()) || "DELIVERED".equals(order.getStatus())) {
                                    hospitalityOrders.add(order);
                                    // Track occupied rooms
                                    if (order.getRoomNumber() != null && !order.getRoomNumber().isEmpty()) {
                                        occupiedRooms.add(order.getRoomNumber());
                                    }
                                }
                            }
                        }
                        
                        // Update room statuses for rooms that are not in occupiedRooms
                        updateAvailableRooms(occupiedRooms);
                        
                        if (hospitalityAdapter != null) {
                            hospitalityAdapter.updateOrders(hospitalityOrders);
                        } else {
                            Log.e(TAG, "hospitalityAdapter is null");
                        }
                        
                        if (swipeRefreshLayout != null) {
                            swipeRefreshLayout.setRefreshing(false);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error processing orders", e);
                        if (swipeRefreshLayout != null) {
                            swipeRefreshLayout.setRefreshing(false);
                        }
                    }
                }

                @Override
                public void onError(Exception exception) {
                    Log.e(TAG, "Error loading orders", exception);
                    if (isAdded()) {
                        Toast.makeText(requireContext(), "Error loading orders: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                    if (swipeRefreshLayout != null) {
                        swipeRefreshLayout.setRefreshing(false);
                    }
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error setting up hospitality orders listener", e);
            if (swipeRefreshLayout != null) {
                swipeRefreshLayout.setRefreshing(false);
            }
        }
    }
    
    private void updateAvailableRooms(Set<String> occupiedRooms) {
        try {
            // Get all rooms from Firebase
            DatabaseReference roomsRef = FirebaseDatabase.getInstance().getReference("rooms");
            roomsRef.get().addOnSuccessListener(snapshot -> {
                if (snapshot.exists()) {
                    for (DataSnapshot roomSnapshot : snapshot.getChildren()) {
                        String roomNumber = roomSnapshot.getKey();
                        if (roomNumber != null && !occupiedRooms.contains(roomNumber)) {
                            // Room is not occupied by any active order, mark it as available
                            Map<String, Object> updates = new HashMap<>();
                            updates.put("occupied", false);
                            updates.put("status", "AVAILABLE");
                            updates.put("currentOrderId", "");
                            updates.put("currentBookingId", "");
                            updates.put("lastUpdated", System.currentTimeMillis());
                            
                            roomSnapshot.getRef().updateChildren(updates)
                                .addOnSuccessListener(aVoid -> {
                                    Log.d(TAG, "Room " + roomNumber + " automatically marked as available");
                                    
                                    // Update local SQLite
                                    AdminRoomDBHelper dbHelper = new AdminRoomDBHelper(requireContext());
                                    dbHelper.updateRoomStatus(Integer.parseInt(roomNumber), "AVAILABLE");
                                    
                                    // Update TableRoomManager
                                    TableRoomManager manager = TableRoomManager.getInstance(requireContext());
                                    manager.forceReleaseTableOrRoom(roomNumber, false);
                                })
                                .addOnFailureListener(e -> 
                                    Log.e(TAG, "Error updating room " + roomNumber + " status", e));
                        }
                    }
                }
            }).addOnFailureListener(e -> 
                Log.e(TAG, "Error getting rooms from Firebase", e));
        } catch (Exception e) {
            Log.e(TAG, "Error in updateAvailableRooms", e);
        }
    }
    
    private void refreshOrders() {
        // This is called when the user pulls to refresh
        setupHospitalityOrdersListener();
    }

    private void updateOrderStatus(FoodOrderModel order, String newStatus) {
        try {
            // Show loading indicator for all status updates since we need to refresh the list
            if (swipeRefreshLayout != null) {
                swipeRefreshLayout.setRefreshing(true);
            }
            
            // Check if the status update is valid
            if (!order.isValidStatusTransition(newStatus)) {
                Toast.makeText(requireContext(), "Invalid status transition from " + order.getStatus() + " to " + newStatus, Toast.LENGTH_SHORT).show();
                if (swipeRefreshLayout != null) {
                    swipeRefreshLayout.setRefreshing(false);
                }
                return;
            }
            
            // Create a batch update for better performance
            Map<String, Object> updates = new HashMap<>();
            updates.put("status", newStatus);
            
            // Add appropriate timestamp
            Timestamp now = Timestamp.now();
            if ("DELIVERED".equals(newStatus)) {
                updates.put("deliveredTime", now);
                // Update local model immediately for better UI responsiveness
                order.setStatus(newStatus);
                order.setDeliveredTime(now);
            } else if ("COMPLETED".equals(newStatus)) {
                updates.put("completedTime", now);
                // Update local model immediately
                order.setStatus(newStatus);
                order.setCompletedTime(now);
            }
            
            // Store order ID for later reference in case we need to retry
            final String orderId = order.getOrderId();
            
            // For all statuses, we'll update in the adapter instead of removing
            // This way completed orders will remain visible until payment is completed
            if (hospitalityAdapter != null) {
                // Update the order status in the adapter without full reload
                hospitalityAdapter.updateOrderStatus(orderId, newStatus, now);
            }
            
            // Use the optimized batch update method with reduced listener overhead
            foodOrderFirebaseHelper.updateOrderStatus(orderId, updates, new FoodOrderFirebaseHelper.OnOrderStatusUpdatedListener() {
                @Override
                public void onOrderStatusUpdated() {
                    if (isAdded()) {
                        // Show success toast
                        Toast.makeText(requireContext(), "Order status updated to " + newStatus, Toast.LENGTH_SHORT).show();
                        
                        // Handle table status updates for COMPLETED orders
                        if ("COMPLETED".equals(newStatus)) {
                            // Force free all tables and rooms for this order
                            handleOrderCompletion(order);
                        }
                        
                        // Also check for waiting for payment status to free tables/rooms
                        if (order.getPaymentStatus() != null && "WAITING_FOR_PAYMENT".equals(order.getPaymentStatus())) {
                            // Force free all tables and rooms for this order
                            handleOrderCompletion(order);
                        }
                        
                        // Refresh the orders list to reflect all changes
                        new android.os.Handler().postDelayed(() -> {
                            if (isAdded() && swipeRefreshLayout != null) {
                                setupHospitalityOrdersListener();
                                swipeRefreshLayout.setRefreshing(false);
                            }
                        }, 300);
                    }
                }
                
                @Override
                public void onError(String errorMessage) {
                    if (isAdded()) {
                        Log.e(TAG, "Failed to update order status: " + errorMessage);
                        Toast.makeText(requireContext(), "Failed to update status: " + errorMessage, Toast.LENGTH_SHORT).show();
                        
                        // No need to retry for UI updates that already happened
                        new android.os.Handler().postDelayed(() -> {
                            // Only refresh orders list instead of retrying update
                            setupHospitalityOrdersListener();
                            if (swipeRefreshLayout != null) {
                                swipeRefreshLayout.setRefreshing(false);
                            }
                        }, 500);
                    }
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error in updateOrderStatus", e);
            if (isAdded()) {
                Toast.makeText(requireContext(), "Error updating status: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                if (swipeRefreshLayout != null) {
                    swipeRefreshLayout.setRefreshing(false);
                }
            }
        }
    }
    
    /**
     * Optimized method to update table status after order completion
     */
    private void updateTableStatusAfterCompletion(String tableNumber) {
        if (tableNumber == null || tableNumber.isEmpty()) {
            return;
        }
        
        // Check if table has any other active orders
        foodOrderFirebaseHelper.checkTableHasActiveOrders(tableNumber, new FoodOrderFirebaseHelper.FirebaseCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean hasActiveOrders) {
                if (!hasActiveOrders) {
                    // Update both SQLite and Firebase table status in parallel for performance
                    updateTableStatus(tableNumber, false);
                    Log.d(TAG, "Table " + tableNumber + " marked as available");
                } else {
                    Log.d(TAG, "Table " + tableNumber + " still has active orders, keeping occupied");
                }
            }

            @Override
            public void onError(Exception exception) {
                Log.e(TAG, "Error checking table status", exception);
            }
        });
    }
    
    /**
     * Optimized method to update room status after order completion
     */
    private void updateRoomStatusAfterCompletion(String roomNumber) {
        if (roomNumber == null || roomNumber.isEmpty()) {
            return;
        }
        
        // 1. First update SQLite directly
        AdminRoomDBHelper dbHelper = new AdminRoomDBHelper(requireContext());
        boolean sqliteSuccess = dbHelper.updateRoomStatus(Integer.parseInt(roomNumber), "AVAILABLE");
        Log.d(TAG, "SQLite room status update for " + roomNumber + ": " + (sqliteSuccess ? "SUCCESS" : "FAILED"));
        
        // 2. Update Firebase Realtime Database directly
        try {
            DatabaseReference roomRef = FirebaseDatabase.getInstance().getReference("rooms").child(roomNumber);
            Map<String, Object> updates = new HashMap<>();
            updates.put("occupied", false);
            updates.put("status", "AVAILABLE");
            updates.put("currentOrderId", "");
            updates.put("currentBookingId", "");
            updates.put("lastUpdated", System.currentTimeMillis());
            
            roomRef.updateChildren(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Room " + roomNumber + " status updated in Firebase to AVAILABLE");
                    
                    // 3. Update TableRoomManager after successful Firebase update
                    TableRoomManager manager = TableRoomManager.getInstance(requireContext());
                    manager.forceReleaseTableOrRoom(roomNumber, false);
                    Log.d(TAG, "Room " + roomNumber + " force released via TableRoomManager");
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating room status in Firebase", e);
                    // Even if Firebase update fails, try to update local state
                    TableRoomManager manager = TableRoomManager.getInstance(requireContext());
                    manager.forceReleaseTableOrRoom(roomNumber, false);
                });
        } catch (Exception e) {
            Log.e(TAG, "Exception updating room status", e);
            // Try to at least update local state
            TableRoomManager manager = TableRoomManager.getInstance(requireContext());
            manager.forceReleaseTableOrRoom(roomNumber, false);
        }
        
        // 4. Schedule a verification check
        new Handler().postDelayed(() -> {
            if (!isAdded()) return;
            
            // Verify room status
            try {
                DatabaseReference roomRef = FirebaseDatabase.getInstance().getReference("rooms").child(roomNumber);
                roomRef.get().addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        Boolean isOccupied = snapshot.child("occupied").getValue(Boolean.class);
                        if (isOccupied != null && isOccupied) {
                            Log.d(TAG, "Room " + roomNumber + " is still occupied - attempting emergency release");
                            // Try emergency release
                            roomRef.updateChildren(new HashMap<String, Object>() {{
                                put("occupied", false);
                                put("status", "AVAILABLE");
                                put("currentOrderId", "");
                                put("currentBookingId", "");
                                put("lastUpdated", System.currentTimeMillis());
                            }});
                            
                            // Force release in TableRoomManager
                            TableRoomManager manager = TableRoomManager.getInstance(requireContext());
                            manager.forceReleaseTableOrRoom(roomNumber, false);
                        } else {
                            Log.d(TAG, "Room " + roomNumber + " is properly AVAILABLE");
                        }
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "Error in verification check", e);
            }
        }, 2000); // 2 second delay
    }
    
    /**
     * Shows an enhanced dialog with detailed order information
     */
    private void showOrderDetails(FoodOrderModel order) {
        try {
            // Create a custom view for the dialog
            View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_order_details, null);
            
            // If we don't have a custom layout, fall back to text-based dialog
            if (dialogView == null) {
                showSimpleOrderDetailsDialog(order);
                return;
            }
            
            // Set order details in the dialog
            TextView tvOrderId = dialogView.findViewById(R.id.tvOrderId);
            TextView tvStatus = dialogView.findViewById(R.id.tvStatus);
            TextView tvLocation = dialogView.findViewById(R.id.tvLocation);
            TextView tvWaiter = dialogView.findViewById(R.id.tvWaiter);
            TextView tvTotal = dialogView.findViewById(R.id.tvTotal);
            TextView tvOrderTime = dialogView.findViewById(R.id.tvOrderTime);
            TextView tvReadyTime = dialogView.findViewById(R.id.tvReadyTime);
            TextView tvDeliveredTime = dialogView.findViewById(R.id.tvDeliveredTime);
            TextView tvNotes = dialogView.findViewById(R.id.tvNotes);
            RecyclerView rvItems = dialogView.findViewById(R.id.rvOrderItems);
            
            // Set data
            if (tvOrderId != null) tvOrderId.setText(order.getOrderId());
            if (tvStatus != null) tvStatus.setText(order.getStatus());
            
            // Set location
            if (tvLocation != null) {
                if (order.getTableNumber() != null && !order.getTableNumber().isEmpty()) {
                    tvLocation.setText("Table: " + order.getTableNumber());
                } else if (order.getRoomNumber() != null && !order.getRoomNumber().isEmpty()) {
                    tvLocation.setText("Room: " + order.getRoomNumber());
                } else {
                    tvLocation.setText("Location: N/A");
                }
            }
            
            // Set waiter
            if (tvWaiter != null) {
                tvWaiter.setText(order.getWaiterName() != null ? order.getWaiterName() : "N/A");
            }
            
            // Set total
            if (tvTotal != null) {
                tvTotal.setText(currencyFormat.format(order.getTotalAmount()));
            }
            
            // Set times
            if (tvOrderTime != null && order.getOrderTime() != null) {
                tvOrderTime.setText(formatTimestamp(order.getOrderTime()));
            }
            
            if (tvReadyTime != null) {
                if (order.getReadyTime() != null) {
                    tvReadyTime.setText(formatTimestamp(order.getReadyTime()));
                    tvReadyTime.setVisibility(View.VISIBLE);
                } else {
                    tvReadyTime.setVisibility(View.GONE);
                }
            }
            
            if (tvDeliveredTime != null) {
                if (order.getDeliveredTime() != null) {
                    tvDeliveredTime.setText(formatTimestamp(order.getDeliveredTime()));
                    tvDeliveredTime.setVisibility(View.VISIBLE);
                } else {
                    tvDeliveredTime.setVisibility(View.GONE);
                }
            }
            
            // Set notes
            if (tvNotes != null) {
                if (order.getNotes() != null && !order.getNotes().isEmpty()) {
                    tvNotes.setText(order.getNotes());
                    tvNotes.setVisibility(View.VISIBLE);
                } else {
                    tvNotes.setVisibility(View.GONE);
                }
            }
            
            // Set items
            if (rvItems != null && order.getItems() != null) {
                rvItems.setLayoutManager(new LinearLayoutManager(requireContext()));
                OrderItemsAdapter adapter = new OrderItemsAdapter(requireContext(), order.getItems());
                rvItems.setAdapter(adapter);
            }
            
            // Create and show dialog
            AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
            builder.setView(dialogView)
                   .setTitle("Order Details")
                   .setPositiveButton("Close", null)
                   .create()
                   .show();
        } catch (Exception e) {
            Log.e(TAG, "Error showing order details", e);
            // Fallback to simple dialog
            showSimpleOrderDetailsDialog(order);
        }
    }
    
    // Fallback dialog with simple text for details
    private void showSimpleOrderDetailsDialog(FoodOrderModel order) {
        try {
            StringBuilder details = new StringBuilder();
            
            // Order ID and Status
            details.append(formatBold("Order ID: ")).append(order.getOrderId()).append("\n\n");
            details.append(formatBold("Status: ")).append(order.getStatus()).append("\n\n");
            
            // Location
            if (order.getTableNumber() != null && !order.getTableNumber().isEmpty()) {
                details.append(formatBold("Table: ")).append(order.getTableNumber()).append("\n\n");
            } else if (order.getRoomNumber() != null && !order.getRoomNumber().isEmpty()) {
                details.append(formatBold("Room: ")).append(order.getRoomNumber()).append("\n\n");
            }
            
            // Waiter
            details.append(formatBold("Waiter: ")).append(order.getWaiterName()).append("\n\n");
            
            // Total
            details.append(formatBold("Total: ")).append(currencyFormat.format(order.getTotalAmount())).append("\n\n");
            
            // Times
            if (order.getOrderTime() != null) {
                details.append(formatBold("Ordered: ")).append(formatTimestamp(order.getOrderTime())).append("\n\n");
            }
            
            if (order.getReadyTime() != null) {
                details.append(formatBold("Ready: ")).append(formatTimestamp(order.getReadyTime())).append("\n\n");
            }
            
            if (order.getDeliveredTime() != null) {
                details.append(formatBold("Delivered: ")).append(formatTimestamp(order.getDeliveredTime())).append("\n\n");
            }
            
            // Notes
            if (order.getNotes() != null && !order.getNotes().isEmpty()) {
                details.append(formatBold("Notes: ")).append(order.getNotes()).append("\n\n");
            }
            
            // Items
            details.append(formatBold("Items:\n"));
            if (order.getItems() != null) {
                for (Map<String, Object> item : order.getItems()) {
                    String name = (String) item.get("name");
                    Double price = item.get("price") instanceof Double ? (Double) item.get("price") : 0.0;
                    Integer quantity = item.get("quantity") instanceof Integer ? (Integer) item.get("quantity") : 
                                     (item.get("quantity") instanceof Long ? ((Long) item.get("quantity")).intValue() : 1);
                    
                    details.append("• ").append(name).append(" x").append(quantity)
                           .append(" - ").append(currencyFormat.format(price * quantity)).append("\n");
                }
            }
            
            // Show dialog
            AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
            builder.setTitle("Order Details")
                   .setMessage(details.toString())
                   .setPositiveButton("Close", null)
                   .create()
                   .show();
        } catch (Exception e) {
            Log.e(TAG, "Error showing simple order details", e);
            Toast.makeText(requireContext(), "Error showing details: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    // Helper method to format timestamps
    private String formatTimestamp(Timestamp timestamp) {
        if (timestamp == null) return "N/A";
        return dateTimeFormat.format(new Date(timestamp.getSeconds() * 1000));
    }
    
    // Helper to make text bold for simple dialog
    private String formatBold(String text) {
        return text; // We use the standard string since SpannableString doesn't work in a StringBuilder
    }
    
    // Helper method to update table status in all places
    private void updateTableStatus(String tableNumber, boolean isOccupied) {
        // 1. Update SQLite
        tableStatusDBHelper.updateTableStatus(
                tableNumber, 
                isOccupied,
                isOccupied ? "active_order" : null); // Set order ID when occupied, clear when free
        
        // 2. Update Firebase for real-time sync
        tablesFirebaseHelper.updateTableStatus(tableNumber, isOccupied, 
            new TablesFirebaseHelper.TablesCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    Log.d(TAG, "Table " + tableNumber + " status updated in Firebase to " + 
                           (isOccupied ? "occupied" : "available"));
                }
                
                @Override
                public void onError(Exception e) {
                    Log.e(TAG, "Error updating table status in Firebase", e);
                }
            });
        
        // 3. Update TableRoomManager
        TableRoomManager tableManager = TableRoomManager.getInstance(requireContext());
        
        if (isOccupied) {
            tableManager.allocateTableOrRoom(tableNumber, true);
        } else {
            tableManager.releaseTableOrRoom(tableNumber, true);
        }
    }

    private void fixTableStatus() {
        // Check tables 1-4
        for (int i = 1; i <= 4; i++) {
            String tableNumber = String.valueOf(i);
            
            // Check if table has any active orders
            foodOrderFirebaseHelper.checkTableHasActiveOrders(tableNumber, new FoodOrderFirebaseHelper.FirebaseCallback<Boolean>() {
                @Override
                public void onSuccess(Boolean hasActiveOrders) {
                    // If no active orders, mark table as available
                    if (!hasActiveOrders) {
                        // Use the helper method to update status in all places
                        updateTableStatus(tableNumber, false);
                        Log.d(TAG, "Fixed table " + tableNumber + " status - no active orders");
                    } else {
                        Log.d(TAG, "Table " + tableNumber + " has active orders, keeping as occupied");
                    }
                }

                @Override
                public void onError(Exception e) {
                    Log.e(TAG, "Error checking active orders for table " + tableNumber, e);
                }
            });
        }
    }

    /**
     * Force release all tables and rooms associated with an order
     * @param order The order to release tables/rooms for
     */
    private void forceReleaseTablesAndRooms(FoodOrderModel order) {
        if (order == null) {
            return;
        }
        
        Log.d(TAG, "Force releasing tables/rooms for order: " + order.getOrderId() + 
              ", Table: " + order.getTableNumber() + ", Room: " + order.getRoomNumber());
        
        // Release table if it exists
        if (order.getTableNumber() != null && !order.getTableNumber().isEmpty()) {
            String tableNumber = order.getTableNumber();
            
            // 1. First update SQLite directly
            boolean sqliteSuccess = tableStatusDBHelper.updateTableStatus(tableNumber, false, null);
            Log.d(TAG, "SQLite table status update for " + tableNumber + ": " + (sqliteSuccess ? "SUCCESS" : "FAILED"));
            
            boolean clearSuccess = tableStatusDBHelper.clearTableStatusForOrder(order.getOrderId());
            Log.d(TAG, "SQLite clear order association for table " + tableNumber + ": " + (clearSuccess ? "SUCCESS" : "FAILED"));
            
            // 2. Update using TablesFirebaseHelper which handles Firebase operations internally
            tablesFirebaseHelper.updateTableStatus(tableNumber, false, new TablesFirebaseHelper.TablesCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    Log.d(TAG, "Table " + tableNumber + " freed via TablesFirebaseHelper");
                }
                
                @Override
                public void onError(Exception e) {
                    Log.e(TAG, "Error freeing table " + tableNumber + " via TablesFirebaseHelper", e);
                    // Retry with a different approach if this fails
                    if (isAdded()) {
                        try {
                            // Direct Firebase Realtime Database update as fallback
                            DatabaseReference tableRef = FirebaseDatabase.getInstance().getReference("tables").child(tableNumber);
                            Map<String, Object> updates = new HashMap<>();
                            updates.put("occupied", false);
                            updates.put("status", "AVAILABLE");
                            updates.put("currentOrderId", "");
                            updates.put("lastUpdated", System.currentTimeMillis());
                            
                            tableRef.updateChildren(updates)
                                .addOnSuccessListener(aVoid -> 
                                    Log.d(TAG, "Direct Firebase update for table " + tableNumber + " succeeded"))
                                .addOnFailureListener(ex -> 
                                    Log.e(TAG, "Direct Firebase update for table " + tableNumber + " failed: " + ex.getMessage()));
                        } catch (Exception ex) {
                            Log.e(TAG, "Exception in fallback table update: " + ex.getMessage());
                        }
                    }
                }
            });
            
            // 3. Update TableRoomManager directly for local state using the robust method
            try {
                TableRoomManager manager = TableRoomManager.getInstance(requireContext());
                manager.forceReleaseTableOrRoom(tableNumber, true);
                Log.d(TAG, "Force released table " + tableNumber + " via TableRoomManager");
            } catch (Exception e) {
                Log.e(TAG, "Error using TableRoomManager for table: " + e.getMessage());
            }
            
            // 4. Final direct SQLite update as extra precaution
            try {
                SQLiteDatabase db = tableStatusDBHelper.getWritableDatabase();
                ContentValues values = new ContentValues();
                values.put("is_occupied", 0);  // 0 = not occupied
                values.put("order_id", (String) null);
                values.put("last_updated", System.currentTimeMillis());
                
                int affected = db.update("table_status", values, "table_number = ?", new String[]{tableNumber});
                Log.d(TAG, "Final direct SQLite update: " + affected + " rows affected for table " + tableNumber);
            } catch (Exception e) {
                Log.e(TAG, "Error in final SQLite update for table: " + e.getMessage());
            }
            
            Log.d(TAG, "Force released table " + tableNumber + " for completed order");
        }
        
        // Release room if it exists
        if (order.getRoomNumber() != null && !order.getRoomNumber().isEmpty()) {
            String roomNumber = order.getRoomNumber();
            
            // 1. Update using RoomsFirebaseHelper which handles Firebase operations internally
            RoomsFirebaseHelper roomsHelper = new RoomsFirebaseHelper(requireContext());
            roomsHelper.updateRoomStatus(roomNumber, false, new RoomsFirebaseHelper.RoomsCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    Log.d(TAG, "Room " + roomNumber + " freed via RoomsFirebaseHelper");
                }
                
                @Override
                public void onError(Exception e) {
                    Log.e(TAG, "Error freeing room " + roomNumber + " via RoomsFirebaseHelper", e);
                    // Retry with a different approach if this fails
                    try {
                        // Direct Firebase Realtime Database update as fallback
                        DatabaseReference roomRef = FirebaseDatabase.getInstance().getReference("rooms").child(roomNumber);
                        Map<String, Object> updates = new HashMap<>();
                        updates.put("occupied", false);
                        updates.put("status", "AVAILABLE");
                        updates.put("currentOrderId", "");
                        updates.put("currentBookingId", "");
                        updates.put("lastUpdated", System.currentTimeMillis());
                        
                        roomRef.updateChildren(updates)
                            .addOnSuccessListener(aVoid -> 
                                Log.d(TAG, "Direct Firebase update for room " + roomNumber + " succeeded"))
                            .addOnFailureListener(ex -> 
                                Log.e(TAG, "Direct Firebase update for room " + roomNumber + " failed: " + ex.getMessage()));
                    } catch (Exception ex) {
                        Log.e(TAG, "Exception in fallback room update: " + ex.getMessage());
                    }
                }
            });
            
            // 2. Update TableRoomManager directly for local state using robust method
            try {
                TableRoomManager manager = TableRoomManager.getInstance(requireContext());
                manager.forceReleaseTableOrRoom(roomNumber, false);
                Log.d(TAG, "Force released room " + roomNumber + " via TableRoomManager");
            } catch (Exception e) {
                Log.e(TAG, "Error using TableRoomManager for room: " + e.getMessage());
            }
            
            // 3. Try direct SQLite update for rooms table as backup
            try {
                SQLiteDatabase db = SQLiteDatabase.openDatabase(
                    requireContext().getDatabasePath("hotel_management.db").getPath(), 
                    null, 
                    SQLiteDatabase.OPEN_READWRITE);
                
                ContentValues values = new ContentValues();
                values.put("occupied", 0); // 0 = false
                values.put("current_order_id", "");
                values.put("status", "AVAILABLE");
                values.put("last_updated", System.currentTimeMillis());
                
                int rows = db.update("rooms", values, "room_number = ?", new String[]{roomNumber});
                db.close();
                Log.d(TAG, "Direct SQLite update for room " + roomNumber + ": " + rows + " rows affected");
            } catch (Exception e) {
                Log.e(TAG, "Note: Room table might not exist in SQLite: " + e.getMessage());
            }
            
            Log.d(TAG, "Force released room " + roomNumber + " for completed order");
        }
        
        // Schedule a verification check after 2 seconds to make sure the release was successful
        new Handler().postDelayed(() -> {
            if (!isAdded()) return;
            
            if (order.getTableNumber() != null && !order.getTableNumber().isEmpty()) {
                boolean isStillOccupied = tableStatusDBHelper.isTableOccupied(order.getTableNumber());
                Log.d(TAG, "Verification check: Table " + order.getTableNumber() + 
                     " is " + (isStillOccupied ? "STILL OCCUPIED - attempting emergency release" : "properly AVAILABLE"));
                
                // If still occupied, try emergency release
                if (isStillOccupied) {
                    tableStatusDBHelper.updateTableStatus(order.getTableNumber(), false, null);
                    if (isAdded()) {
                        TableRoomManager manager = TableRoomManager.getInstance(requireContext());
                        manager.forceReleaseTableOrRoom(order.getTableNumber(), true);
                    }
                }
            }
        }, 2000); // 2 second delay
    }

    private void handleOrderCompletion(FoodOrderModel order) {
        if (order == null) return;
        
        // Update table status if table was used
        if (order.getTableNumber() != null && !order.getTableNumber().isEmpty()) {
            updateTableStatusAfterCompletion(order.getTableNumber());
        }
        
        // Update room status if room was used
        if (order.getRoomNumber() != null && !order.getRoomNumber().isEmpty()) {
            updateRoomStatusAfterCompletion(order.getRoomNumber());
        }
        
        // Update the order's payment status to indicate it's waiting for payment
        if (order.getPaymentStatus() == null || "PENDING".equals(order.getPaymentStatus())) {
            Map<String, Object> updates = new HashMap<>();
            updates.put("paymentStatus", "WAITING_FOR_PAYMENT");
            updates.put("lastUpdated", Timestamp.now());
            
            foodOrderFirebaseHelper.updateOrderFields(order.getOrderId(), updates, new FoodOrderFirebaseHelper.FirebaseCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    Log.d(TAG, "Order marked as waiting for payment: " + order.getOrderId());
                }

                @Override
                public void onError(Exception exception) {
                    Log.e(TAG, "Error updating payment status: " + exception.getMessage());
                }
            });
        }
    }
} 