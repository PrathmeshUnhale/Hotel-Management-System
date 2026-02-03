package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.RequestOptions;
import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.FoodItem;
import com.example.hotelmanagement.models.LocalizedMenuItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.text.NumberFormat;
import java.util.Locale;

public class MenuItemSelectionAdapter extends RecyclerView.Adapter<MenuItemSelectionAdapter.ViewHolder> {

    private final Context context;
    private final List<FoodItem> foodItems;
    private final Map<FoodItem, Boolean> selectedItems;
    private final Map<FoodItem, Integer> itemQuantities;
    private final TextView totalAmountView;
    private final boolean isSelectionMode; // true for selection dialog, false for display only

    public MenuItemSelectionAdapter(Context context, List<FoodItem> foodItems) {
        this.context = context;
        this.foodItems = foodItems;
        this.selectedItems = new HashMap<>();
        this.itemQuantities = new HashMap<>();
        this.totalAmountView = null;
        this.isSelectionMode = true;
        
        // Initialize selection state
        for (FoodItem item : foodItems) {
            selectedItems.put(item, false);
            itemQuantities.put(item, 1);
        }
    }

    public MenuItemSelectionAdapter(Context context, List<FoodItem> foodItems, TextView totalAmountView) {
        this.context = context;
        this.foodItems = foodItems;
        this.selectedItems = new HashMap<>();
        this.itemQuantities = new HashMap<>();
        this.totalAmountView = totalAmountView;
        this.isSelectionMode = false;
        
        // Initialize selection state
        for (FoodItem item : foodItems) {
            selectedItems.put(item, true); // All items already selected
            itemQuantities.put(item, 1);
        }
        
        updateTotalAmount();
    }

