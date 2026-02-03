package com.example.hotelmanagement.fragments;

import android.app.AlertDialog;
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
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.KitchenOrdersAdapter;
import com.example.hotelmanagement.adapters.SelectedFoodItemAdapter;
import com.example.hotelmanagement.firebase.FoodOrderFirebaseHelper;
import com.example.hotelmanagement.firebase.TablesFirebaseHelper;
import com.example.hotelmanagement.managers.TableRoomManager;
import com.example.hotelmanagement.models.FoodOrderModel;
import com.example.hotelmanagement.views.FilterSpinner;
import com.google.firebase.Timestamp;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class KitchenStaffFragment extends Fragment {
    private static final String TAG = "KitchenStaffFragment";
    
    // UI Components
    private RecyclerView recyclerViewOrders;
    private SwipeRefreshLayout swipeRefreshLayout;
    private KitchenOrdersAdapter ordersAdapter;
    private List<FoodOrderModel> ordersList;
    private FilterSpinner statusFilter;
    private TextView tvNoOrders;
    
    // Firebase Helper
    private FoodOrderFirebaseHelper firebaseHelper;
    private TablesFirebaseHelper tablesFirebaseHelper;
    private boolean isDataLoaded = false;
    private ListenerState listenerState = ListenerState.NONE;
    
    // Enum to track listener state
    private enum ListenerState {
        NONE,
        ALL_ORDERS,
        FILTERED_ORDERS
    }

    public KitchenStaffFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                           Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_kitchen_staff, container, false);
        
        initializeViews(view);
        setupSwipeRefresh();
        setupRecyclerView();
        setupFilters();
        
        return view;
    }
    
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        loadOrders();
    }
    
    private void initializeViews(View view) {
        recyclerViewOrders = view.findViewById(R.id.recyclerViewOrders);
        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayout);
        statusFilter = view.findViewById(R.id.statusFilter);
        tvNoOrders = view.findViewById(R.id.tvNoOrders);
        ordersList = new ArrayList<>();
        
        // Initialize Firebase helper
        firebaseHelper = new FoodOrderFirebaseHelper(requireContext());
        tablesFirebaseHelper = new TablesFirebaseHelper(requireContext());
    }

    private void setupSwipeRefresh() {
        swipeRefreshLayout.setOnRefreshListener(this::refreshOrders);
        swipeRefreshLayout.setColorSchemeResources(
                R.color.colorPrimary,
                R.color.colorAccent,
                R.color.colorPrimaryDark
        );
    }

    private void setupRecyclerView() {
        recyclerViewOrders.setLayoutManager(new LinearLayoutManager(getContext()));
        
        ordersAdapter = new KitchenOrdersAdapter(requireContext(), ordersList);
        ordersAdapter.setOnOrderClickListener(position -> {
            if (position >= 0 && position < ordersList.size()) {
                FoodOrderModel order = ordersList.get(position);
                handleOrderClick(order);
            }
        });
        
        // Set long press listener for editing orders
        ordersAdapter.setOnOrderLongClickListener(position -> {
            if (position >= 0 && position < ordersList.size()) {
                FoodOrderModel order = ordersList.get(position);
                Log.d(TAG, "Long press on order with status: " + order.getStatus());
                showOrderOptions(order);
                return true;
            }
            return false;
        });
        
        recyclerViewOrders.setAdapter(ordersAdapter);
        recyclerViewOrders.setHasFixedSize(true);
    }

    private void setupFilters() {
        List<String> filterOptions = Arrays.asList(
                "All Orders", 
                "PENDING", 
                "PREPARING", 
                "READY",
                "DELIVERED",
                "COMPLETED"
        );
        
        statusFilter.setItems(filterOptions);
        statusFilter.setOnItemSelectedListener((view, position, id, item) -> {
            filterOrdersByStatus(position, item);
            return true;
        });
    }

    private void filterOrdersByStatus(int position, String selectedStatus) {
        swipeRefreshLayout.setRefreshing(true);
        
        if (position == 0) { // "All Orders"
            loadOrders();
            return;
        }
        
        // Stop existing listeners
        stopListeners();
        listenerState = ListenerState.FILTERED_ORDERS;
        
        firebaseHelper.getOrdersByStatus(selectedStatus, new FoodOrderFirebaseHelper.OrderListCallback() {
            @Override
            public void onOrdersLoaded(List<FoodOrderModel> orders) {
                if (isAdded()) {
                    // Log order status information for debugging
                    logOrdersData(orders);
                    
                    List<FoodOrderModel> filteredOrders = filterKitchenOrders(orders);
                    updateOrdersList(filteredOrders);
                }
            }
            
            @Override
            public void onError(Exception e) {
                if (isAdded()) {
                    swipeRefreshLayout.setRefreshing(false);
                    Toast.makeText(getContext(), "Error loading orders: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Error loading orders by status", e);
                    
                    // Show empty state with option to create test order
                    updateEmptyState(true);
                }
            }
        });
    }

    private List<FoodOrderModel> filterKitchenOrders(List<FoodOrderModel> orders) {
        List<FoodOrderModel> filteredOrders = new ArrayList<>();
        int originalSize = orders.size();
        Log.d(TAG, "Total orders from Firebase: " + originalSize);
        
        for (FoodOrderModel order : orders) {
            // Include kitchen-relevant orders:
            // 1. PENDING, PREPARING, READY, DELIVERED, or COMPLETED status
            // 2. Only filter out orders marked as PAID status directly
            if ((order.getStatus().equals("PENDING") || 
                order.getStatus().equals("PREPARING") || 
                order.getStatus().equals("READY") ||
                order.getStatus().equals("DELIVERED") ||
                order.getStatus().equals("COMPLETED")) && 
                !"PAID".equals(order.getStatus())) {
                
                filteredOrders.add(order);
            }
        }
        
        Log.d(TAG, "Filtered kitchen orders count: " + filteredOrders.size());
        return filteredOrders;
    }

    private void loadOrders() {
        swipeRefreshLayout.setRefreshing(true);
        
        // Stop existing listeners
        stopListeners();
        listenerState = ListenerState.ALL_ORDERS;
        
        // Set up real-time listener for all kitchen orders
        firebaseHelper.listenForKitchenOrders(new FoodOrderFirebaseHelper.OrdersUpdateListener() {
            @Override
            public void onOrdersUpdated(List<FoodOrderModel> orders) {
                if (isAdded()) {
                    // Log order status information for debugging
                    logOrdersData(orders);
                    
                    List<FoodOrderModel> kitchenOrders = filterKitchenOrders(orders);
                    sortOrdersByPriority(kitchenOrders);
                    updateOrdersList(kitchenOrders);
                }
            }
        });
    }
    
    private void sortOrdersByPriority(List<FoodOrderModel> orders) {
        Collections.sort(orders, (o1, o2) -> {
            Map<String, Integer> statusPriority = new HashMap<>();
            statusPriority.put("PENDING", 1);
            statusPriority.put("PREPARING", 2);
            statusPriority.put("READY", 3);
            statusPriority.put("DELIVERED", 4);
            statusPriority.put("COMPLETED", 5);
            
            int p1 = statusPriority.getOrDefault(o1.getStatus(), 999);
            int p2 = statusPriority.getOrDefault(o2.getStatus(), 999);
            
            if (p1 != p2) {
                return p1 - p2;
            }
            
            if (o1.getOrderTime() != null && o2.getOrderTime() != null) {
                return o2.getOrderTime().compareTo(o1.getOrderTime());
            }
            
            return 0;
        });
    }

    private void updateOrdersList(List<FoodOrderModel> newOrders) {
        if (isAdded()) {
            ordersList.clear();
            ordersList.addAll(newOrders);
            updateUI();
            swipeRefreshLayout.setRefreshing(false);
        }
    }

    private void refreshOrders() {
        // Just reload with the same filter
        int selectedPosition = statusFilter.getSelectedItemPosition();
        if (selectedPosition == 0) {
            loadOrders();
        } else {
            String selectedStatus = statusFilter.getSelectedItem().toString();
            filterOrdersByStatus(selectedPosition, selectedStatus);
        }
    }

    private void updateUI() {
        if (isAdded()) {
            updateEmptyState(ordersList.isEmpty());
            ordersAdapter.notifyDataSetChanged();
        }
    }
    
    private void updateEmptyState(boolean isEmpty) {
        if (isAdded()) {
            if (isEmpty) {
                tvNoOrders.setVisibility(View.VISIBLE);
                recyclerViewOrders.setVisibility(View.GONE);
                tvNoOrders.setText("No orders found. Tap to create a test order.");
                tvNoOrders.setOnClickListener(v -> createTestOrder());
            } else {
                tvNoOrders.setVisibility(View.GONE);
                recyclerViewOrders.setVisibility(View.VISIBLE);
                tvNoOrders.setOnClickListener(null);
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!isDataLoaded) {
            loadOrders();
            isDataLoaded = true;
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        // Do not set isDataLoaded to false here to preserve state
    }
    
    @Override
    public void onDestroy() {
        super.onDestroy();
        stopListeners();
    }
    
    private void stopListeners() {
        if (firebaseHelper != null) {
            firebaseHelper.stopListening();
        }
        listenerState = ListenerState.NONE;
    }

    /**
     * Show options dialog for the selected order (Edit, Change Status, View Details)
     */
    private void showOrderOptions(FoodOrderModel order) {
        try {
            AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
            builder.setTitle("Order #" + order.getOrderId().substring(0, 8));
            
            String[] options = {"Change Status", "View Details", "Create Test Order"};
            
            builder.setItems(options, (dialog, which) -> {
                switch (which) {
                    case 0: // Change Status
                        showChangeStatusDialog(order);
                        break;
                    case 1: // View Details
                        showOrderDetails(order);
                        break;
                    case 2: // Create Test Order
                        createTestOrder();
                        break;
                }
            });
            
            builder.create().show();
        } catch (Exception e) {
            Log.e(TAG, "Error showing order options", e);
            Toast.makeText(requireContext(), "Error showing options: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * Show dialog to change order status
     */
    private void showChangeStatusDialog(FoodOrderModel order) {
        try {
            // Don't allow changing status for orders that are already READY or beyond
            if ("READY".equals(order.getStatus()) || "DELIVERED".equals(order.getStatus()) || "COMPLETED".equals(order.getStatus())) {
                Toast.makeText(requireContext(), "Orders in " + order.getStatus() + " state must be handled by hospitality staff", Toast.LENGTH_SHORT).show();
                return;
            }
            
            AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
            builder.setTitle("Change Order Status");
            
            // Only show valid next statuses based on current status
            String[] statuses;
            if ("PENDING".equals(order.getStatus())) {
                statuses = new String[]{"PREPARING"};
            } else if ("PREPARING".equals(order.getStatus())) {
                statuses = new String[]{"READY"};
            } else {
                // Shouldn't happen based on our checks above
                Toast.makeText(requireContext(), "Cannot change status for this order", Toast.LENGTH_SHORT).show();
                return;
            }
            
            builder.setItems(statuses, (dialog, which) -> {
                String newStatus = statuses[which];
                if (!newStatus.equals(order.getStatus())) {
                    updateOrderStatus(order, newStatus);
                }
            });
            
            builder.setNegativeButton("Cancel", null);
            builder.create().show();
        } catch (Exception e) {
            Log.e(TAG, "Error showing change status dialog", e);
            Toast.makeText(requireContext(), "Error showing status options: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * Show dialog with order details
     */
    private void showOrderDetails(FoodOrderModel order) {
        try {
            StringBuilder details = new StringBuilder();
            details.append("Order ID: ").append(order.getOrderId()).append("\n\n");
            details.append("Status: ").append(order.getStatus()).append("\n\n");
            
            if (order.getTableNumber() != null && !order.getTableNumber().isEmpty()) {
                details.append("Table: ").append(order.getTableNumber()).append("\n\n");
            }
            
            if (order.getRoomNumber() != null && !order.getRoomNumber().isEmpty()) {
                details.append("Room: ").append(order.getRoomNumber()).append("\n\n");
            }
            
            details.append("Waiter: ").append(order.getWaiterName()).append("\n\n");
            details.append("Total: $").append(String.format("%.2f", order.getTotalAmount())).append("\n\n");
            
            details.append("Items:\n");
            if (order.getItems() != null) {
                for (Map<String, Object> item : order.getItems()) {
                    String name = (String) item.get("name");
                    
                    // Safely handle price which might be different types
                    double price = 0.0;
                    Object priceObj = item.get("price");
                    if (priceObj instanceof Double) {
                        price = (Double) priceObj;
                    } else if (priceObj instanceof Long) {
                        price = ((Long) priceObj).doubleValue();
                    } else if (priceObj instanceof Integer) {
                        price = ((Integer) priceObj).doubleValue();
                    }
                    
                    // Safely handle quantity which might be different types
                    int quantity = 1;
                    Object quantityObj = item.get("quantity");
                    if (quantityObj instanceof Integer) {
                        quantity = (Integer) quantityObj;
                    } else if (quantityObj instanceof Long) {
                        quantity = ((Long) quantityObj).intValue();
                    } else if (quantityObj instanceof Double) {
                        quantity = ((Double) quantityObj).intValue();
                    }
                    
                    details.append("- ").append(name)
                          .append(" (").append(quantity).append(")")
                          .append(" $").append(String.format("%.2f", price * quantity))
                          .append("\n");
                }
            }
            
            if (order.getNotes() != null && !order.getNotes().isEmpty()) {
                details.append("\nNotes: ").append(order.getNotes());
            }
            
            AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
            builder.setTitle("Order Details");
            builder.setMessage(details.toString());
            builder.setPositiveButton("Close", null);
            builder.create().show();
        } catch (Exception e) {
            Log.e(TAG, "Error showing order details", e);
            Toast.makeText(requireContext(), "Error showing details: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void handleOrderClick(FoodOrderModel order) {
        String currentStatus = order.getStatus();
        
        // Prevent kitchen staff from handling orders in READY state or beyond
        if ("READY".equals(currentStatus) || "DELIVERED".equals(currentStatus) || "COMPLETED".equals(currentStatus)) {
            Toast.makeText(requireContext(), "Orders in " + currentStatus + " state must be handled by hospitality staff", Toast.LENGTH_SHORT).show();
            return;
        }
        
        String newStatus;
        
        switch (currentStatus) {
            case "PENDING":
                newStatus = "PREPARING";
                break;
            case "PREPARING":
                newStatus = "READY";
                break;
            default:
                return;
        }
        
        updateOrderStatus(order, newStatus);
    }

    private void updateOrderStatus(FoodOrderModel order, String newStatus) {
        try {
            // Show loading indicator
            if (swipeRefreshLayout != null) {
                swipeRefreshLayout.setRefreshing(true);
            }
            
            // Check if kitchen staff can update orders after READY status
            if ("READY".equals(order.getStatus())) {
                Toast.makeText(requireContext(), "Kitchen staff cannot update orders after READY status. Order has been sent to hospitality.", Toast.LENGTH_SHORT).show();
                if (swipeRefreshLayout != null) {
                    swipeRefreshLayout.setRefreshing(false);
                }
                return;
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
            if ("PREPARING".equals(newStatus)) {
                updates.put("preparedTime", Timestamp.now());
            } else if ("READY".equals(newStatus)) {
                updates.put("readyTime", Timestamp.now());
            } else if ("DELIVERED".equals(newStatus)) {
                updates.put("deliveredTime", Timestamp.now());
            } else if ("COMPLETED".equals(newStatus)) {
                updates.put("completedTime", Timestamp.now());
            }
            
            // Use the optimized batch update method
            firebaseHelper.updateOrderStatus(order.getOrderId(), updates, new FoodOrderFirebaseHelper.OnOrderStatusUpdatedListener() {
                @Override
                public void onOrderStatusUpdated() {
                    if (isAdded()) {
                        Toast.makeText(requireContext(), "Order status updated to " + newStatus, Toast.LENGTH_SHORT).show();
                        
                        // If order has become READY, inform the user that it's now with hospitality
                        if ("READY".equals(newStatus)) {
                            Toast.makeText(requireContext(), "Order is ready and has been sent to hospitality for service", Toast.LENGTH_LONG).show();
                        }
                        
                        // Handle table status updates for COMPLETED orders
                        if ("COMPLETED".equals(newStatus)) {
                            updateTableStatusAfterCompletion(order.getTableNumber());
                        }
                        
                        // No need to refresh the entire list as the real-time listener will handle updates
                        if (swipeRefreshLayout != null) {
                            swipeRefreshLayout.setRefreshing(false);
                        }
                    }
                }
                
                @Override
                public void onError(String errorMessage) {
                    if (isAdded()) {
                        Log.e(TAG, "Failed to update order status: " + errorMessage);
                        Toast.makeText(requireContext(), "Failed to update status: " + errorMessage, Toast.LENGTH_SHORT).show();
                        if (swipeRefreshLayout != null) {
                            swipeRefreshLayout.setRefreshing(false);
                        }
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
        
        // Update Firebase table status 
        tablesFirebaseHelper.updateTableStatus(tableNumber, false, new TablesFirebaseHelper.TablesCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                Log.d(TAG, "Table " + tableNumber + " marked as available after order completion");
                
                // Also update the TableRoomManager
                if (getContext() != null) {
                    TableRoomManager manager = TableRoomManager.getInstance(getContext());
                    manager.releaseTableOrRoom(tableNumber, true);
                    Log.d(TAG, "TableRoomManager updated for table " + tableNumber);
                }
            }
            
            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error updating table status", e);
            }
        });
    }
    
    // Helper method to create a test order for debugging
    private void createTestOrder() {
        try {
            // Create a simple test order
            FoodOrderModel testOrder = new FoodOrderModel();
            testOrder.setOrderId(UUID.randomUUID().toString());
            testOrder.setTableNumber("T1");
            testOrder.setStatus("PENDING");
            testOrder.setOrderTime(Timestamp.now());
            testOrder.setWaiterName("Test Waiter");
            testOrder.setWaiterId("testwaiter123");
            testOrder.setTotalAmount(25.99);
            
            // Create test items
            List<Map<String, Object>> items = new ArrayList<>();
            
            Map<String, Object> item1 = new HashMap<>();
            item1.put("name", "Test Pizza");
            item1.put("price", 15.99);
            item1.put("quantity", 1);
            items.add(item1);
            
            Map<String, Object> item2 = new HashMap<>();
            item2.put("name", "Test Soda");
            item2.put("price", 5.0);
            item2.put("quantity", 2);
            items.add(item2);
            
            testOrder.setItems(items);
            
            // Show loading
            swipeRefreshLayout.setRefreshing(true);
            
            // Add the test order to Firebase
            firebaseHelper.createOrder(testOrder, new FoodOrderFirebaseHelper.FirebaseCallback<String>() {
                @Override
                public void onSuccess(String result) {
                    if (isAdded()) {
                        Toast.makeText(requireContext(), "Test order created!", Toast.LENGTH_SHORT).show();
                        swipeRefreshLayout.setRefreshing(false);
                        Log.d(TAG, "Created test order with ID: " + result);
                        
                        // The real-time listener will handle the UI update
                    }
                }
                
                @Override
                public void onError(Exception exception) {
                    if (isAdded()) {
                        Toast.makeText(requireContext(), 
                                "Error creating test order: " + exception.getMessage(), 
                                Toast.LENGTH_SHORT).show();
                        swipeRefreshLayout.setRefreshing(false);
                        Log.e(TAG, "Error creating test order", exception);
                    }
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error in createTestOrder", e);
            Toast.makeText(requireContext(), "Error creating test order: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            swipeRefreshLayout.setRefreshing(false);
        }
    }
    
    // Helper method to log orders data for debugging
    private void logOrdersData(List<FoodOrderModel> orders) {
        if (orders == null || orders.isEmpty()) {
            Log.d(TAG, "No orders found");
            return;
        }
        
        Log.d(TAG, "Orders summary: " + orders.size() + " orders");
        Map<String, Integer> statusCounts = new HashMap<>();
        
        for (FoodOrderModel order : orders) {
            String status = order.getStatus() != null ? order.getStatus() : "NULL";
            
            // Count by status
            statusCounts.put(status, statusCounts.getOrDefault(status, 0) + 1);
            
            // Log each order basic info
            Log.d(TAG, "Order #" + 
                order.getOrderId().substring(0, 8) + 
                ", Status: " + status + 
                ", Location: " + (order.getTableNumber() != null ? "Table " + order.getTableNumber() : 
                                (order.getRoomNumber() != null ? "Room " + order.getRoomNumber() : "N/A")));
        }
        
        // Print summary of statuses
        for (Map.Entry<String, Integer> entry : statusCounts.entrySet()) {
            Log.d(TAG, "Status '" + entry.getKey() + "': " + entry.getValue() + " orders");
        }
    }
} 