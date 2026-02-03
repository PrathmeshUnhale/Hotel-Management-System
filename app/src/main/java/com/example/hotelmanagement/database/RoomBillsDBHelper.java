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
 * SQLite Database Helper for Room Bills
 * This class handles all room bill transactions and stores them locally
 */
public class RoomBillsDBHelper extends SQLiteOpenHelper {
    private static final String TAG = "RoomBillsDBHelper";
    
    // Database Info
    private static final String DATABASE_NAME = "room_bills.db";
    private static final int DATABASE_VERSION = 1;

    // Table Names
    private static final String TABLE_BILLS = "room_bills";
    private static final String TABLE_BILL_ITEMS = "room_bill_items";

    // Bills Table Columns
    private static final String KEY_BILL_ID = "bill_id";
    private static final String KEY_ROOM_NUMBER = "room_number";
    private static final String KEY_ROOM_TYPE = "room_type";
    private static final String KEY_GUEST_NAME = "guest_name";
    private static final String KEY_BOOKING_ID = "booking_id";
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
    private static final String KEY_DAYS_STAYED = "days_stayed";
    private static final String KEY_CHECK_IN_DATE = "check_in_date";
    private static final String KEY_CHECK_OUT_DATE = "check_out_date";
    private static final String KEY_TIMESTAMP = "timestamp";
    private static final String KEY_NOTES = "notes";
    private static final String KEY_BUSINESS_NAME = "business_name";
    private static final String KEY_BUSINESS_ADDRESS = "business_address";
    private static final String KEY_BUSINESS_GSTIN = "business_gstin";
    private static final String KEY_BUSINESS_PHONE = "business_phone";
    private static final String KEY_BUSINESS_EMAIL = "business_email";
    
    // Bill Items Table Columns
    private static final String KEY_ITEM_ID = "item_id";
    private static final String KEY_ITEM_NAME = "item_name";
    private static final String KEY_ITEM_PRICE = "price";
    private static final String KEY_ITEM_QUANTITY = "quantity";

    public RoomBillsDBHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Create Bills table
        String CREATE_BILLS_TABLE = "CREATE TABLE " + TABLE_BILLS + "("
                + KEY_BILL_ID + " TEXT PRIMARY KEY,"
                + KEY_ROOM_NUMBER + " TEXT,"
                + KEY_ROOM_TYPE + " TEXT,"
                + KEY_GUEST_NAME + " TEXT,"
                + KEY_BOOKING_ID + " TEXT,"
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
                + KEY_BILL_TIME + " TEXT,"
                + KEY_PAYMENT_TIME + " TEXT,"
                + KEY_DAYS_STAYED + " INTEGER,"
                + KEY_CHECK_IN_DATE + " TEXT,"
                + KEY_CHECK_OUT_DATE + " TEXT,"
                + KEY_TIMESTAMP + " INTEGER,"
                + KEY_NOTES + " TEXT,"
                + KEY_BUSINESS_NAME + " TEXT,"
                + KEY_BUSINESS_ADDRESS + " TEXT,"
                + KEY_BUSINESS_GSTIN + " TEXT,"
                + KEY_BUSINESS_PHONE + " TEXT,"
                + KEY_BUSINESS_EMAIL + " TEXT"
                + ")";
        
        // Create Bill Items table
        String CREATE_BILL_ITEMS_TABLE = "CREATE TABLE " + TABLE_BILL_ITEMS + "("
                + KEY_ITEM_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + KEY_BILL_ID + " TEXT,"
                + KEY_ITEM_NAME + " TEXT,"
                + KEY_ITEM_PRICE + " REAL,"
                + KEY_ITEM_QUANTITY + " REAL,"
                + "FOREIGN KEY(" + KEY_BILL_ID + ") REFERENCES " + TABLE_BILLS + "(" + KEY_BILL_ID + ")"
                + ")";
        
        db.execSQL(CREATE_BILLS_TABLE);
        db.execSQL(CREATE_BILL_ITEMS_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Drop older tables if they exist
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_BILL_ITEMS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_BILLS);
        
