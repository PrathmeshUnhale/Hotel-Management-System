package com.example.hotelmanagement.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.example.hotelmanagement.models.FoodOrderModel;
import com.google.firebase.Timestamp;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FoodOrderDBHelper extends SQLiteOpenHelper {
    private static final String TAG = "FoodOrderDBHelper";
    
    // Database Info
    private static final String DATABASE_NAME = "FoodOrdersDatabase";
    private static final int DATABASE_VERSION = 1;
    
    // Table Names
    private static final String TABLE_FOOD_ORDERS = "food_orders";
    
    // Food Orders Table Columns
    private static final String KEY_ORDER_ID = "order_id";
    private static final String KEY_TABLE_NUMBER = "table_number";
    private static final String KEY_ROOM_NUMBER = "room_number";
    private static final String KEY_STATUS = "status";
    private static final String KEY_NOTES = "notes";
    private static final String KEY_WAITER_ID = "waiter_id";
    private static final String KEY_WAITER_NAME = "waiter_name";
    private static final String KEY_ORDER_TIME = "order_time";
    private static final String KEY_PREPARED_TIME = "prepared_time";
    private static final String KEY_READY_TIME = "ready_time";
    private static final String KEY_DELIVERED_TIME = "delivered_time";
    private static final String KEY_COMPLETED_TIME = "completed_time";
    private static final String KEY_TOTAL_AMOUNT = "total_amount";
    private static final String KEY_ITEMS = "items"; // JSON string of order items
    private static final String KEY_BILL_ID = "bill_id";
    private static final String KEY_PAYMENT_STATUS = "payment_status";
    private static final String KEY_PAYMENT_METHOD = "payment_method";
    private static final String KEY_PAYMENT_TIME = "payment_time";
    
    // Singleton instance
    private static FoodOrderDBHelper instance;
    
    // Get singleton instance
    public static synchronized FoodOrderDBHelper getInstance(Context context) {
        if (instance == null) {
            instance = new FoodOrderDBHelper(context.getApplicationContext());
        }
        return instance;
    }
    
    private FoodOrderDBHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }
    
    @Override
    public void onCreate(SQLiteDatabase db) {
        String CREATE_FOOD_ORDERS_TABLE = "CREATE TABLE " + TABLE_FOOD_ORDERS + "("
                + KEY_ORDER_ID + " TEXT PRIMARY KEY,"
                + KEY_TABLE_NUMBER + " TEXT,"
                + KEY_ROOM_NUMBER + " TEXT,"
                + KEY_STATUS + " TEXT,"
                + KEY_NOTES + " TEXT,"
                + KEY_WAITER_ID + " TEXT,"
                + KEY_WAITER_NAME + " TEXT,"
                + KEY_ORDER_TIME + " INTEGER,"
                + KEY_PREPARED_TIME + " INTEGER,"
                + KEY_READY_TIME + " INTEGER,"
                + KEY_DELIVERED_TIME + " INTEGER,"
                + KEY_COMPLETED_TIME + " INTEGER,"
                + KEY_TOTAL_AMOUNT + " REAL,"
                + KEY_ITEMS + " TEXT,"
                + KEY_BILL_ID + " TEXT,"
                + KEY_PAYMENT_STATUS + " TEXT,"
                + KEY_PAYMENT_METHOD + " TEXT,"
                + KEY_PAYMENT_TIME + " INTEGER"
                + ")";
        
        db.execSQL(CREATE_FOOD_ORDERS_TABLE);
        Log.d(TAG, "Food orders table created");
    }
    
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion != newVersion) {
            // Drop older table if it exists
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_FOOD_ORDERS);
            // Create tables again
            onCreate(db);
        }
    }
    
    // Add a new food order
    public boolean addFoodOrder(FoodOrderModel order) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            
            ContentValues values = createContentValuesFromOrder(order);
            
            // Insert the new row
            long result = db.insert(TABLE_FOOD_ORDERS, null, values);
            
            Log.d(TAG, "Food order added with ID: " + order.getOrderId() + ", result: " + result);
            
            return result != -1;
        } catch (Exception e) {
            Log.e(TAG, "Error adding food order", e);
            return false;
        }
    }
    
    // Update an existing food order
    public boolean updateFoodOrder(FoodOrderModel order) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            
            ContentValues values = createContentValuesFromOrder(order);
            
            // Update the row
            int rowsAffected = db.update(TABLE_FOOD_ORDERS, values, KEY_ORDER_ID + " = ?", 
                    new String[]{order.getOrderId()});
            
            Log.d(TAG, "Food order updated with ID: " + order.getOrderId() + ", rows affected: " + rowsAffected);
            
            return rowsAffected > 0;
        } catch (Exception e) {
            Log.e(TAG, "Error updating food order", e);
            return false;
        }
    }
    
    // Update order status
    public boolean updateOrderStatus(String orderId, String newStatus) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            
            // First get the current order to update timestamps correctly
            FoodOrderModel order = getFoodOrder(orderId);
            if (order == null) {
                Log.e(TAG, "Order not found with ID: " + orderId);
                return false;
            }
            
            // Update status and timestamp based on the new status
            order.setStatus(newStatus);
            
            // Now update in database
            return updateFoodOrder(order);
        } catch (Exception e) {
            Log.e(TAG, "Error updating order status", e);
            return false;
        }
    }
    
    // Delete a food order
    public boolean deleteFoodOrder(String orderId) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            
            // Delete the row
            int rowsAffected = db.delete(TABLE_FOOD_ORDERS, KEY_ORDER_ID + " = ?", new String[]{orderId});
            
            Log.d(TAG, "Food order deleted with ID: " + orderId + ", rows affected: " + rowsAffected);
            
            return rowsAffected > 0;
        } catch (Exception e) {
            Log.e(TAG, "Error deleting food order", e);
            return false;
        }
    }
    
    // Get all food orders
    public List<FoodOrderModel> getAllFoodOrders() {
        List<FoodOrderModel> orders = new ArrayList<>();
        
        // Select All Query
        String selectQuery = "SELECT * FROM " + TABLE_FOOD_ORDERS;
        
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(selectQuery, null);
        
        // Loop through all rows and add to list
        if (cursor.moveToFirst()) {
            do {
                FoodOrderModel order = createOrderFromCursor(cursor);
                orders.add(order);
            } while (cursor.moveToNext());
        }
        
        cursor.close();
        
        return orders;
    }
    
    // Get food orders by status
    public List<FoodOrderModel> getFoodOrdersByStatus(String status) {
        List<FoodOrderModel> orders = new ArrayList<>();
        
        SQLiteDatabase db = getReadableDatabase();
        
        Cursor cursor = db.query(
                TABLE_FOOD_ORDERS,
                null,
                KEY_STATUS + " = ?",
                new String[]{status},
                null,
                null,
                KEY_ORDER_TIME + " DESC"
        );
        
        if (cursor.moveToFirst()) {
            do {
                FoodOrderModel order = createOrderFromCursor(cursor);
                orders.add(order);
            } while (cursor.moveToNext());
        }
        
        cursor.close();
        
        return orders;
    }
    
    // Get food orders by multiple statuses
    public List<FoodOrderModel> getFoodOrdersByStatuses(List<String> statuses) {
        List<FoodOrderModel> orders = new ArrayList<>();
        
        if (statuses == null || statuses.isEmpty()) {
            return orders;
        }
        
        SQLiteDatabase db = getReadableDatabase();
        
        // Build the WHERE clause with placeholders for each status
        StringBuilder whereClause = new StringBuilder();
        whereClause.append(KEY_STATUS).append(" IN (");
        for (int i = 0; i < statuses.size(); i++) {
            whereClause.append("?");
            if (i < statuses.size() - 1) {
                whereClause.append(",");
            }
        }
        whereClause.append(")");
        
        String[] whereArgs = statuses.toArray(new String[0]);
        
        Cursor cursor = db.query(
                TABLE_FOOD_ORDERS,
                null,
                whereClause.toString(),
                whereArgs,
                null,
                null,
                KEY_ORDER_TIME + " DESC"
        );
        
        if (cursor.moveToFirst()) {
            do {
                FoodOrderModel order = createOrderFromCursor(cursor);
                orders.add(order);
            } while (cursor.moveToNext());
        }
        
        cursor.close();
        
        return orders;
    }
    
    // Get pending orders for kitchen (PENDING, PREPARING, READY)
    public List<FoodOrderModel> getPendingOrders() {
        return getFoodOrdersByStatuses(Arrays.asList("PENDING", "PREPARING", "READY"));
    }
    
    // Get a food order by ID
    public FoodOrderModel getFoodOrder(String orderId) {
        SQLiteDatabase db = getReadableDatabase();
        
        Cursor cursor = db.query(
                TABLE_FOOD_ORDERS,
                null,
                KEY_ORDER_ID + " = ?",
                new String[]{orderId},
                null,
                null,
                null
        );
        
        FoodOrderModel order = null;
        
        if (cursor.moveToFirst()) {
            order = createOrderFromCursor(cursor);
        }
        
        cursor.close();
        
        return order;
    }
    
    // Get food orders by table number
    public List<FoodOrderModel> getFoodOrdersByTableNumber(String tableNumber) {
        List<FoodOrderModel> orders = new ArrayList<>();
        
        SQLiteDatabase db = getReadableDatabase();
        
        Cursor cursor = db.query(
                TABLE_FOOD_ORDERS,
                null,
                KEY_TABLE_NUMBER + " = ?",
                new String[]{tableNumber},
                null,
                null,
                KEY_ORDER_TIME + " DESC"
        );
        
        if (cursor.moveToFirst()) {
            do {
                FoodOrderModel order = createOrderFromCursor(cursor);
                orders.add(order);
            } while (cursor.moveToNext());
        }
        
        cursor.close();
        
        return orders;
    }
    
    // Get food orders by room number
    public List<FoodOrderModel> getFoodOrdersByRoomNumber(String roomNumber) {
        List<FoodOrderModel> orders = new ArrayList<>();
        
        SQLiteDatabase db = getReadableDatabase();
        
        Cursor cursor = db.query(
                TABLE_FOOD_ORDERS,
                null,
                KEY_ROOM_NUMBER + " = ?",
                new String[]{roomNumber},
                null,
                null,
                KEY_ORDER_TIME + " DESC"
        );
        
        if (cursor.moveToFirst()) {
            do {
                FoodOrderModel order = createOrderFromCursor(cursor);
                orders.add(order);
            } while (cursor.moveToNext());
        }
        
        cursor.close();
        
        return orders;
    }
    
    // Helper method to create ContentValues from a FoodOrderModel
    private ContentValues createContentValuesFromOrder(FoodOrderModel order) throws JSONException {
        ContentValues values = new ContentValues();
        
        values.put(KEY_ORDER_ID, order.getOrderId());
        values.put(KEY_TABLE_NUMBER, order.getTableNumber());
        values.put(KEY_ROOM_NUMBER, order.getRoomNumber());
        values.put(KEY_STATUS, order.getStatus());
        values.put(KEY_NOTES, order.getNotes());
        values.put(KEY_WAITER_ID, order.getWaiterId());
        values.put(KEY_WAITER_NAME, order.getWaiterName());
        
        // Convert timestamps to milliseconds for storage
        if (order.getOrderTime() != null) {
            values.put(KEY_ORDER_TIME, order.getOrderTime().toDate().getTime());
        }
        if (order.getPreparedTime() != null) {
            values.put(KEY_PREPARED_TIME, order.getPreparedTime().toDate().getTime());
        }
        if (order.getReadyTime() != null) {
            values.put(KEY_READY_TIME, order.getReadyTime().toDate().getTime());
        }
        if (order.getDeliveredTime() != null) {
            values.put(KEY_DELIVERED_TIME, order.getDeliveredTime().toDate().getTime());
        }
        if (order.getCompletedTime() != null) {
            values.put(KEY_COMPLETED_TIME, order.getCompletedTime().toDate().getTime());
        }
        
        values.put(KEY_TOTAL_AMOUNT, order.getTotalAmount());
        values.put(KEY_BILL_ID, order.getBillId());
        values.put(KEY_PAYMENT_STATUS, order.getPaymentStatus());
        values.put(KEY_PAYMENT_METHOD, order.getPaymentMethod());
        
        if (order.getPaymentTime() != null) {
            values.put(KEY_PAYMENT_TIME, order.getPaymentTime().toDate().getTime());
        }
        
        // Convert items list to JSON
        if (order.getItems() != null) {
            JSONArray itemsArray = new JSONArray();
            for (Map<String, Object> item : order.getItems()) {
                JSONObject itemObject = new JSONObject();
                for (Map.Entry<String, Object> entry : item.entrySet()) {
                    itemObject.put(entry.getKey(), entry.getValue());
                }
                itemsArray.put(itemObject);
            }
            values.put(KEY_ITEMS, itemsArray.toString());
        }
        
        return values;
    }
    
    // Helper method to create a FoodOrderModel from a Cursor
    private FoodOrderModel createOrderFromCursor(Cursor cursor) {
        FoodOrderModel order = new FoodOrderModel();
        
        order.setOrderId(cursor.getString(cursor.getColumnIndexOrThrow(KEY_ORDER_ID)));
        order.setTableNumber(cursor.getString(cursor.getColumnIndexOrThrow(KEY_TABLE_NUMBER)));
        order.setRoomNumber(cursor.getString(cursor.getColumnIndexOrThrow(KEY_ROOM_NUMBER)));
        order.setStatus(cursor.getString(cursor.getColumnIndexOrThrow(KEY_STATUS)));
        order.setNotes(cursor.getString(cursor.getColumnIndexOrThrow(KEY_NOTES)));
        order.setWaiterId(cursor.getString(cursor.getColumnIndexOrThrow(KEY_WAITER_ID)));
        order.setWaiterName(cursor.getString(cursor.getColumnIndexOrThrow(KEY_WAITER_NAME)));
        
        // Convert timestamps from milliseconds
        int orderTimeIndex = cursor.getColumnIndex(KEY_ORDER_TIME);
        if (orderTimeIndex != -1 && !cursor.isNull(orderTimeIndex)) {
            long timestamp = cursor.getLong(orderTimeIndex);
            order.setOrderTime(new Timestamp(new Date(timestamp)));
        }
        
        int preparedTimeIndex = cursor.getColumnIndex(KEY_PREPARED_TIME);
        if (preparedTimeIndex != -1 && !cursor.isNull(preparedTimeIndex)) {
            long timestamp = cursor.getLong(preparedTimeIndex);
            order.setPreparedTime(new Timestamp(new Date(timestamp)));
        }
        
        int readyTimeIndex = cursor.getColumnIndex(KEY_READY_TIME);
        if (readyTimeIndex != -1 && !cursor.isNull(readyTimeIndex)) {
            long timestamp = cursor.getLong(readyTimeIndex);
            order.setReadyTime(new Timestamp(new Date(timestamp)));
        }
        
        int deliveredTimeIndex = cursor.getColumnIndex(KEY_DELIVERED_TIME);
        if (deliveredTimeIndex != -1 && !cursor.isNull(deliveredTimeIndex)) {
            long timestamp = cursor.getLong(deliveredTimeIndex);
            order.setDeliveredTime(new Timestamp(new Date(timestamp)));
        }
        
        int completedTimeIndex = cursor.getColumnIndex(KEY_COMPLETED_TIME);
        if (completedTimeIndex != -1 && !cursor.isNull(completedTimeIndex)) {
            long timestamp = cursor.getLong(completedTimeIndex);
            order.setCompletedTime(new Timestamp(new Date(timestamp)));
        }
        
        order.setTotalAmount(cursor.getDouble(cursor.getColumnIndexOrThrow(KEY_TOTAL_AMOUNT)));
        
        int billIdIndex = cursor.getColumnIndex(KEY_BILL_ID);
        if (billIdIndex != -1 && !cursor.isNull(billIdIndex)) {
            order.setBillId(cursor.getString(billIdIndex));
        }
        
        int paymentStatusIndex = cursor.getColumnIndex(KEY_PAYMENT_STATUS);
        if (paymentStatusIndex != -1 && !cursor.isNull(paymentStatusIndex)) {
            order.setPaymentStatus(cursor.getString(paymentStatusIndex));
        }
        
        int paymentMethodIndex = cursor.getColumnIndex(KEY_PAYMENT_METHOD);
        if (paymentMethodIndex != -1 && !cursor.isNull(paymentMethodIndex)) {
            order.setPaymentMethod(cursor.getString(paymentMethodIndex));
        }
        
        int paymentTimeIndex = cursor.getColumnIndex(KEY_PAYMENT_TIME);
        if (paymentTimeIndex != -1 && !cursor.isNull(paymentTimeIndex)) {
            long timestamp = cursor.getLong(paymentTimeIndex);
            order.setPaymentTime(new Timestamp(new Date(timestamp)));
        }
        
        // Parse items from JSON
        String itemsJson = cursor.getString(cursor.getColumnIndexOrThrow(KEY_ITEMS));
        if (itemsJson != null && !itemsJson.isEmpty()) {
            try {
                JSONArray itemsArray = new JSONArray(itemsJson);
                List<Map<String, Object>> items = new ArrayList<>();
                
                for (int i = 0; i < itemsArray.length(); i++) {
                    JSONObject itemObj = itemsArray.getJSONObject(i);
                    Map<String, Object> item = new HashMap<>();
                    
                    // Extract all keys
                    JSONArray names = itemObj.names();
                    if (names != null) {
                        for (int j = 0; j < names.length(); j++) {
                            String key = names.getString(j);
                            Object value = itemObj.get(key);
                            item.put(key, value);
                        }
                    }
                    
                    items.add(item);
                }
                
                order.setItems(items);
            } catch (JSONException e) {
                Log.e(TAG, "Error parsing order items JSON", e);
            }
        }
        
        return order;
    }
} 