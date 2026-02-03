package com.example.hotelmanagement.database;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.hotelmanagement.models.FoodItem;
import com.example.hotelmanagement.models.LocalizedMenuItem;
import com.example.hotelmanagement.utils.IndianFoodMenuGenerator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.UUID;

/**
 * SQLite implementation of food item management to replace Firebase.
 * Provides a similar interface to FoodFirebaseHelper for compatibility.
 */
public class FoodSQLiteHelper {
    private static final String TAG = "FoodSQLiteHelper";
    
    private final Context context;
    private final FoodItemDBHelper dbHelper;
    private final Executor executor;
    private final Handler mainHandler;
    
    // Maps to store category listeners
    private final Map<String, List<OnFoodItemsLoadedListener>> categoryListeners = new HashMap<>();
    
    public FoodSQLiteHelper(Context context) {
        this.context = context;
        this.dbHelper = FoodItemDBHelper.getInstance(context);
        this.executor = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }
    
    /**
     * Get all food items from SQLite database
     */
    public void getAllFoodItems(OnFoodItemsLoadedListener listener) {
        executor.execute(() -> {
            try {
                List<FoodItem> foodItems = dbHelper.getAllFoodItems();
                
                // If the database is empty, add sample data
                if (foodItems.isEmpty()) {
                    Log.d(TAG, "Food items database is empty. Adding sample data...");
                    addSampleFoodItems(listener);
                    return;
                }
                
                // Return the results on the main thread
                mainHandler.post(() -> listener.onFoodItemsLoaded(foodItems));
            } catch (Exception e) {
                Log.e(TAG, "Error getting all food items", e);
                mainHandler.post(() -> listener.onError(e));
            }
        });
    }
    
    /**
     * Get food items by category
     */
    public void getFoodItemsByCategory(String category, OnFoodItemsLoadedListener listener) {
        executor.execute(() -> {
            try {
                List<FoodItem> foodItems = dbHelper.getFoodItemsByCategory(category);
                
                // Return the results on the main thread
                mainHandler.post(() -> listener.onFoodItemsLoaded(foodItems));
            } catch (Exception e) {
                Log.e(TAG, "Error getting food items by category", e);
                mainHandler.post(() -> listener.onError(e));
            }
        });
    }
    
    /**
     * Get a single food item by id
     */
    public void getFoodItem(String id, OnFoodItemLoadedListener listener) {
        executor.execute(() -> {
            try {
                FoodItem foodItem = dbHelper.getFoodItem(id);
                
                // Return the results on the main thread
                if (foodItem != null) {
                    mainHandler.post(() -> listener.onSuccess(foodItem));
                } else {
                    mainHandler.post(() -> listener.onError(new Exception("Food item not found")));
                }
            } catch (Exception e) {
                Log.e(TAG, "Error getting food item", e);
                mainHandler.post(() -> listener.onError(e));
            }
        });
    }
    
