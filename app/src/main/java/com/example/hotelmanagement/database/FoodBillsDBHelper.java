package com.example.hotelmanagement.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.example.hotelmanagement.models.BillModel;
import com.google.firebase.Timestamp;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * SQLite Database Helper for Food Bills
 * This class handles all food bill transactions and stores them locally
 */
public class FoodBillsDBHelper extends SQLiteOpenHelper {
    private static final String TAG = "FoodBillsDBHelper";
    
    // Database Info
    private static final String DATABASE_NAME = "food_bills.db";
    private static final int DATABASE_VERSION = 1;

    // Table Names
    private static final String TABLE_BILLS = "food_bills";
    private static final String TABLE_BILL_ITEMS = "food_bill_items";

    // Bills Table Columns
    private static final String KEY_BILL_ID = "bill_id";
    private static final String KEY_ORDER_ID = "order_id";
    private static final String KEY_TABLE_NUMBER = "table_number";
    private static final String KEY_ROOM_NUMBER = "room_number";
    private static final String KEY_SUBTOTAL = "subtotal";
    private static final String KEY_DISCOUNT_PERCENTAGE = "discount_percentage";
    private static final String KEY_DISCOUNT_AMOUNT = "discount_amount";
    private static final String KEY_CGST_RATE = "cgst_rate";
    private static final String KEY_CGST_AMOUNT = "cgst_amount";
    private static final String KEY_SGST_RATE = "sgst_rate";
    private static final String KEY_SGST_AMOUNT = "sgst_amount";
    private static final String KEY_TAX_AMOUNT = "tax_amount";
    private static final String KEY_TOTAL_AMOUNT = "total_amount";
    private static final String KEY_PAYMENT_METHOD = "payment_method";
    private static final String KEY_PAYMENT_STATUS = "payment_status";
    private static final String KEY_BILL_TIME = "bill_time";
    private static final String KEY_PAYMENT_TIME = "payment_time";
    private static final String KEY_TIMESTAMP = "timestamp";
    private static final String KEY_NOTES = "notes";
    private static final String KEY_STAFF_ID = "staff_id";
    private static final String KEY_STAFF_NAME = "staff_name";
    private static final String KEY_BUSINESS_NAME = "business_name";
    private static final String KEY_BUSINESS_ADDRESS = "business_address";
    private static final String KEY_BUSINESS_GSTIN = "business_gstin";
    private static final String KEY_BUSINESS_PHONE = "business_phone";
    private static final String KEY_BUSINESS_EMAIL = "business_email";
    private static final String KEY_ROOM_BILL_FLAG = "is_room_bill";
    
    // Bill Items Table Columns
    private static final String KEY_ITEM_ID = "item_id";
    private static final String KEY_ITEM_NAME = "item_name";
    private static final String KEY_ITEM_PRICE = "price";
    private static final String KEY_ITEM_QUANTITY = "quantity";

