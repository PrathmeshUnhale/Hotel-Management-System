package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.utils.CurrencyUtils;

import java.util.List;
import java.util.Map;

/**
 * Adapter for displaying order items in the bill receipt
 */
public class BillItemsAdapter extends RecyclerView.Adapter<BillItemsAdapter.ItemViewHolder> {
    
    private Context context;
    private List<Map<String, Object>> items;
    
    public BillItemsAdapter(Context context, List<Map<String, Object>> items) {
        this.context = context;
        this.items = items;
    }
    
    @NonNull
    @Override
    public ItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_bill_item, parent, false);
        return new ItemViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull ItemViewHolder holder, int position) {
        Map<String, Object> item = items.get(position);
        
        // Get item details
        String name = item.containsKey("name") ? (String) item.get("name") : "Unknown Item";
        double price = 0;
        int quantity = 0;
        
        // Extract price and quantity with type safety
        if (item.containsKey("price")) {
            Object priceObj = item.get("price");
            if (priceObj instanceof Number) {
                price = ((Number) priceObj).doubleValue();
            } else if (priceObj instanceof String) {
                try {
                    price = Double.parseDouble((String) priceObj);
                } catch (NumberFormatException e) {
                    // Keep default 0
                }
            }
        }
        
        if (item.containsKey("quantity")) {
            Object quantityObj = item.get("quantity");
            if (quantityObj instanceof Number) {
                quantity = ((Number) quantityObj).intValue();
            } else if (quantityObj instanceof String) {
                try {
                    quantity = Integer.parseInt((String) quantityObj);
                } catch (NumberFormatException e) {
                    // Keep default 0
                }
            }
        }
        
        // Calculate total
        double total = price * quantity;
        
        // Set item details
        holder.tvItemName.setText(name);
        holder.tvItemPrice.setText(CurrencyUtils.formatToRupees(price));
        holder.tvItemQuantity.setText(String.valueOf(quantity));
        holder.tvItemTotal.setText(CurrencyUtils.formatToRupees(total));
    }
    
    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }
    
    public static class ItemViewHolder extends RecyclerView.ViewHolder {
        TextView tvItemName, tvItemPrice, tvItemQuantity, tvItemTotal;
        
        public ItemViewHolder(@NonNull View itemView) {
            super(itemView);
            tvItemName = itemView.findViewById(R.id.tvItemName);
            tvItemPrice = itemView.findViewById(R.id.tvItemPrice);
            tvItemQuantity = itemView.findViewById(R.id.tvItemQuantity);
            tvItemTotal = itemView.findViewById(R.id.tvItemTotal);
        }
    }
} 