    // Constructor for selection mode with total amount display
    public MenuItemSelectionAdapter(Context context, List<FoodItem> foodItems, TextView totalAmountView, boolean isSelectionMode) {
        this.context = context;
        this.foodItems = foodItems;
        this.selectedItems = new HashMap<>();
        this.itemQuantities = new HashMap<>();
        this.totalAmountView = totalAmountView;
        this.isSelectionMode = isSelectionMode;
        
        // Initialize selection state
        for (FoodItem item : foodItems) {
            selectedItems.put(item, false);
            itemQuantities.put(item, 1);
        }
        
        updateTotalAmount();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(
                isSelectionMode ? R.layout.item_menu_selection : R.layout.item_menu_selected,
                parent,
                false
        );
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        try {
            if (position < 0 || position >= foodItems.size() || holder == null) {
                return; // Safety check
            }
            
            FoodItem foodItem = foodItems.get(position);
            if (foodItem == null) {
                return; // Safety check
            }
            
            // Set food name with localization support
            if (holder.tvFoodName != null) {
                if (foodItem instanceof LocalizedMenuItem) {
                    holder.tvFoodName.setText(((LocalizedMenuItem) foodItem).getLocalizedName(context));
                } else {
                    holder.tvFoodName.setText(foodItem.getName());
                }
            }
            
            // Set price
            if (holder.tvFoodPrice != null) {
                holder.tvFoodPrice.setText(String.format("$%.2f", foodItem.getPrice()));
            }
            
            // Load image if available with enhanced error handling
            if (holder.ivFoodImage != null) {
                String imageUrl = foodItem.getImageUrl();
                if (imageUrl != null && !imageUrl.isEmpty()) {
                    try {
                        Log.d("MenuItemAdapter", "Loading image for " + foodItem.getName() + ": " + imageUrl);
                        
                        // Create request options with cache and timeout settings
                        RequestOptions requestOptions = new RequestOptions()
                            .placeholder(R.drawable.placeholder_food)
                            .diskCacheStrategy(DiskCacheStrategy.ALL)
                            .error(R.drawable.placeholder_food)
                            .timeout(15000);
                        
                        // Enhanced image loading with Glide
                        Glide.with(context)
                            .load(imageUrl)
                            .apply(requestOptions)
                            .into(holder.ivFoodImage);
                    } catch (Exception e) {
                        Log.e("MenuItemSelectionAdapter", "Error loading image: " + e.getMessage(), e);
                        
                        // Try with category default if the main URL fails
                        try {
                            RequestOptions requestOptions = new RequestOptions()
                                .placeholder(R.drawable.placeholder_food)
                                .diskCacheStrategy(DiskCacheStrategy.ALL)
                                .error(R.drawable.placeholder_food);
                                
                            Glide.with(context)
                                .load(getCategoryDefaultImage(foodItem.getCategory()))
                                .apply(requestOptions)
                                .into(holder.ivFoodImage);
                        } catch (Exception ex) {
                            // Last resort fallback
                            holder.ivFoodImage.setImageResource(R.drawable.placeholder_food);
                            Log.e("MenuItemSelectionAdapter", "Error loading fallback image: " + ex.getMessage(), ex);
                        }
                    }
                } else {
                    // No image URL, use category-based default
                    try {
                        RequestOptions requestOptions = new RequestOptions()
                            .placeholder(R.drawable.placeholder_food)
                            .diskCacheStrategy(DiskCacheStrategy.ALL)
                            .error(R.drawable.placeholder_food);
                            
                        Glide.with(context)
                            .load(getCategoryDefaultImage(foodItem.getCategory()))
                            .apply(requestOptions)
                            .into(holder.ivFoodImage);
                    } catch (Exception e) {
                        holder.ivFoodImage.setImageResource(R.drawable.placeholder_food);
                        Log.e("MenuItemSelectionAdapter", "Error loading default image: " + e.getMessage(), e);
                    }
                }
            }
            
            // Set selection state for selection mode
            if (holder.checkboxSelectItem != null) {
                boolean isSelected = Boolean.TRUE.equals(selectedItems.get(foodItem));
                holder.checkboxSelectItem.setChecked(isSelected);
                
                // Show/hide quantity controls based on selection state
                if (holder.layoutQuantity != null) {
                    holder.layoutQuantity.setVisibility(isSelected ? View.VISIBLE : View.GONE);
                }
                
                // Set current quantity
                if (holder.tvQuantity != null) {
                    Integer quantity = itemQuantities.getOrDefault(foodItem, 1);
                    holder.tvQuantity.setText(String.valueOf(quantity));
                }
                
                // Set up quantity control listeners for selection mode
                if (isSelected && holder.btnIncreaseQuantity != null && holder.btnDecreaseQuantity != null) {
                    holder.btnIncreaseQuantity.setOnClickListener(v -> {
                        try {
                            int currentQty = itemQuantities.getOrDefault(foodItem, 1);
                            int newQuantity = currentQty + 1;
                            itemQuantities.put(foodItem, newQuantity);
                            holder.tvQuantity.setText(String.valueOf(newQuantity));
                            updateTotalAmount();
                        } catch (Exception e) {
                            Log.e("MenuItemSelectionAdapter", "Error increasing quantity: " + e.getMessage());
                        }
                    });
                    
                    holder.btnDecreaseQuantity.setOnClickListener(v -> {
                        try {
                            int currentQty = itemQuantities.getOrDefault(foodItem, 1);
                            if (currentQty > 1) {
                                int newQuantity = currentQty - 1;
                                itemQuantities.put(foodItem, newQuantity);
                                holder.tvQuantity.setText(String.valueOf(newQuantity));
                                updateTotalAmount();
                            }
                        } catch (Exception e) {
                            Log.e("MenuItemSelectionAdapter", "Error decreasing quantity: " + e.getMessage());
                        }
                    });
                }
                
                // Checkbox click handler
                holder.checkboxSelectItem.setOnClickListener(v -> {
                    try {
                        boolean checked = holder.checkboxSelectItem.isChecked();
                        selectedItems.put(foodItem, checked);
                        
                        // Show/hide quantity controls based on new selection state
                        if (holder.layoutQuantity != null) {
                            holder.layoutQuantity.setVisibility(checked ? View.VISIBLE : View.GONE);
                        }
                        
                        // Reset quantity to 1 if unchecked
                        if (!checked) {
                            itemQuantities.put(foodItem, 1);
                        }
                        
                        // Update total amount when selection changes
                        updateTotalAmount();
                    } catch (Exception e) {
                        Log.e("MenuItemSelectionAdapter", "Error handling checkbox click: " + e.getMessage());
                    }
                });
                
                // Make the entire item clickable to toggle selection
                holder.itemView.setOnClickListener(v -> {
                    try {
                        boolean newState = !holder.checkboxSelectItem.isChecked();
                        holder.checkboxSelectItem.setChecked(newState);
                        selectedItems.put(foodItem, newState);
                        
                        // Show/hide quantity controls based on new selection state
                        if (holder.layoutQuantity != null) {
                            holder.layoutQuantity.setVisibility(newState ? View.VISIBLE : View.GONE);
                        }
                        
                        // Reset quantity to 1 if unchecked
                        if (!newState) {
                            itemQuantities.put(foodItem, 1);
                        }
                        
                        // Update total amount when selection changes
                        updateTotalAmount();
                    } catch (Exception e) {
                        Log.e("MenuItemSelectionAdapter", "Error handling item click: " + e.getMessage());
                    }
                });
            }
            
            // Set quantity controls for display mode
            if (!isSelectionMode && holder.tvQuantity != null) {
                try {
                    Integer quantity = itemQuantities.getOrDefault(foodItem, 1);
                    holder.tvQuantity.setText(String.valueOf(quantity));
                    
                    if (holder.btnIncreaseQuantity != null) {
                        holder.btnIncreaseQuantity.setOnClickListener(v -> {
                            try {
                                int newQuantity = quantity + 1;
                                itemQuantities.put(foodItem, newQuantity);
                                holder.tvQuantity.setText(String.valueOf(newQuantity));
                                updateTotalAmount();
                                notifyItemChanged(position);
                            } catch (Exception e) {
                                Log.e("MenuItemSelectionAdapter", "Error increasing quantity in display mode: " + e.getMessage());
                            }
                        });
                    }
                    
                    if (holder.btnDecreaseQuantity != null) {
                        holder.btnDecreaseQuantity.setOnClickListener(v -> {
                            try {
                                if (quantity > 1) {
                                    int newQuantity = quantity - 1;
                                    itemQuantities.put(foodItem, newQuantity);
                                    holder.tvQuantity.setText(String.valueOf(newQuantity));
                                    updateTotalAmount();
                                    notifyItemChanged(position);
                                }
                            } catch (Exception e) {
                                Log.e("MenuItemSelectionAdapter", "Error decreasing quantity in display mode: " + e.getMessage());
                            }
                        });
                    }
                    
                    if (holder.btnRemove != null) {
                        holder.btnRemove.setOnClickListener(v -> {
                            try {
                                foodItems.remove(position);
                                selectedItems.remove(foodItem);
                                itemQuantities.remove(foodItem);
                                notifyItemRemoved(position);
                                updateTotalAmount();
                            } catch (Exception e) {
                                Log.e("MenuItemSelectionAdapter", "Error removing item: " + e.getMessage());
                            }
                        });
                    }
                } catch (Exception e) {
                    Log.e("MenuItemSelectionAdapter", "Error setting up display mode controls: " + e.getMessage());
                }
            }
        } catch (Exception e) {
            Log.e("MenuItemSelectionAdapter", "Error in onBindViewHolder: " + e.getMessage());
        }
    }

