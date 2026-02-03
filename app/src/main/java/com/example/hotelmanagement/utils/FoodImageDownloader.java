package com.example.hotelmanagement.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.ImageRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.example.hotelmanagement.database.FoodSQLiteHelper;
import com.example.hotelmanagement.database.ImageDBHelper;
import com.example.hotelmanagement.models.FoodItem;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Utility class for downloading food item images from the internet
 */
public class FoodImageDownloader {
    private static final String TAG = "FoodImageDownloader";
    
    // Google Custom Search API details
    private static final String API_KEY = "YOUR_API_KEY"; // You will need to replace this with your own API key
    private static final String SEARCH_ENGINE_ID = "YOUR_SEARCH_ENGINE_ID"; // You will need to replace this with your own search engine ID
    private static final String SEARCH_API_URL = "https://www.googleapis.com/customsearch/v1";
    
    // Fallback API - use unsplash.com for image search - update with more reliable URL
    private static final String UNSPLASH_API_URL = "https://source.unsplash.com/featured/?";
    
    // Direct image URLs for different food categories as fallback
    private static final Map<String, String> DEFAULT_FOOD_IMAGES = new HashMap<String, String>() {{
        put("Breakfast", "https://images.unsplash.com/photo-1533089860892-a9c9bd4562ec?w=600");
        put("Starter", "https://images.unsplash.com/photo-1541014741259-de529411b96a?w=600");
        put("Main Course", "https://images.unsplash.com/photo-1512058564366-18510be2db19?w=600");
        put("Breads", "https://images.unsplash.com/photo-1509440159596-0249088772ff?w=600");
        put("Dessert", "https://images.unsplash.com/photo-1563729784474-d77dbb933a9e?w=600");
        put("Drinks", "https://images.unsplash.com/photo-1544145945-f90425340c7e?w=600");
        put("Snacks", "https://images.unsplash.com/photo-1621939514649-280e2ee25f60?w=600");
    }};
    
    private final Context context;
    private final RequestQueue requestQueue;
    private final ImageDBHelper imageDBHelper;
    private final Executor executor;
    private final Handler mainHandler;
    
    // Track images being processed to avoid duplicates
    private final Set<String> processingFoodNames = new HashSet<>();
    
    // Cache of used URLs to avoid assigning the same image to different foods
    private final Set<String> usedImageUrls = new HashSet<>();
    
    /**
     * Callback interface for image download operations
     */
    public interface ImageDownloadCallback {
        void onSuccess(String message);
        void onError(Exception e);
        void onProgress(int current, int total);
    }
    
    public FoodImageDownloader(Context context) {
        this.context = context;
        this.requestQueue = Volley.newRequestQueue(context);
        this.imageDBHelper = ImageDBHelper.getInstance(context);
        this.executor = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }
    
