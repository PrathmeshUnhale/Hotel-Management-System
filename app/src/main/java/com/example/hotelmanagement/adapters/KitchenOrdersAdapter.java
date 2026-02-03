package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.FoodOrderModel;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class KitchenOrdersAdapter extends RecyclerView.Adapter<KitchenOrdersAdapter.OrderViewHolder> {
    
    private final Context context;
    private final List<FoodOrderModel> ordersList;
    private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
    
    // Interface for handling order clicks
    public interface OnOrderClickListener {
        void onOrderClick(int position);
    }
    
    // Interface for handling order long clicks
    public interface OnOrderLongClickListener {
        boolean onOrderLongClick(int position);
    }
    
    // Click listener field
    private OnOrderClickListener orderClickListener;
    // Long click listener field
    private OnOrderLongClickListener orderLongClickListener;
    
    // Method to set the click listener
    public void setOnOrderClickListener(OnOrderClickListener listener) {
        this.orderClickListener = listener;
    }
    
    // Method to set the long click listener
    public void setOnOrderLongClickListener(OnOrderLongClickListener listener) {
        this.orderLongClickListener = listener;
    }
    
    public KitchenOrdersAdapter(Context context, List<FoodOrderModel> ordersList) {
        this.context = context;
        this.ordersList = ordersList;
    }
    
    public KitchenOrdersAdapter(Context context, List<FoodOrderModel> ordersList, OnOrderClickListener listener) {
        this.context = context;
        this.ordersList = ordersList;
        this.orderClickListener = listener;
    }
    
    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Use the kitchen-specific layout
        View view = LayoutInflater.from(context).inflate(R.layout.item_kitchen_order, parent, false);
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
            status = "PENDING";
            order.setStatus(status); // Update the status if it's null
        }
        holder.tvStatus.setText(status);
        updateStatusBackground(holder.tvStatus, status);
        
        // Check if items exist before setting up adapter
        List<Map<String, Object>> items = order.getItems();
        if (items != null && !items.isEmpty()) {
            // Setup order items adapter with clear labeling
            holder.rvOrderItems.setVisibility(View.VISIBLE);
            setupOrderItemsAdapter(holder.rvOrderItems, items);
        } else {
            holder.rvOrderItems.setVisibility(View.GONE);
            System.out.println("KITCHEN_ADAPTER: No items found for order " + order.getOrderId());
        }
        
        // Handle UI for orders that are now with hospitality (READY or beyond)
        if ("READY".equals(status) || "DELIVERED".equals(status) || "COMPLETED".equals(status)) {
            // Add a visual indication that this order is now with hospitality
            holder.tvStatus.setText(status + " (With Hospitality)");
            // Disable action buttons for kitchen staff
            holder.layoutActions.setVisibility(View.GONE);
            // Apply a semi-transparent overlay to indicate it's not actionable
            holder.itemView.setAlpha(0.7f);
        } else {
            // Normal kitchen orders (PENDING or PREPARING)
            holder.itemView.setAlpha(1.0f);
            holder.layoutActions.setVisibility(View.VISIBLE);
        }
        
        // Set up the click listener and long click listener
        holder.bind(order, orderClickListener, orderLongClickListener);
    }
    
    private void setupOrderItemsAdapter(RecyclerView recyclerView, List<Map<String, Object>> items) {
        OrderItemsAdapter adapter = new OrderItemsAdapter(context, items);
        recyclerView.setLayoutManager(new LinearLayoutManager(context));
        recyclerView.setAdapter(adapter);
    }
    
    private void updateStatusBackground(TextView statusTextView, String status) {
        int backgroundResource;
        
        switch (status) {
            case "PENDING":
                backgroundResource = R.drawable.bg_status_pending;
                break;
            case "PREPARING":
                backgroundResource = R.drawable.bg_status_preparing;
                break;
            case "READY":
                backgroundResource = R.drawable.bg_status_ready;
                break;
            case "DELIVERED":
                backgroundResource = R.drawable.bg_status_delivered;
                break;
            case "CANCELLED":
                backgroundResource = R.drawable.bg_status_cancelled;
                break;
            default:
                backgroundResource = R.drawable.bg_status_pending;
                break;
        }
        
        statusTextView.setBackgroundResource(backgroundResource);
    }
    
    @Override
    public int getItemCount() {
        return ordersList.size();
    }
    
    static class OrderViewHolder extends RecyclerView.ViewHolder {
        TextView tvOrderId, tvLocation, tvTotal, tvWaiter, tvStatus, tvNotes, tvPaymentStatus;
        RecyclerView rvOrderItems;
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
            rvOrderItems = itemView.findViewById(R.id.rvOrderItems);
            layoutActions = itemView.findViewById(R.id.layoutActions);
            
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
        
        public void bind(final FoodOrderModel order, final OnOrderClickListener clickListener, final OnOrderLongClickListener longClickListener) {
            if (clickListener != null) {
                itemView.setOnClickListener(v -> clickListener.onOrderClick(getAdapterPosition()));
            }
            
            if (longClickListener != null) {
                itemView.setOnLongClickListener(v -> {
                    // Debug log
                    System.out.println("KitchenOrdersAdapter: Long press detected for order: " + 
                                      order.getOrderId() + ", status: " + order.getStatus());
                    return longClickListener.onOrderLongClick(getAdapterPosition());
                });
            }
        }
    }
    
    // Inner adapter class for order items
    private static class OrderItemsAdapter extends RecyclerView.Adapter<OrderItemsAdapter.ItemViewHolder> {
        
        private final Context context;
        private final List<Map<String, Object>> items;
        private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        private static final String TAG = "OrderItemsAdapter";
        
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
                        android.util.Log.e(TAG, "Error parsing price as string: " + e.getMessage());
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
            android.util.Log.d(TAG, "Final quantity for " + name + ": " + finalQuantity);
            
            // Make quantity display more prominent with color based on quantity
            String quantityText = "Qty: " + finalQuantity;
            holder.tvItemQuantity.setText(quantityText);
            
            // Highlight quantities greater than 1 with a stronger visual style
            if (finalQuantity > 1) {
                // We already set a highlighted style in the layout XML
                holder.tvItemQuantity.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
                holder.tvItemQuantity.setTypeface(holder.tvItemQuantity.getTypeface(), android.graphics.Typeface.BOLD);
            } else {
                // Use regular styling for quantity 1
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
} 