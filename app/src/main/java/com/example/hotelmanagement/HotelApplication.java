package com.example.hotelmanagement;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteDatabase;
import android.os.Handler;
import android.os.Looper;
import android.os.StrictMode;
import android.util.Log;

import androidx.multidex.MultiDex;
import androidx.multidex.MultiDexApplication;

import com.example.hotelmanagement.database.FoodOrdersDBHelper;
import com.example.hotelmanagement.models.FoodItem;
import com.example.hotelmanagement.utils.ThemeHelper;
import com.example.hotelmanagement.utils.LanguageHelper;
import com.example.hotelmanagement.utils.FoodMenuGenerator;
import com.example.hotelmanagement.utils.IndianFoodMenuGenerator;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.database.FirebaseDatabase;

import java.util.Objects;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.example.hotelmanagement.firebase.FoodFirebaseHelper;
import com.example.hotelmanagement.database.FoodSQLiteHelper;

public class HotelApplication extends MultiDexApplication {
    private static final String TAG = "HotelApplication";
    private static boolean persistenceSet = false;
    private static Context appContext;
    private static final String PREF_NAME = "HotelAppPreferences";
    private static final String KEY_FIREBASE_MIGRATED = "firebase_migration_completed";
    
    // Thread pool for background operations
    private final ExecutorService executorService = Executors.newFixedThreadPool(4);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void attachBaseContext(Context base) {
        // Apply the saved language first (before any UI is created)
        super.attachBaseContext(LanguageHelper.applyLanguage(base));
        
        // Initialize MultiDex
        MultiDex.install(this);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        
        // Enable strict mode for debug builds to catch potential issues
        if (BuildConfig.DEBUG) {
            enableStrictMode();
        }
        
        // Save application context
        appContext = getApplicationContext();
        
        // Apply light theme
        ThemeHelper.setThemeMode(this, ThemeHelper.MODE_LIGHT);
        
        // Initialize Firebase first - critical task
        initializeFirebase();
        
        // Run non-critical initialization tasks in background
        executorService.execute(this::initializeBackgroundTasks);
    }
    
    private void initializeBackgroundTasks() {
        // Initialize local databases
        initializeLocalDatabases();
        
        // Run on main thread if UI updates are needed
        mainHandler.post(() -> {
            // Initialize language settings
            LanguageHelper.applyLanguage(this);
        });
        
        // These tasks don't need UI thread
        ensurePredefinedFoodItems();
        ensureFoodItemsHaveImages();
    }
    
    private void enableStrictMode() {
        StrictMode.setThreadPolicy(new StrictMode.ThreadPolicy.Builder()
                .detectAll()
                .penaltyLog()
                .build());
                
        StrictMode.setVmPolicy(new StrictMode.VmPolicy.Builder()
                .detectLeakedSqlLiteObjects()
                .detectLeakedClosableObjects()
                .penaltyLog()
                .build());
    }
    
    /**
     * Get the application context
     * @return Application context
     */
    public static Context getAppContext() {
        return appContext;
    }
    
    /**
     * Initializes Firebase with proper error handling
     */
    private void initializeFirebase() {
        try {
            // Initialize Firebase if not already initialized
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this);
            }
            
            // Enable offline capabilities if it hasn't already been set
            if (!persistenceSet) {
                FirebaseDatabase.getInstance().setPersistenceEnabled(true);
                persistenceSet = true;
            }
            