    /**
     * Download images for all food items
     * 
     * @param callback Callback to handle completion and progress
     */
    public void downloadAllFoodImages(ImageDownloadCallback callback) {
        FoodSQLiteHelper foodHelper = new FoodSQLiteHelper(context);
        
        foodHelper.getAllFoodItems(new FoodSQLiteHelper.OnFoodItemsLoadedListener() {
            @Override
            public void onFoodItemsLoaded(List<FoodItem> items) {
                if (items == null || items.isEmpty()) {
                    mainHandler.post(() -> callback.onSuccess("No food items found to update"));
                    return;
                }
                
                executor.execute(() -> {
                    try {
                        final int[] processed = {0};
                        final int[] downloaded = {0};
                        final int total = items.size();
                        
                        // Process each food item sequentially to avoid excessive API calls
                        for (FoodItem item : items) {
                            // Skip if already processing this food item
                            if (processingFoodNames.contains(item.getName())) {
                                processed[0]++;
                                mainHandler.post(() -> callback.onProgress(processed[0], total));
                                continue;
                            }
                            
                            // Check if we already have an image for this food
                            if (imageDBHelper.hasImage(item.getName())) {
                                processed[0]++;
                                mainHandler.post(() -> callback.onProgress(processed[0], total));
                                continue;
                            }
                            
                            // Mark as processing
                            processingFoodNames.add(item.getName());
                            
                            // Start download process
                            downloadImageForFood(item, new ImageSingleDownloadCallback() {
                                @Override
                                public void onImageDownloaded(Bitmap bitmap, String imageUrl) {
                                    // Save the image to SQLite
                                    imageDBHelper.saveImage(item.getName(), bitmap, imageUrl);
                                    
                                    // Update food item in database with URL
                                    item.setImageUrl(imageUrl);
                                    updateFoodItemImageUrl(item);
                                    
                                    // Track progress
                                    downloaded[0]++;
                                    processed[0]++;
                                    processingFoodNames.remove(item.getName());
                                    
                                    mainHandler.post(() -> callback.onProgress(processed[0], total));
                                    
                                    // Check if we're done
                                    if (processed[0] >= total) {
                                        mainHandler.post(() -> callback.onSuccess("Downloaded " + downloaded[0] + " new food images"));
                                    }
                                }
                                
                                @Override
                                public void onError(Exception e) {
                                    Log.e(TAG, "Error downloading image for " + item.getName(), e);
                                    processed[0]++;
                                    processingFoodNames.remove(item.getName());
                                    
                                    mainHandler.post(() -> callback.onProgress(processed[0], total));
                                    
                                    // Check if we're done
                                    if (processed[0] >= total) {
                                        mainHandler.post(() -> callback.onSuccess("Downloaded " + downloaded[0] + " new food images"));
                                    }
                                }
                            });
                            
                            // Add a small delay to avoid rate limiting
                            try {
                                Thread.sleep(500);
                            } catch (InterruptedException e) {
                                Log.e(TAG, "Sleep interrupted", e);
                            }
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error in downloadAllFoodImages", e);
                        mainHandler.post(() -> callback.onError(e));
                    }
                });
            }
            
            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error getting food items", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }
    
    /**
     * Update a food item's image URL in the database
     */
    private void updateFoodItemImageUrl(FoodItem item) {
        FoodSQLiteHelper foodHelper = new FoodSQLiteHelper(context);
        foodHelper.updateFoodItem(item, new FoodSQLiteHelper.OnFoodItemUpdatedListener() {
            @Override
            public void onFoodItemUpdated(FoodItem foodItem) {
                Log.d(TAG, "Updated food item with new image URL: " + foodItem.getName());
            }
            
            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error updating food item with new image URL: " + item.getName(), e);
            }
        });
    }
    
    /**
     * Interface for single image download callback
     */
    public interface ImageSingleDownloadCallback {
        void onImageDownloaded(Bitmap bitmap, String imageUrl);
        void onError(Exception e);
    }
    
    /**
     * Download an image for a single food item - can be called directly from adapter
     * 
     * @param item The food item to download an image for
     * @param callback Callback to handle result
     */
    public void downloadImageForSingleFood(FoodItem item, ImageSingleDownloadCallback callback) {
        String searchQuery = item.getName() + " " + item.getCategory() + " food";
        Log.d(TAG, "Searching for image with query: " + searchQuery);
        
        // Try Google Custom Search API first if API key is provided
        if (!API_KEY.equals("YOUR_API_KEY") && !SEARCH_ENGINE_ID.equals("YOUR_SEARCH_ENGINE_ID")) {
            searchWithGoogleApi(searchQuery, callback);
        } else {
            // Fallback to Unsplash API
            searchWithUnsplashApi(searchQuery, callback);
        }
    }
    
    /**
     * Download an image for a specific food item
     */
    private void downloadImageForFood(FoodItem item, ImageSingleDownloadCallback callback) {
        String searchQuery = item.getName() + " " + item.getCategory() + " food";
        Log.d(TAG, "Searching for image with query: " + searchQuery);
        
        // Try Google Custom Search API first if API key is provided
        if (!API_KEY.equals("YOUR_API_KEY") && !SEARCH_ENGINE_ID.equals("YOUR_SEARCH_ENGINE_ID")) {
            searchWithGoogleApi(searchQuery, callback);
        } else {
            // Fallback to Unsplash API
            searchWithUnsplashApi(searchQuery, callback);
        }
    }
    
    /**
     * Search for an image using Google Custom Search API
     */
    private void searchWithGoogleApi(String searchQuery, ImageSingleDownloadCallback callback) {
        String url = SEARCH_API_URL + "?key=" + API_KEY + "&cx=" + SEARCH_ENGINE_ID + 
                "&q=" + searchQuery.replace(" ", "+") + "&searchType=image&imgSize=large&num=5";
        
        JsonObjectRequest request = new JsonObjectRequest(
                url,
                null,
                new Response.Listener<JSONObject>() {
                    @Override
                    public void onResponse(JSONObject response) {
                        try {
                            if (response.has("items")) {
                                JSONArray items = response.getJSONArray("items");
                                List<String> imageUrls = new ArrayList<>();
                                
                                // Extract image URLs
                                for (int i = 0; i < items.length(); i++) {
                                    JSONObject item = items.getJSONObject(i);
                                    String imageUrl = item.getString("link");
                                    
                                    // Skip already used URLs
                                    if (!usedImageUrls.contains(imageUrl)) {
                                        imageUrls.add(imageUrl);
                                    }
                                }
                                
                                if (!imageUrls.isEmpty()) {
                                    // Use the first non-used URL
                                    String imageUrl = imageUrls.get(0);
                                    usedImageUrls.add(imageUrl);
                                    
                                    // Download the actual image
                                    downloadImageFromUrl(imageUrl, callback);
                                } else {
                                    // All URLs already used, try Unsplash
                                    searchWithUnsplashApi(searchQuery, callback);
                                }
                            } else {
                                // No results, try Unsplash
                                searchWithUnsplashApi(searchQuery, callback);
                            }
                        } catch (JSONException e) {
                            Log.e(TAG, "Error parsing JSON response", e);
                            searchWithUnsplashApi(searchQuery, callback);
                        }
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        Log.e(TAG, "Error with Google API search", error);
                        searchWithUnsplashApi(searchQuery, callback);
                    }
                });
        
        requestQueue.add(request);
    }
    
    /**
     * Search for an image using Unsplash API
     */
    private void searchWithUnsplashApi(String searchQuery, ImageSingleDownloadCallback callback) {
        try {
            String formattedQuery = searchQuery.replace(" ", "+");
            String unsplashUrl = UNSPLASH_API_URL + formattedQuery + "&random=" + System.currentTimeMillis();
            
            Log.d(TAG, "Searching Unsplash with URL: " + unsplashUrl);
            
            // Unsplash API directly returns an image, not JSON
            downloadImageFromUrl(unsplashUrl, callback);
        } catch (Exception e) {
            Log.e(TAG, "Error with Unsplash search, using default fallback", e);
            // If Unsplash fails, use a default fallback image based on category
            useFallbackImage(searchQuery, callback);
        }
    }
    
    /**
     * Use a fallback image if all other methods fail
     */
    private void useFallbackImage(String searchQuery, ImageSingleDownloadCallback callback) {
        try {
            // Extract the category from the search query if possible
            String category = null;
            for (String key : DEFAULT_FOOD_IMAGES.keySet()) {
                if (searchQuery.contains(key)) {
                    category = key;
                    break;
                }
            }
            
            // If no matching category found, use a default
            if (category == null) {
                category = "Main Course"; // Default category
            }
            
            // Get the URL for this category
            String fallbackUrl = DEFAULT_FOOD_IMAGES.get(category);
            
            // Add a random parameter to avoid caching
            fallbackUrl += "&random=" + System.currentTimeMillis();
            
            Log.d(TAG, "Using fallback image for query: " + searchQuery + ", URL: " + fallbackUrl);
            
            // Download the image
            downloadImageFromUrl(fallbackUrl, callback);
        } catch (Exception e) {
            Log.e(TAG, "Error using fallback image", e);
            callback.onError(e);
        }
    }
    
    /**
     * Download an image from a URL
     */
    private void downloadImageFromUrl(String imageUrl, ImageSingleDownloadCallback callback) {
        try {
            Log.d(TAG, "Downloading image from URL: " + imageUrl);
            
            ImageRequest request = new ImageRequest(
                    imageUrl,
                    new Response.Listener<Bitmap>() {
                        @Override
                        public void onResponse(Bitmap bitmap) {
                            Log.d(TAG, "Successfully downloaded image, size: " + bitmap.getWidth() + "x" + bitmap.getHeight());
                            callback.onImageDownloaded(bitmap, imageUrl);
                        }
                    },
                    0, 0, null, Bitmap.Config.ARGB_8888,
                    new Response.ErrorListener() {
                        @Override
                        public void onErrorResponse(VolleyError error) {
                            Log.e(TAG, "Error downloading image from URL: " + imageUrl, error);
                            // Try with a fallback image instead
                            if (!imageUrl.equals(DEFAULT_FOOD_IMAGES.get("Main Course"))) {
                                useFallbackImage("Main Course", callback);
                            } else {
                                callback.onError(new Exception("Failed to download image: " + error.getMessage()));
                            }
                        }
                    });
            
            // Increase timeout for slow connections
            request.setRetryPolicy(new DefaultRetryPolicy(
                    30000, // 30 seconds timeout
                    2, // Max retries
                    1.0f)); // Backoff multiplier
            
            requestQueue.add(request);
        } catch (Exception e) {
            Log.e(TAG, "Exception in downloadImageFromUrl", e);
            callback.onError(e);
        }
    }
} 