    /**
     * Save a food item to the database
     */
    public void saveFoodItem(FoodItem foodItem, FirebaseCallback<Void> callback) {
        executor.execute(() -> {
            try {
                boolean success = dbHelper.addFoodItem(foodItem);
                
                // Return the results on the main thread
                if (success) {
                    mainHandler.post(() -> callback.onSuccess(null));
                } else {
                    mainHandler.post(() -> callback.onError(new Exception("Failed to add food item")));
                }
            } catch (Exception e) {
                Log.e(TAG, "Error saving food item", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }
    
    /**
     * Update a food item in the database
     */
    public void updateFoodItem(FoodItem foodItem, OnFoodItemUpdatedListener listener) {
        executor.execute(() -> {
            try {
                boolean success = dbHelper.updateFoodItem(foodItem);
                
                // Return the results on the main thread
                if (success) {
                    mainHandler.post(() -> listener.onFoodItemUpdated(foodItem));
                } else {
                    mainHandler.post(() -> listener.onError(new Exception("Failed to update food item")));
                }
            } catch (Exception e) {
                Log.e(TAG, "Error updating food item", e);
                mainHandler.post(() -> listener.onError(e));
            }
        });
    }
    
    /**
     * Delete a food item from the database
     */
    public void deleteFoodItem(String id, FirebaseCallback<Void> callback) {
        executor.execute(() -> {
            try {
                boolean success = dbHelper.deleteFoodItem(id);
                
                // Return the results on the main thread
                if (success) {
                    mainHandler.post(() -> callback.onSuccess(null));
                } else {
                    mainHandler.post(() -> callback.onError(new Exception("Failed to delete food item")));
                }
            } catch (Exception e) {
                Log.e(TAG, "Error deleting food item", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }
    
    /**
     * Delete a food item from the database (alternate interface)
     */
    public void deleteFoodItem(String id, OnFoodItemDeletedListener listener) {
        deleteFoodItem(id, new FirebaseCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                listener.onFoodItemDeleted();
            }
            
            @Override
            public void onError(Exception e) {
                listener.onError(e);
            }
        });
    }
    
    /**
     * Check if a food item with the given name exists
     */
    public void checkFoodItemNameExists(String name, FoodNameExistsCallback callback) {
        executor.execute(() -> {
            try {
                boolean exists = dbHelper.checkFoodItemNameExists(name);
                
                // Return the results on the main thread
                mainHandler.post(() -> callback.onResult(exists));
            } catch (Exception e) {
                Log.e(TAG, "Error checking if food item name exists", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }
    
    /**
     * Check if a food item with the given name exists, excluding a specific ID
     */
    public void checkFoodItemNameExistsExcludingCurrent(String name, String currentItemId, FoodNameExistsCallback callback) {
        executor.execute(() -> {
            try {
                boolean exists = dbHelper.checkFoodItemNameExistsExcludingCurrent(name, currentItemId);
                
                // Return the results on the main thread
                mainHandler.post(() -> callback.onResult(exists));
            } catch (Exception e) {
                Log.e(TAG, "Error checking if food item name exists excluding current", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }
    
    /**
     * Add a listener for food items in a specific category
     */
    public void addCategoryItemsListener(String category, OnFoodItemsLoadedListener listener) {
        // Add the listener to the map
        if (!categoryListeners.containsKey(category)) {
            categoryListeners.put(category, new ArrayList<>());
        }
        categoryListeners.get(category).add(listener);
        
        // Load the items immediately
        getFoodItemsByCategory(category, listener);
    }
    
    /**
     * Remove a category listener
     */
    public void removeCategoryItemsListener(String category) {
        categoryListeners.remove(category);
    }
    
    /**
     * Remove all listeners
     */
    public void removeAllListeners() {
        categoryListeners.clear();
    }
    
    /**
     * Clean up resources
     */
    public void cleanup() {
        // Nothing to clean up for SQLite
    }
    
    /**
     * Create sample food items in the database
     */
    public void createSampleFoodItems(FirebaseCallback<String> callback) {
        executor.execute(() -> {
            try {
                List<FoodItem> sampleItems = get50IndianFoodItems();
                boolean allSuccessful = true;
                
                for (FoodItem item : sampleItems) {
                    boolean success = dbHelper.addFoodItem(item);
                    if (!success) {
                        allSuccessful = false;
                    }
                }
                
                // Return the results on the main thread
                if (allSuccessful) {
                    mainHandler.post(() -> callback.onSuccess("Successfully added Indian food items"));
                } else {
                    mainHandler.post(() -> callback.onSuccess("Added some Indian food items, but some failed"));
                }
            } catch (Exception e) {
                Log.e(TAG, "Error creating sample food items", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }
    
    /**
     * Add sample food items if the database is empty
     */
    private void addSampleFoodItems(OnFoodItemsLoadedListener callback) {
        executor.execute(() -> {
            try {
                // Only add Indian food items, skip continental food items
                List<FoodItem> indianItems = get50IndianFoodItems();
                
                // Use only Indian items
                List<FoodItem> allItems = new ArrayList<>(indianItems);
                
                Log.d(TAG, "Adding " + allItems.size() + " Indian food items to the database");
                
                for (FoodItem item : allItems) {
                    dbHelper.addFoodItem(item);
                }
                
                // Return the updated list
                List<FoodItem> updatedItems = dbHelper.getAllFoodItems();
                mainHandler.post(() -> callback.onFoodItemsLoaded(updatedItems));
            } catch (Exception e) {
                Log.e(TAG, "Error adding sample food items", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }
    
    /**
     * Add 50 Indian food items to the database
     */
    public void add50IndianFoodItems(FirebaseCallback<String> callback) {
        executor.execute(() -> {
            try {
                List<FoodItem> indianFoodItems = get50IndianFoodItems();
                boolean allSuccessful = true;
                
                for (FoodItem item : indianFoodItems) {
                    boolean success = dbHelper.addFoodItem(item);
                    if (!success) {
                        allSuccessful = false;
                    }
                }
                
                // Return the results on the main thread
                if (allSuccessful) {
                    mainHandler.post(() -> callback.onSuccess("Successfully added Indian food items"));
                } else {
                    mainHandler.post(() -> callback.onSuccess("Added some Indian food items, but some failed"));
                }
            } catch (Exception e) {
                Log.e(TAG, "Error adding Indian food items", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }
    
    /**
     * Get a list of sample food items
     */
    private List<FoodItem> getSampleFoodItems() {
        List<FoodItem> items = new ArrayList<>();
        
        items.add(new LocalizedMenuItem("b1", "Continental Breakfast", 12.99, "Breakfast", "", true, "A hearty start to your day with eggs, toast, bacon, and fresh fruit."));
        items.add(new LocalizedMenuItem("b2", "Pancake Stack", 8.99, "Breakfast", "", true, "Fluffy pancakes served with maple syrup and butter."));
        items.add(new LocalizedMenuItem("b3", "Avocado Toast", 10.99, "Breakfast", "", true, "Toasted artisan bread topped with avocado, poached eggs, and microgreens."));
        
        items.add(new LocalizedMenuItem("s1", "Caesar Salad", 9.99, "Starter", "", true, "Crisp romaine lettuce, croutons, parmesan cheese with Caesar dressing."));
        items.add(new LocalizedMenuItem("s2", "Garlic Bread", 5.99, "Starter", "", true, "Toasted bread with garlic butter and herbs."));
        items.add(new LocalizedMenuItem("s3", "Bruschetta", 7.99, "Starter", "", true, "Toasted bread topped with tomatoes, garlic, and fresh basil."));
        
        items.add(new LocalizedMenuItem("m1", "Grilled Salmon", 24.99, "Main Course", "", true, "Fresh salmon fillet grilled to perfection, served with seasonal vegetables."));
        items.add(new LocalizedMenuItem("m2", "Chicken Alfredo Pasta", 18.99, "Main Course", "", true, "Creamy Alfredo sauce with grilled chicken over fettuccine pasta."));
        items.add(new LocalizedMenuItem("m3", "Vegetable Stir Fry", 15.99, "Main Course", "", true, "Assorted fresh vegetables stir-fried in a savory sauce, served with rice."));
        
        items.add(new LocalizedMenuItem("d1", "Chocolate Cake", 7.99, "Dessert", "", true, "Rich chocolate cake with a molten center, served with vanilla ice cream."));
        items.add(new LocalizedMenuItem("d2", "Cheesecake", 8.99, "Dessert", "", true, "Creamy cheesecake with a graham cracker crust, topped with berry compote."));
        items.add(new LocalizedMenuItem("d3", "Fruit Parfait", 6.99, "Dessert", "", true, "Layers of yogurt, granola, and fresh seasonal fruits."));
        
        return items;
    }
    
    /**
     * Get a list of 50 Indian food items
     */
    private List<FoodItem> get50IndianFoodItems() {
        List<FoodItem> items = new ArrayList<>();
        
        // Add Indian breakfast items
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Masala Dosa", 120.00, "Breakfast", "", true, 
            "Crispy rice and lentil crepe filled with spiced potato masala, served with coconut chutney and sambar"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Idli Sambar", 80.00, "Breakfast", "", true, 
            "Soft steamed rice cakes served with lentil soup and coconut chutney"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Aloo Paratha", 90.00, "Breakfast", "", true, 
            "Whole wheat flatbread stuffed with spiced potato filling, served with yogurt and pickle"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Poha", 70.00, "Breakfast", "", true, 
            "Flattened rice cooked with onions, peas, and spices, garnished with fresh coriander and lemon"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Chole Bhature", 150.00, "Breakfast", "", true, 
            "Deep-fried bread served with spicy chickpea curry, pickled onions, and yogurt"));
            
        // Add Indian starter items    
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Paneer Tikka", 220.00, "Starter", "", true, 
            "Cubes of cottage cheese marinated in yogurt and spices, grilled in tandoor"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Samosa", 50.00, "Starter", "", true, 
            "Triangular pastry filled with spiced potatoes and peas, served with mint and tamarind chutney"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Onion Bhaji", 100.00, "Starter", "", true, 
            "Crispy onion fritters made with gram flour and spices"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Paani Puri", 80.00, "Starter", "", true, 
            "Hollow crispy puri filled with spiced water, tamarind chutney, and potato"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Dahi Puri", 90.00, "Starter", "", true, 
            "Crispy puris topped with potatoes, yogurt, tamarind chutney, and sev"));
            
        // Add Indian main course items
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Butter Chicken", 280.00, "Main Course", "", true, 
            "Tandoori chicken cooked in rich tomato, butter, and cream sauce"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Palak Paneer", 240.00, "Main Course", "", true, 
            "Cottage cheese cubes in a creamy spinach gravy"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Chicken Biryani", 260.00, "Main Course", "", true, 
            "Fragrant rice layered with spiced chicken and cooked on dum, served with raita"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Dal Makhani", 200.00, "Main Course", "", true, 
            "Black lentils and kidney beans slow-cooked with butter and cream"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Chana Masala", 180.00, "Main Course", "", true, 
            "Chickpeas cooked in a spicy tomato-based gravy"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Malai Kofta", 250.00, "Main Course", "", true, 
            "Deep-fried paneer balls in a rich and creamy tomato gravy"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Rogan Josh", 290.00, "Main Course", "", true, 
            "Aromatic Kashmiri lamb curry cooked with a blend of spices"));
            
        // Add Indian bread items
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Butter Naan", 40.00, "Breads", "", true, 
            "Soft leavened flatbread brushed with butter"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Garlic Naan", 50.00, "Breads", "", true, 
            "Soft flatbread topped with garlic and butter"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Tandoori Roti", 25.00, "Breads", "", true, 
            "Whole wheat flatbread baked in tandoor"));
            
        // Add Indian dessert items
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Gulab Jamun", 120.00, "Dessert", "", true, 
            "Deep-fried milk solids soaked in sugar syrup, flavored with cardamom and rose water"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Rasmalai", 140.00, "Dessert", "", true, 
            "Soft cottage cheese dumplings soaked in sweetened, thickened milk"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Kulfi", 90.00, "Dessert", "", true, 
            "Traditional Indian ice cream flavored with cardamom, saffron, and pistachios"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Jalebi", 100.00, "Dessert", "", true, 
            "Deep-fried batter soaked in sugar syrup, served hot"));
            
        // Add a few Indian drinks
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Masala Chai", 30.00, "Drinks", "", true, 
            "Spiced tea made with milk, cardamom, cinnamon, and other spices"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Lassi", 60.00, "Drinks", "", true, 
            "Yogurt-based drink that can be sweet or savory, flavored with fruits or spices"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Mango Shake", 70.00, "Drinks", "", true, 
            "Fresh mango blended with milk and sugar"));
            
        return items;
    }
    
    /**
     * Upload a food image to local storage and save the path to the database
     * This replaces Firebase Storage upload with local storage
     */
    public void uploadFoodImage(Uri imageUri, String itemId, StringCallback callback) {
        if (imageUri == null) {
            callback.onError(new IllegalArgumentException("Image URI cannot be null"));
            return;
        }

        executor.execute(() -> {
            try {
                // Create a unique filename based on the item ID or a new UUID
                String filename = itemId != null ? itemId : UUID.randomUUID().toString();
                filename += ".jpg";
                
                // Get a bitmap from the URI
                android.graphics.Bitmap bitmap = android.provider.MediaStore.Images.Media.getBitmap(
                        context.getContentResolver(), imageUri);
                
                // Use ImageDBHelper to save the image
                ImageDBHelper imageHelper = ImageDBHelper.getInstance(context);
                String localPath = "file://" + context.getFilesDir().getAbsolutePath() + "/" + filename;
                
                boolean saved = imageHelper.saveImage(filename, bitmap, localPath);
                
                if (saved) {
                    mainHandler.post(() -> callback.onSuccess(localPath));
                } else {
                    mainHandler.post(() -> callback.onError(new Exception("Failed to save image")));
                }
            } catch (Exception e) {
                Log.e(TAG, "Error uploading food image: " + e.getMessage(), e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }
    
    /**
     * Ensure a food item has an image by providing a default one based on category if needed
     */
    public void ensureFoodItemHasImage(FoodItem foodItem, StringCallback callback) {
        if (foodItem == null) {
            callback.onError(new IllegalArgumentException("Food item cannot be null"));
            return;
        }
        
        // If the food item already has an image URL, just return it
        if (foodItem.getImageUrl() != null && !foodItem.getImageUrl().isEmpty()) {
            callback.onSuccess(foodItem.getImageUrl());
            return;
        }
        
        executor.execute(() -> {
            try {
                // Check if we have a stored image for this food item by name
                ImageDBHelper imageHelper = ImageDBHelper.getInstance(context);
                android.graphics.Bitmap existingImage = imageHelper.getImage(foodItem.getName());
                
                if (existingImage != null) {
                    // We already have an image for this food item
                    String localPath = "file://" + context.getFilesDir().getAbsolutePath() + "/" + 
                                      foodItem.getId() + ".jpg";
                    mainHandler.post(() -> callback.onSuccess(localPath));
                    return;
                }
                
                // No existing image, use a category-based default
                String defaultImageUrl = getDefaultImageUrlForCategory(foodItem.getCategory());
                
                // Save the default image for future use
                try {
                    // Download the image from the URL using a utility
                    com.example.hotelmanagement.utils.FoodImageDownloader downloader = 
                            new com.example.hotelmanagement.utils.FoodImageDownloader(context);
                    
                    downloader.downloadImageForSingleFood(foodItem, new com.example.hotelmanagement.utils.FoodImageDownloader.ImageSingleDownloadCallback() {
                        @Override
                        public void onImageDownloaded(android.graphics.Bitmap bitmap, String imageUrl) {
                            // Save the downloaded image
                            boolean saved = imageHelper.saveImage(foodItem.getName(), bitmap, imageUrl);
                            
                            if (saved) {
                                mainHandler.post(() -> callback.onSuccess(imageUrl));
                            } else {
                                mainHandler.post(() -> callback.onSuccess(defaultImageUrl));
                            }
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            mainHandler.post(() -> callback.onSuccess(defaultImageUrl));
                        }
                    });
                } catch (Exception e) {
                    // If download fails, just use the default URL
                    mainHandler.post(() -> callback.onSuccess(defaultImageUrl));
                }
            } catch (Exception e) {
                Log.e(TAG, "Error ensuring food item has image: " + e.getMessage(), e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }
    
    /**
     * Get a default image URL for a specific category
     */
    private String getDefaultImageUrlForCategory(String category) {
        if (category == null) {
            return "file:///android_asset/default_food.jpg";
        }
        
        String lowerCategory = category.toLowerCase();
        
        if (lowerCategory.contains("breakfast")) {
            return "file:///android_asset/default_breakfast.jpg";
        } else if (lowerCategory.contains("starter") || lowerCategory.contains("appetizer")) {
            return "file:///android_asset/default_starter.jpg";
        } else if (lowerCategory.contains("main") || lowerCategory.contains("course")) {
            return "file:///android_asset/default_main_course.jpg";
        } else if (lowerCategory.contains("bread")) {
            return "file:///android_asset/default_bread.jpg";
        } else if (lowerCategory.contains("dessert") || lowerCategory.contains("sweet")) {
            return "file:///android_asset/default_dessert.jpg";
        } else if (lowerCategory.contains("drink") || lowerCategory.contains("beverage")) {
            return "file:///android_asset/default_drink.jpg";
        } else if (lowerCategory.contains("snack") || lowerCategory.contains("side")) {
            return "file:///android_asset/default_snack.jpg";
        } else {
            return "file:///android_asset/default_food.jpg";
        }
    }
    
    /**
     * Clear all food items from the database
     */
    public void clearAllFoodItems(FirebaseCallback<Void> callback) {
        executor.execute(() -> {
            try {
                boolean success = dbHelper.clearAllFoodItems();
                
                // Return the results on the main thread
                if (success) {
                    mainHandler.post(() -> callback.onSuccess(null));
                } else {
                    mainHandler.post(() -> callback.onError(new Exception("Failed to clear food items")));
                }
            } catch (Exception e) {
                Log.e(TAG, "Error clearing food items", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }
    
    // Callback interfaces
    
    public interface OnFoodItemsLoadedListener {
        void onFoodItemsLoaded(List<FoodItem> items);
        void onError(Exception e);
    }
    
    public interface OnFoodItemLoadedListener {
        void onSuccess(FoodItem item);
        void onError(Exception e);
    }
    
    public interface OnFoodItemUpdatedListener {
        void onFoodItemUpdated(FoodItem foodItem);
        void onError(Exception e);
    }
    
    public interface OnFoodItemDeletedListener {
        void onFoodItemDeleted();
        void onError(Exception e);
    }
    
    public interface FirebaseCallback<T> {
        void onSuccess(T result);
        void onError(Exception e);
    }
    
    public interface FoodNameExistsCallback {
        void onResult(boolean exists);
        void onError(Exception e);
    }
    
    /**
     * Callback interface for string results (for image URLs)
     */
    public interface StringCallback {
        void onSuccess(String result);
        void onError(Exception e);
    }
} 