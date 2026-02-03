package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;

import java.util.List;
import java.util.Map;

/**
 * Adapter for displaying order items in a RecyclerView without editing capabilities.
 * Used in the ModifyOrderDialog to show existing order items.
 */
public class OrderItemAdapter extends RecyclerView.Adapter<OrderItemAdapter.ViewHolder> {
    private final Context context;
    private final List<Map<String, Object>> items;

    public OrderItemAdapter(Context context, List<Map<String, Object>> items) {
        this.context = context;
        this.items = items;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_order_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Map<String, Object> item = items.get(position);
        
        // Set item name
        holder.tvItemName.setText((String) item.get("name"));
        
        // Safely extract quantity with type checking
        int quantity = 1; // Default value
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
                    // Use default value
                }
            } else if (quantityObj instanceof Number) {
                quantity = ((Number) quantityObj).intValue();
            }
        }
        
        // Ensure quantity is at least 1
        if (quantity < 1) quantity = 1;
        
        // Set quantity
        holder.tvQuantity.setText(String.valueOf(quantity) + "x");
        
        // Set item price
        double price = Double.parseDouble(item.get("price").toString());
        holder.tvPrice.setText(String.format("$%.2f", price));
        
        // Set item subtotal
        double subtotal;
        if (item.containsKey("subtotal")) {
            subtotal = Double.parseDouble(item.get("subtotal").toString());
        } else {
            subtotal = price * quantity;
        }
        holder.tvSubtotal.setText(String.format("$%.2f", subtotal));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvItemName;
        TextView tvQuantity;
        TextView tvPrice;
        TextView tvSubtotal;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvItemName = itemView.findViewById(R.id.tvItemName);
            tvQuantity = itemView.findViewById(R.id.tvQuantity);
            tvPrice = itemView.findViewById(R.id.tvPrice);
            tvSubtotal = itemView.findViewById(R.id.tvSubtotal);
        }
    }
} 