    public FoodBillsDBHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        try {
            Log.d(TAG, "Creating food bills tables");
            
            // Create bills table
            String CREATE_BILLS_TABLE = "CREATE TABLE IF NOT EXISTS " + TABLE_BILLS + "("
                + KEY_BILL_ID + " TEXT PRIMARY KEY,"
                + KEY_ORDER_ID + " TEXT,"
                + KEY_TABLE_NUMBER + " TEXT,"
                + KEY_ROOM_NUMBER + " TEXT,"
                + KEY_SUBTOTAL + " REAL,"
                + KEY_DISCOUNT_PERCENTAGE + " REAL,"
                + KEY_DISCOUNT_AMOUNT + " REAL,"
                + KEY_CGST_RATE + " REAL,"
                + KEY_CGST_AMOUNT + " REAL,"
                + KEY_SGST_RATE + " REAL,"
                + KEY_SGST_AMOUNT + " REAL,"
                + KEY_TAX_AMOUNT + " REAL,"
                + KEY_TOTAL_AMOUNT + " REAL,"
                + KEY_PAYMENT_METHOD + " TEXT,"
                + KEY_PAYMENT_STATUS + " TEXT,"
                    + KEY_TIMESTAMP + " INTEGER,"
                + KEY_BILL_TIME + " TEXT,"
                + KEY_PAYMENT_TIME + " TEXT,"
                + KEY_NOTES + " TEXT,"
                + KEY_STAFF_ID + " TEXT,"
                + KEY_STAFF_NAME + " TEXT,"
                + KEY_BUSINESS_NAME + " TEXT,"
                + KEY_BUSINESS_ADDRESS + " TEXT,"
                + KEY_BUSINESS_GSTIN + " TEXT,"
                + KEY_BUSINESS_PHONE + " TEXT,"
                    + KEY_BUSINESS_EMAIL + " TEXT,"
                    + KEY_ROOM_BILL_FLAG + " INTEGER DEFAULT 0"
                + ")";
            db.execSQL(CREATE_BILLS_TABLE);
        
            // Create bill items table
            String CREATE_BILL_ITEMS_TABLE = "CREATE TABLE IF NOT EXISTS " + TABLE_BILL_ITEMS + "("
                + KEY_ITEM_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + KEY_BILL_ID + " TEXT,"
                + KEY_ITEM_NAME + " TEXT,"
                + KEY_ITEM_PRICE + " REAL,"
                + KEY_ITEM_QUANTITY + " REAL,"
                + "FOREIGN KEY(" + KEY_BILL_ID + ") REFERENCES " + TABLE_BILLS + "(" + KEY_BILL_ID + ")"
                + ")";
            db.execSQL(CREATE_BILL_ITEMS_TABLE);
            
            Log.d(TAG, "Food bills tables created successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error creating food bills tables: " + e.getMessage(), e);
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        try {
            Log.d(TAG, "Upgrading food bills database from version " + oldVersion + " to " + newVersion);
            
            // Check if tables exist before dropping
            Cursor cursor = db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name='" + TABLE_BILLS + "'", null);
            boolean billsTableExists = (cursor != null && cursor.getCount() > 0);
            if (cursor != null) cursor.close();
            
            cursor = db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name='" + TABLE_BILL_ITEMS + "'", null);
            boolean billItemsTableExists = (cursor != null && cursor.getCount() > 0);
            if (cursor != null) cursor.close();
            
            // Drop tables if they exist
            if (billItemsTableExists) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_BILL_ITEMS);
            }
            
