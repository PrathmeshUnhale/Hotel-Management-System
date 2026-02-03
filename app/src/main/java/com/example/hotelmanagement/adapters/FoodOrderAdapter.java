package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.FoodOrderModel;
import com.google.firebase.Timestamp;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class FoodOrderAdapter extends RecyclerView.Adapter<FoodOrderAdapter.OrderViewHolder> {
    private final Context context;
    private final List<FoodOrderModel> ordersList;
    private OnOrderClickListener onOrderClickListener;
    
    // Interface for click events
    public interface OnOrderClickListener {
        void onOrderClicked(FoodOrderModel order);
    }
    
    public FoodOrderAdapter(Context context, List<FoodOrderModel> ordersList) {
        this.context = context;
        this.ordersList = ordersList;
    }
    
    public void setOnOrderClickListener(OnOrderClickListener listener) {
        this.onOrderClickListener = listener;
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_food_order, parent, false);
        return new OrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        FoodOrderModel order = ordersList.get(position);
        
        // Set order ID
        holder.tvOrderId.setText(order.getOrderId().substring(0, 8));
        
        // Set status with appropriate background
        holder.tvStatus.setText(order.getStatus());
        switch (order.getStatus()) {
            case "PENDING":
                holder.tvStatus.setBackgroundResource(R.drawable.bg_status_pending);
                break;
            case "PREPARING":
                holder.tvStatus.setBackgroundResource(R.drawable.bg_status_preparing);
                break;
            case "READY":
                holder.tvStatus.setBackgroundResource(R.drawable.bg_status_ready);
                break;
            case "DELIVERED":
                holder.tvStatus.setBackgroundResource(R.drawable.bg_status_delivered);
                break;
            case "CANCELLED":
                holder.tvStatus.setBackgroundResource(R.drawable.bg_status_cancelled);
                break;
        }
        
        // Set location (table or room)
        String location = !order.getTableNumber().isEmpty() ? 
                "Table " + order.getTableNumber() : 
                "Room " + order.getRoomNumber();
        holder.tvLocation.setText(location);
        
        // Set order items
        setupOrderItems(holder.rvOrderItems, order.getItems());
        
        // Set total amount
        holder.tvTotal.setText(String.format(Locale.getDefault(), "₹%.2f", order.getTotalAmount()));
        
        // Set waiter name
        holder.tvWaiter.setText(order.getWaiterName());
        
        // Set notes if available
        if (order.getNotes() != null && !order.getNotes().isEmpty()) {
            holder.tvNotes.setVisibility(View.VISIBLE);
            holder.tvNotes.setText("Notes: " + order.getNotes());
        } else {
            holder.tvNotes.setVisibility(View.GONE);
        }
        
        // Add order time
        if (order.getOrderTime() != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault());
            String orderTime = sdf.format(order.getOrderTime().toDate());
            holder.tvOrderTime.setText("Ordered: " + orderTime);
        } else {
            holder.tvOrderTime.setVisibility(View.GONE);
        }
        
        // Set click listener
        holder.itemView.setOnClickListener(v -> {
            if (onOrderClickListener != null) {
                onOrderClickListener.onOrderClicked(order);
            }
        });
    }

    @Override
    public int getItemCount() {
        return ordersList.size();
    }
    
    private void setupOrderItems(RecyclerView recyclerView, List<Map<String, Object>> items) {
        OrderItemsAdapter adapter = new OrderItemsAdapter(context, items);
        recyclerView.setLayoutManager(new LinearLayoutManager(context));
        recyclerView.setAdapter(adapter);
    }
    
    static class OrderViewHolder extends RecyclerView.ViewHolder {
        TextView tvOrderId, tvStatus, tvLocation, tvTotal, tvWaiter, tvNotes, tvOrderTime;
        RecyclerView rvOrderItems;
        LinearLayout layoutActions;
        
        public OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvOrderId = itemView.findViewById(R.id.tvOrderId);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvLocation = itemView.findViewById(R.id.tvLocation);
            rvOrderItems = itemView.findViewById(R.id.rvOrderItems);
            tvTotal = itemView.findViewById(R.id.tvTotal);
            tvWaiter = itemView.findViewById(R.id.tvWaiter);
            tvNotes = itemView.findViewById(R.id.tvNotes);
            tvOrderTime = itemView.findViewById(R.id.tvOrderTime);
            layoutActions = itemView.findViewById(R.id.layoutActions);
        }
    }
    
    // Adapter for the order items RecyclerView
    private static class OrderItemsAdapter extends RecyclerView.Adapter<OrderItemsAdapter.ItemViewHolder> {
        private final Context context;
        private final List<Map<String, Object>> items;
        
        public OrderItemsAdapter(Context context, List<Map<String, Object>> items) {
            this.context = context;
            this.items = items;
        }

        @NonNull
        @Override
        public ItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_order_food, parent, false);
            return new ItemViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ItemViewHolder holder, int position) {
            Map<String, Object> item = items.get(position);
            
            // Set item name and quantity
            String itemName = (String) item.get("name");
            
            // Safely handle quantity with null check and type conversion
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
            
            holder.tvItemName.setText(String.format(Locale.getDefault(), "%s x%d", itemName, quantity));
            
            // Safely handle price with null check and type conversion
            double price = 0.0;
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
                        price = 0.0;
                    }
                } else if (priceObj instanceof Number) {
                    price = ((Number) priceObj).doubleValue();
                }
            }
            
            holder.tvItemPrice.setText(String.format(Locale.getDefault(), "₹%.2f", price));
            
            // Calculate subtotal or use existing value if present
            double subtotal = price * quantity;
            Object subtotalObj = item.get("subtotal");
            if (subtotalObj != null) {
                if (subtotalObj instanceof Double) {
                    subtotal = (Double) subtotalObj;
                } else if (subtotalObj instanceof Long) {
                    subtotal = ((Long) subtotalObj).doubleValue();
                } else if (subtotalObj instanceof Integer) {
                    subtotal = ((Integer) subtotalObj).doubleValue();
                } else if (subtotalObj instanceof String) {
                    try {
                        subtotal = Double.parseDouble((String) subtotalObj);
                    } catch (NumberFormatException e) {
                        // Use calculated subtotal
                    }
                } else if (subtotalObj instanceof Number) {
                    subtotal = ((Number) subtotalObj).doubleValue();
                }
            }
            
            holder.tvItemSubtotal.setText(String.format(Locale.getDefault(), "₹%.2f", subtotal));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
        
        static class ItemViewHolder extends RecyclerView.ViewHolder {
            TextView tvItemName, tvItemPrice, tvItemSubtotal;
            
            public ItemViewHolder(@NonNull View itemView) {
                super(itemView);
                tvItemName = itemView.findViewById(R.id.tvItemName);
                tvItemPrice = itemView.findViewById(R.id.tvItemPrice);
                tvItemSubtotal = itemView.findViewById(R.id.tvItemSubtotal);
            }
        }
    }
} 