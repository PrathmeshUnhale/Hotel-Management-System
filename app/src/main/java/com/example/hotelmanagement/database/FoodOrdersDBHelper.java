package com.example.hotelmanagement.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.example.hotelmanagement.models.FoodOrderModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SQLite Database Helper for Food Orders
 * This class is used for managing local food order data
 */
public class FoodOrdersDBHelper extends SQLiteOpenHelper {
    private static final String TAG = "FoodOrdersDBHelper";
    
    // Database Info
    private static final String DATABASE_NAME = "food_orders.db";
    private static final int DATABASE_VERSION = 1;

    // Table Names
    private static final String TABLE_ORDERS = "orders";
    private static final String TABLE_ORDER_ITEMS = "order_items";

    // Orders Table Columns
    private static final String KEY_ORDER_ID = "order_id";
    private static final String KEY_TABLE_NUMBER = "table_number";
    private static final String KEY_ROOM_NUMBER = "room_number";
    private static final String KEY_ORDER_STATUS = "status";
    private static final String KEY_ORDER_TIME = "order_time";
    private static final String KEY_WAITER_ID = "waiter_id";
    private static final String KEY_WAITER_NAME = "waiter_name";
    private static final String KEY_TOTAL_AMOUNT = "total_amount";
    
    // Order Items Table Columns
    private static final String KEY_ITEM_ID = "item_id";
    private static final String KEY_ITEM_NAME = "item_name";
    private static final String KEY_ITEM_PRICE = "price";
    private static final String KEY_ITEM_QUANTITY = "quantity";

    public FoodOrdersDBHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Create Orders table
        String CREATE_ORDERS_TABLE = "CREATE TABLE " + TABLE_ORDERS + "("
                + KEY_ORDER_ID + " TEXT PRIMARY KEY,"
                + KEY_TABLE_NUMBER + " TEXT,"
                + KEY_ROOM_NUMBER + " TEXT,"
                + KEY_ORDER_STATUS + " TEXT,"
                + KEY_ORDER_TIME + " INTEGER,"
                + KEY_WAITER_ID + " TEXT,"
                + KEY_WAITER_NAME + " TEXT,"
                + KEY_TOTAL_AMOUNT + " REAL"
                + ")";

        // Create Order Items table
        String CREATE_ORDER_ITEMS_TABLE = "CREATE TABLE " + TABLE_ORDER_ITEMS + "("
                + KEY_ITEM_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + KEY_ORDER_ID + " TEXT,"
                + KEY_ITEM_NAME + " TEXT,"
                + KEY_ITEM_PRICE + " REAL,"
                + KEY_ITEM_QUANTITY + " INTEGER,"
                + "FOREIGN KEY(" + KEY_ORDER_ID + ") REFERENCES " + TABLE_ORDERS + "(" + KEY_ORDER_ID + ")"
                + ")";

        db.execSQL(CREATE_ORDERS_TABLE);
        db.execSQL(CREATE_ORDER_ITEMS_TABLE);
        
