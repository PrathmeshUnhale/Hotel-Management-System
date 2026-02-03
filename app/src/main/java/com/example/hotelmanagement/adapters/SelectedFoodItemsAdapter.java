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
import com.example.hotelmanagement.models.FoodItem;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SelectedFoodItemsAdapter extends RecyclerView.Adapter<SelectedFoodItemsAdapter.SelectedItemViewHolder> {

    private final Context context;
    private final List<FoodItem> selectedItems;
    private final Map<FoodItem, Integer> itemQuantities;
    private final NumberFormat currencyFormat;
    private OnSelectionUpdateListener selectionUpdateListener;

    public interface OnSelectionUpdateListener {
        void onQuantityChanged(double newTotalAmount);
        void onItemRemoved(double newTotalAmount);
    }

    public SelectedFoodItemsAdapter(Context context) {
        this.context = context;
        this.selectedItems = new ArrayList<>();
        this.itemQuantities = new HashMap<>();
        this.currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
    }

    public void setOnSelectionUpdateListener(OnSelectionUpdateListener listener) {
        this.selectionUpdateListener = listener;
    }

    @NonNull
    @Override
    public SelectedItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_selected_food, parent, false);
        return new SelectedItemViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SelectedItemViewHolder holder, int position) {
        FoodItem item = selectedItems.get(position);
        int quantity = itemQuantities.containsKey(item) ? itemQuantities.get(item) : 1;
        double unitPrice = item.getPrice();
        double subtotal = unitPrice * quantity;

        // Set item details
        holder.tvSelectedItemName.setText(item.getName());
        holder.tvSelectedItemPrice.setText("Unit Price: " + currencyFormat.format(unitPrice));
        holder.tvSelectedItemQuantity.setText("x" + quantity);
        holder.tvSelectedItemSubtotal.setText(currencyFormat.format(subtotal));
        holder.tvSelectedQuantityValue.setText(String.valueOf(quantity));

        // Set click listeners for quantity controls
        holder.btnIncreaseSelectedQuantity.setOnClickListener(v -> {
            int newQuantity = quantity + 1;
            itemQuantities.put(item, newQuantity);
            notifyItemChanged(position);
            updateTotalAmount();
        });

        holder.btnDecreaseSelectedQuantity.setOnClickListener(v -> {
            if (quantity > 1) {
                int newQuantity = quantity - 1;
                itemQuantities.put(item, newQuantity);
                notifyItemChanged(position);
                updateTotalAmount();
            }
        });

        // Set click listener for remove button
        holder.btnRemoveSelectedItem.setOnClickListener(v -> {
            int itemPosition = selectedItems.indexOf(item);
            if (itemPosition != -1) {
                itemQuantities.remove(item);
                selectedItems.remove(itemPosition);
                notifyItemRemoved(itemPosition);
                
                if (selectionUpdateListener != null) {
                    selectionUpdateListener.onItemRemoved(calculateTotalAmount());
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return selectedItems.size();
    }

    private void updateTotalAmount() {
        if (selectionUpdateListener != null) {
            selectionUpdateListener.onQuantityChanged(calculateTotalAmount());
        }
    }

    private double calculateTotalAmount() {
        double total = 0.0;
        for (FoodItem item : selectedItems) {
            int quantity = itemQuantities.containsKey(item) ? itemQuantities.get(item) : 1;
            total += (item.getPrice() * quantity);
        }
        return total;
    }

    public void updateItems(List<FoodItem> items, Map<FoodItem, Integer> quantities) {
        selectedItems.clear();
        itemQuantities.clear();
        
        if (items != null) {
            selectedItems.addAll(items);
        }
        
        if (quantities != null) {
            itemQuantities.putAll(quantities);
        }
        
        notifyDataSetChanged();
        updateTotalAmount();
    }

    public void addItem(FoodItem item, int quantity) {
        if (!selectedItems.contains(item)) {
            selectedItems.add(item);
            itemQuantities.put(item, quantity);
            notifyItemInserted(selectedItems.size() - 1);
            updateTotalAmount();
        } else {
            // If item already exists, update its quantity
            int existingQuantity = itemQuantities.get(item);
            itemQuantities.put(item, existingQuantity + quantity);
            int position = selectedItems.indexOf(item);
            notifyItemChanged(position);
            updateTotalAmount();
        }
    }

    public List<FoodItem> getSelectedItems() {
        return new ArrayList<>(selectedItems);
    }

    public Map<FoodItem, Integer> getItemQuantities() {
        return new HashMap<>(itemQuantities);
    }

    public static class SelectedItemViewHolder extends RecyclerView.ViewHolder {
        TextView tvSelectedItemName, tvSelectedItemPrice, tvSelectedItemQuantity,
                tvSelectedItemSubtotal, tvSelectedQuantityValue;
        ImageButton btnRemoveSelectedItem, btnIncreaseSelectedQuantity, btnDecreaseSelectedQuantity;

        public SelectedItemViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSelectedItemName = itemView.findViewById(R.id.tvSelectedItemName);
            tvSelectedItemPrice = itemView.findViewById(R.id.tvSelectedItemPrice);
            tvSelectedItemQuantity = itemView.findViewById(R.id.tvSelectedItemQuantity);
            tvSelectedItemSubtotal = itemView.findViewById(R.id.tvSelectedItemSubtotal);
            tvSelectedQuantityValue = itemView.findViewById(R.id.tvSelectedQuantityValue);
            btnRemoveSelectedItem = itemView.findViewById(R.id.btnRemoveSelectedItem);
            btnIncreaseSelectedQuantity = itemView.findViewById(R.id.btnIncreaseSelectedQuantity);
            btnDecreaseSelectedQuantity = itemView.findViewById(R.id.btnDecreaseSelectedQuantity);
        }
    }
} 