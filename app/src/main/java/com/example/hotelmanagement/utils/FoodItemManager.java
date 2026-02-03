package com.example.hotelmanagement.utils;

import android.content.Context;
import android.util.Log;

import com.example.hotelmanagement.adapters.MenuPagerAdapter;
import com.example.hotelmanagement.database.FoodSQLiteHelper;
import com.example.hotelmanagement.models.FoodItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Singleton manager class that centralizes food item management
 * and synchronizes between menu management and food ordering.
 */
public class FoodItemManager {
    private static final String TAG = "FoodItemManager";
    private static FoodItemManager instance;
    
    // Caches of food items
    private List<FoodItem> availableFoodItems = new ArrayList<>();
    private final Map<String, List<FoodItem>> foodItemsByCategory = new HashMap<>();
    
    // Database helper
    private FoodSQLiteHelper databaseHelper;
    
    // Listeners for food item changes
    private final List<FoodItemUpdateListener> listeners = new CopyOnWriteArrayList<>();
    
    /**
     * Interface for notifying components about food item updates
     */
    public interface FoodItemUpdateListener {
        void onFoodItemsUpdated(List<FoodItem> updatedItems);
        void onFoodItemAdded(FoodItem item);
        void onFoodItemRemoved(FoodItem item);
        void onFoodItemModified(FoodItem item);
    }
    
    /**
     * Private constructor for singleton pattern
     */
    private FoodItemManager() {
        // Private constructor to enforce singleton pattern
    }
    
    /**
     * Get the singleton instance
     */
    public static synchronized FoodItemManager getInstance() {
        if (instance == null) {
            instance = new FoodItemManager();
        }
        return instance;
    }
    
    /**
     * Initialize with a context
     */
    public void initialize(Context context) {
        if (databaseHelper == null) {
            databaseHelper = new FoodSQLiteHelper(context.getApplicationContext());
            refreshFoodItems();
        }
    }
    
    /**
     * Register a listener for food item updates
     */
    public void registerListener(FoodItemUpdateListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }
    
    /**
     * Unregister a listener
     */
    public void unregisterListener(FoodItemUpdateListener listener) {
        listeners.remove(listener);
    }
    
