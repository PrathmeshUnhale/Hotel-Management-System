package com.example.hotelmanagement.utils;

import android.util.Log;

import com.example.hotelmanagement.firebase.FoodFirebaseHelper;
import com.example.hotelmanagement.models.FoodItem;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Utility class for handling food item images
 */
public class FoodImageHelper {
    private static final String TAG = "FoodImageHelper";
    
    /**
     * Updates all food items with appropriate images based on their names
     * Images are fetched from the web and stored in Firebase Storage
     * @param callback Callback to handle completion
     */
    public static void updateAllFoodItemsWithImages(FoodFirebaseHelper.FirebaseCallback<String> callback) {
        FoodFirebaseHelper firebaseHelper = new FoodFirebaseHelper();
        
        firebaseHelper.getAllFoodItems(new FoodFirebaseHelper.FoodItemsCallback() {
            @Override
            public void onSuccess(java.util.List<FoodItem> items) {
                if (items == null || items.isEmpty()) {
                    callback.onSuccess("No food items found to update");
                    return;
                }
                
                final int[] itemsProcessed = {0};
                final int totalItems = items.size();
                final AtomicInteger updatedItems = new AtomicInteger(0);
                
                // Get predefined image map
                Map<String, String> imageMap = IndianFoodMenuGenerator.getImageUrlMap();
                
                // Process each food item
                for (FoodItem item : items) {
                    // Skip items that already have valid image URLs
                    if (item.getImageUrl() != null && 
                        !item.getImageUrl().isEmpty() && 
                        (item.getImageUrl().startsWith("https://") || item.getImageUrl().startsWith("http://"))) {
                        
                        itemsProcessed[0]++;
                        checkCompletion(itemsProcessed[0], totalItems, updatedItems.get(), callback);
                        continue;
                    }
                    
                    // Try to find an image URL for this food item
                    String imageUrl = findImageForFoodItem(item.getName(), item.getCategory(), imageMap);
                    
                    if (imageUrl != null && !imageUrl.isEmpty()) {
                        // Update the food item with the new image URL
                        item.setImageUrl(imageUrl);
                        
                        // Save the updated item to Firebase
                        firebaseHelper.saveFoodItem(item, new FoodFirebaseHelper.FirebaseCallback<Void>() {
                            @Override
                            public void onSuccess(Void result) {
                                Log.d(TAG, "Successfully updated image for: " + item.getName());
                                updatedItems.incrementAndGet();
                                itemsProcessed[0]++;
                                checkCompletion(itemsProcessed[0], totalItems, updatedItems.get(), callback);
                            }
                            
                            @Override
                            public void onError(Exception e) {
                                Log.e(TAG, "Error updating image for " + item.getName() + ": " + e.getMessage());
                                itemsProcessed[0]++;
                                checkCompletion(itemsProcessed[0], totalItems, updatedItems.get(), callback);
                            }
                        });
                    } else {
                        // Couldn't find an image for this food item
                        Log.w(TAG, "No image found for food item: " + item.getName());
                        itemsProcessed[0]++;
                        checkCompletion(itemsProcessed[0], totalItems, updatedItems.get(), callback);
                    }
                }
            }
            
            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error getting food items: " + e.getMessage());
                callback.onError(e);
            }
        });
    }
    
    /**
     * Check if all items have been processed and call the callback if so
     */
    private static void checkCompletion(int processed, int total, int updated, 
                                      FoodFirebaseHelper.FirebaseCallback<String> callback) {
        if (processed >= total) {
            callback.onSuccess("Updated " + updated + " food items with images");
        }
    }
    
    /**
     * Find an appropriate image URL for a food item based on its name and category
     * @param foodName The name of the food item
     * @param category The category of the food item
     * @param imageMap A map of food names to image URLs
     * @return The URL of an appropriate image, or null if none found
     */
    private static String findImageForFoodItem(String foodName, String category, Map<String, String> imageMap) {
        if (foodName == null || foodName.isEmpty()) {
            return null;
        }
        
        String name = foodName.toLowerCase();
        
        // Check if we have a direct match in the predefined image map
        for (Map.Entry<String, String> entry : imageMap.entrySet()) {
            if (entry.getKey().toLowerCase().equals(name)) {
                return entry.getValue();
            }
        }
        
        // Check for partial matches
        for (Map.Entry<String, String> entry : imageMap.entrySet()) {
            if (name.contains(entry.getKey().toLowerCase()) || 
                entry.getKey().toLowerCase().contains(name)) {
                return entry.getValue();
            }
        }
        
        // If no match found, use a default image based on category
        return IndianFoodMenuGenerator.getDefaultImageForCategory(category);
    }
    
    /**
     * Create an online search URL to find images for a food item.
     * This can be used for displaying search results in a WebView if needed.
     * @param foodName The name of the food item
     * @return A URL for searching for images of this food item
     */
    public static String createImageSearchUrl(String foodName) {
        if (foodName == null || foodName.isEmpty()) {
            return "https://www.google.com/search?q=food&tbm=isch";
        }
        
        String encodedName = foodName.replace(" ", "+");
        return "https://www.google.com/search?q=" + encodedName + "+food&tbm=isch";
    }
} 