package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.RequestOptions;
import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.FoodItem;
import com.example.hotelmanagement.models.LocalizedMenuItem;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A read-only adapter for displaying food items without edit/delete functionality
 */
public class ReadOnlyFoodAdapter extends RecyclerView.Adapter<ReadOnlyFoodAdapter.FoodViewHolder> {

    private final Context context;
    private List<FoodItem> foodItems;
    private final OnFoodItemClickListener listener;
    private final NumberFormat currencyFormat;

    public interface OnFoodItemClickListener {
        void onItemClick(FoodItem foodItem);
    }

    public ReadOnlyFoodAdapter(Context context, List<FoodItem> foodItems, OnFoodItemClickListener listener) {
        this.context = context;
        this.foodItems = foodItems;
        this.listener = listener;
        
        // Format currency as Indian Rupees
        this.currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        this.currencyFormat.setMaximumFractionDigits(0); // No decimal places for rupees
    }

    public void updateData(List<FoodItem> newFoodItems) {
        try {
            if (newFoodItems == null) {
                this.foodItems = new ArrayList<>();
            } else {
                System.out.println("ReadOnlyFoodAdapter: Updating with " + newFoodItems.size() + " items");
                
                // Reset language cache for all localized items
                for (FoodItem item : newFoodItems) {
                    if (item instanceof LocalizedMenuItem) {
                        ((LocalizedMenuItem) item).resetLanguageCache();
                        System.out.println("Reset language cache for item: " + item.getName());
                    } else {
                        // Convert regular FoodItem to LocalizedMenuItem for better language support
                        try {
                            LocalizedMenuItem localizedItem = new LocalizedMenuItem(
                                item.getId(),
                                item.getName(),
                                item.getPrice(),
                                item.getCategory(),
                                item.getImageUrl(),
                                item.isAvailable(),
                                item.getDescription()
                            );
                            // Replace in the original list
                            int index = newFoodItems.indexOf(item);
                            if (index >= 0) {
                                newFoodItems.set(index, localizedItem);
                                System.out.println("Converted regular item to localized: " + item.getName());
                            }
                        } catch (Exception e) {
                            System.out.println("Error converting to LocalizedMenuItem: " + e.getMessage());
                        }
                    }
                }
                
                // For customer view, filter out unavailable items
                List<FoodItem> availableItems = new ArrayList<>();
                for (FoodItem item : newFoodItems) {
                    if (item != null && item.isAvailable()) {
                        if (item instanceof LocalizedMenuItem) {
                            System.out.println("Localized item: " + ((LocalizedMenuItem) item).getLocalizedName(context));
                        } else {
                            System.out.println("Regular item: " + item.getName());
                        }
                        availableItems.add(item);
                    }
                }
                this.foodItems = availableItems;
            }
            
            // Use notifyDataSetChanged to force a complete refresh of all views
            // This is important when language changes to ensure all items are redrawn
            notifyDataSetChanged();
        } catch (Exception e) {
            System.out.println("Error updating food adapter data: " + e.getMessage());
            e.printStackTrace();
            // Set to empty list to prevent crashes
            this.foodItems = new ArrayList<>();
            notifyDataSetChanged();
        }
    }

    @NonNull
    @Override
    public FoodViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        try {
            View view = LayoutInflater.from(context).inflate(R.layout.item_food_readonly, parent, false);
            return new FoodViewHolder(view);
        } catch (Exception e) {
            System.out.println("Error creating view holder: " + e.getMessage());
            // Fallback to a simple TextView if inflation fails
            TextView errorView = new TextView(context);
            errorView.setLayoutParams(new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            errorView.setPadding(20, 20, 20, 20);
            return new FallbackViewHolder(errorView);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull FoodViewHolder holder, int position) {
        try {
            if (position < 0 || position >= foodItems.size()) {
                System.out.println("Warning: Invalid position " + position + " in food adapter");
                return;
            }
            
            FoodItem foodItem = foodItems.get(position);
            if (foodItem != null) {
                holder.bind(foodItem);
            }
        } catch (Exception e) {
            System.out.println("Error binding view holder at position " + position + ": " + e.getMessage());
        }
    }
    
    @Override
    public int getItemCount() {
        return foodItems == null ? 0 : foodItems.size();
    }
    
    // Fallback ViewHolder for error cases
    private class FallbackViewHolder extends FoodViewHolder {
        public FallbackViewHolder(@NonNull View itemView) {
            super(itemView);
        }
        
        @Override
        public void bind(FoodItem foodItem) {
            // Do nothing in fallback view
        }
    }

    class FoodViewHolder extends RecyclerView.ViewHolder {
        private final TextView textFoodName;
        private final TextView textFoodPrice;
        private final TextView textFoodCategory;
        private final TextView textFoodAvailability;
        private final View categoryColorIndicator;

        public FoodViewHolder(@NonNull View itemView) {
            super(itemView);
            textFoodName = itemView.findViewById(R.id.textFoodName);
            textFoodPrice = itemView.findViewById(R.id.textFoodPrice);
            textFoodCategory = itemView.findViewById(R.id.textFoodCategory);
            textFoodAvailability = itemView.findViewById(R.id.textFoodAvailability);
            categoryColorIndicator = itemView.findViewById(R.id.categoryColorIndicator);
            
            // Hide availability indicator for customer view since we only show available items
            if (textFoodAvailability != null) {
                textFoodAvailability.setVisibility(View.GONE);
            }
        }

        public void bind(FoodItem foodItem) {
            try {
                // Safety check
                if (foodItem == null) return;
                
                // Use localized text if available
                if (foodItem instanceof LocalizedMenuItem) {
                    LocalizedMenuItem localizedItem = (LocalizedMenuItem) foodItem;
                    setTextSafely(textFoodName, localizedItem.getLocalizedName(context));
                    setTextSafely(textFoodCategory, localizedItem.getLocalizedCategory(context));
                    
                    // Log for debugging
                    System.out.println("Binding localized item: " + localizedItem.getLocalizedName(context) + 
                        " (Category: " + localizedItem.getLocalizedCategory(context) + ")");
                } else {
                    setTextSafely(textFoodName, foodItem.getName());
                    setTextSafely(textFoodCategory, foodItem.getCategory());
                    
                    // Log for debugging
                    System.out.println("Binding regular item: " + foodItem.getName() + 
                        " (Category: " + foodItem.getCategory() + ")");
                }
                
                setTextSafely(textFoodPrice, currencyFormat.format(foodItem.getPrice()));
                
                // Set the category color indicator
                setCategoryColor(foodItem.getCategory());
                
                // Set click listeners
                itemView.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onItemClick(foodItem);
                    }
                });
            } catch (Exception e) {
                System.out.println("Error binding food item: " + e.getMessage());
                e.printStackTrace();
            }
        }
        
        /**
         * Set category color based on food category
         */
        private void setCategoryColor(String category) {
            if (categoryColorIndicator == null) return;
            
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
            
            categoryColorIndicator.setBackgroundColor(color);
        }
        
        private void setTextSafely(TextView textView, String text) {
            if (textView != null && text != null) {
                textView.setText(text);
            }
        }
    }
} 