            if (billsTableExists) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_BILLS);
            }
        
        // Create tables again
        onCreate(db);
            
            Log.d(TAG, "Food bills database upgraded successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error upgrading food bills database: " + e.getMessage(), e);
        }
    }
    
    /**
     * Add a new food bill to the database
     * @param bill The bill model to save
     * @return The ID of the inserted bill
     */
    public String addBill(BillModel bill) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        
        try {
            Log.d(TAG, "Adding food bill to SQLite: " + bill.getBillId() + 
                  ", OrderID: " + bill.getOrderId() + 
                  ", Amount: " + bill.getTotalAmount() + 
                  ", Payment: " + bill.getPaymentMethod());
            
            // Make sure room_bill_flag is explicitly set to 0 (false)
            bill.setRoomBill(false);
            
            ContentValues values = new ContentValues();
            // Set bill values
            values.put(KEY_BILL_ID, bill.getBillId());
            values.put(KEY_ORDER_ID, bill.getOrderId());
            values.put(KEY_TABLE_NUMBER, bill.getTableNumber());
            values.put(KEY_ROOM_NUMBER, bill.getRoomNumber());
            values.put(KEY_SUBTOTAL, bill.getSubtotal());
            values.put(KEY_DISCOUNT_PERCENTAGE, bill.getDiscountPercentage());
            values.put(KEY_DISCOUNT_AMOUNT, bill.getDiscountAmount());
            values.put(KEY_CGST_RATE, bill.getCgstRate());
            values.put(KEY_CGST_AMOUNT, bill.getCgstAmount());
            values.put(KEY_SGST_RATE, bill.getSgstRate());
            values.put(KEY_SGST_AMOUNT, bill.getSgstAmount());
            values.put(KEY_TAX_AMOUNT, bill.getTaxAmount());
            values.put(KEY_TOTAL_AMOUNT, bill.getTotalAmount());
            values.put(KEY_PAYMENT_METHOD, bill.getPaymentMethod());
            values.put(KEY_PAYMENT_STATUS, bill.getPaymentStatus());
            
            // Convert Timestamp to string for storage
            if (bill.getBillTime() != null) {
                values.put(KEY_BILL_TIME, timestampToString(bill.getBillTime()));
            }
            
            if (bill.getPaymentTime() != null) {
                values.put(KEY_PAYMENT_TIME, timestampToString(bill.getPaymentTime()));
            }
            
            values.put(KEY_TIMESTAMP, bill.getTimestamp());
            values.put(KEY_NOTES, bill.getNotes());
            values.put(KEY_STAFF_ID, bill.getStaffId());
            values.put(KEY_STAFF_NAME, bill.getStaffName());
            values.put(KEY_BUSINESS_NAME, bill.getBusinessName());
            values.put(KEY_BUSINESS_ADDRESS, bill.getBusinessAddress());
            values.put(KEY_BUSINESS_GSTIN, bill.getBusinessGSTIN());
            values.put(KEY_BUSINESS_PHONE, bill.getBusinessPhone());
            values.put(KEY_BUSINESS_EMAIL, bill.getBusinessEmail());
            
            // Explicitly set room_bill_flag to 0 (false) for food bills
            values.put(KEY_ROOM_BILL_FLAG, 0);
            
            // Insert bill with CONFLICT_REPLACE to update if bill ID already exists
            long rowId = db.insertWithOnConflict(TABLE_BILLS, null, values, SQLiteDatabase.CONFLICT_REPLACE);
            if (rowId == -1) {
                Log.e(TAG, "Error inserting food bill: insert returned -1");
                return null;
            }
            
            Log.d(TAG, "Food bill inserted with row ID: " + rowId);
            
            // Insert bill items if available
            int itemCount = 0;
            if (bill.getItems() != null && !bill.getItems().isEmpty()) {
                // First delete any existing items for this bill
                db.delete(TABLE_BILL_ITEMS, KEY_BILL_ID + "=?", new String[]{bill.getBillId()});
                
                for (Map<String, Object> item : bill.getItems()) {
                    ContentValues itemValues = new ContentValues();
                    itemValues.put(KEY_BILL_ID, bill.getBillId());
                    itemValues.put(KEY_ITEM_NAME, (String) item.get("name"));
                    
                    // Handle numeric values safely
                    if (item.get("price") instanceof Number) {
                        itemValues.put(KEY_ITEM_PRICE, ((Number) item.get("price")).doubleValue());
                    } else if (item.get("price") instanceof String) {
                        try {
                            double price = Double.parseDouble((String)item.get("price"));
                            itemValues.put(KEY_ITEM_PRICE, price);
                        } catch (NumberFormatException e) {
                            itemValues.put(KEY_ITEM_PRICE, 0.0);
                        }
                    } else {
                        itemValues.put(KEY_ITEM_PRICE, 0.0);
                    }
                    
                    if (item.get("quantity") instanceof Number) {
                        itemValues.put(KEY_ITEM_QUANTITY, ((Number) item.get("quantity")).doubleValue());
                    } else if (item.get("quantity") instanceof String) {
                        try {
                            double quantity = Double.parseDouble((String)item.get("quantity"));
                            itemValues.put(KEY_ITEM_QUANTITY, quantity);
                        } catch (NumberFormatException e) {
                            itemValues.put(KEY_ITEM_QUANTITY, 1.0);
                        }
                    } else {
                        itemValues.put(KEY_ITEM_QUANTITY, 1.0);
                    }
                    
                    long itemRowId = db.insertWithOnConflict(TABLE_BILL_ITEMS, null, itemValues, SQLiteDatabase.CONFLICT_REPLACE);
                    if (itemRowId != -1) {
                        itemCount++;
                    }
                }
            }
            Log.d(TAG, "Inserted " + itemCount + " bill items for bill " + bill.getBillId());
            
            // Verify that the bill was properly inserted by retrieving it from the database
            verifyBillInsertion(db, bill.getBillId());
            
            db.setTransactionSuccessful();
            return bill.getBillId();
        } catch (Exception e) {
            Log.e(TAG, "Error adding bill to SQLite: " + e.getMessage(), e);
            return null;
        } finally {
            db.endTransaction();
        }
    }
    
    /**
     * Verify that a bill was properly inserted by retrieving it from the database
     */
    private void verifyBillInsertion(SQLiteDatabase db, String billId) {
        try {
            Cursor cursor = db.query(TABLE_BILLS, null, KEY_BILL_ID + "=?",
                    new String[] { billId }, null, null, null);
            
            if (cursor != null && cursor.moveToFirst()) {
                double amount = cursor.getDouble(cursor.getColumnIndex(KEY_TOTAL_AMOUNT));
                String paymentMethod = cursor.getString(cursor.getColumnIndex(KEY_PAYMENT_METHOD));
                long timestamp = cursor.getLong(cursor.getColumnIndex(KEY_TIMESTAMP));
                
                Log.d(TAG, "Verified bill in database: ID=" + billId + 
                      ", Amount=" + amount + 
                      ", Payment=" + paymentMethod + 
                      ", Timestamp=" + timestamp);
                
                cursor.close();
            } else {
                Log.e(TAG, "Could not verify bill in database: " + billId);
                if (cursor != null) cursor.close();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error verifying bill insertion: " + e.getMessage(), e);
        }
    }
    
    /**
     * Get a bill by its ID
     * @param billId The ID of the bill to retrieve
     * @return The bill model, or null if not found
     */
    public BillModel getBillById(String billId) {
        SQLiteDatabase db = this.getReadableDatabase();
        
        Cursor cursor = db.query(TABLE_BILLS, null, KEY_BILL_ID + "=?",
                new String[] { billId }, null, null, null);
        
        if (cursor != null && cursor.moveToFirst()) {
            BillModel bill = cursorToBill(cursor);
            cursor.close();
            
            // Fetch bill items
            bill.setItems(getBillItems(billId));
            
            return bill;
        }
        
        if (cursor != null) {
            cursor.close();
        }
        
        return null;
    }
    
    /**
     * Get all food bills from the database
     * @return List of all food bills
     */
    public List<BillModel> getAllBills() {
        List<BillModel> bills = new ArrayList<>();
        
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT * FROM " + TABLE_BILLS + " ORDER BY " + KEY_TIMESTAMP + " DESC";
        
        Cursor cursor = null;
        try {
            Log.d(TAG, "Getting all food bills from SQLite database");
            cursor = db.rawQuery(query, null);
            
            if (cursor != null && cursor.moveToFirst()) {
                int count = 0;
                do {
                    BillModel bill = cursorToBill(cursor);
                    
                    // Set room bill flag to false since these are food bills
                    bill.setRoomBill(false);
                    
                    // Fetch bill items
                    bill.setItems(getBillItems(bill.getBillId()));
                    
                    bills.add(bill);
                    count++;
                    
                    // Log details of first few bills for debugging
                    if (count <= 3) {
                        Log.d(TAG, "Retrieved food bill: ID=" + bill.getBillId() + 
                             ", OrderID=" + bill.getOrderId() + 
                             ", Amount=" + bill.getTotalAmount() + 
                             ", Date=" + (bill.getBillTime() != null ? bill.getBillTime().toDate() : "null") +
                             ", Timestamp=" + bill.getTimestamp());
                    }
                } while (cursor.moveToNext());
            }
            
            Log.d(TAG, "Retrieved " + bills.size() + " food bills from database");
        } catch (Exception e) {
            Log.e(TAG, "Error getting all bills from SQLite: " + e.getMessage(), e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        
        return bills;
    }
    
    /**
     * Get bills by date range
     * @param startDate Start date
     * @param endDate End date
     * @return List of bills in the date range
     */
    public List<BillModel> getBillsByDateRange(Date startDate, Date endDate) {
        List<BillModel> bills = new ArrayList<>();
        
        SQLiteDatabase db = this.getReadableDatabase();
        
        long startMillis = startDate.getTime();
        long endMillis = endDate.getTime();
        
        // Query for bills within the date range
        String query = "SELECT * FROM " + TABLE_BILLS + 
                     " WHERE " + KEY_TIMESTAMP + " >= ? AND " + KEY_TIMESTAMP + " <= ?" +
                     " ORDER BY " + KEY_TIMESTAMP + " DESC";
        
        Cursor cursor = null;
        try {
            Log.d(TAG, "Getting food bills in date range: " + startDate + " to " + endDate);
            cursor = db.rawQuery(query, new String[] { String.valueOf(startMillis), String.valueOf(endMillis) });
            
            if (cursor != null && cursor.moveToFirst()) {
                int count = 0;
                do {
                    BillModel bill = cursorToBill(cursor);
                    
                    // Explicitly set room bill flag to false for food bills
                    bill.setRoomBill(false);
                    
                    // Fetch bill items
                    bill.setItems(getBillItems(bill.getBillId()));
                    
                    bills.add(bill);
                    count++;
                    
                    // Log details of first few bills for debugging
                    if (count <= 3) {
                        Log.d(TAG, "Retrieved food bill in date range: ID=" + bill.getBillId() + 
                             ", Amount=" + bill.getTotalAmount() + 
                             ", Date=" + (bill.getBillTime() != null ? bill.getBillTime().toDate() : "null") +
                             ", Timestamp=" + bill.getTimestamp());
                    }
                } while (cursor.moveToNext());
            }
            
            Log.d(TAG, "Retrieved " + bills.size() + " food bills in date range");
        } catch (Exception e) {
            Log.e(TAG, "Error getting bills by date range: " + e.getMessage(), e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        
        return bills;
    }
    
    /**
     * Get bills by payment method
     * @param paymentMethod The payment method to filter by
     * @return List of bills with the specified payment method
     */
    public List<BillModel> getBillsByPaymentMethod(String paymentMethod) {
        List<BillModel> bills = new ArrayList<>();
        
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_BILLS, null, 
                KEY_PAYMENT_METHOD + "=?",
                new String[] { paymentMethod }, 
                null, null, KEY_TIMESTAMP + " DESC");
        
        if (cursor != null && cursor.moveToFirst()) {
            do {
                BillModel bill = cursorToBill(cursor);
                
                // Fetch bill items
                bill.setItems(getBillItems(bill.getBillId()));
                
                bills.add(bill);
            } while (cursor.moveToNext());
            
            cursor.close();
        }
        
        return bills;
    }
    
    /**
     * Get bills by date range and payment method
     * @param startDate Start date
     * @param endDate End date
     * @param paymentMethod Payment method
     * @return List of filtered bills
     */
    public List<BillModel> getBillsByDateAndPaymentMethod(Date startDate, Date endDate, String paymentMethod) {
        List<BillModel> bills = new ArrayList<>();
        
        // Convert dates to timestamps
        long startTimestamp = startDate.getTime();
        long endTimestamp = endDate.getTime();
        
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_BILLS, null, 
                KEY_TIMESTAMP + " BETWEEN ? AND ? AND " + KEY_PAYMENT_METHOD + "=?",
                new String[] { String.valueOf(startTimestamp), String.valueOf(endTimestamp), paymentMethod }, 
                null, null, KEY_TIMESTAMP + " DESC");
        
        if (cursor != null && cursor.moveToFirst()) {
            do {
                BillModel bill = cursorToBill(cursor);
                
                // Fetch bill items
                bill.setItems(getBillItems(bill.getBillId()));
                
                bills.add(bill);
            } while (cursor.moveToNext());
            
            cursor.close();
        }
        
        return bills;
    }
    
    /**
     * Get bill items for a specific bill
     * @param billId Bill ID
     * @return List of bill items as Map objects
     */
    private List<Map<String, Object>> getBillItems(String billId) {
        List<Map<String, Object>> items = new ArrayList<>();
        
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_BILL_ITEMS, null, 
                KEY_BILL_ID + "=?",
                new String[] { billId }, 
                null, null, null);
        
        if (cursor != null && cursor.moveToFirst()) {
            do {
                Map<String, Object> item = new HashMap<>();
                
                item.put("name", cursor.getString(cursor.getColumnIndex(KEY_ITEM_NAME)));
                item.put("price", cursor.getDouble(cursor.getColumnIndex(KEY_ITEM_PRICE)));
                item.put("quantity", cursor.getDouble(cursor.getColumnIndex(KEY_ITEM_QUANTITY)));
                
                items.add(item);
            } while (cursor.moveToNext());
            
            cursor.close();
        }
        
        return items;
    }
    
    /**
     * Convert a database cursor to a BillModel object
     * @param cursor Database cursor positioned at the bill row
     * @return BillModel object
     */
    private BillModel cursorToBill(Cursor cursor) {
        try {
        BillModel bill = new BillModel();
        
            // Get column indices safely
            int billIdIndex = cursor.getColumnIndex(KEY_BILL_ID);
            int orderIdIndex = cursor.getColumnIndex(KEY_ORDER_ID);
            int tableNumberIndex = cursor.getColumnIndex(KEY_TABLE_NUMBER);
            int roomNumberIndex = cursor.getColumnIndex(KEY_ROOM_NUMBER);
            int subtotalIndex = cursor.getColumnIndex(KEY_SUBTOTAL);
            int discountPercentageIndex = cursor.getColumnIndex(KEY_DISCOUNT_PERCENTAGE);
            int discountAmountIndex = cursor.getColumnIndex(KEY_DISCOUNT_AMOUNT);
            int cgstRateIndex = cursor.getColumnIndex(KEY_CGST_RATE);
            int cgstAmountIndex = cursor.getColumnIndex(KEY_CGST_AMOUNT);
            int sgstRateIndex = cursor.getColumnIndex(KEY_SGST_RATE);
            int sgstAmountIndex = cursor.getColumnIndex(KEY_SGST_AMOUNT);
            int taxAmountIndex = cursor.getColumnIndex(KEY_TAX_AMOUNT);
            int totalAmountIndex = cursor.getColumnIndex(KEY_TOTAL_AMOUNT);
            int paymentMethodIndex = cursor.getColumnIndex(KEY_PAYMENT_METHOD);
            int paymentStatusIndex = cursor.getColumnIndex(KEY_PAYMENT_STATUS);
            int timestampIndex = cursor.getColumnIndex(KEY_TIMESTAMP);
            
            // Set values safely
            if (billIdIndex >= 0) bill.setBillId(cursor.getString(billIdIndex));
            if (orderIdIndex >= 0) bill.setOrderId(cursor.getString(orderIdIndex));
            if (tableNumberIndex >= 0) bill.setTableNumber(cursor.getString(tableNumberIndex));
            if (roomNumberIndex >= 0) bill.setRoomNumber(cursor.getString(roomNumberIndex));
            if (subtotalIndex >= 0) bill.setSubtotal(cursor.getDouble(subtotalIndex));
            if (discountPercentageIndex >= 0) bill.setDiscountPercentage(cursor.getDouble(discountPercentageIndex));
            if (discountAmountIndex >= 0) bill.setDiscountAmount(cursor.getDouble(discountAmountIndex));
            if (cgstRateIndex >= 0) bill.setCgstRate(cursor.getDouble(cgstRateIndex));
            if (cgstAmountIndex >= 0) bill.setCgstAmount(cursor.getDouble(cgstAmountIndex));
            if (sgstRateIndex >= 0) bill.setSgstRate(cursor.getDouble(sgstRateIndex));
            if (sgstAmountIndex >= 0) bill.setSgstAmount(cursor.getDouble(sgstAmountIndex));
            if (taxAmountIndex >= 0) bill.setTaxAmount(cursor.getDouble(taxAmountIndex));
            if (totalAmountIndex >= 0) bill.setTotalAmount(cursor.getDouble(totalAmountIndex));
            if (paymentMethodIndex >= 0) bill.setPaymentMethod(cursor.getString(paymentMethodIndex));
            if (paymentStatusIndex >= 0) bill.setPaymentStatus(cursor.getString(paymentStatusIndex));
            if (timestampIndex >= 0) bill.setTimestamp(cursor.getLong(timestampIndex));
            
            // Set room bill flag to false since it's a food bill
        bill.setRoomBill(false);
        
        return bill;
        } catch (Exception e) {
            Log.e(TAG, "Error converting cursor to bill: " + e.getMessage(), e);
            return new BillModel(); // Return empty model rather than null
        }
    }
    
    /**
     * Convert Timestamp to string for storage
     * @param timestamp Timestamp object
     * @return String representation
     */
    private String timestampToString(Timestamp timestamp) {
        if (timestamp == null) return null;
        
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        return sdf.format(timestamp.toDate());
    }
    
    /**
     * Convert string to Timestamp
     * @param dateStr String date
     * @return Timestamp object
     */
    private Timestamp stringToTimestamp(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return null;
        
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            Date date = sdf.parse(dateStr);
            return date != null ? new Timestamp(date) : null;
        } catch (Exception e) {
            Log.e(TAG, "Error parsing date: " + dateStr, e);
            return null;
        }
    }
    
    /**
     * Update payment status of a bill
     * @param billId Bill ID
     * @param status New payment status
     * @return true if successful, false otherwise
     */
    public boolean updatePaymentStatus(String billId, String status) {
        SQLiteDatabase db = this.getWritableDatabase();
        
        ContentValues values = new ContentValues();
        values.put(KEY_PAYMENT_STATUS, status);
        
        if (status.equals("COMPLETED")) {
            // Update payment time when marking as completed
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            values.put(KEY_PAYMENT_TIME, sdf.format(new Date()));
        }
        
        int rowsAffected = db.update(TABLE_BILLS, values, KEY_BILL_ID + "=?", new String[] { billId });
        return rowsAffected > 0;
    }
    
    /**
     * Delete a bill and its items
     * @param billId Bill ID
     * @return true if successful, false otherwise
     */
    public boolean deleteBill(String billId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        
        try {
            // Delete bill items first
            db.delete(TABLE_BILL_ITEMS, KEY_BILL_ID + "=?", new String[] { billId });
            
            // Delete the bill
            int rowsAffected = db.delete(TABLE_BILLS, KEY_BILL_ID + "=?", new String[] { billId });
            
            db.setTransactionSuccessful();
            return rowsAffected > 0;
        } catch (Exception e) {
            Log.e(TAG, "Error deleting bill: " + e.getMessage(), e);
            return false;
        } finally {
            db.endTransaction();
        }
    }
} 