package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.utils.LanguageHelper;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class OrderDisplayAdapter extends RecyclerView.Adapter<OrderDisplayAdapter.ViewHolder> {
    private final Context context;
    private final List<Map<String, Object>> orderItems;
    private final TextView totalTextView;
    private double totalAmount = 0.0;

    public OrderDisplayAdapter(Context context, List<Map<String, Object>> orderItems, TextView totalTextView) {
        this.context = context;
        this.orderItems = orderItems;
        this.totalTextView = totalTextView;
        calculateTotalAmount();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_order_display, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Map<String, Object> item = orderItems.get(position);
        String name = (String) item.get("name");
        long quantity = (long) item.get("quantity");
        double price = (double) item.get("price");
        double itemTotal = quantity * price;

        holder.itemNameTextView.setText(name);
        holder.quantityTextView.setText(String.valueOf(quantity));
        
        // Format price according to current locale
        String currentLanguage = LanguageHelper.getLanguageCode(context);
        switch (currentLanguage) {
            case LanguageHelper.LANGUAGE_SPANISH:
                holder.priceTextView.setText(String.format(new Locale("es", "ES"), "%.2f €", price));
                holder.totalTextView.setText(String.format(new Locale("es", "ES"), "%.2f €", itemTotal));
                break;
            case LanguageHelper.LANGUAGE_FRENCH:
                holder.priceTextView.setText(String.format(new Locale("fr", "FR"), "%.2f €", price));
                holder.totalTextView.setText(String.format(new Locale("fr", "FR"), "%.2f €", itemTotal));
                break;
            case LanguageHelper.LANGUAGE_MARATHI:
            case LanguageHelper.LANGUAGE_HINDI:
                holder.priceTextView.setText(String.format(new Locale("hi", "IN"), "₹%.2f", price * 83)); // Approximate USD to INR conversion
                holder.totalTextView.setText(String.format(new Locale("hi", "IN"), "₹%.2f", itemTotal * 83));
                break;
            case LanguageHelper.LANGUAGE_ENGLISH:
            case LanguageHelper.LANGUAGE_SYSTEM:
            default:
                holder.priceTextView.setText(String.format(Locale.US, "$%.2f", price));
                holder.totalTextView.setText(String.format(Locale.US, "$%.2f", itemTotal));
                break;
        }
    }

    @Override
    public int getItemCount() {
        return orderItems.size();
    }

    private void calculateTotalAmount() {
        totalAmount = 0;
        for (Map<String, Object> item : orderItems) {
            long quantity = (long) item.get("quantity");
            double price = (double) item.get("price");
            totalAmount += quantity * price;
        }
    }

    public void updateTotalAmount() {
        if (totalTextView != null) {
            // Format total according to current locale
            String currentLanguage = LanguageHelper.getLanguageCode(context);
            switch (currentLanguage) {
                case LanguageHelper.LANGUAGE_SPANISH:
                    totalTextView.setText(String.format(new Locale("es", "ES"), 
                        "%s: %.2f €", context.getString(R.string.total), totalAmount));
                    break;
                case LanguageHelper.LANGUAGE_FRENCH:
                    totalTextView.setText(String.format(new Locale("fr", "FR"), 
                        "%s: %.2f €", context.getString(R.string.total), totalAmount));
                    break;
                case LanguageHelper.LANGUAGE_MARATHI:
                case LanguageHelper.LANGUAGE_HINDI:
                    totalTextView.setText(String.format(new Locale("hi", "IN"), 
                        "%s: ₹%.2f", context.getString(R.string.total), totalAmount * 83)); // Approximate USD to INR
                    break;
                case LanguageHelper.LANGUAGE_ENGLISH:
                case LanguageHelper.LANGUAGE_SYSTEM:
                default:
                    totalTextView.setText(String.format(Locale.US, 
                        "%s: $%.2f", context.getString(R.string.total), totalAmount));
                    break;
            }
        }
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView itemNameTextView;
        TextView quantityTextView;
        TextView priceTextView;
        TextView totalTextView;

        ViewHolder(View itemView) {
            super(itemView);
            itemNameTextView = itemView.findViewById(R.id.itemNameTextView);
            quantityTextView = itemView.findViewById(R.id.quantityTextView);
            priceTextView = itemView.findViewById(R.id.priceTextView);
            totalTextView = itemView.findViewById(R.id.totalTextView);
        }
    }
} 