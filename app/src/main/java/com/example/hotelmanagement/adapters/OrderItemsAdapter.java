package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class OrderItemsAdapter extends RecyclerView.Adapter<OrderItemsAdapter.ItemViewHolder> {
    
    private static final String TAG = "OrderItemsAdapter";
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
        
        // Extract item name
        String name = (String) item.get("name");
        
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
        
        // Set data to views
        holder.tvItemName.setText(name);
        holder.tvItemQuantity.setText("x" + quantity);
        holder.tvItemPrice.setText(currencyFormat.format(price * quantity));
    }
    
    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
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