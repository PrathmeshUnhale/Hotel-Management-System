package com.example.hotelmanagement.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.example.hotelmanagement.models.FoodItem;
import com.example.hotelmanagement.models.LocalizedMenuItem;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class FoodItemDBHelper extends SQLiteOpenHelper {
    private static final String TAG = "FoodItemDBHelper";
    
    // Database Info
    private static final String DATABASE_NAME = "FoodItemsDatabase";
    private static final int DATABASE_VERSION = 1;
    
    // Table Names
    private static final String TABLE_FOOD_ITEMS = "food_items";
    
    // Food Items Table Columns
    private static final String KEY_FOOD_ITEM_ID = "id";
    private static final String KEY_FOOD_ITEM_NAME = "name";
    private static final String KEY_FOOD_ITEM_PRICE = "price";
    private static final String KEY_FOOD_ITEM_CATEGORY = "category";
    private static final String KEY_FOOD_ITEM_IMAGE_URL = "image_url";
    private static final String KEY_FOOD_ITEM_DESCRIPTION = "description";
    private static final String KEY_FOOD_ITEM_IS_AVAILABLE = "is_available";
    
    // Singleton instance
    private static FoodItemDBHelper instance;
    
    // Get singleton instance
    public static synchronized FoodItemDBHelper getInstance(Context context) {
        if (instance == null) {
            instance = new FoodItemDBHelper(context.getApplicationContext());
        }
        return instance;
    }
    
    private FoodItemDBHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }
    
    @Override
    public void onCreate(SQLiteDatabase db) {
        String CREATE_FOOD_ITEMS_TABLE = "CREATE TABLE " + TABLE_FOOD_ITEMS + "("
                + KEY_FOOD_ITEM_ID + " TEXT PRIMARY KEY,"
                + KEY_FOOD_ITEM_NAME + " TEXT UNIQUE,"
                + KEY_FOOD_ITEM_PRICE + " REAL,"
                + KEY_FOOD_ITEM_CATEGORY + " TEXT,"
                + KEY_FOOD_ITEM_IMAGE_URL + " TEXT,"
                + KEY_FOOD_ITEM_DESCRIPTION + " TEXT,"
                + KEY_FOOD_ITEM_IS_AVAILABLE + " INTEGER"
                + ")";
        
        db.execSQL(CREATE_FOOD_ITEMS_TABLE);
        Log.d(TAG, "Food items table created");
    }
    
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion != newVersion) {
            // Drop older table if it exists
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_FOOD_ITEMS);
            // Create tables again
            onCreate(db);
        }
    }
    
    // Add a new food item
    public boolean addFoodItem(FoodItem foodItem) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            
            // Ensure the food item has an ID
            if (foodItem.getId() == null || foodItem.getId().isEmpty()) {
                foodItem.setId(UUID.randomUUID().toString());
            }
            
            ContentValues values = new ContentValues();
            values.put(KEY_FOOD_ITEM_ID, foodItem.getId());
            values.put(KEY_FOOD_ITEM_NAME, foodItem.getName());
            values.put(KEY_FOOD_ITEM_PRICE, foodItem.getPrice());
            values.put(KEY_FOOD_ITEM_CATEGORY, foodItem.getCategory());
            values.put(KEY_FOOD_ITEM_IMAGE_URL, foodItem.getImageUrl());
            values.put(KEY_FOOD_ITEM_DESCRIPTION, foodItem.getDescription());
            values.put(KEY_FOOD_ITEM_IS_AVAILABLE, foodItem.isAvailable() ? 1 : 0);
            
            // Insert the new row, returning the primary key value of the new row
            long result = db.insertWithOnConflict(TABLE_FOOD_ITEMS, null, values, SQLiteDatabase.CONFLICT_IGNORE);
            
            Log.d(TAG, "Food item added with ID: " + foodItem.getId() + ", result: " + result);
            
            return result != -1;
        } catch (Exception e) {
            Log.e(TAG, "Error adding food item", e);
            return false;
        }
    }
    
    // Update an existing food item
    public boolean updateFoodItem(FoodItem foodItem) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            
            ContentValues values = new ContentValues();
            values.put(KEY_FOOD_ITEM_NAME, foodItem.getName());
            values.put(KEY_FOOD_ITEM_PRICE, foodItem.getPrice());
            values.put(KEY_FOOD_ITEM_CATEGORY, foodItem.getCategory());
            values.put(KEY_FOOD_ITEM_IMAGE_URL, foodItem.getImageUrl());
            values.put(KEY_FOOD_ITEM_DESCRIPTION, foodItem.getDescription());
            values.put(KEY_FOOD_ITEM_IS_AVAILABLE, foodItem.isAvailable() ? 1 : 0);
            
            // Update the row
            int rowsAffected = db.update(TABLE_FOOD_ITEMS, values, KEY_FOOD_ITEM_ID + " = ?", 
                    new String[]{foodItem.getId()});
            
            Log.d(TAG, "Food item updated with ID: " + foodItem.getId() + ", rows affected: " + rowsAffected);
            
            return rowsAffected > 0;
        } catch (Exception e) {
            Log.e(TAG, "Error updating food item", e);
            return false;
        }
    }
    
    // Delete a food item
    public boolean deleteFoodItem(String id) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            
            // Delete the row
            int rowsAffected = db.delete(TABLE_FOOD_ITEMS, KEY_FOOD_ITEM_ID + " = ?", new String[]{id});
            
            Log.d(TAG, "Food item deleted with ID: " + id + ", rows affected: " + rowsAffected);
            
            return rowsAffected > 0;
        } catch (Exception e) {
            Log.e(TAG, "Error deleting food item", e);
            return false;
        }
    }
    
    // Get all food items
    public List<FoodItem> getAllFoodItems() {
        List<FoodItem> foodItems = new ArrayList<>();
        
        // Select All Query
        String selectQuery = "SELECT * FROM " + TABLE_FOOD_ITEMS;
        
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(selectQuery, null);
        
        // Loop through all rows and add to list
        if (cursor.moveToFirst()) {
            do {
                FoodItem foodItem = createFoodItemFromCursor(cursor);
                foodItems.add(foodItem);
            } while (cursor.moveToNext());
        }
        
        cursor.close();
        
        return foodItems;
    }
    
    // Get food items by category
    public List<FoodItem> getFoodItemsByCategory(String category) {
        List<FoodItem> foodItems = new ArrayList<>();
        
        SQLiteDatabase db = getReadableDatabase();
        
        // Define a projection that specifies which columns from the database
        // you will actually use after this query.
        String[] projection = {
                KEY_FOOD_ITEM_ID,
                KEY_FOOD_ITEM_NAME,
                KEY_FOOD_ITEM_PRICE,
                KEY_FOOD_ITEM_CATEGORY,
                KEY_FOOD_ITEM_IMAGE_URL,
                KEY_FOOD_ITEM_DESCRIPTION,
                KEY_FOOD_ITEM_IS_AVAILABLE
        };
        
        // Filter results WHERE "category" = 'category'
        String selection = KEY_FOOD_ITEM_CATEGORY + " = ?";
        String[] selectionArgs = {category};
        
        Cursor cursor = db.query(
                TABLE_FOOD_ITEMS,
                projection,
                selection,
                selectionArgs,
                null,
                null,
                null
        );
        
        // Loop through all rows and add to list
        if (cursor.moveToFirst()) {
            do {
                FoodItem foodItem = createFoodItemFromCursor(cursor);
                foodItems.add(foodItem);
            } while (cursor.moveToNext());
        }
        
        cursor.close();
        
        return foodItems;
    }
    
    // Get a food item by ID
    public FoodItem getFoodItem(String id) {
        SQLiteDatabase db = getReadableDatabase();
        
        Cursor cursor = db.query(
                TABLE_FOOD_ITEMS,
                null,
                KEY_FOOD_ITEM_ID + " = ?",
                new String[]{id},
                null,
                null,
                null
        );
        
        FoodItem foodItem = null;
        
        if (cursor.moveToFirst()) {
            foodItem = createFoodItemFromCursor(cursor);
        }
        
        cursor.close();
        
        return foodItem;
    }
    
    // Check if a food item with the given name exists
    public boolean checkFoodItemNameExists(String name) {
        SQLiteDatabase db = getReadableDatabase();
        
        Cursor cursor = db.query(
                TABLE_FOOD_ITEMS,
                new String[]{KEY_FOOD_ITEM_ID},
                KEY_FOOD_ITEM_NAME + " = ?",
                new String[]{name},
                null,
                null,
                null
        );
        
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        
        return exists;
    }
    
    // Check if a food item with the given name exists, excluding a specific ID
    public boolean checkFoodItemNameExistsExcludingCurrent(String name, String currentItemId) {
        SQLiteDatabase db = getReadableDatabase();
        
        Cursor cursor = db.query(
                TABLE_FOOD_ITEMS,
                new String[]{KEY_FOOD_ITEM_ID},
                KEY_FOOD_ITEM_NAME + " = ? AND " + KEY_FOOD_ITEM_ID + " != ?",
                new String[]{name, currentItemId},
                null,
                null,
                null
        );
        
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        
        return exists;
    }
    
    // Helper method to create a FoodItem from cursor
    private FoodItem createFoodItemFromCursor(Cursor cursor) {
        String id = cursor.getString(cursor.getColumnIndexOrThrow(KEY_FOOD_ITEM_ID));
        String name = cursor.getString(cursor.getColumnIndexOrThrow(KEY_FOOD_ITEM_NAME));
        double price = cursor.getDouble(cursor.getColumnIndexOrThrow(KEY_FOOD_ITEM_PRICE));
        String category = cursor.getString(cursor.getColumnIndexOrThrow(KEY_FOOD_ITEM_CATEGORY));
        String imageUrl = cursor.getString(cursor.getColumnIndexOrThrow(KEY_FOOD_ITEM_IMAGE_URL));
        String description = cursor.getString(cursor.getColumnIndexOrThrow(KEY_FOOD_ITEM_DESCRIPTION));
        boolean isAvailable = cursor.getInt(cursor.getColumnIndexOrThrow(KEY_FOOD_ITEM_IS_AVAILABLE)) == 1;
        
        return new LocalizedMenuItem(id, name, price, category, imageUrl, isAvailable, description);
    }
    
    // Check if the database is empty
    public boolean isDatabaseEmpty() {
        SQLiteDatabase db = getReadableDatabase();
        String countQuery = "SELECT COUNT(*) FROM " + TABLE_FOOD_ITEMS;
        Cursor cursor = db.rawQuery(countQuery, null);
        cursor.moveToFirst();
        int count = cursor.getInt(0);
        cursor.close();
        return count == 0;
    }
    
    // Clear all food items from the database
    public boolean clearAllFoodItems() {
        try {
            SQLiteDatabase db = getWritableDatabase();
            
            // Delete all rows
            int rowsAffected = db.delete(TABLE_FOOD_ITEMS, null, null);
            
            Log.d(TAG, "Cleared all food items, rows affected: " + rowsAffected);
            
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Error clearing food items", e);
            return false;
        }
    }
} 