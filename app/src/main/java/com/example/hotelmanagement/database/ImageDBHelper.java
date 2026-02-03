package com.example.hotelmanagement.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Helper class for storing and retrieving food item images in SQLite
 */
public class ImageDBHelper extends SQLiteOpenHelper {
    private static final String TAG = "ImageDBHelper";
    
    // Database Info
    private static final String DATABASE_NAME = "FoodImagesDatabase";
    private static final int DATABASE_VERSION = 2; // Increased for schema change
    
    // Table Names
    private static final String TABLE_FOOD_IMAGES = "food_images";
    
    // Food Images Table Columns
    private static final String KEY_FOOD_ID = "food_id"; // Changed from KEY_FOOD_NAME
    private static final String KEY_FOOD_NAME = "food_name"; // Keep for backward compatibility 
    private static final String KEY_IMAGE_DATA = "image_data";
    private static final String KEY_IMAGE_URL = "image_url";
    private static final String KEY_LAST_UPDATED = "last_updated";
    
    // Singleton instance
    private static ImageDBHelper instance;
    
    // In-memory cache to prevent repeated database reads
    private final Map<String, byte[]> imageCache = new HashMap<>();
    
    // Get singleton instance
    public static synchronized ImageDBHelper getInstance(Context context) {
        if (instance == null) {
            instance = new ImageDBHelper(context.getApplicationContext());
        }
        return instance;
    }
    
