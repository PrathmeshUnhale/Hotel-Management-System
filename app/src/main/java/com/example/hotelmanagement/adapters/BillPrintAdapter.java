package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.util.Log;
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

public class BillPrintAdapter extends RecyclerView.Adapter<BillPrintAdapter.BillItemViewHolder> {
    private static final String TAG = "BillPrintAdapter";
    
    private Context context;
    private List<Map<String, Object>> items;

    public BillPrintAdapter(Context context, List<Map<String, Object>> items) {
        this.context = context;
        this.items = items;
        
        // Log initialized items
        Log.d(TAG, "Adapter initialized with " + (items != null ? items.size() : 0) + " items");
    }

    @NonNull
    @Override
    public BillItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_bill_print, parent, false);
        return new BillItemViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BillItemViewHolder holder, int position) {
        if (items == null) {
            Log.e(TAG, "Items list is null in onBindViewHolder");
            displayErrorState(holder);
            return;
        }
        
        Map<String, Object> item = items.get(position);
        if (item == null) {
            Log.e(TAG, "Item at position " + position + " is null");
            displayErrorState(holder);
            return;
        }
        
        try {
            String itemName = item.containsKey("name") ? (String) item.get("name") : "Unknown Item";
            int quantity = getIntValue(item.get("quantity"));
            double price = getDoubleValue(item.get("price"));
            double totalPrice = price * quantity;
            
            // Log item details for debugging
            Log.d(TAG, "Binding item[" + position + "]: " + itemName + 
                  ", qty: " + quantity + ", price: " + price);
            
            holder.tvItemName.setText(itemName);
            holder.tvItemQuantity.setText(String.valueOf(quantity));
            holder.tvItemPrice.setText(CurrencyUtils.formatToRupees(price));
            holder.tvItemTotal.setText(CurrencyUtils.formatToRupees(totalPrice));
        } catch (Exception e) {
            // Log the exception and display error state
            Log.e(TAG, "Error binding item at position " + position + ": " + e.getMessage(), e);
            displayErrorState(holder);
        }
    }

    /**
     * Display error state in the view holder
     */
    private void displayErrorState(BillItemViewHolder holder) {
        holder.tvItemName.setText("Error displaying item");
        holder.tvItemQuantity.setText("0");
        holder.tvItemPrice.setText(CurrencyUtils.formatToRupees(0));
        holder.tvItemTotal.setText(CurrencyUtils.formatToRupees(0));
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }
    
    // Helper method to safely convert quantity to int
    private int getIntValue(Object value) {
        if (value == null) {
            Log.w(TAG, "Null value found when converting to int");
            return 0;
        }
        
        if (value instanceof Integer) {
            return (Integer) value;
        } else if (value instanceof Long) {
            return ((Long) value).intValue();
        } else if (value instanceof Double) {
            return ((Double) value).intValue();
        } else if (value instanceof String) {
            try {
                return Integer.parseInt((String) value);
            } catch (NumberFormatException e) {
                Log.w(TAG, "Failed to parse '" + value + "' as int: " + e.getMessage());
                return 0;
            }
        }
        
        Log.w(TAG, "Unsupported value type for int conversion: " + value.getClass().getName());
        return 0;
    }
    
    // Helper method to handle different number formats
    private double getDoubleValue(Object value) {
        if (value == null) {
            Log.w(TAG, "Null value found when converting to double");
            return 0.0;
        }
        
        if (value instanceof Double) {
            return (Double) value;
        } else if (value instanceof Long) {
            return ((Long) value).doubleValue();
        } else if (value instanceof Integer) {
            return ((Integer) value).doubleValue();
        } else if (value instanceof String) {
            try {
                return Double.parseDouble((String) value);
            } catch (NumberFormatException e) {
                Log.w(TAG, "Failed to parse '" + value + "' as double: " + e.getMessage());
                return 0.0;
            }
        }
        
        Log.w(TAG, "Unsupported value type for double conversion: " + value.getClass().getName());
        return 0.0;
    }

    static class BillItemViewHolder extends RecyclerView.ViewHolder {
        TextView tvItemName, tvItemQuantity, tvItemPrice, tvItemTotal;

        public BillItemViewHolder(@NonNull View itemView) {
            super(itemView);
            tvItemName = itemView.findViewById(R.id.tvItemName);
            tvItemQuantity = itemView.findViewById(R.id.tvItemQuantity);
            tvItemPrice = itemView.findViewById(R.id.tvItemPrice);
            tvItemTotal = itemView.findViewById(R.id.tvItemTotal);
        }
    }
} 