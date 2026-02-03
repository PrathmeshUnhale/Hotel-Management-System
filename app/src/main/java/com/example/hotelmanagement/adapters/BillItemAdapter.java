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

/**
 * Adapter for displaying bill items in a print/share invoice
 */
public class BillItemAdapter extends RecyclerView.Adapter<BillItemAdapter.BillItemViewHolder> {
    private Context context;
    private List<Map<String, Object>> items;
    private NumberFormat currencyFormat;
    
    public BillItemAdapter(Context context, List<Map<String, Object>> items) {
        this.context = context;
        this.items = items;
        this.currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
    }
    
    public BillItemAdapter(List<Map<String, Object>> items) {
        this.items = items;
        this.currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
    }
    
    @NonNull
    @Override
    public BillItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (context == null) {
            context = parent.getContext();
        }
        View view = LayoutInflater.from(context).inflate(R.layout.item_bill_print, parent, false);
        return new BillItemViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull BillItemViewHolder holder, int position) {
        Map<String, Object> item = items.get(position);
        
        try {
            String itemName = (String) item.get("name");
            // Use a safer method to get quantity that handles different types
            int quantity = getIntValue(item.get("quantity"));
            double price = getDoubleValue(item.get("price"));
            double totalPrice = price * quantity;
            
            holder.tvItemName.setText(itemName);
            holder.tvItemQuantity.setText(String.valueOf(quantity));
            holder.tvItemPrice.setText(currencyFormat.format(price));
            holder.tvItemTotal.setText(currencyFormat.format(totalPrice));
        } catch (Exception e) {
            // Handle any parsing errors to prevent crashes
            holder.tvItemName.setText("Error parsing item");
            holder.tvItemQuantity.setText("0");
            holder.tvItemPrice.setText(currencyFormat.format(0));
            holder.tvItemTotal.setText(currencyFormat.format(0));
        }
    }
    
    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }
    
    /**
     * ViewHolder for bill items
     */
    static class BillItemViewHolder extends RecyclerView.ViewHolder {
        final TextView tvItemName;
        final TextView tvItemQuantity;
        final TextView tvItemPrice;
        final TextView tvItemTotal;
        
        public BillItemViewHolder(@NonNull View itemView) {
            super(itemView);
            tvItemName = itemView.findViewById(R.id.tvItemName);
            tvItemQuantity = itemView.findViewById(R.id.tvItemQuantity);
            tvItemPrice = itemView.findViewById(R.id.tvItemPrice);
            tvItemTotal = itemView.findViewById(R.id.tvItemTotal);
        }
    }

    private int getIntValue(Object quantity) {
        if (quantity instanceof Number) {
            return ((Number) quantity).intValue();
        } else if (quantity instanceof String) {
            return Integer.parseInt((String) quantity);
        } else {
            throw new IllegalArgumentException("Invalid quantity format");
        }
    }

    private double getDoubleValue(Object price) {
        if (price instanceof Number) {
            return ((Number) price).doubleValue();
        } else if (price instanceof String) {
            return Double.parseDouble((String) price);
        } else {
            throw new IllegalArgumentException("Invalid price format");
        }
    }
} 