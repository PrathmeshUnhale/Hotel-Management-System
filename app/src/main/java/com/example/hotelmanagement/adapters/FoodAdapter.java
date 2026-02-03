package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.hotelmanagement.R;
import com.example.hotelmanagement.database.ImageDBHelper;
import com.example.hotelmanagement.models.FoodItem;
import com.example.hotelmanagement.models.LocalizedMenuItem;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class FoodAdapter extends RecyclerView.Adapter<FoodAdapter.FoodViewHolder> {

    private final Context context;
    private List<FoodItem> foodItems;
    private final OnFoodItemClickListener listener;
    private final NumberFormat currencyFormat;
    private final ImageDBHelper imageDBHelper;

    public interface OnFoodItemClickListener {
        void onItemClick(FoodItem foodItem);
    }

    public FoodAdapter(Context context, List<FoodItem> foodItems, OnFoodItemClickListener listener) {
        this.context = context;
        this.foodItems = foodItems;
        this.listener = listener;
        this.currencyFormat = NumberFormat.getCurrencyInstance(Locale.US);
        this.imageDBHelper = ImageDBHelper.getInstance(context);
    }

    public void updateData(List<FoodItem> newFoodItems) {
        this.foodItems = newFoodItems;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public FoodViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_food, parent, false);
        return new FoodViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FoodViewHolder holder, int position) {
        FoodItem foodItem = foodItems.get(position);
        holder.bind(foodItem);
    }

    @Override
    public int getItemCount() {
        return foodItems == null ? 0 : foodItems.size();
    }

    class FoodViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvFoodName;
        private final TextView tvFoodPrice;
        private final TextView tvFoodDescription;
        private final TextView tvFoodCategory;
        private final ImageView ivFoodImage;

        public FoodViewHolder(@NonNull View itemView) {
            super(itemView);
            tvFoodName = itemView.findViewById(R.id.tvFoodName);
            tvFoodPrice = itemView.findViewById(R.id.tvFoodPrice);
            tvFoodDescription = itemView.findViewById(R.id.tvFoodDescription);
            tvFoodCategory = itemView.findViewById(R.id.tvFoodCategory);
            ivFoodImage = itemView.findViewById(R.id.ivFoodImage);
        }

        public void bind(FoodItem foodItem) {
            // Use localized name if the item is a LocalizedMenuItem
            if (foodItem instanceof LocalizedMenuItem) {
                LocalizedMenuItem localizedItem = (LocalizedMenuItem) foodItem;
                tvFoodName.setText(localizedItem.getLocalizedName(context));
                
                // Set description if available
                if (foodItem.getDescription() != null && !foodItem.getDescription().isEmpty()) {
                    tvFoodDescription.setVisibility(View.VISIBLE);
                    tvFoodDescription.setText(localizedItem.getLocalizedDescription(context));
                } else {
                    tvFoodDescription.setVisibility(View.GONE);
                }
                
                // Set category
                tvFoodCategory.setText(localizedItem.getLocalizedCategory(context));
            } else {
                tvFoodName.setText(foodItem.getName());
                
                // Set description if available
                if (foodItem.getDescription() != null && !foodItem.getDescription().isEmpty()) {
                    tvFoodDescription.setVisibility(View.VISIBLE);
                    tvFoodDescription.setText(foodItem.getDescription());
                } else {
                    tvFoodDescription.setVisibility(View.GONE);
                }
                
                // Set category
                tvFoodCategory.setText(foodItem.getCategory());
            }
            
            tvFoodPrice.setText(currencyFormat.format(foodItem.getPrice()));

            // Load and display food image
            loadFoodImage(foodItem, ivFoodImage);

            // Set listener for item click
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onItemClick(foodItem);
                }
            });
        }
        
        // Helper method to load food images from various sources
        private void loadFoodImage(FoodItem foodItem, ImageView imageView) {
            // First check if we have a locally stored image using the food item ID instead of name
            Bitmap imageBitmap = imageDBHelper.getImage(foodItem.getId());
            
            if (imageBitmap != null) {
                // Local image found in SQLite
                imageView.setImageBitmap(imageBitmap);
            } else if (foodItem.getImageUrl() != null && !foodItem.getImageUrl().isEmpty() 
                    && (foodItem.getImageUrl().startsWith("http://") || foodItem.getImageUrl().startsWith("https://"))) {
                // Remote image URL available
                Glide.with(context)
                        .load(foodItem.getImageUrl())
                        .placeholder(R.drawable.ic_food)
                        .error(R.drawable.ic_food)
                        .into(imageView);
            } else {
                // No image available, use placeholder
                imageView.setImageResource(R.drawable.ic_food);
            }
        }
    }
} 