    @Override
    public int getItemCount() {
        return foodItems.size();
    }
    
    public List<FoodItem> getSelectedItems() {
        List<FoodItem> selected = new ArrayList<>();
        try {
            if (selectedItems == null || foodItems == null) {
                return selected; // Return empty list if maps are null
            }
            
            // For safety, iterate through the foodItems list which is guaranteed to contain the items shown
            for (FoodItem item : foodItems) {
                if (item != null && selectedItems.containsKey(item) && Boolean.TRUE.equals(selectedItems.get(item))) {
                    selected.add(item);
                }
            }
        } catch (Exception e) {
            Log.e("MenuItemSelectionAdapter", "Error getting selected items: " + e.getMessage());
        }
        return selected;
    }
    
    /**
     * Get quantities for selected items
     * @return A map of food items to their quantities
     */
    public Map<FoodItem, Integer> getItemQuantities() {
        Map<FoodItem, Integer> result = new HashMap<>();
        try {
            if (itemQuantities == null || foodItems == null) {
                return result; // Return empty map if necessary maps are null
            }
            
            // Only return quantities for selected items, and ensure every selected item has a quantity
            List<FoodItem> selectedItems = getSelectedItems();
            for (FoodItem item : selectedItems) {
                if (item != null) {
                    // Get quantity with default of 1 if not found
                    Integer quantity = itemQuantities.getOrDefault(item, 1);
                    // Ensure quantity is at least 1
                    result.put(item, quantity != null && quantity > 0 ? quantity : 1);
                }
            }
        } catch (Exception e) {
            Log.e("MenuItemSelectionAdapter", "Error getting item quantities: " + e.getMessage());
        }
        return result;
    }

