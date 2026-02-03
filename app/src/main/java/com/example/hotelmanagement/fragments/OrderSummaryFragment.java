package com.example.hotelmanagement.fragments;

import android.os.Bundle;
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
import com.example.hotelmanagement.adapters.OrderSummaryAdapter;
import com.example.hotelmanagement.firebase.FoodOrderFirebaseHelper;
import com.example.hotelmanagement.models.FoodOrderModel;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class OrderSummaryFragment extends Fragment {
    private RecyclerView ordersRecyclerView;
    private SwipeRefreshLayout swipeRefreshLayout;
    private OrderSummaryAdapter ordersAdapter;
    private List<FoodOrderModel> allOrders = new ArrayList<>();
    private List<FoodOrderModel> filteredOrders = new ArrayList<>();
    private FoodOrderFirebaseHelper firebaseHelper;
    private TextView tvEmptyState;
    private TextView tvTotalOrders;
    private TextView tvCompletedOrders;
    private TextView tvTotalRevenue;
    private ChipGroup filterChipGroup;
    private Chip chipAll, chipToday, chipCompleted, chipCancelled;
    private NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_order_summary, container, false);

        // Initialize views
        ordersRecyclerView = view.findViewById(R.id.ordersRecyclerView);
        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayout);
        tvEmptyState = view.findViewById(R.id.tvEmptyState);
        tvTotalOrders = view.findViewById(R.id.tvTotalOrders);
        tvCompletedOrders = view.findViewById(R.id.tvCompletedOrders);
        tvTotalRevenue = view.findViewById(R.id.tvTotalRevenue);
        filterChipGroup = view.findViewById(R.id.filterChipGroup);
        chipAll = view.findViewById(R.id.chipAll);
        chipToday = view.findViewById(R.id.chipToday);
        chipCompleted = view.findViewById(R.id.chipCompleted);
        chipCancelled = view.findViewById(R.id.chipCancelled);

        // Initialize Firebase helper
        firebaseHelper = new FoodOrderFirebaseHelper(requireContext());
        
        // Initialize adapter
        ordersAdapter = new OrderSummaryAdapter(requireContext(), filteredOrders);
        
        // Setup RecyclerView
        ordersRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        ordersRecyclerView.setAdapter(ordersAdapter);
        
        // Setup swipe refresh
        swipeRefreshLayout.setOnRefreshListener(this::loadOrders);
        
        // Setup filter chip listeners
        filterChipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                chipAll.setChecked(true);
                return;
            }
            
            int checkedId = checkedIds.get(0);
            applyFilter(checkedId);
        });
        
        return view;
    }
    
    @Override
    public void onStart() {
        super.onStart();
        loadOrders();
    }
    
    private void loadOrders() {
        swipeRefreshLayout.setRefreshing(true);
        
        firebaseHelper.getAllOrders(new FoodOrderFirebaseHelper.OnOrdersLoadedListener() {
            @Override
            public void onOrdersLoaded(List<FoodOrderModel> orders) {
                allOrders = orders;
                applyCurrentFilter();
                updateSummary();
                swipeRefreshLayout.setRefreshing(false);
            }
            
            @Override
            public void onError(Exception e) {
                Toast.makeText(requireContext(), "Error loading orders: " + e.getMessage(), 
                        Toast.LENGTH_SHORT).show();
                swipeRefreshLayout.setRefreshing(false);
            }
        });
    }
    
    private void applyCurrentFilter() {
        int checkedChipId = filterChipGroup.getCheckedChipId();
        applyFilter(checkedChipId);
    }
    
    private void applyFilter(int chipId) {
        filteredOrders.clear();
        
        if (chipId == R.id.chipAll) {
            filteredOrders.addAll(allOrders);
        } else if (chipId == R.id.chipToday) {
            Calendar today = Calendar.getInstance();
            today.set(Calendar.HOUR_OF_DAY, 0);
            today.set(Calendar.MINUTE, 0);
            today.set(Calendar.SECOND, 0);
            
            filteredOrders.addAll(allOrders.stream()
                    .filter(order -> order.getOrderTime() != null && 
                            order.getOrderTime().toDate().after(today.getTime()))
                    .collect(Collectors.toList()));
        } else if (chipId == R.id.chipCompleted) {
            filteredOrders.addAll(allOrders.stream()
                    .filter(order -> "DELIVERED".equals(order.getStatus()) || 
                            "COMPLETED".equals(order.getStatus()))
                    .collect(Collectors.toList()));
        } else if (chipId == R.id.chipCancelled) {
            filteredOrders.addAll(allOrders.stream()
                    .filter(order -> "CANCELLED".equals(order.getStatus()))
                    .collect(Collectors.toList()));
        } else {
            // Default to all orders
            filteredOrders.addAll(allOrders);
        }
        
        ordersAdapter.notifyDataSetChanged();
        updateEmptyState();
    }
    
    private void updateEmptyState() {
        if (filteredOrders.isEmpty()) {
            tvEmptyState.setVisibility(View.VISIBLE);
            ordersRecyclerView.setVisibility(View.GONE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
            ordersRecyclerView.setVisibility(View.VISIBLE);
        }
    }
    
    private void updateSummary() {
        // Total orders
        tvTotalOrders.setText(String.valueOf(allOrders.size()));
        
        // Completed orders
        long completedCount = allOrders.stream()
                .filter(order -> "DELIVERED".equals(order.getStatus()) || 
                        "COMPLETED".equals(order.getStatus()))
                .count();
        tvCompletedOrders.setText(String.valueOf(completedCount));
        
        // Total revenue
        double totalRevenue = allOrders.stream()
                .filter(order -> "DELIVERED".equals(order.getStatus()) || 
                        "COMPLETED".equals(order.getStatus()))
                .mapToDouble(FoodOrderModel::getTotalAmount)
                .sum();
        tvTotalRevenue.setText(currencyFormat.format(totalRevenue));
    }
} 