        Log.d(TAG, "Created food orders database tables");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion != newVersion) {
            // Drop older tables if they exist
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_ORDER_ITEMS);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_ORDERS);
            
            // Recreate database
            onCreate(db);
        }
    }

    /**
     * Add a new food order to the database
     * @param order The order to add
     * @return The row ID or -1 if failed
     */
    public long addOrder(FoodOrderModel order) {
        SQLiteDatabase db = getWritableDatabase();
        long result = -1;
        
        try {
            db.beginTransaction();
            
            ContentValues orderValues = new ContentValues();
            orderValues.put(KEY_ORDER_ID, order.getOrderId());
            orderValues.put(KEY_TABLE_NUMBER, order.getTableNumber());
            orderValues.put(KEY_ROOM_NUMBER, order.getRoomNumber());
            orderValues.put(KEY_ORDER_STATUS, order.getStatus());
            orderValues.put(KEY_ORDER_TIME, order.getOrderTime() != null ? 
                    order.getOrderTime().getSeconds() * 1000 : System.currentTimeMillis());
            orderValues.put(KEY_WAITER_ID, order.getWaiterId());
            orderValues.put(KEY_WAITER_NAME, order.getWaiterName());
            orderValues.put(KEY_TOTAL_AMOUNT, order.getTotalAmount());
            
            result = db.insert(TABLE_ORDERS, null, orderValues);
            
            if (result != -1 && order.getItems() != null) {
                for (Map<String, Object> item : order.getItems()) {
                    ContentValues itemValues = new ContentValues();
                    itemValues.put(KEY_ORDER_ID, order.getOrderId());
                    itemValues.put(KEY_ITEM_NAME, (String) item.get("name"));
                    itemValues.put(KEY_ITEM_PRICE, (Double) item.get("price"));
                    itemValues.put(KEY_ITEM_QUANTITY, (Integer) item.get("quantity"));
                    
                    db.insert(TABLE_ORDER_ITEMS, null, itemValues);
                }
            }
            
            db.setTransactionSuccessful();
        } catch (Exception e) {
            Log.e(TAG, "Error adding order: " + e.getMessage());
            result = -1;
        } finally {
            db.endTransaction();
        }
        
        return result;
    }

    /**
     * Update an existing food order
     * @param order The order to update
     * @return The number of rows affected
     */
    public int updateOrder(FoodOrderModel order) {
        SQLiteDatabase db = getWritableDatabase();
        int result = 0;
        
        try {
            db.beginTransaction();
            
            ContentValues orderValues = new ContentValues();
            orderValues.put(KEY_ORDER_STATUS, order.getStatus());
            orderValues.put(KEY_TOTAL_AMOUNT, order.getTotalAmount());
            
            result = db.update(TABLE_ORDERS, orderValues, 
                    KEY_ORDER_ID + " = ?", 
                    new String[]{order.getOrderId()});
            
            if (result > 0 && order.getItems() != null) {
                // Delete previous items
                db.delete(TABLE_ORDER_ITEMS, KEY_ORDER_ID + " = ?", 
                        new String[]{order.getOrderId()});
                
                // Insert new items
                for (Map<String, Object> item : order.getItems()) {
                    ContentValues itemValues = new ContentValues();
                    itemValues.put(KEY_ORDER_ID, order.getOrderId());
                    itemValues.put(KEY_ITEM_NAME, (String) item.get("name"));
                    itemValues.put(KEY_ITEM_PRICE, (Double) item.get("price"));
                    itemValues.put(KEY_ITEM_QUANTITY, (Integer) item.get("quantity"));
                    
                    db.insert(TABLE_ORDER_ITEMS, null, itemValues);
                }
            }
            
            db.setTransactionSuccessful();
        } catch (Exception e) {
            Log.e(TAG, "Error updating order: " + e.getMessage());
            result = 0;
        } finally {
            db.endTransaction();
        }
        
        return result;
    }

    /**
     * Delete a food order and its items
     * @param orderId The ID of the order to delete
     * @return The number of rows affected
     */
    public int deleteOrder(String orderId) {
        SQLiteDatabase db = getWritableDatabase();
        int result = 0;
        
        try {
            db.beginTransaction();
            
            // Delete order items first (foreign key constraint)
            db.delete(TABLE_ORDER_ITEMS, KEY_ORDER_ID + " = ?", 
                    new String[]{orderId});
            
            // Then delete the order
            result = db.delete(TABLE_ORDERS, KEY_ORDER_ID + " = ?", 
                    new String[]{orderId});
            
            db.setTransactionSuccessful();
        } catch (Exception e) {
            Log.e(TAG, "Error deleting order: " + e.getMessage());
            result = 0;
        } finally {
            db.endTransaction();
        }
        
        return result;
    }

    /**
     * Utility method to close the database
     */
    public void closeDB() {
        SQLiteDatabase db = getReadableDatabase();
        if (db != null && db.isOpen()) {
            db.close();
        }
    }
} 