package com.example.hotelmanagement.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.KitchenOrdersAdapter;
import com.example.hotelmanagement.firebase.FoodOrderFirebaseHelper;
import com.example.hotelmanagement.models.FoodOrderModel;
import com.example.hotelmanagement.views.FilterSpinner;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class KitchenActivity extends BaseActivity implements KitchenOrdersAdapter.OnOrderClickListener {
    private RecyclerView recyclerViewOrders;
    private SwipeRefreshLayout swipeRefreshLayout;
    private KitchenOrdersAdapter ordersAdapter;
    private List<FoodOrderModel> ordersList;
    private FilterSpinner statusFilter;
    private TextView tvNoOrders;
    private TextView tvTitle;
    private FoodOrderFirebaseHelper firebaseHelper;
    private boolean isDataLoaded = false;
    
    private FloatingActionButton fabBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_kitchen);
        
        // Initialize views and helpers
        initializeViews();
        
        // Load initial data
        loadOrders();
    }

    private void initializeViews() {
        // Set up views
        tvTitle = findViewById(R.id.tvTitle);
        tvNoOrders = findViewById(R.id.tvNoOrders);
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout);
        recyclerViewOrders = findViewById(R.id.recyclerViewOrders);
        statusFilter = findViewById(R.id.statusFilter);
        fabBack = findViewById(R.id.fabBack);
        
        // Set up RecyclerView
        setupRecyclerView();
        
        // Set up swipe refresh
        setupSwipeRefresh();
        
        // Set up filters
        setupFilters();
        
        // Set up button listeners
        setupButtons();
        
        // Initialize Firebase helpers
        firebaseHelper = new FoodOrderFirebaseHelper(this);
        
        // Set up order click listener
        ordersAdapter.setOnOrderClickListener(position -> {
            if (position >= 0 && position < ordersList.size()) {
                FoodOrderModel order = ordersList.get(position);
                handleOrderClick(order);
            }
        });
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
        ordersList = new ArrayList<>();
        recyclerViewOrders.setLayoutManager(new LinearLayoutManager(this));
        
        ordersAdapter = new KitchenOrdersAdapter(this, ordersList, this);
        recyclerViewOrders.setAdapter(ordersAdapter);
    }
    
    private void setupButtons() {
        fabBack.setOnClickListener(v -> finish());
    }

    private void handleOrderClick(FoodOrderModel order) {
        String currentStatus = order.getStatus();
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
        swipeRefreshLayout.setRefreshing(true);
        
        firebaseHelper.updateOrderStatus(order.getOrderId(), newStatus, new FoodOrderFirebaseHelper.FirebaseCallback<String>() {
            @Override
            public void onSuccess(String result) {
                swipeRefreshLayout.setRefreshing(false);
                Toast.makeText(KitchenActivity.this, result, Toast.LENGTH_SHORT).show();
                loadOrders();
            }
            
            @Override
            public void onError(Exception exception) {
                swipeRefreshLayout.setRefreshing(false);
                Toast.makeText(KitchenActivity.this, 
                        "Failed to update order status: " + exception.getMessage(), 
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupFilters() {
        List<String> filterOptions = Arrays.asList(
                "All Orders", 
                "PENDING", 
                "PREPARING", 
                "READY"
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
        
        firebaseHelper.getOrdersByStatus(selectedStatus, new FoodOrderFirebaseHelper.OrderListCallback() {
            @Override
            public void onOrdersLoaded(List<FoodOrderModel> orders) {
                List<FoodOrderModel> filteredOrders = filterKitchenOrders(orders);
                ordersList.clear();
                ordersList.addAll(filteredOrders);
                updateUI();
                swipeRefreshLayout.setRefreshing(false);
            }
            
            @Override
            public void onError(Exception e) {
                swipeRefreshLayout.setRefreshing(false);
                Toast.makeText(KitchenActivity.this, "Error loading orders: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private List<FoodOrderModel> filterKitchenOrders(List<FoodOrderModel> orders) {
        List<FoodOrderModel> filteredOrders = new ArrayList<>();
        for (FoodOrderModel order : orders) {
            // Include all relevant kitchen orders:
            // 1. PENDING, PREPARING, READY, or DELIVERED status only
            // 2. Include all orders from tables and rooms regardless of bill status
            if (order.getStatus().equals("PENDING") || 
                order.getStatus().equals("PREPARING") || 
                order.getStatus().equals("READY") ||
                order.getStatus().equals("DELIVERED")) {
                
                filteredOrders.add(order);
            }
        }
        return filteredOrders;
    }

    private void loadOrders() {
        swipeRefreshLayout.setRefreshing(true);
        
        firebaseHelper.getAllOrders(new FoodOrderFirebaseHelper.OnOrdersLoadedListener() {
            @Override
            public void onOrdersLoaded(List<FoodOrderModel> orders) {
                List<FoodOrderModel> kitchenOrders = filterKitchenOrders(orders);
                Collections.sort(kitchenOrders, (o1, o2) -> {
                    Map<String, Integer> statusPriority = new HashMap<>();
                    statusPriority.put("PENDING", 1);
                    statusPriority.put("PREPARING", 2);
                    statusPriority.put("READY", 3);
                    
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
                
                ordersList.clear();
                ordersList.addAll(kitchenOrders);
                updateUI();
                swipeRefreshLayout.setRefreshing(false);
            }
            
            @Override
            public void onError(Exception exception) {
                swipeRefreshLayout.setRefreshing(false);
                Toast.makeText(KitchenActivity.this, 
                        "Error loading orders: " + exception.getMessage(), 
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Refresh data when swipe refresh is triggered
     */
    private void refreshOrders() {
        loadOrders();
    }

    private void updateUI() {
        if (ordersList.isEmpty()) {
            tvNoOrders.setVisibility(View.VISIBLE);
            recyclerViewOrders.setVisibility(View.GONE);
        } else {
            tvNoOrders.setVisibility(View.GONE);
            recyclerViewOrders.setVisibility(View.VISIBLE);
        }
        ordersAdapter.notifyDataSetChanged();
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        if (!isDataLoaded) {
            loadOrders();
            isDataLoaded = true;
        }
        
        // Set up real-time listener for kitchen orders
        if (firebaseHelper != null) {
            firebaseHelper.listenForKitchenOrders(new FoodOrderFirebaseHelper.OrdersUpdateListener() {
                @Override
                public void onOrdersUpdated(List<FoodOrderModel> orders) {
                    // Filter and update the orders list
                    List<FoodOrderModel> kitchenOrders = filterKitchenOrders(orders);
                    ordersList.clear();
                    ordersList.addAll(kitchenOrders);
                    updateUI();
                }
            });
        }
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        // Stop listening for real-time updates
        if (firebaseHelper != null) {
            firebaseHelper.stopListening();
        }
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        isDataLoaded = false;
        // Clean up resources
        if (firebaseHelper != null) {
            firebaseHelper.cleanup();
        }
    }

    @Override
    public void onOrderClick(int position) {
        if (position >= 0 && position < ordersList.size()) {
            FoodOrderModel order = ordersList.get(position);
            handleOrderClick(order);
        }
    }
} 