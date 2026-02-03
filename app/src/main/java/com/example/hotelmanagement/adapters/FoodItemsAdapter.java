package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.FoodItem;
import com.example.hotelmanagement.models.LocalizedMenuItem;
import com.google.android.material.chip.Chip;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class FoodItemsAdapter extends RecyclerView.Adapter<FoodItemsAdapter.ViewHolder> {

    private final Context context;
    private final List<FoodItem> foodItems;
    private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(Locale.US);
    private OnItemClickListener onItemClickListener;
    private OnDeleteClickListener onDeleteClickListener;
    private static final String TAG = "FoodItemsAdapter";

    public FoodItemsAdapter(Context context, List<FoodItem> foodItems) {
        this.context = context;
        this.foodItems = foodItems;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_food_manage, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        FoodItem foodItem = foodItems.get(position);
        
        // Set basic info with localization support
        if (foodItem instanceof LocalizedMenuItem) {
            LocalizedMenuItem localizedItem = (LocalizedMenuItem) foodItem;
            holder.tvName.setText(localizedItem.getLocalizedName(context));
            holder.tvDescription.setText(localizedItem.getLocalizedDescription(context));
            holder.tvCategory.setText(localizedItem.getLocalizedCategory(context));
        } else {
            holder.tvName.setText(foodItem.getName());
            holder.tvDescription.setText(foodItem.getDescription());
            holder.tvCategory.setText(foodItem.getCategory());
        }
        
        holder.tvPrice.setText(currencyFormat.format(foodItem.getPrice()));
        
        // Set availability chip
        if (foodItem.isAvailable()) {
            holder.chipAvailability.setText(R.string.available);
            holder.chipAvailability.setChipBackgroundColorResource(R.color.colorSuccess);
        } else {
            holder.chipAvailability.setText(R.string.unavailable);
            holder.chipAvailability.setChipBackgroundColorResource(R.color.colorError);
        }
        
        // Set category color indicator
        if (holder.categoryColorIndicator != null) {
            setCategoryColor(holder.categoryColorIndicator, foodItem.getCategory());
        }
        
        // Set click listeners
        holder.itemView.setOnClickListener(v -> {
            if (onItemClickListener != null) {
                Log.d(TAG, "Item clicked: " + foodItem.getName());
                onItemClickListener.onItemClick(foodItem);
            } else {
                Log.e(TAG, "onItemClickListener is null!");
            }
        });
        
        // Set delete container click listener
        View.OnClickListener deleteListener = v -> {
            if (onDeleteClickListener != null) {
                Log.d(TAG, "Delete button clicked for: " + foodItem.getName());
                onDeleteClickListener.onDeleteClick(foodItem);
            } else {
                Log.e(TAG, "onDeleteClickListener is null!");
            }
        };
        
        holder.btnDelete.setOnClickListener(deleteListener);
        
        // Also set click listener on the delete container
        if (holder.deleteContainer != null) {
            holder.deleteContainer.setOnClickListener(deleteListener);
        }
    }

    @Override
    public int getItemCount() {
        return foodItems.size();
    }
    
    public void updateData(List<FoodItem> newItems) {
        this.foodItems.clear();
        this.foodItems.addAll(newItems);
        notifyDataSetChanged();
        Log.d(TAG, "Data updated with " + newItems.size() + " items");
    }
    
    public void setOnItemClickListener(OnItemClickListener listener) {
        this.onItemClickListener = listener;
        Log.d(TAG, "Item click listener set: " + (listener != null));
    }
    
    public void setOnDeleteClickListener(OnDeleteClickListener listener) {
        this.onDeleteClickListener = listener;
        Log.d(TAG, "Delete click listener set: " + (listener != null));
    }
    
    public interface OnItemClickListener {
        void onItemClick(FoodItem item);
    }
    
    public interface OnDeleteClickListener {
        void onDeleteClick(FoodItem item);
    }
    
    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivFood;
        TextView tvName, tvPrice, tvDescription, tvCategory;
        ImageButton btnDelete;
        Chip chipAvailability;
        View deleteContainer;
        View categoryColorIndicator;
        
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivFood = itemView.findViewById(R.id.ivFoodImage);
            tvName = itemView.findViewById(R.id.tvFoodName);
            tvPrice = itemView.findViewById(R.id.tvFoodPrice);
            tvDescription = itemView.findViewById(R.id.tvFoodDescription);
            tvCategory = itemView.findViewById(R.id.tvFoodCategory);
            btnDelete = itemView.findViewById(R.id.btnDelete);
            deleteContainer = itemView.findViewById(R.id.deleteContainer);
            chipAvailability = itemView.findViewById(R.id.chipAvailability);
            categoryColorIndicator = itemView.findViewById(R.id.categoryColorIndicator);
        }
    }
    
    /**
     * Set color for category color indicator based on food category
     */
    private void setCategoryColor(View categoryIndicator, String category) {
        if (categoryIndicator == null) return;
        
        int color;
        switch (category.toLowerCase()) {
            case "breakfast":
                color = android.graphics.Color.parseColor("#FFA726"); // Orange
                break;
            case "starter":
                color = android.graphics.Color.parseColor("#42A5F5"); // Blue
                break;
            case "main course":
                color = android.graphics.Color.parseColor("#EF5350"); // Red
                break;
            case "breads":
                color = android.graphics.Color.parseColor("#9CCC65"); // Green
                break;
            case "dessert":
                color = android.graphics.Color.parseColor("#EC407A"); // Pink
                break;
            case "drinks":
                color = android.graphics.Color.parseColor("#5C6BC0"); // Indigo
                break;
            case "snacks":
                color = android.graphics.Color.parseColor("#26A69A"); // Teal
                break;
            default:
                color = android.graphics.Color.parseColor("#78909C"); // Blue Grey
                break;
        }
        
        categoryIndicator.setBackgroundColor(color);
        
        // Also update the category tag background with the same color
        try {
            android.graphics.drawable.GradientDrawable tagBackground = 
                    new android.graphics.drawable.GradientDrawable();
            tagBackground.setCornerRadius(12 * categoryIndicator.getContext().getResources().getDisplayMetrics().density);
            tagBackground.setColor(color);
            
            // Set the background for the category tag
            android.widget.TextView tvCategory = ((ViewGroup) categoryIndicator.getParent().getParent())
                    .findViewById(R.id.tvFoodCategory);
            if (tvCategory != null) {
                tvCategory.setBackground(tagBackground);
            }
        } catch (Exception e) {
            // Fallback to default if something goes wrong
            Log.e("FoodItemsAdapter", "Error setting tag background: " + e.getMessage());
        }
    }
} 