    /**
     * Refresh all food items from the database
     */
    public void refreshFoodItems() {
        if (databaseHelper == null) {
            Log.e(TAG, "Database helper not initialized");
            return;
        }
        
        databaseHelper.getAllFoodItems(new FoodSQLiteHelper.OnFoodItemsLoadedListener() {
            @Override
            public void onFoodItemsLoaded(List<FoodItem> items) {
                handleFoodItemsLoaded(items);
            }
            
            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error loading food items: " + e.getMessage());
            }
        });
    }
    
    /**
     * Get all available food items
     */
    public List<FoodItem> getAllFoodItems() {
        return new ArrayList<>(availableFoodItems);
    }
    
    /**
     * Get food items by category
     */
    public List<FoodItem> getFoodItemsByCategory(String category) {
        if (foodItemsByCategory.containsKey(category)) {
            return new ArrayList<>(foodItemsByCategory.get(category));
        }
        return new ArrayList<>();
    }
    
    /**
     * Add a new food item
     */
    public void addFoodItem(FoodItem item, FoodItemOperationCallback callback) {
        if (databaseHelper == null) {
            if (callback != null) {
                callback.onError(new IllegalStateException("Database helper not initialized"));
            }
            return;
        }
        
        databaseHelper.saveFoodItem(item, new FoodSQLiteHelper.FirebaseCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                // Update local cache
                availableFoodItems.add(item);
                
                // Update category cache
                String category = item.getCategory();
                if (!foodItemsByCategory.containsKey(category)) {
                    foodItemsByCategory.put(category, new ArrayList<>());
                }
                foodItemsByCategory.get(category).add(item);
                
                // Notify listeners
                for (FoodItemUpdateListener listener : listeners) {
                    listener.onFoodItemAdded(item);
                    listener.onFoodItemsUpdated(availableFoodItems);
                }
                
                if (callback != null) {
                    callback.onSuccess();
                }
            }
            
            @Override
            public void onError(Exception e) {
                if (callback != null) {
                    callback.onError(e);
                }
            }
        });
    }
    
    /**
     * Remove a food item
     */
    public void removeFoodItem(FoodItem item, FoodItemOperationCallback callback) {
        if (databaseHelper == null) {
            if (callback != null) {
                callback.onError(new IllegalStateException("Database helper not initialized"));
            }
            return;
        }
        
        databaseHelper.deleteFoodItem(item.getId(), new FoodSQLiteHelper.FirebaseCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                // Update local cache
                availableFoodItems.remove(item);
                
                // Update category cache
                String category = item.getCategory();
                if (foodItemsByCategory.containsKey(category)) {
                    foodItemsByCategory.get(category).remove(item);
                }
                
                // Notify listeners
                for (FoodItemUpdateListener listener : listeners) {
                    listener.onFoodItemRemoved(item);
                    listener.onFoodItemsUpdated(availableFoodItems);
                }
                
                if (callback != null) {
                    callback.onSuccess();
                }
            }
            
            @Override
            public void onError(Exception e) {
                if (callback != null) {
                    callback.onError(e);
                }
            }
        });
    }
    
    /**
     * Update a food item
     */
    public void updateFoodItem(FoodItem item, FoodItemOperationCallback callback) {
        if (databaseHelper == null) {
            if (callback != null) {
                callback.onError(new IllegalStateException("Database helper not initialized"));
            }
            return;
        }
        
        databaseHelper.updateFoodItem(item, new FoodSQLiteHelper.OnFoodItemUpdatedListener() {
            @Override
            public void onFoodItemUpdated(FoodItem foodItem) {
                // Update local cache
                for (int i = 0; i < availableFoodItems.size(); i++) {
                    if (availableFoodItems.get(i).getId().equals(item.getId())) {
                        availableFoodItems.set(i, item);
                        break;
                    }
                }
                
                // Update category cache
                String category = item.getCategory();
                if (foodItemsByCategory.containsKey(category)) {
                    List<FoodItem> categoryItems = foodItemsByCategory.get(category);
                    for (int i = 0; i < categoryItems.size(); i++) {
                        if (categoryItems.get(i).getId().equals(item.getId())) {
                            categoryItems.set(i, item);
                            break;
                        }
                    }
                }
                
                // Notify listeners
                for (FoodItemUpdateListener listener : listeners) {
                    listener.onFoodItemModified(item);
                    listener.onFoodItemsUpdated(availableFoodItems);
                }
                
                if (callback != null) {
                    callback.onSuccess();
                }
            }
            
            @Override
            public void onError(Exception e) {
                if (callback != null) {
                    callback.onError(e);
                }
            }
        });
    }
    
    /**
     * Check if a food item exists
     */
    public boolean foodItemExists(String id) {
        for (FoodItem item : availableFoodItems) {
            if (item.getId().equals(id)) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * Get a food item by ID
     */
    public FoodItem getFoodItemById(String id) {
        for (FoodItem item : availableFoodItems) {
            if (item.getId().equals(id)) {
                return item;
            }
        }
        return null;
    }
    
    /**
     * Handle food items loaded from database
     */
    private void handleFoodItemsLoaded(List<FoodItem> items) {
        // Clear existing caches
        availableFoodItems.clear();
        foodItemsByCategory.clear();
        
        if (items != null) {
            // Update available items cache
            availableFoodItems.addAll(items);
            
            // Organize by category
            for (FoodItem item : items) {
                String category = item.getCategory();
                if (!foodItemsByCategory.containsKey(category)) {
                    foodItemsByCategory.put(category, new ArrayList<>());
                }
                foodItemsByCategory.get(category).add(item);
            }
        }
        
        // Notify listeners of update
        for (FoodItemUpdateListener listener : listeners) {
            listener.onFoodItemsUpdated(availableFoodItems);
        }
    }
    
    /**
     * Callback interface for food item operations
     */
    public interface FoodItemOperationCallback {
        void onSuccess();
        void onError(Exception e);
    }
} 