    private void updateTotalAmount() {
        try {
            if (totalAmountView == null) return;
            
            double total = 0.0;
            // Calculate total from selected items and their quantities
            for (FoodItem item : foodItems) {
                if (Boolean.TRUE.equals(selectedItems.get(item))) {
                    // Get the quantity with default of 1
                    Integer quantity = itemQuantities.getOrDefault(item, 1);
                    if (quantity == null) quantity = 1;
                    
                    // Calculate item total
                    total += item.getPrice() * quantity;
                }
            }
            
            // Format with currency
            NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
            totalAmountView.setText("Total: " + formatter.format(total));
        } catch (Exception e) {
            Log.e("MenuItemSelectionAdapter", "Error updating total amount: " + e.getMessage());
            if (totalAmountView != null) {
                totalAmountView.setText("Total: $0.00");
            }
        }
    }

    /**
     * Get a default image URL based on food category
     */
    private String getCategoryDefaultImage(String category) {
        if (category == null) {
            return "https://cdn.pixabay.com/photo/2016/12/26/17/28/food-1932466_1280.jpg"; // Generic food
        }
        
        String lowerCategory = category.toLowerCase();
        
        if (lowerCategory.contains("breakfast")) {
            return "https://cdn.pixabay.com/photo/2018/07/10/21/23/pancake-3529653_1280.jpg";
        } else if (lowerCategory.contains("starter") || lowerCategory.contains("appetizer")) {
            return "https://cdn.pixabay.com/photo/2020/05/11/15/06/food-5158702_1280.jpg";
        } else if (lowerCategory.contains("main") || lowerCategory.contains("course")) {
            return "https://cdn.pixabay.com/photo/2018/04/07/15/03/pizza-3298685_1280.jpg";
        } else if (lowerCategory.contains("bread")) {
            return "https://upload.wikimedia.org/wikipedia/commons/thumb/f/fe/Amritsari_Kulcha.JPG/1280px-Amritsari_Kulcha.JPG";
        } else if (lowerCategory.contains("dessert") || lowerCategory.contains("sweet")) {
            return "https://cdn.pixabay.com/photo/2016/11/22/18/52/cake-1850011_1280.jpg";
        } else if (lowerCategory.contains("drink") || lowerCategory.contains("beverage") || lowerCategory.contains("juice")) {
            return "https://cdn.pixabay.com/photo/2017/05/21/16/50/juice-2331722_1280.jpg";
        } else if (lowerCategory.contains("snack") || lowerCategory.contains("side")) {
            return "https://cdn.pixabay.com/photo/2016/11/20/09/06/bowl-1842294_1280.jpg";
        } else {
            return "https://cdn.pixabay.com/photo/2016/12/26/17/28/food-1932466_1280.jpg"; // Generic food
        }
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivFoodImage;
        final TextView tvFoodName;
        final TextView tvFoodPrice;
        final CheckBox checkboxSelectItem; // for selection mode
        final TextView tvQuantity; // for both modes
        final ImageButton btnIncreaseQuantity; // for both modes
        final ImageButton btnDecreaseQuantity; // for both modes
        final ImageButton btnRemove; // for display mode only
        final LinearLayout layoutQuantity; // for selection mode

        ViewHolder(View itemView) {
            super(itemView);
            ivFoodImage = itemView.findViewById(R.id.ivFoodImage);
            tvFoodName = itemView.findViewById(R.id.tvFoodName);
            tvFoodPrice = itemView.findViewById(R.id.tvFoodPrice);
            
            // Selection mode views
            checkboxSelectItem = itemView.findViewById(R.id.checkboxSelectItem);
            layoutQuantity = itemView.findViewById(R.id.layoutQuantity);
            
            // Common views
            tvQuantity = itemView.findViewById(R.id.tvQuantity);
            btnIncreaseQuantity = itemView.findViewById(R.id.btnIncreaseQuantity);
            btnDecreaseQuantity = itemView.findViewById(R.id.btnDecreaseQuantity);
            
            // Display mode views
            btnRemove = itemView.findViewById(R.id.btnRemove);
        }
    }
} 

