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

import java.util.List;
import java.util.Map;

public class SelectedFoodItemAdapter extends RecyclerView.Adapter<SelectedFoodItemAdapter.ViewHolder> {
    private final Context context;
    private final List<Map<String, Object>> items;
    private OnQuantityChangeListener quantityChangeListener;
    private OnRemoveItemListener removeItemListener;

    public interface OnQuantityChangeListener {
        void onQuantityChanged(int position, int quantity);
    }

    public interface OnRemoveItemListener {
        void onRemoveItem(int position);
    }

    public SelectedFoodItemAdapter(Context context, List<Map<String, Object>> items) {
        this.context = context;
        this.items = items;
    }

    public void setOnQuantityChangeListener(OnQuantityChangeListener listener) {
        this.quantityChangeListener = listener;
    }

    public void setOnRemoveItemListener(OnRemoveItemListener listener) {
        this.removeItemListener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_selected_food, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Map<String, Object> item = items.get(position);
        
        // Set item name
        holder.tvName.setText((String) item.get("name"));
        
        // Set item price
        double price = Double.parseDouble(item.get("price").toString());
        holder.tvPrice.setText(String.format("$%.2f", price));
        
        // Safely extract quantity with type checking
        int initialQuantity = 1; // Default value
        Object quantityObj = item.get("quantity");
        
        if (quantityObj != null) {
            if (quantityObj instanceof Integer) {
                initialQuantity = (Integer) quantityObj;
            } else if (quantityObj instanceof Long) {
                initialQuantity = ((Long) quantityObj).intValue();
            } else if (quantityObj instanceof Double) {
                initialQuantity = ((Double) quantityObj).intValue();
            } else if (quantityObj instanceof String) {
                try {
                    initialQuantity = Integer.parseInt((String) quantityObj);
                } catch (NumberFormatException e) {
                    // Log error but use default value
                }
            } else if (quantityObj instanceof Number) {
                initialQuantity = ((Number) quantityObj).intValue();
            }
        }
        
        // Ensure quantity is at least 1
        if (initialQuantity < 1) initialQuantity = 1;
        
        holder.tvQuantity.setText(String.valueOf(initialQuantity));
        
        // Set item subtotal
        double subtotal = price * initialQuantity;
        holder.tvSubtotal.setText(String.format("$%.2f", subtotal));
        
        // Handle increase quantity
        holder.btnIncrease.setOnClickListener(v -> {
            // Get the current quantity with proper type handling
            int currentQuantity = 1; // Default value
            Object currentQuantityObj = items.get(position).get("quantity");
            
            if (currentQuantityObj != null) {
                if (currentQuantityObj instanceof Integer) {
                    currentQuantity = (Integer) currentQuantityObj;
                } else if (currentQuantityObj instanceof Long) {
                    currentQuantity = ((Long) currentQuantityObj).intValue();
                } else if (currentQuantityObj instanceof Double) {
                    currentQuantity = ((Double) currentQuantityObj).intValue();
                } else if (currentQuantityObj instanceof String) {
                    try {
                        currentQuantity = Integer.parseInt((String) currentQuantityObj);
                    } catch (NumberFormatException e) {
                        // Use default value
                    }
                } else if (currentQuantityObj instanceof Number) {
                    currentQuantity = ((Number) currentQuantityObj).intValue();
                }
            }
            
            // Ensure quantity is at least 1
            if (currentQuantity < 1) currentQuantity = 1;
            
            int newQuantity = currentQuantity + 1;
            if (quantityChangeListener != null) {
                quantityChangeListener.onQuantityChanged(position, newQuantity);
            }
        });
        
        // Handle decrease quantity
        holder.btnDecrease.setOnClickListener(v -> {
            // Get the current quantity with proper type handling
            int currentQuantity = 1; // Default value
            Object currentQuantityObj = items.get(position).get("quantity");
            
            if (currentQuantityObj != null) {
                if (currentQuantityObj instanceof Integer) {
                    currentQuantity = (Integer) currentQuantityObj;
                } else if (currentQuantityObj instanceof Long) {
                    currentQuantity = ((Long) currentQuantityObj).intValue();
                } else if (currentQuantityObj instanceof Double) {
                    currentQuantity = ((Double) currentQuantityObj).intValue();
                } else if (currentQuantityObj instanceof String) {
                    try {
                        currentQuantity = Integer.parseInt((String) currentQuantityObj);
                    } catch (NumberFormatException e) {
                        // Use default value
                    }
                } else if (currentQuantityObj instanceof Number) {
                    currentQuantity = ((Number) currentQuantityObj).intValue();
                }
            }
            
            // Ensure quantity is at least 1
            if (currentQuantity < 1) currentQuantity = 1;
            
            if (currentQuantity > 1) {
                int newQuantity = currentQuantity - 1;
                if (quantityChangeListener != null) {
                    quantityChangeListener.onQuantityChanged(position, newQuantity);
                }
            }
        });
        
        // Handle remove item
        holder.btnRemove.setOnClickListener(v -> {
            if (removeItemListener != null) {
                removeItemListener.onRemoveItem(position);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }
    
    /**
     * Returns the list of items in the adapter
     * @return List of items as maps
     */
    public List<Map<String, Object>> getItems() {
        return items;
    }

    /**
     * Updates the adapter's items with FoodItemModel objects and their quantities
     * 
     * @param foodItems List of FoodItemModel objects
     * @param quantities Map of FoodItemModel to their quantities
     */
    public void updateItems(List<com.example.hotelmanagement.models.FoodItemModel> foodItems, 
                            Map<com.example.hotelmanagement.models.FoodItemModel, Integer> quantities) {
        // Clear existing items
        items.clear();
        
        // Convert FoodItemModel objects to Map<String, Object> format
        for (com.example.hotelmanagement.models.FoodItemModel foodItem : foodItems) {
            Map<String, Object> item = new java.util.HashMap<>();
            item.put("id", foodItem.getItemId());
            item.put("name", foodItem.getName());
            item.put("price", foodItem.getPrice());
            item.put("description", foodItem.getDescription());
            item.put("category", foodItem.getCategory());
            item.put("imageUrl", foodItem.getImageUrl());
            item.put("quantity", quantities.getOrDefault(foodItem, 1));
            
            items.add(item);
        }
        
        // Notify the adapter that data has changed
        notifyDataSetChanged();
    }
    
    /**
     * Returns a list of selected FoodItemModel objects from the adapter's items
     * 
     * @return List of FoodItemModel objects
     */
    public List<com.example.hotelmanagement.models.FoodItemModel> getSelectedItems() {
        List<com.example.hotelmanagement.models.FoodItemModel> selectedItems = new java.util.ArrayList<>();
        
        for (Map<String, Object> item : items) {
            com.example.hotelmanagement.models.FoodItemModel foodItem = 
                new com.example.hotelmanagement.models.FoodItemModel(
                    (String) item.get("name"),
                    Double.parseDouble(item.get("price").toString()),
                    (String) item.get("description"),
                    (String) item.get("category"),
                    (String) item.get("imageUrl")
                );
            
            foodItem.setItemId((String) item.get("id"));
            selectedItems.add(foodItem);
        }
        
        return selectedItems;
    }
    
    /**
     * Returns a map of FoodItemModel to quantities
     * 
     * @return Map of FoodItemModel to Integer quantities
     */
    public Map<com.example.hotelmanagement.models.FoodItemModel, Integer> getItemQuantities() {
        Map<com.example.hotelmanagement.models.FoodItemModel, Integer> quantities = 
            new java.util.HashMap<>();
        
        for (Map<String, Object> item : items) {
            com.example.hotelmanagement.models.FoodItemModel foodItem = 
                new com.example.hotelmanagement.models.FoodItemModel(
                    (String) item.get("name"),
                    Double.parseDouble(item.get("price").toString()),
                    (String) item.get("description"),
                    (String) item.get("category"),
                    (String) item.get("imageUrl")
                );
            
            foodItem.setItemId((String) item.get("id"));
            
            // Get quantity with proper type handling
            int quantity = 1; // Default value
            Object quantityObj = item.get("quantity");
            
            if (quantityObj != null) {
                if (quantityObj instanceof Integer) {
                    quantity = (Integer) quantityObj;
                } else if (quantityObj instanceof Long) {
                    quantity = ((Long) quantityObj).intValue();
                } else if (quantityObj instanceof Double) {
                    quantity = ((Double) quantityObj).intValue();
                } else if (quantityObj instanceof String) {
                    try {
                        quantity = Integer.parseInt((String) quantityObj);
                    } catch (NumberFormatException e) {
                        // Use default value
                    }
                } else if (quantityObj instanceof Number) {
                    quantity = ((Number) quantityObj).intValue();
                }
            }
            
            quantities.put(foodItem, quantity);
        }
        
        return quantities;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName;
        TextView tvPrice;
        TextView tvQuantity;
        TextView tvSubtotal;
        ImageButton btnDecrease;
        ImageButton btnIncrease;
        ImageButton btnRemove;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvName);
            tvPrice = itemView.findViewById(R.id.tvPrice);
            tvQuantity = itemView.findViewById(R.id.tvQuantity);
            tvSubtotal = itemView.findViewById(R.id.tvSubtotal);
            btnDecrease = itemView.findViewById(R.id.btnDecrease);
            btnIncrease = itemView.findViewById(R.id.btnIncrease);
            btnRemove = itemView.findViewById(R.id.btnRemove);
        }
    }
} 