            Log.d(TAG, "Firebase initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error initializing Firebase: " + e.getMessage());
        }
    }
    
    /**
     * Check if migration to Firebase Realtime Database has been completed
     * @return true if migration is complete, false otherwise
     */
    public static boolean isFirebaseMigrationCompleted() {
        if (appContext == null) {
            Log.e(TAG, "App context is null, cannot check migration status");
            return false;
        }
        
        SharedPreferences prefs = appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(KEY_FIREBASE_MIGRATED, false);
    }
    
    /**
     * Mark Firebase migration as completed
     */
    public static void setFirebaseMigrationCompleted() {
        if (appContext == null) {
            Log.e(TAG, "App context is null, cannot set migration status");
            return;
        }
        
        SharedPreferences prefs = appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean(KEY_FIREBASE_MIGRATED, true);
        editor.apply();
        
        Log.d(TAG, "Firebase migration marked as completed");
    }
    
    /**
     * Initializes local SQLite databases
     */
    private void initializeLocalDatabases() {
        try {
            // Initialize food orders database
            FoodOrdersDBHelper dbHelper = new FoodOrdersDBHelper(this);
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            db.close();
            
            Log.d(TAG, "Local databases initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error initializing local databases: " + e.getMessage());
        }
    }
    
    /**
     * Ensures predefined food items exist in the database
     */
    private void ensurePredefinedFoodItems() {
        try {
            // Check and add predefined food items if none exist
            FoodMenuGenerator.ensurePredefinedFoodItemsExist();
            Log.d(TAG, "Predefined food items check initialized");
            
            // Make a direct call to ensure food items exist
            checkAndInitializeFoodItems();
        } catch (Exception e) {
            Log.e(TAG, "Error checking predefined food items: " + e.getMessage());
        }
    }
    
    /**
     * Initialize the food database with default items if empty
     */
    private void initializeDefaultFoodItems() {
        Log.d(TAG, "Initializing default food items");
        
        // Create an instance of the food helper
        FoodFirebaseHelper foodHelper = new FoodFirebaseHelper();
        
        // Add 50 Indian food items directly
        foodHelper.add50IndianFoodItems(new FoodFirebaseHelper.FirebaseCallback<String>() {
            @Override
            public void onSuccess(String result) {
                Log.d(TAG, "Added Indian food items: " + result);
            }
            
            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error adding Indian food items: " + e.getMessage());
                // Fallback to basic default items
                foodHelper.ensureDefaultFoodItemsExist();
            }
        });
    }
    
    /**
     * Makes a complete check for existing food items and adds them if none exist
     */
    private void checkAndInitializeFoodItems() {
        try {
            Log.d(TAG, "Performing comprehensive food items check");
            
            FoodFirebaseHelper foodHelper = new FoodFirebaseHelper();
            
            // Check for any food items
            foodHelper.getAllFoodItems(new FoodFirebaseHelper.FoodItemsCallback() {
                @Override
                public void onSuccess(List<FoodItem> items) {
                    if (items == null || items.isEmpty()) {
                        Log.d(TAG, "No food items found, adding default items");
                        // Add default items
                        addDefaultFoodItems(foodHelper);
                    } else {
                        Log.d(TAG, "Found " + items.size() + " food items");
                        // Check for any missing categories
                        checkForMissingCategories(foodHelper, items);
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    Log.e(TAG, "Error checking food items: " + e.getMessage());
                    // Add default items in case of error
                    addDefaultFoodItems(foodHelper);
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error in food items check: " + e.getMessage());
        }
    }
    
    private void addDefaultFoodItems(FoodFirebaseHelper foodHelper) {
        foodHelper.add50IndianFoodItems(new FoodFirebaseHelper.FirebaseCallback<String>() {
            @Override
            public void onSuccess(String result) {
                Log.d(TAG, "Added default food items: " + result);
            }
            
            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error adding default food items: " + e.getMessage());
            }
        });
    }
    
    private void checkForMissingCategories(FoodFirebaseHelper foodHelper, List<FoodItem> allItems) {
        try {
            // Define expected categories
            Set<String> expectedCategories = new HashSet<>();
            expectedCategories.add("Appetizers");
            expectedCategories.add("Main Course");
            expectedCategories.add("Desserts");
            expectedCategories.add("Beverages");
            
            // Check existing categories
            Set<String> existingCategories = new HashSet<>();
            for (FoodItem item : allItems) {
                if (item.getCategory() != null && !item.getCategory().isEmpty()) {
                    existingCategories.add(item.getCategory());
                }
            }
            
            // If any categories are missing, add a few items in those categories
            if (!existingCategories.containsAll(expectedCategories)) {
                Log.d(TAG, "Missing some food categories, adding additional items");
                foodHelper.addMissingCategoryItems(existingCategories);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error checking categories: " + e.getMessage());
        }
    }
    
    private void ensureFoodItemsHaveImages() {
        try {
            FoodFirebaseHelper foodHelper = new FoodFirebaseHelper();
            
            // Get all food items
            foodHelper.getAllFoodItems(new FoodFirebaseHelper.FoodItemsCallback() {
                @Override
                public void onSuccess(List<FoodItem> items) {
                    if (items == null || items.isEmpty()) {
                        return;
                    }
                    
                    // Count items missing images
                    int missingImageCount = 0;
                    for (FoodItem item : items) {
                        if (item.getImageUrl() == null || item.getImageUrl().isEmpty()) {
                            missingImageCount++;
                        }
                    }
                    
                    // If more than 5 items are missing images, run the standard update
                    if (missingImageCount > 5) {
                        Log.d(TAG, missingImageCount + " food items missing images, running standard update");
                        runStandardImageUpdate();
                        return;
                    }
                    
                    // Otherwise, just update individual items
                    for (FoodItem item : items) {
                        if (item.getImageUrl() == null || item.getImageUrl().isEmpty()) {
                            // If an item doesn't have an image URL, assign a default one based on item name
                            String itemId = item.getId();
                            if (itemId == null || itemId.isEmpty()) {
                                continue;
                            }
                            
                            String defaultImageUrl = "https://example.com/default_" + 
                                    (Math.abs(item.getName().hashCode()) % 5 + 1) + ".jpg";
                            
                            Log.d(TAG, "Updating missing image for " + item.getName());
                            
                            // Update the item with the new image URL
                            foodHelper.updateFoodItemImage(itemId, defaultImageUrl, new FoodFirebaseHelper.FirebaseCallback<Void>() {
                                @Override
                                public void onSuccess(Void result) {
                                    Log.d(TAG, "Updated image for " + item.getName());
                                }
                                
                                @Override
                                public void onError(Exception e) {
                                    Log.e(TAG, "Error updating image for " + item.getName() + ": " + e.getMessage());
                                }
                            });
                        }
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    Log.e(TAG, "Error getting food items for image check: " + e.getMessage());
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error in image verification: " + e.getMessage());
        }
    }
    
    private void runStandardImageUpdate() {
        IndianFoodMenuGenerator.updateFoodItemImages(new FoodSQLiteHelper.FirebaseCallback<String>() {
            @Override
            public void onSuccess(String result) {
                Log.d(TAG, "Updated Indian food item images: " + result);
            }
            
            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error updating Indian food item images: " + e.getMessage(), e);
            }
        });
    }
    
    @Override
    public void onTerminate() {
        // Clean up resources
        executorService.shutdown();
        super.onTerminate();
    }
} 