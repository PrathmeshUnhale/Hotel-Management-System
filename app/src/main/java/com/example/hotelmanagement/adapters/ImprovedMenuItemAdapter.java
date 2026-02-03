package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.FoodItem;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ImprovedMenuItemAdapter extends RecyclerView.Adapter<ImprovedMenuItemAdapter.MenuItemViewHolder> implements Filterable {

    private final Context context;
    private final List<FoodItem> allItems;
    private List<FoodItem> filteredItems;
    private final Map<String, Integer> selectedItemQuantities;
    private final NumberFormat currencyFormat;
    private OnSelectionChangedListener selectionChangedListener;
    private String currentCategory = "All";

    public interface OnSelectionChangedListener {
        void onSelectionChanged(int totalSelectedItems, double totalAmount);
    }

    public ImprovedMenuItemAdapter(Context context, List<FoodItem> items) {
        this.context = context;
        this.allItems = new ArrayList<>(items);
        this.filteredItems = new ArrayList<>(items);
        this.selectedItemQuantities = new HashMap<>();
        this.currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
    }

    public void setOnSelectionChangedListener(OnSelectionChangedListener listener) {
        this.selectionChangedListener = listener;
    }

    @NonNull
    @Override
    public MenuItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_menu_selection, parent, false);
        return new MenuItemViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MenuItemViewHolder holder, int position) {
        FoodItem item = filteredItems.get(position);
        
        // Set food item details
        holder.tvFoodName.setText(item.getName());
        holder.tvFoodPrice.setText(currencyFormat.format(item.getPrice()));
        
        // Set category tag
        if (item.getCategory() != null && !item.getCategory().isEmpty()) {
            holder.tvItemCategory.setText(item.getCategory());
            holder.tvItemCategory.setVisibility(View.VISIBLE);
            
            // Apply category-specific color to the category stripe
            setCategoryColor(holder.categoryStripe, item.getCategory());
        } else {
            holder.tvItemCategory.setVisibility(View.GONE);
        }
        
        // Hide the food image as we're not using images anymore
        if (holder.ivFoodImage != null) {
            holder.ivFoodImage.setVisibility(View.GONE);
        }
        
        // Check if item is selected
        boolean isSelected = selectedItemQuantities.containsKey(item.getId());
        holder.checkboxSelectItem.setChecked(isSelected);
        
        // Show/hide quantity controls based on selection state
        holder.layoutQuantity.setVisibility(isSelected ? View.VISIBLE : View.GONE);
        
        // Set quantity if item is selected
        if (isSelected) {
            int quantity = selectedItemQuantities.get(item.getId());
            holder.tvQuantity.setText(String.valueOf(quantity));
        }
        
        // Handle checkbox changes
        holder.checkboxSelectItem.setOnClickListener(v -> {
            boolean newCheckedState = holder.checkboxSelectItem.isChecked();
            
            if (newCheckedState) {
                // Item was just checked, add with quantity 1
                selectedItemQuantities.put(item.getId(), 1);
                holder.tvQuantity.setText("1");
                holder.layoutQuantity.setVisibility(View.VISIBLE);
            } else {
                // Item was unchecked, remove from selection
                selectedItemQuantities.remove(item.getId());
                holder.layoutQuantity.setVisibility(View.GONE);
            }
            
            notifySelectionChanged();
        });
        
        // Click listener for the whole item
        holder.itemView.setOnClickListener(v -> {
            // Toggle checkbox when clicking anywhere on the item
            holder.checkboxSelectItem.setChecked(!holder.checkboxSelectItem.isChecked());
            // Trigger the checkbox click handler
            holder.checkboxSelectItem.performClick();
        });
        
        // Set quantity control listeners
        holder.btnIncreaseQuantity.setOnClickListener(v -> {
            if (selectedItemQuantities.containsKey(item.getId())) {
                int currentQty = selectedItemQuantities.get(item.getId());
                int newQty = currentQty + 1;
                selectedItemQuantities.put(item.getId(), newQty);
                holder.tvQuantity.setText(String.valueOf(newQty));
                notifySelectionChanged();
            }
        });
        
        holder.btnDecreaseQuantity.setOnClickListener(v -> {
            if (selectedItemQuantities.containsKey(item.getId())) {
                int currentQty = selectedItemQuantities.get(item.getId());
                if (currentQty > 1) {
                    int newQty = currentQty - 1;
                    selectedItemQuantities.put(item.getId(), newQty);
                    holder.tvQuantity.setText(String.valueOf(newQty));
                } else {
                    // If quantity would go below 1, unselect the item
                    selectedItemQuantities.remove(item.getId());
                    holder.checkboxSelectItem.setChecked(false);
                    holder.layoutQuantity.setVisibility(View.GONE);
                }
                notifySelectionChanged();
            }
        });
    }

    @Override
    public int getItemCount() {
        return filteredItems.size();
    }

    public void filterByCategory(String category) {
        this.currentCategory = category;
        getFilter().filter(category);
    }

    public void filterByText(String query) {
        getFilter().filter(query);
    }

    private void notifySelectionChanged() {
        if (selectionChangedListener != null) {
            selectionChangedListener.onSelectionChanged(
                    selectedItemQuantities.size(),
                    calculateTotalAmount()
            );
        }
    }

    private double calculateTotalAmount() {
        double total = 0.0;
        for (FoodItem item : allItems) {
            if (selectedItemQuantities.containsKey(item.getId())) {
                int quantity = selectedItemQuantities.get(item.getId());
                total += (item.getPrice() * quantity);
            }
        }
        return total;
    }

    public List<FoodItem> getSelectedItems() {
        List<FoodItem> selectedItems = new ArrayList<>();
        for (FoodItem item : allItems) {
            if (selectedItemQuantities.containsKey(item.getId())) {
                selectedItems.add(item);
            }
        }
        return selectedItems;
    }

    public Map<FoodItem, Integer> getSelectedItemsWithQuantities() {
        Map<FoodItem, Integer> itemQuantities = new HashMap<>();
        for (FoodItem item : allItems) {
            if (selectedItemQuantities.containsKey(item.getId())) {
                itemQuantities.put(item, selectedItemQuantities.get(item.getId()));
            }
        }
        return itemQuantities;
    }

    public void clearSelections() {
        selectedItemQuantities.clear();
        notifyDataSetChanged();
        notifySelectionChanged();
    }
    
    /**
     * Apply previous selections from a stored order
     * @param selections Map of item IDs to quantities
     */
    public void applyPreviousSelections(Map<String, Integer> selections) {
        if (selections == null || selections.isEmpty()) {
            return;
        }
        
        // Clear existing selections first
        selectedItemQuantities.clear();
        
        // Add previous selections
        for (String itemId : selections.keySet()) {
            int quantity = selections.get(itemId);
            if (quantity > 0) {
                selectedItemQuantities.put(itemId, quantity);
            }
        }
        
        // Notify data set changed to refresh UI
        notifyDataSetChanged();
        
        // Notify listener about selection change
        notifySelectionChanged();
    }

    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence constraint) {
                List<FoodItem> filteredList = new ArrayList<>();
                
                if (constraint == null || constraint.length() == 0) {
                    // No filter, show all items or category filtered items
                    if (currentCategory.equals("All")) {
                        filteredList.addAll(allItems);
                    } else {
                        for (FoodItem item : allItems) {
                            if (currentCategory.equals(item.getCategory())) {
                                filteredList.add(item);
                            }
                        }
                    }
                } else {
                    String filterPattern = constraint.toString().toLowerCase().trim();
                    
                    for (FoodItem item : allItems) {
                        // Filter by search text
                        if (item.getName().toLowerCase().contains(filterPattern)) {
                            // If category filter is active, respect it
                            if (currentCategory.equals("All") || currentCategory.equals(item.getCategory())) {
                                filteredList.add(item);
                            }
                        }
                    }
                }
                
                FilterResults results = new FilterResults();
                results.values = filteredList;
                return results;
            }

            @Override
            protected void publishResults(CharSequence constraint, FilterResults results) {
                filteredItems = (List<FoodItem>) results.values;
                notifyDataSetChanged();
            }
        };
    }

    /**
     * Set color for category stripe based on food category
     */
    private void setCategoryColor(View categoryStripe, String category) {
        if (categoryStripe == null) return;
        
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
        
        categoryStripe.setBackgroundColor(color);
        
        // Also update the category tag background with the same color
        try {
            android.graphics.drawable.GradientDrawable tagBackground = 
                    new android.graphics.drawable.GradientDrawable();
            tagBackground.setCornerRadius(12 * categoryStripe.getContext().getResources().getDisplayMetrics().density);
            tagBackground.setColor(color);
            
            // Set the background for the category tag
            android.widget.TextView tvCategory = ((ViewGroup) categoryStripe.getParent())
                    .findViewById(R.id.tvItemCategory);
            if (tvCategory != null) {
                tvCategory.setBackground(tagBackground);
            }
        } catch (Exception e) {
            // Fallback to default if something goes wrong
            Log.e("ImprovedMenuItemAdapter", "Error setting tag background: " + e.getMessage());
        }
    }

    public static class MenuItemViewHolder extends RecyclerView.ViewHolder {
        TextView tvFoodName, tvFoodPrice, tvItemCategory, tvQuantity;
        ImageView ivFoodImage;
        CheckBox checkboxSelectItem;
        View layoutQuantity;
        ImageButton btnIncreaseQuantity, btnDecreaseQuantity;
        View categoryStripe; // Add the category stripe view

        public MenuItemViewHolder(@NonNull View itemView) {
            super(itemView);
            tvFoodName = itemView.findViewById(R.id.tvFoodName);
            tvFoodPrice = itemView.findViewById(R.id.tvFoodPrice);
            tvItemCategory = itemView.findViewById(R.id.tvItemCategory);
            ivFoodImage = itemView.findViewById(R.id.ivFoodImage);
            checkboxSelectItem = itemView.findViewById(R.id.checkboxSelectItem);
            layoutQuantity = itemView.findViewById(R.id.layoutQuantity);
            tvQuantity = itemView.findViewById(R.id.tvQuantity);
            btnIncreaseQuantity = itemView.findViewById(R.id.btnIncreaseQuantity);
            btnDecreaseQuantity = itemView.findViewById(R.id.btnDecreaseQuantity);
            categoryStripe = itemView.findViewById(R.id.categoryStripe); // Initialize the category stripe
        }
    }
} 