    private ImageDBHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }
    
    @Override
    public void onCreate(SQLiteDatabase db) {
        String CREATE_FOOD_IMAGES_TABLE = "CREATE TABLE " + TABLE_FOOD_IMAGES + "("
                + KEY_FOOD_ID + " TEXT PRIMARY KEY,"
                + KEY_FOOD_NAME + " TEXT,"
                + KEY_IMAGE_DATA + " BLOB,"
                + KEY_IMAGE_URL + " TEXT,"
                + KEY_LAST_UPDATED + " INTEGER"
                + ")";
        
        db.execSQL(CREATE_FOOD_IMAGES_TABLE);
        Log.d(TAG, "Food images table created");
    }
    
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            // Migration from version 1 to 2
            try {
                // Create a temporary table with the new schema
                db.execSQL("CREATE TABLE food_images_temp ("
                        + KEY_FOOD_ID + " TEXT PRIMARY KEY,"
                        + KEY_FOOD_NAME + " TEXT,"
                        + KEY_IMAGE_DATA + " BLOB,"
                        + KEY_IMAGE_URL + " TEXT,"
                        + KEY_LAST_UPDATED + " INTEGER"
                        + ")");
                
                // Copy data from old table to new table
                // For existing rows, we'll use the food name as the ID temporarily
                db.execSQL("INSERT INTO food_images_temp ("
                        + KEY_FOOD_ID + ", "
                        + KEY_FOOD_NAME + ", "
                        + KEY_IMAGE_DATA + ", "
                        + KEY_IMAGE_URL + ", "
                        + KEY_LAST_UPDATED
                        + ") SELECT "
                        + KEY_FOOD_NAME + ", "
                        + KEY_FOOD_NAME + ", "
                        + KEY_IMAGE_DATA + ", "
                        + KEY_IMAGE_URL + ", "
                        + KEY_LAST_UPDATED
                        + " FROM " + TABLE_FOOD_IMAGES);
                
                // Drop the old table
                db.execSQL("DROP TABLE " + TABLE_FOOD_IMAGES);
                
                // Rename the new table to the original name
                db.execSQL("ALTER TABLE food_images_temp RENAME TO " + TABLE_FOOD_IMAGES);
                
                Log.d(TAG, "Successfully migrated food_images table from version 1 to 2");
            } catch (Exception e) {
                Log.e(TAG, "Error migrating database", e);
                // If migration fails, recreate the table
                db.execSQL("DROP TABLE IF EXISTS " + TABLE_FOOD_IMAGES);
                db.execSQL("DROP TABLE IF EXISTS food_images_temp");
                onCreate(db);
            }
        }
    }
    
    /**
     * Save an image for a food item using its ID
     * 
     * @param foodId The ID of the food item
     * @param foodName The name of the food item
     * @param bitmap The image to save
     * @param imageUrl The URL the image was downloaded from
     * @return true if successful, false otherwise
     */
    public boolean saveImage(String foodId, String foodName, Bitmap bitmap, String imageUrl) {
        if (foodId == null || bitmap == null) {
            return false;
        }
        
        try {
            SQLiteDatabase db = getWritableDatabase();
            
            // Convert bitmap to byte array
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, stream);
            byte[] imageData = stream.toByteArray();
            
            // Store in cache for faster retrieval
            imageCache.put(foodId, imageData);
            
            ContentValues values = new ContentValues();
            values.put(KEY_FOOD_ID, foodId);
            values.put(KEY_FOOD_NAME, foodName);
            values.put(KEY_IMAGE_DATA, imageData);
            values.put(KEY_IMAGE_URL, imageUrl);
            values.put(KEY_LAST_UPDATED, System.currentTimeMillis());
            
            // Insert or update
            long result = db.insertWithOnConflict(
                    TABLE_FOOD_IMAGES, 
                    null, 
                    values, 
                    SQLiteDatabase.CONFLICT_REPLACE);
            
            Log.d(TAG, "Image saved for food ID: " + foodId + ", name: " + foodName + ", size: " + imageData.length + " bytes");
            
            return result != -1;
        } catch (Exception e) {
            Log.e(TAG, "Error saving image for food ID: " + foodId, e);
            return false;
        }
    }
    
    /**
     * Backward compatible method for saving image by name
     */
    public boolean saveImage(String foodName, Bitmap bitmap, String imageUrl) {
        return saveImage(foodName, foodName, bitmap, imageUrl);
    }
    
    /**
     * Get an image for a food item by ID
     * 
     * @param foodId The ID of the food item
     * @return The image as a Bitmap, or null if no image is found
     */
    public Bitmap getImage(String foodId) {
        if (foodId == null) {
            return null;
        }
        
        try {
            // Check cache first
            if (imageCache.containsKey(foodId)) {
                byte[] cachedData = imageCache.get(foodId);
                if (cachedData != null && cachedData.length > 0) {
                    return BitmapFactory.decodeByteArray(cachedData, 0, cachedData.length);
                }
            }
            
            SQLiteDatabase db = getReadableDatabase();
            
            Cursor cursor = db.query(
                    TABLE_FOOD_IMAGES,
                    new String[]{KEY_IMAGE_DATA},
                    KEY_FOOD_ID + " = ?",
                    new String[]{foodId},
                    null,
                    null,
                    null
            );
            
            Bitmap bitmap = null;
            
            if (cursor.moveToFirst()) {
                byte[] imageData = cursor.getBlob(0);
                if (imageData != null && imageData.length > 0) {
                    bitmap = BitmapFactory.decodeByteArray(imageData, 0, imageData.length);
                    // Store in cache
                    imageCache.put(foodId, imageData);
                }
            }
            
            cursor.close();
            return bitmap;
        } catch (Exception e) {
            Log.e(TAG, "Error getting image for food ID: " + foodId, e);
            return null;
        }
    }
    
    /**
     * Check if an image exists for a food item
     * 
     * @param foodId The ID of the food item
     * @return true if an image exists, false otherwise
     */
    public boolean hasImage(String foodId) {
        if (foodId == null) {
            return false;
        }
        
        try {
            // Check cache first
            if (imageCache.containsKey(foodId)) {
                byte[] cachedData = imageCache.get(foodId);
                return cachedData != null && cachedData.length > 0;
            }
            
            SQLiteDatabase db = getReadableDatabase();
            
            Cursor cursor = db.query(
                    TABLE_FOOD_IMAGES,
                    new String[]{KEY_FOOD_ID},
                    KEY_FOOD_ID + " = ?",
                    new String[]{foodId},
                    null,
                    null,
                    null
            );
            
            boolean exists = cursor.getCount() > 0;
            cursor.close();
            
            return exists;
        } catch (Exception e) {
            Log.e(TAG, "Error checking if image exists for food ID: " + foodId, e);
            return false;
        }
    }
    
    /**
     * Get the URL from which the image was downloaded
     * 
     * @param foodId The ID of the food item
     * @return The URL, or null if no image is found
     */
    public String getImageUrl(String foodId) {
        if (foodId == null) {
            return null;
        }
        
        try {
            SQLiteDatabase db = getReadableDatabase();
            
            Cursor cursor = db.query(
                    TABLE_FOOD_IMAGES,
                    new String[]{KEY_IMAGE_URL},
                    KEY_FOOD_ID + " = ?",
                    new String[]{foodId},
                    null,
                    null,
                    null
            );
            
            String url = null;
            
            if (cursor.moveToFirst()) {
                url = cursor.getString(0);
            }
            
            cursor.close();
            return url;
        } catch (Exception e) {
            Log.e(TAG, "Error getting image URL for food ID: " + foodId, e);
            return null;
        }
    }
    
    /**
     * Delete an image for a food item
     * 
     * @param foodId The ID of the food item
     * @return true if successful, false otherwise
     */
    public boolean deleteImage(String foodId) {
        if (foodId == null) {
            return false;
        }
        
        try {
            SQLiteDatabase db = getWritableDatabase();
            
            // Remove from cache
            if (imageCache.containsKey(foodId)) {
                imageCache.remove(foodId);
            }
            
            // Delete from database
            int rowsDeleted = db.delete(
                    TABLE_FOOD_IMAGES,
                    KEY_FOOD_ID + " = ?",
                    new String[]{foodId}
            );
            
            Log.d(TAG, "Deleted image for food ID: " + foodId + ", rows affected: " + rowsDeleted);
            
            return rowsDeleted > 0;
        } catch (Exception e) {
            Log.e(TAG, "Error deleting image for food ID: " + foodId, e);
            return false;
        }
    }
    
    /**
     * Clear the image cache
     */
    public void clearCache() {
        imageCache.clear();
    }
    
    /**
     * Clear all stored images from the database
     * 
     * @return true if successful, false otherwise
     */
    public boolean clearAllImages() {
        try {
            SQLiteDatabase db = getWritableDatabase();
            
            // Clear cache first
            clearCache();
            
            // Delete all rows from the table
            int rowsAffected = db.delete(TABLE_FOOD_IMAGES, null, null);
            
            Log.d(TAG, "Cleared all stored images: " + rowsAffected + " entries removed");
            
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Error clearing all stored images", e);
            return false;
        }
    }
} 