        // Create tables again
        onCreate(db);
    }
    
    /**
     * Add a new room bill to the database
     * @param bill The bill model to save
     * @return The ID of the inserted bill
     */
    public String addBill(BillModel bill) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        
        try {
            ContentValues values = new ContentValues();
            // Set bill values
            values.put(KEY_BILL_ID, bill.getBillId());
            values.put(KEY_ROOM_NUMBER, bill.getRoomNumber());
            values.put(KEY_ROOM_TYPE, bill.getRoomType());
            values.put(KEY_GUEST_NAME, bill.getGuestName());
            values.put(KEY_BOOKING_ID, bill.getBookingId());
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
            
            values.put(KEY_DAYS_STAYED, bill.getDaysStayed());
            
            if (bill.getCheckInDate() != null) {
                values.put(KEY_CHECK_IN_DATE, timestampToString(bill.getCheckInDate()));
            }
            
            if (bill.getCheckOutDate() != null) {
                values.put(KEY_CHECK_OUT_DATE, timestampToString(bill.getCheckOutDate()));
            }
            
            values.put(KEY_TIMESTAMP, bill.getTimestamp());
            values.put(KEY_NOTES, bill.getNotes());
            values.put(KEY_BUSINESS_NAME, bill.getBusinessName());
            values.put(KEY_BUSINESS_ADDRESS, bill.getBusinessAddress());
            values.put(KEY_BUSINESS_GSTIN, bill.getBusinessGSTIN());
            values.put(KEY_BUSINESS_PHONE, bill.getBusinessPhone());
            values.put(KEY_BUSINESS_EMAIL, bill.getBusinessEmail());
            
            // Insert bill
            db.insertOrThrow(TABLE_BILLS, null, values);
            
            // Insert bill items if available
            if (bill.getItems() != null && !bill.getItems().isEmpty()) {
                for (Map<String, Object> item : bill.getItems()) {
                    ContentValues itemValues = new ContentValues();
                    itemValues.put(KEY_BILL_ID, bill.getBillId());
                    itemValues.put(KEY_ITEM_NAME, (String) item.get("name"));
                    
                    // Handle numeric values safely
                    if (item.get("price") instanceof Number) {
                        itemValues.put(KEY_ITEM_PRICE, ((Number) item.get("price")).doubleValue());
                    }
                    
                    if (item.get("quantity") instanceof Number) {
                        itemValues.put(KEY_ITEM_QUANTITY, ((Number) item.get("quantity")).doubleValue());
                    }
                    
                    db.insertOrThrow(TABLE_BILL_ITEMS, null, itemValues);
                }
            }
            
            db.setTransactionSuccessful();
            return bill.getBillId();
        } catch (Exception e) {
            Log.e(TAG, "Error adding bill: " + e.getMessage(), e);
            return null;
        } finally {
            db.endTransaction();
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
     * Get all room bills from the database
     * @return List of all room bills
     */
    public List<BillModel> getAllBills() {
        List<BillModel> bills = new ArrayList<>();
        
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_BILLS, null, null, null, null, null, KEY_TIMESTAMP + " DESC");
        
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
     * Get bills by date range
     * @param startDate Start date
     * @param endDate End date
     * @return List of bills in the date range
     */
    public List<BillModel> getBillsByDateRange(Date startDate, Date endDate) {
        List<BillModel> bills = new ArrayList<>();
        
        // Convert dates to timestamps
        long startTimestamp = startDate.getTime();
        long endTimestamp = endDate.getTime();
        
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_BILLS, null, 
                KEY_TIMESTAMP + " BETWEEN ? AND ?",
                new String[] { String.valueOf(startTimestamp), String.valueOf(endTimestamp) }, 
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
        BillModel bill = new BillModel();
        
        bill.setBillId(cursor.getString(cursor.getColumnIndex(KEY_BILL_ID)));
        bill.setRoomNumber(cursor.getString(cursor.getColumnIndex(KEY_ROOM_NUMBER)));
        bill.setRoomType(cursor.getString(cursor.getColumnIndex(KEY_ROOM_TYPE)));
        bill.setGuestName(cursor.getString(cursor.getColumnIndex(KEY_GUEST_NAME)));
        bill.setBookingId(cursor.getString(cursor.getColumnIndex(KEY_BOOKING_ID)));
        bill.setSubtotal(cursor.getDouble(cursor.getColumnIndex(KEY_SUBTOTAL)));
        bill.setDiscountPercentage(cursor.getDouble(cursor.getColumnIndex(KEY_DISCOUNT_PERCENTAGE)));
        bill.setDiscountAmount(cursor.getDouble(cursor.getColumnIndex(KEY_DISCOUNT_AMOUNT)));
        bill.setCgstRate(cursor.getDouble(cursor.getColumnIndex(KEY_CGST_RATE)));
        bill.setCgstAmount(cursor.getDouble(cursor.getColumnIndex(KEY_CGST_AMOUNT)));
        bill.setSgstRate(cursor.getDouble(cursor.getColumnIndex(KEY_SGST_RATE)));
        bill.setSgstAmount(cursor.getDouble(cursor.getColumnIndex(KEY_SGST_AMOUNT)));
        bill.setTaxAmount(cursor.getDouble(cursor.getColumnIndex(KEY_TAX_AMOUNT)));
        bill.setTotalAmount(cursor.getDouble(cursor.getColumnIndex(KEY_TOTAL_AMOUNT)));
        bill.setPaymentMethod(cursor.getString(cursor.getColumnIndex(KEY_PAYMENT_METHOD)));
        bill.setPaymentStatus(cursor.getString(cursor.getColumnIndex(KEY_PAYMENT_STATUS)));
        
        // Convert stored string dates to Timestamp objects
        String billTimeStr = cursor.getString(cursor.getColumnIndex(KEY_BILL_TIME));
        if (billTimeStr != null && !billTimeStr.isEmpty()) {
            bill.setBillTime(stringToTimestamp(billTimeStr));
        }
        
        String paymentTimeStr = cursor.getString(cursor.getColumnIndex(KEY_PAYMENT_TIME));
        if (paymentTimeStr != null && !paymentTimeStr.isEmpty()) {
            bill.setPaymentTime(stringToTimestamp(paymentTimeStr));
        }
        
        bill.setDaysStayed(cursor.getInt(cursor.getColumnIndex(KEY_DAYS_STAYED)));
        
        String checkInDateStr = cursor.getString(cursor.getColumnIndex(KEY_CHECK_IN_DATE));
        if (checkInDateStr != null && !checkInDateStr.isEmpty()) {
            bill.setCheckInDate(stringToTimestamp(checkInDateStr));
        }
        
        String checkOutDateStr = cursor.getString(cursor.getColumnIndex(KEY_CHECK_OUT_DATE));
        if (checkOutDateStr != null && !checkOutDateStr.isEmpty()) {
            bill.setCheckOutDate(stringToTimestamp(checkOutDateStr));
        }
        
        bill.setTimestamp(cursor.getLong(cursor.getColumnIndex(KEY_TIMESTAMP)));
        bill.setNotes(cursor.getString(cursor.getColumnIndex(KEY_NOTES)));
        bill.setBusinessName(cursor.getString(cursor.getColumnIndex(KEY_BUSINESS_NAME)));
        bill.setBusinessAddress(cursor.getString(cursor.getColumnIndex(KEY_BUSINESS_ADDRESS)));
        bill.setBusinessGSTIN(cursor.getString(cursor.getColumnIndex(KEY_BUSINESS_GSTIN)));
        bill.setBusinessPhone(cursor.getString(cursor.getColumnIndex(KEY_BUSINESS_PHONE)));
        bill.setBusinessEmail(cursor.getString(cursor.getColumnIndex(KEY_BUSINESS_EMAIL)));
        
        // Set room bill flag (always true for this database)
        bill.setRoomBill(true);
        
        return bill;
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