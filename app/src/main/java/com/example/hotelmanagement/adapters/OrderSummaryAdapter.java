package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.FoodOrderModel;
import com.google.firebase.Timestamp;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class OrderSummaryAdapter extends RecyclerView.Adapter<OrderSummaryAdapter.OrderViewHolder> {
    
    private final Context context;
    private final List<FoodOrderModel> ordersList;
    private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
    
    public OrderSummaryAdapter(Context context, List<FoodOrderModel> ordersList) {
        this.context = context;
        this.ordersList = ordersList;
    }
    
    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_order_summary, parent, false);
        return new OrderViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        FoodOrderModel order = ordersList.get(position);
        
        // Set order details
        holder.tvOrderId.setText(order.getOrderId());
        
        // Set order time
        Timestamp orderTime = order.getOrderTime();
        if (orderTime != null) {
            Date date = orderTime.toDate();
            holder.tvOrderTime.setText(dateFormat.format(date));
        } else {
            holder.tvOrderTime.setText("N/A");
        }
        
        // Set location (table or room)
        if (order.getTableNumber() != null && !order.getTableNumber().isEmpty()) {
            holder.tvLocation.setText("Table " + order.getTableNumber());
        } else if (order.getRoomNumber() != null && !order.getRoomNumber().isEmpty()) {
            holder.tvLocation.setText("Room " + order.getRoomNumber());
        } else {
            holder.tvLocation.setText("Location: N/A");
        }
        
        // Set total amount
        holder.tvTotal.setText(currencyFormat.format(order.getTotalAmount()));
        
        // Set waiter name
        holder.tvWaiter.setText(order.getWaiterName());
        
        // Set status and update status background
        holder.tvStatus.setText(order.getStatus());
        updateStatusBackground(holder.tvStatus, order.getStatus());
        
        // Setup order items adapter
        setupOrderItemsAdapter(holder.rvOrderItems, order.getItems());
        
        // Handle item expansion
        holder.itemView.setOnClickListener(v -> {
            boolean expanded = holder.rvOrderItems.getVisibility() == View.VISIBLE;
            holder.rvOrderItems.setVisibility(expanded ? View.GONE : View.VISIBLE);
            holder.tvExpandIndicator.setText(expanded ? "▼ View Items" : "▲ Hide Items");
        });
    }
    
    private void setupOrderItemsAdapter(RecyclerView recyclerView, List<Map<String, Object>> items) {
        OrderItemsAdapter adapter = new OrderItemsAdapter(context, items);
        recyclerView.setLayoutManager(new LinearLayoutManager(context));
        recyclerView.setAdapter(adapter);
    }
    
    private void updateStatusBackground(TextView statusView, String status) {
        int backgroundResId;
        int textColorResId = android.R.color.white;
        
        switch (status) {
            case "PREPARING":
                backgroundResId = R.drawable.bg_status_pending; // Orange
                break;
            case "READY":
                backgroundResId = R.drawable.bg_status_approved; // Green
                break;
            case "DELIVERED":
            case "COMPLETED":
                backgroundResId = R.drawable.status_active_bg; // Blue - corrected reference
                break;
            case "CANCELLED":
                backgroundResId = R.drawable.bg_status_rejected; // Red
                break;
            default: // PENDING
                backgroundResId = R.drawable.bg_status_pending; // Orange
                break;
        }
        
        statusView.setBackgroundResource(backgroundResId);
        statusView.setTextColor(context.getResources().getColor(textColorResId));
    }
    
    @Override
    public int getItemCount() {
        return ordersList.size();
    }
    
    static class OrderViewHolder extends RecyclerView.ViewHolder {
        TextView tvOrderId, tvOrderTime, tvLocation, tvTotal, tvWaiter, tvStatus, tvExpandIndicator;
        RecyclerView rvOrderItems;
        
        public OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            
            tvOrderId = itemView.findViewById(R.id.tvOrderId);
            tvOrderTime = itemView.findViewById(R.id.tvOrderTime);
            tvLocation = itemView.findViewById(R.id.tvLocation);
            tvTotal = itemView.findViewById(R.id.tvTotal);
            tvWaiter = itemView.findViewById(R.id.tvWaiter);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvExpandIndicator = itemView.findViewById(R.id.tvExpandIndicator);
            rvOrderItems = itemView.findViewById(R.id.rvOrderItems);
            
            // Initially hide order items
            rvOrderItems.setVisibility(View.GONE);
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
            
            String name = (String) item.get("name");
            Long quantity = (Long) item.get("quantity");
            Double price = (Double) item.get("price");
            
            holder.tvItemName.setText(name);
            holder.tvItemQuantity.setText("x" + quantity);
            
            if (price != null) {
                holder.tvItemPrice.setText(currencyFormat.format(price * quantity));
            } else {
                holder.tvItemPrice.setText("N/A");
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