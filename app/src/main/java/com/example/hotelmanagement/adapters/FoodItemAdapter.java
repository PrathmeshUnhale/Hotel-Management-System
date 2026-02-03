package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.ImageButton;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.FoodItemModel;
import com.example.hotelmanagement.models.LocalizedMenuItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FoodItemAdapter extends RecyclerView.Adapter<FoodItemAdapter.FoodItemViewHolder> {
    private final Context context;
    private final List<FoodItemModel> foodItems;
    private final boolean[] selectedItems;
    private final int[] quantities;

    public FoodItemAdapter(Context context, List<FoodItemModel> foodItems) {
        this.context = context;
        this.foodItems = foodItems;
        this.selectedItems = new boolean[foodItems.size()];
        this.quantities = new int[foodItems.size()];
        
        // Initialize all quantities to 1
        for (int i = 0; i < quantities.length; i++) {
            quantities[i] = 1;
        }
    }

    @NonNull
    @Override
    public FoodItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_food_selection, parent, false);
        return new FoodItemViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FoodItemViewHolder holder, int position) {
        FoodItemModel foodItem = foodItems.get(position);

        // Set name and description (handle localization if possible)
        holder.tvName.setText(foodItem.getName());
        holder.tvDescription.setText(foodItem.getDescription());
            
        // Set category
        if (foodItem.getCategory() != null && !foodItem.getCategory().isEmpty()) {
            holder.tvCategory.setText(foodItem.getCategory());
            holder.tvCategory.setVisibility(View.VISIBLE);
        } else {
            holder.tvCategory.setVisibility(View.GONE);
        }
        
        holder.tvPrice.setText(String.format("$%.2f", foodItem.getPrice()));
        
        // Load image if available
        if (foodItem.getImageUrl() != null && !foodItem.getImageUrl().isEmpty()) {
            Glide.with(context)
                    .load(foodItem.getImageUrl())
                    .placeholder(R.drawable.placeholder_food)
                    .error(R.drawable.placeholder_food)
                    .into(holder.ivFood);
            holder.ivFood.setVisibility(View.VISIBLE);
        } else {
            holder.ivFood.setVisibility(View.GONE);
        }
        
        // Set checkbox state
        holder.cbSelect.setChecked(selectedItems[position]);
        
        // Show/hide quantity controls based on selection
        holder.quantityLayout.setVisibility(selectedItems[position] ? View.VISIBLE : View.GONE);
        
        // Set quantity value
        holder.tvQuantity.setText(String.valueOf(quantities[position]));
        
        // Set up quantity buttons
        holder.btnDecrease.setOnClickListener(v -> {
            if (quantities[position] > 1) {
                quantities[position]--;
                holder.tvQuantity.setText(String.valueOf(quantities[position]));
            }
        });
        
        holder.btnIncrease.setOnClickListener(v -> {
            if (quantities[position] < 50) {
                quantities[position]++;
                holder.tvQuantity.setText(String.valueOf(quantities[position]));
            }
        });
        
        // Handle checkbox clicks
        holder.cbSelect.setOnClickListener(v -> {
            boolean isChecked = holder.cbSelect.isChecked();
            selectedItems[position] = isChecked;
            holder.quantityLayout.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            notifyItemChanged(position);
        });
        
        // Make the entire item clickable to toggle selection
        holder.itemView.setOnClickListener(v -> {
            holder.cbSelect.setChecked(!holder.cbSelect.isChecked());
            selectedItems[position] = holder.cbSelect.isChecked();
            holder.quantityLayout.setVisibility(selectedItems[position] ? View.VISIBLE : View.GONE);
            notifyItemChanged(position);
        });
    }

    @Override
    public int getItemCount() {
        return foodItems.size();
    }
    
    // Get list of selected items with their quantities
    public List<Map<String, Integer>> getSelectedItems() {
        List<Map<String, Integer>> result = new ArrayList<>();
        
        for (int i = 0; i < selectedItems.length; i++) {
            if (selectedItems[i]) {
                Map<String, Integer> item = new HashMap<>();
                item.put("position", i);
                item.put("quantity", quantities[i]);
                result.add(item);
            }
        }
        
        return result;
    }
    
    // Set an item as selected with a specific quantity
    public void setItemSelected(int position, boolean selected, int quantity) {
        if (position >= 0 && position < selectedItems.length) {
            selectedItems[position] = selected;
            quantities[position] = Math.max(1, quantity); // Ensure minimum quantity of 1
            notifyItemChanged(position);
        }
    }

    static class FoodItemViewHolder extends RecyclerView.ViewHolder {
        CheckBox cbSelect;
        TextView tvName;
        TextView tvPrice;
        TextView tvDescription;
        TextView tvCategory;
        ImageView ivFood;
        View quantityLayout;
        ImageButton btnDecrease;
        ImageButton btnIncrease;
        TextView tvQuantity;

        FoodItemViewHolder(@NonNull View itemView) {
            super(itemView);
            cbSelect = itemView.findViewById(R.id.cbSelect);
            tvName = itemView.findViewById(R.id.tvName);
            tvPrice = itemView.findViewById(R.id.tvPrice);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            ivFood = itemView.findViewById(R.id.ivFood);
            quantityLayout = itemView.findViewById(R.id.quantityLayout);
            btnDecrease = itemView.findViewById(R.id.btnDecrease);
            btnIncrease = itemView.findViewById(R.id.btnIncrease);
            tvQuantity = itemView.findViewById(R.id.tvQuantity);
        }
    }
} 