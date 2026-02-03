package com.example.hotelmanagement.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * SQLite Database Helper for Table Status Management
 * This class handles tracking table occupancy status in local SQLite storage
 */
public class TableStatusDBHelper extends SQLiteOpenHelper {
    private static final String TAG = "TableStatusDBHelper";
    private static TableStatusDBHelper sInstance;
    
    // Database Info
    private static final String DATABASE_NAME = "table_status.db";
    private static final int DATABASE_VERSION = 1;

    // Table Names
    private static final String TABLE_STATUS = "table_status";

    // Table Status Columns
    private static final String KEY_TABLE_NUMBER = "table_number";
    private static final String KEY_OCCUPIED = "is_occupied";
    private static final String KEY_ORDER_ID = "order_id";
    private static final String KEY_LAST_UPDATED = "last_updated";

    // Singleton pattern to prevent multiple database connections
    public static synchronized TableStatusDBHelper getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new TableStatusDBHelper(context.getApplicationContext());
        }
        return sInstance;
    }

    private TableStatusDBHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Create table_status table
        String CREATE_TABLE_STATUS = "CREATE TABLE " + TABLE_STATUS + "("
                + KEY_TABLE_NUMBER + " TEXT PRIMARY KEY,"
                + KEY_OCCUPIED + " INTEGER DEFAULT 0,"  // 0 = not occupied, 1 = occupied
                + KEY_ORDER_ID + " TEXT,"
                + KEY_LAST_UPDATED + " INTEGER"
                + ")";

        db.execSQL(CREATE_TABLE_STATUS);
        Log.d(TAG, "Created table status database table");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion != newVersion) {
            // Drop older table if it exists
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_STATUS);
            
            // Recreate database
            onCreate(db);
        }
    }

    /**
     * Update a table's status
     * @param tableNumber The table number
     * @param isOccupied Whether the table is occupied
     * @param orderId Associated order ID (can be null)
     * @return success or failure
     */
    public boolean updateTableStatus(String tableNumber, boolean isOccupied, String orderId) {
        SQLiteDatabase db = getWritableDatabase();
        
        try {
            ContentValues values = new ContentValues();
            values.put(KEY_OCCUPIED, isOccupied ? 1 : 0);
            values.put(KEY_ORDER_ID, orderId);
            values.put(KEY_LAST_UPDATED, System.currentTimeMillis());
            
            // Check if record exists
            Cursor cursor = db.query(TABLE_STATUS, new String[]{KEY_TABLE_NUMBER}, 
                    KEY_TABLE_NUMBER + "=?", new String[]{tableNumber}, null, null, null);
            
            int rows;
            if (cursor != null && cursor.getCount() > 0) {
                // Update existing record
                rows = db.update(TABLE_STATUS, values, KEY_TABLE_NUMBER + "=?", new String[]{tableNumber});
            } else {
                // Insert new record
                values.put(KEY_TABLE_NUMBER, tableNumber);
                rows = db.insert(TABLE_STATUS, null, values) != -1 ? 1 : 0;
            }
            
            if (cursor != null) {
                cursor.close();
            }
            
            return rows > 0;
        } catch (Exception e) {
            Log.e(TAG, "Error updating table status", e);
            return false;
        }
    }

    /**
     * Check if a table is occupied
     * @param tableNumber The table number
     * @return true if occupied, false if not or if table not found
     */
    public boolean isTableOccupied(String tableNumber) {
        SQLiteDatabase db = getReadableDatabase();
        
        try {
            Cursor cursor = db.query(TABLE_STATUS, new String[]{KEY_OCCUPIED}, 
                    KEY_TABLE_NUMBER + "=?", new String[]{tableNumber}, null, null, null);
            
            boolean isOccupied = false;
            if (cursor != null && cursor.moveToFirst()) {
                isOccupied = cursor.getInt(0) == 1;
                cursor.close();
            }
            
            return isOccupied;
        } catch (Exception e) {
            Log.e(TAG, "Error checking if table is occupied", e);
            return false;
        }
    }

    /**
     * Get all table status records
     * @return List of table numbers and their occupied status
     */
    public List<TableStatus> getAllTableStatus() {
        List<TableStatus> tableStatuses = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        
        try {
            Cursor cursor = db.query(TABLE_STATUS, null, null, null, null, null, KEY_TABLE_NUMBER);
            
            if (cursor != null && cursor.moveToFirst()) {
                int tableNumberIndex = cursor.getColumnIndex(KEY_TABLE_NUMBER);
                int occupiedIndex = cursor.getColumnIndex(KEY_OCCUPIED);
                int orderIdIndex = cursor.getColumnIndex(KEY_ORDER_ID);
                
                do {
                    TableStatus status = new TableStatus();
                    status.tableNumber = cursor.getString(tableNumberIndex);
                    status.isOccupied = cursor.getInt(occupiedIndex) == 1;
                    status.orderId = cursor.getString(orderIdIndex);
                    
                    tableStatuses.add(status);
                } while (cursor.moveToNext());
                
                cursor.close();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting all table statuses", e);
        }
        
        return tableStatuses;
    }
    
    /**
     * Clear table status for a completed order
     * @param orderId The order ID to clear
     * @return success or failure
     */
    public boolean clearTableStatusForOrder(String orderId) {
        if (orderId == null || orderId.isEmpty()) {
            return false;
        }
        
        SQLiteDatabase db = getWritableDatabase();
        
        try {
            // Find tables associated with this order
            Cursor cursor = db.query(TABLE_STATUS, new String[]{KEY_TABLE_NUMBER}, 
                    KEY_ORDER_ID + "=?", new String[]{orderId}, null, null, null);
            
            boolean success = false;
            if (cursor != null && cursor.moveToFirst()) {
                int tableNumberIndex = cursor.getColumnIndex(KEY_TABLE_NUMBER);
                
                do {
                    String tableNumber = cursor.getString(tableNumberIndex);
                    
                    // Mark table as not occupied and clear order ID
                    ContentValues values = new ContentValues();
                    values.put(KEY_OCCUPIED, 0);
                    values.put(KEY_ORDER_ID, (String) null);
                    values.put(KEY_LAST_UPDATED, System.currentTimeMillis());
                    
                    db.update(TABLE_STATUS, values, KEY_TABLE_NUMBER + "=?", 
                            new String[]{tableNumber});
                    
                    success = true;
                } while (cursor.moveToNext());
                
                cursor.close();
            }
            
            return success;
        } catch (Exception e) {
            Log.e(TAG, "Error clearing table status for order", e);
            return false;
        }
    }
    
    /**
     * Inner class to hold table status data
     */
    public static class TableStatus {
        public String tableNumber;
        public boolean isOccupied;
        public String orderId;
    }
} 