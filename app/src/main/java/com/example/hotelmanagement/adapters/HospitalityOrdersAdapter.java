package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.FoodOrderModel;
import com.google.firebase.Timestamp;
import com.google.android.material.button.MaterialButton;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;

public class HospitalityOrdersAdapter extends RecyclerView.Adapter<HospitalityOrdersAdapter.OrderViewHolder> {
    
    private static final String TAG = "HospitalityOrdersAdapter";
    private final Context context;
    private final List<FoodOrderModel> ordersList;
    private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault());
    
    // Interface for handling order clicks
    public interface OnOrderClickListener {
        void onOrderClick(int position);
    }
    
    // Interface for handling order long clicks
    public interface OnOrderLongClickListener {
        boolean onOrderLongClick(int position);
    }
    
    // Interface for handling delivery button click
    public interface OnDeliverOrderClickListener {
        void onDeliverOrder(FoodOrderModel order);
    }
    
    // Interface for handling view details button click
    public interface OnViewDetailsClickListener {
        void onViewDetails(FoodOrderModel order);
    }
    
    // Interface for handling status change
    public interface OnStatusChangeListener {
        void onStatusChange(FoodOrderModel order, String newStatus);
    }
    
    // Click listener fields
    private OnOrderClickListener orderClickListener;
    private OnOrderLongClickListener orderLongClickListener;
    private OnDeliverOrderClickListener deliverOrderClickListener;
    private OnViewDetailsClickListener viewDetailsClickListener;
    private OnStatusChangeListener statusChangeListener;
    
    // Method to set the click listeners
    public void setOnOrderClickListener(OnOrderClickListener listener) {
        this.orderClickListener = listener;
    }
    
    public void setOnOrderLongClickListener(OnOrderLongClickListener listener) {
        this.orderLongClickListener = listener;
    }
    
    public void setOnDeliverOrderClickListener(OnDeliverOrderClickListener listener) {
        this.deliverOrderClickListener = listener;
    }
    
    public void setOnViewDetailsClickListener(OnViewDetailsClickListener listener) {
        this.viewDetailsClickListener = listener;
    }
    
    public void setOnStatusChangeListener(OnStatusChangeListener listener) {
        this.statusChangeListener = listener;
    }
    
    public HospitalityOrdersAdapter(Context context, List<FoodOrderModel> ordersList) {
        this.context = context;
        this.ordersList = ordersList;
    }
    
    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Use the hospitality-specific layout
        View view = LayoutInflater.from(context).inflate(R.layout.item_hospitality_order, parent, false);
        return new OrderViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        FoodOrderModel order = ordersList.get(position);
        
        // Set order details with proper formatting
        holder.tvOrderId.setText("Order #" + order.getOrderId().substring(0, 8));
        
        // Set location (table or room) with clear formatting
        if (order.getTableNumber() != null && !order.getTableNumber().isEmpty()) {
            holder.tvLocation.setText("Table: " + order.getTableNumber());
        } else if (order.getRoomNumber() != null && !order.getRoomNumber().isEmpty()) {
            holder.tvLocation.setText("Room: " + order.getRoomNumber());
        } else {
            holder.tvLocation.setText("Location: N/A");
        }
        
        // Set total amount
        holder.tvTotal.setText(currencyFormat.format(order.getTotalAmount()));
        
        // Set waiter name with proper label
        holder.tvWaiter.setText(order.getWaiterName() != null ? order.getWaiterName() : "Staff: N/A");
        
        // Set notes if available with proper visibility
        if (order.getNotes() != null && !order.getNotes().isEmpty()) {
            holder.tvNotes.setVisibility(View.VISIBLE);
            holder.tvNotes.setText("Notes: " + order.getNotes());
        } else {
            holder.tvNotes.setVisibility(View.GONE);
        }
        
        // Set payment status
        if (order.getPaymentStatus() != null && order.getPaymentStatus().equals("COMPLETED")) {
            holder.tvPaymentStatus.setText("PAID");
            holder.tvPaymentStatus.setTextColor(context.getResources().getColor(android.R.color.holo_green_dark));
        } else {
            holder.tvPaymentStatus.setText("PENDING");
            holder.tvPaymentStatus.setTextColor(context.getResources().getColor(android.R.color.holo_orange_dark));
        }
        
        // Set status and update status pill background
        String status = order.getStatus();
        if (status == null) {
            status = "READY";
            order.setStatus(status); // Update the status if it's null
        }
        holder.tvStatus.setText(status);
        updateStatusBackground(holder.tvStatus, status);
        
        // Set ready time if available
        if (order.getReadyTime() != null) {
            holder.tvReadyTime.setVisibility(View.VISIBLE);
            holder.tvReadyTime.setText("Ready since: " + formatTimestamp(order.getReadyTime()));
        } else if (order.getOrderTime() != null) {
            holder.tvReadyTime.setVisibility(View.VISIBLE);
            holder.tvReadyTime.setText("Ordered: " + formatTimestamp(order.getOrderTime()));
        } else {
            holder.tvReadyTime.setVisibility(View.GONE);
        }
        
        // Check if items exist before setting up adapter
        List<Map<String, Object>> items = order.getItems();
        if (items != null && !items.isEmpty()) {
            // Setup order items adapter with clear labeling
            holder.rvOrderItems.setVisibility(View.VISIBLE);
            setupOrderItemsAdapter(holder.rvOrderItems, items);
        } else {
            holder.rvOrderItems.setVisibility(View.GONE);
        }
        
        // Reset button first
        holder.btnMarkDelivered.setEnabled(true);
        
        // Apply visual styling for completed orders awaiting payment
        if ("COMPLETED".equals(status)) {
            // Special visual treatment for completed orders
            if (holder.itemView.getBackground() != null) {
                // Add a subtle background tint for completed orders
                holder.itemView.setBackgroundResource(R.drawable.bg_completed_order_item);
            }
            
            // Show badge indicating waiting for payment
            if (order.getPaymentStatus() == null || !"COMPLETED".equals(order.getPaymentStatus())) {
                holder.tvPaymentStatus.setVisibility(View.VISIBLE);
                holder.tvPaymentStatus.setText("AWAITING PAYMENT");
                holder.tvPaymentStatus.setTextColor(context.getResources().getColor(android.R.color.holo_blue_dark));
                
                // Add completion time if available
                if (order.getCompletedTime() != null) {
                    holder.tvReadyTime.setVisibility(View.VISIBLE);
                    holder.tvReadyTime.setText("Completed: " + formatTimestamp(order.getCompletedTime()));
                }
                
                // Show a different button for completed orders
                holder.btnMarkDelivered.setVisibility(View.VISIBLE);
                holder.btnMarkDelivered.setText("Awaiting Payment");
                holder.btnMarkDelivered.setEnabled(false);
                // Apply a disabled style
                holder.btnMarkDelivered.setAlpha(0.7f);
            } else {
                // If payment is already completed, this should not be visible
                // (though the fragment filters these out)
                holder.btnMarkDelivered.setVisibility(View.GONE);
            }
        } else {
            // Reset background for non-completed orders
            if (holder.itemView.getBackground() != null) {
                holder.itemView.setBackground(context.getDrawable(android.R.drawable.list_selector_background));
            }
            
            // Show appropriate button based on status for non-completed orders
            if ("READY".equals(status)) {
                holder.btnMarkDelivered.setVisibility(View.VISIBLE);
                holder.btnMarkDelivered.setText("Mark as Delivered");
                holder.btnMarkDelivered.setAlpha(1.0f);
                holder.btnMarkDelivered.setOnClickListener(v -> {
                    // Disable the button immediately to prevent double-clicks
                    holder.btnMarkDelivered.setEnabled(false);
                    holder.btnMarkDelivered.setText("Updating...");
                    
                    if (deliverOrderClickListener != null) {
                        deliverOrderClickListener.onDeliverOrder(order);
                    }
                });
            } else if ("DELIVERED".equals(status)) {
                holder.btnMarkDelivered.setVisibility(View.VISIBLE);
                holder.btnMarkDelivered.setText("Mark as Completed");
                holder.btnMarkDelivered.setAlpha(1.0f);
                holder.btnMarkDelivered.setOnClickListener(v -> {
                    // Disable the button immediately to prevent double-clicks
                    holder.btnMarkDelivered.setEnabled(false);
                    holder.btnMarkDelivered.setText("Completing...");
                    
                    if (statusChangeListener != null) {
                        statusChangeListener.onStatusChange(order, "COMPLETED");
                    }
                });
            } else {
                holder.btnMarkDelivered.setVisibility(View.GONE);
            }
        }
        
        // Set up the click listeners
        holder.bind(order, position);
    }
    
    private String formatTimestamp(Timestamp timestamp) {
        if (timestamp == null) {
            return "N/A";
        }
        
        return timeFormat.format(new Date(timestamp.getSeconds() * 1000));
    }
    
    private void setupOrderItemsAdapter(RecyclerView recyclerView, List<Map<String, Object>> items) {
        OrderItemsAdapter adapter = new OrderItemsAdapter(context, items);
        recyclerView.setLayoutManager(new LinearLayoutManager(context));
        recyclerView.setAdapter(adapter);
    }
    
    private void updateStatusBackground(TextView statusTextView, String status) {
        int backgroundResource;
        
        switch (status) {
            case "READY":
                backgroundResource = R.drawable.bg_status_ready;
                break;
            case "DELIVERED":
                backgroundResource = R.drawable.bg_status_delivered;
                break;
            case "COMPLETED":
                backgroundResource = R.drawable.bg_status_completed;
                break;
            default:
                backgroundResource = R.drawable.bg_status_ready;
                break;
        }
        
        statusTextView.setBackgroundResource(backgroundResource);
    }
    
    @Override
    public int getItemCount() {
        return ordersList.size();
    }
    
    class OrderViewHolder extends RecyclerView.ViewHolder {
        TextView tvOrderId, tvLocation, tvTotal, tvWaiter, tvStatus, tvNotes, tvPaymentStatus, tvReadyTime;
        RecyclerView rvOrderItems;
        Button btnMarkDelivered, btnViewDetails;
        View layoutActions;
        
        public OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            
            tvOrderId = itemView.findViewById(R.id.tvOrderId);
            tvLocation = itemView.findViewById(R.id.tvLocation);
            tvTotal = itemView.findViewById(R.id.tvTotal);
            tvWaiter = itemView.findViewById(R.id.tvWaiter);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvNotes = itemView.findViewById(R.id.tvNotes);
            tvPaymentStatus = itemView.findViewById(R.id.tvPaymentStatus);
            tvReadyTime = itemView.findViewById(R.id.tvReadyTime);
            rvOrderItems = itemView.findViewById(R.id.rvOrderItems);
            layoutActions = itemView.findViewById(R.id.layoutActions);
            btnMarkDelivered = itemView.findViewById(R.id.btnMarkDelivered);
            btnViewDetails = itemView.findViewById(R.id.btnViewDetails);
            
            // Make the whole item more visibly clickable with ripple effect
            try {
                itemView.setBackground(itemView.getContext().getDrawable(android.R.drawable.list_selector_background));
            } catch (Exception e) {
                // Fallback for older API levels
                itemView.setBackgroundResource(android.R.drawable.list_selector_background);
            }
            itemView.setClickable(true);
            itemView.setFocusable(true);
        }
        
        public void bind(final FoodOrderModel order, final int position) {
            // Set click listener for the entire item
            if (orderClickListener != null) {
                itemView.setOnClickListener(v -> orderClickListener.onOrderClick(position));
            }
            
            // Set long click listener
            if (orderLongClickListener != null) {
                itemView.setOnLongClickListener(v -> orderLongClickListener.onOrderLongClick(position));
            }
            
            // Set click listener for the view details button
            btnViewDetails.setOnClickListener(v -> {
                if (viewDetailsClickListener != null) {
                    viewDetailsClickListener.onViewDetails(order);
                }
            });
        }
    }
    
    // Inner adapter class for order items
    private static class OrderItemsAdapter extends RecyclerView.Adapter<OrderItemsAdapter.ItemViewHolder> {
        
        private final Context context;
        private final List<Map<String, Object>> items;
        private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        
        public OrderItemsAdapter(Context context, List<Map<String, Object>> items) {
            this.context = context;
            this.items = items;
        }
        
        @NonNull
        @Override
        public ItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_order_detail, parent, false);
            return new ItemViewHolder(view);
        }
        
        @Override
        public void onBindViewHolder(@NonNull ItemViewHolder holder, int position) {
            Map<String, Object> item = items.get(position);
            
            // Get item name
            String name = (String) item.get("name");
            holder.tvItemName.setText(name != null ? name : "Unknown Item");
            
            // Get item price safely (handling different types)
            Double price = null;
            Object priceObj = item.get("price");
            if (priceObj != null) {
                if (priceObj instanceof Double) {
                    price = (Double) priceObj;
                } else if (priceObj instanceof Long) {
                    price = ((Long) priceObj).doubleValue();
                } else if (priceObj instanceof Integer) {
                    price = ((Integer) priceObj).doubleValue();
                } else if (priceObj instanceof String) {
                    try {
                        price = Double.parseDouble((String) priceObj);
                    } catch (NumberFormatException e) {
                        // Error parsing price
                    }
                }
            }
            
            // Get item quantity safely (handling different types)
            int quantity = 1;
            Object quantityObj = item.get("quantity");
            if (quantityObj != null) {
                if (quantityObj instanceof Integer) {
                    quantity = (Integer) quantityObj;
                } else if (quantityObj instanceof Long) {
                    quantity = ((Long) quantityObj).intValue();
                } else if (quantityObj instanceof Double) {
                    quantity = ((Double) quantityObj).intValue();
                } else if (quantityObj instanceof String) {
                    try {
                        quantity = Integer.parseInt((String) quantityObj);
                    } catch (NumberFormatException e) {
                        quantity = 1;
                    }
                } else if (quantityObj instanceof Number) {
                    quantity = ((Number) quantityObj).intValue();
                }
            }
            
            final int finalQuantity = quantity;
            
            // Make quantity display more prominent with color based on quantity
            String quantityText = "Qty: " + finalQuantity;
            holder.tvItemQuantity.setText(quantityText);
            
            // Highlight quantities greater than 1 with a stronger visual style
            if (finalQuantity > 1) {
                holder.tvItemQuantity.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
                holder.tvItemQuantity.setTypeface(holder.tvItemQuantity.getTypeface(), android.graphics.Typeface.BOLD);
            } else {
                holder.tvItemQuantity.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14);
                holder.tvItemQuantity.setTypeface(holder.tvItemQuantity.getTypeface(), android.graphics.Typeface.NORMAL);
            }
            
            // Format price with clear label
            if (price != null) {
                double totalItemPrice = price * finalQuantity;
                holder.tvItemPrice.setText("Total: " + currencyFormat.format(totalItemPrice));
            } else {
                holder.tvItemPrice.setText("Price: N/A");
            }
        }
        
        @Override
        public int getItemCount() {
            return items.size();
        }
        
        static class ItemViewHolder extends RecyclerView.ViewHolder {
            TextView tvItemName, tvItemQuantity, tvItemPrice;
            
            public ItemViewHolder(@NonNull View itemView) {
                super(itemView);
                tvItemName = itemView.findViewById(R.id.tvItemName);
                tvItemQuantity = itemView.findViewById(R.id.tvItemQuantity);
                tvItemPrice = itemView.findViewById(R.id.tvItemPrice);
            }
        }
    }
    
    /**
     * Method to get the current list of orders
     * @return List of current orders
     */
    public List<FoodOrderModel> getOrders() {
        return new ArrayList<>(ordersList);
    }
    
    /**
     * Update a specific order's status without full data refresh
     * This dramatically improves performance by avoiding unnecessary adapters recreation
     * @param orderId ID of the order to update
     * @param newStatus New status to set
     * @param timestamp Timestamp for the status change
     */
    public void updateOrderStatus(String orderId, String newStatus, Timestamp timestamp) {
        // Find the order with the given ID
        int updatePosition = -1;
        FoodOrderModel orderToUpdate = null;
        
        for (int i = 0; i < ordersList.size(); i++) {
            FoodOrderModel order = ordersList.get(i);
            if (order.getOrderId().equals(orderId)) {
                updatePosition = i;
                orderToUpdate = order;
                break;
            }
        }
        
        // If order found, update status and timestamp
        if (updatePosition >= 0 && orderToUpdate != null) {
            // Update the order's status
            orderToUpdate.setStatus(newStatus);
            
            // Update the corresponding timestamp
            if ("DELIVERED".equals(newStatus)) {
                orderToUpdate.setDeliveredTime(timestamp);
            } else if ("COMPLETED".equals(newStatus)) {
                orderToUpdate.setCompletedTime(timestamp);
            }
            
            // Only update the specific item that changed
            notifyItemChanged(updatePosition);
        }
    }
    
    /**
     * Fast update method that avoids animations for smoother UI updates
     * @param newOrders New list of orders
     */
    public void updateOrdersWithoutAnimation(List<FoodOrderModel> newOrders) {
        this.ordersList.clear();
        this.ordersList.addAll(newOrders);
        // Use immediate update without animation
        notifyDataSetChanged();
    }
    
    /**
     * Standard update method with animations for regular updates
     * @param newOrders New list of orders
     */
    public void updateOrders(List<FoodOrderModel> newOrders) {
        // Debug log the new orders
        Log.d(TAG, "Updating adapter with " + newOrders.size() + " orders");
        
        // Debug each order
        for (FoodOrderModel order : newOrders) {
            Log.d(TAG, "Order to display: ID=" + order.getOrderId() + 
                  ", Status=" + order.getStatus() + 
                  ", Table=" + order.getTableNumber() + 
                  ", Room=" + order.getRoomNumber() + 
                  ", Items=" + (order.getItems() != null ? order.getItems().size() : "null"));
        }
        
        // Save scroll position by remembering items with IDs
        Map<String, Integer> oldPositions = new HashMap<>();
        for (int i = 0; i < ordersList.size(); i++) {
            oldPositions.put(ordersList.get(i).getOrderId(), i);
        }
        
        this.ordersList.clear();
        this.ordersList.addAll(newOrders);
        
        // Use better animation method if available
        notifyDataSetChanged();
        
        Log.d(TAG, "Adapter updated with " + ordersList.size() + " orders");
    }
} 