package com.example.hotelmanagement.activities;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.database.FoodSQLiteHelper;
import com.example.hotelmanagement.database.ImageDBHelper;
import com.example.hotelmanagement.models.FoodItem;
import com.example.hotelmanagement.utils.FoodImageDownloader;

import java.util.List;

/**
 * Test activity to verify food image loading functionality
 * Add this activity to your AndroidManifest.xml with:
 * 
 * <activity android:name=".activities.TestFoodImagesActivity" />
 */
public class TestFoodImagesActivity extends AppCompatActivity {
    private static final String TAG = "TestFoodImagesActivity";
    
    private Button btnTestLoading;
    private Button btnClearImages;
    private ProgressBar progressBar;
    private TextView tvStatus;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_test_food_images);
        
        // Initialize views
        btnTestLoading = findViewById(R.id.btnTestLoading);
        btnClearImages = findViewById(R.id.btnClearImages);
        progressBar = findViewById(R.id.progressBar);
        tvStatus = findViewById(R.id.tvStatus);
        
        // Set up listeners
        btnTestLoading.setOnClickListener(v -> testImageLoading());
        btnClearImages.setOnClickListener(v -> clearStoredImages());
    }
    
    /**
     * Test loading food images
     */
    private void testImageLoading() {
        // Show loading indicator
        progressBar.setVisibility(View.VISIBLE);
        tvStatus.setText("Loading food items...");
        
        // Create database helper
        FoodSQLiteHelper foodHelper = new FoodSQLiteHelper(this);
        
        // Get all food items
        foodHelper.getAllFoodItems(new FoodSQLiteHelper.OnFoodItemsLoadedListener() {
            @Override
            public void onFoodItemsLoaded(List<FoodItem> items) {
                if (items == null || items.isEmpty()) {
                    tvStatus.setText("No food items found. Creating sample items...");
                    
                    // Create sample items
                    foodHelper.createSampleFoodItems(new FoodSQLiteHelper.FirebaseCallback<String>() {
                        @Override
                        public void onSuccess(String result) {
                            // Retry after creating sample items
                            testImageLoading();
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            tvStatus.setText("Error creating sample items: " + e.getMessage());
                            progressBar.setVisibility(View.GONE);
                        }
                    });
                } else {
                    tvStatus.setText("Found " + items.size() + " food items. Downloading images...");
                    
                    // Download images
                    FoodImageDownloader downloader = new FoodImageDownloader(TestFoodImagesActivity.this);
                    downloader.downloadAllFoodImages(new FoodImageDownloader.ImageDownloadCallback() {
                        @Override
                        public void onSuccess(String message) {
                            tvStatus.setText("Success: " + message);
                            progressBar.setVisibility(View.GONE);
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            tvStatus.setText("Error: " + e.getMessage());
                            progressBar.setVisibility(View.GONE);
                        }
                        
                        @Override
                        public void onProgress(int current, int total) {
                            int progress = (int) ((current / (float) total) * 100);
                            progressBar.setProgress(progress);
                            tvStatus.setText("Downloading: " + current + "/" + total);
                        }
                    });
                }
            }
            
            @Override
            public void onError(Exception e) {
                tvStatus.setText("Error loading food items: " + e.getMessage());
                progressBar.setVisibility(View.GONE);
            }
        });
    }
    
    /**
     * Clear all stored food images
     */
    private void clearStoredImages() {
        // Show loading indicator
        progressBar.setVisibility(View.VISIBLE);
        tvStatus.setText("Clearing stored images...");
        
        // Create database helper
        ImageDBHelper imageDBHelper = ImageDBHelper.getInstance(this);
        
        // Create a new thread to avoid blocking UI
        new Thread(() -> {
            try {
                // Clear all images and cache using the new method
                boolean success = imageDBHelper.clearAllImages();
                
                // Update UI on main thread
                runOnUiThread(() -> {
                    tvStatus.setText("Images cleared successfully: " + success);
                    progressBar.setVisibility(View.GONE);
                    
                    // Also update all food items to clear their imageUrl
                    clearFoodItemImageUrls();
                });
            } catch (Exception e) {
                // Update UI on main thread
                runOnUiThread(() -> {
                    tvStatus.setText("Error clearing images: " + e.getMessage());
                    progressBar.setVisibility(View.GONE);
                });
            }
        }).start();
    }
    
    /**
     * Clear image URLs from all food items
     */
    private void clearFoodItemImageUrls() {
        // Create database helper
        FoodSQLiteHelper foodHelper = new FoodSQLiteHelper(this);
        
        // Get all food items
        foodHelper.getAllFoodItems(new FoodSQLiteHelper.OnFoodItemsLoadedListener() {
            @Override
            public void onFoodItemsLoaded(List<FoodItem> items) {
                if (items != null && !items.isEmpty()) {
                    int[] processed = {0};
                    int total = items.size();
                    
                    // Update each food item
                    for (FoodItem item : items) {
                        // Clear image URL
                        item.setImageUrl("");
                        
                        // Update in database
                        foodHelper.updateFoodItem(item, new FoodSQLiteHelper.OnFoodItemUpdatedListener() {
                            @Override
                            public void onFoodItemUpdated(FoodItem foodItem) {
                                processed[0]++;
                                if (processed[0] >= total) {
                                    // All done
                                    tvStatus.setText("All food items updated: " + processed[0] + "/" + total);
                                }
                            }
                            
                            @Override
                            public void onError(Exception e) {
                                processed[0]++;
                                if (processed[0] >= total) {
                                    // All done
                                    tvStatus.setText("All food items updated: " + processed[0] + "/" + total);
                                }
                            }
                        });
                    }
                }
            }
            
            @Override
            public void onError(Exception e) {
                tvStatus.setText("Error loading food items: " + e.getMessage());
            }
        });
    }
} 