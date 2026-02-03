package com.example.hotelmanagement.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import com.example.hotelmanagement.MyDatabaseHelper;
import com.example.hotelmanagement.models.StaffModel;

import java.util.ArrayList;
import java.util.List;

public class StaffDBHelper {
    private static final String TAG = "StaffDBHelper";
    private static StaffDBHelper instance;
    private MyDatabaseHelper dbHelper;
    
    // Table name
    public static final String TABLE_STAFF = "staff";
    
    // Column names
    public static final String COLUMN_ID = "id";
    public static final String COLUMN_NAME = "name";
    public static final String COLUMN_POSITION = "position";
    public static final String COLUMN_CONTACT = "contact";
    public static final String COLUMN_EMAIL = "email";
    public static final String COLUMN_ADDRESS = "address";
    public static final String COLUMN_JOIN_DATE = "join_date";
    public static final String COLUMN_STATUS = "status";
    
    // Singleton pattern
    public static synchronized StaffDBHelper getInstance(Context context) {
        if (instance == null) {
            instance = new StaffDBHelper(context.getApplicationContext());
        }
        return instance;
    }
    
    private StaffDBHelper(Context context) {
        dbHelper = MyDatabaseHelper.getInstance(context);
        
        // Create staff table if it doesn't exist
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String createStaffTable = "CREATE TABLE IF NOT EXISTS " + TABLE_STAFF + " (" +
                COLUMN_ID + " TEXT PRIMARY KEY, " +
                COLUMN_NAME + " TEXT NOT NULL, " +
                COLUMN_POSITION + " TEXT, " +
                COLUMN_CONTACT + " TEXT, " +
                COLUMN_EMAIL + " TEXT, " +
                COLUMN_ADDRESS + " TEXT, " +
                COLUMN_JOIN_DATE + " TEXT, " +
                COLUMN_STATUS + " TEXT DEFAULT 'Active'" +
                ")";
        db.execSQL(createStaffTable);
    }
    
    // Add a new staff member
    public long addStaff(StaffModel staff) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long id = -1;
        
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put(COLUMN_ID, staff.getId());
            values.put(COLUMN_NAME, staff.getName());
            values.put(COLUMN_POSITION, staff.getPosition());
            values.put(COLUMN_CONTACT, staff.getContact());
            values.put(COLUMN_EMAIL, staff.getEmail());
            values.put(COLUMN_ADDRESS, staff.getAddress());
            values.put(COLUMN_JOIN_DATE, staff.getJoinDate());
            values.put(COLUMN_STATUS, staff.getStatus());
            
            id = db.insertWithOnConflict(TABLE_STAFF, null, values, SQLiteDatabase.CONFLICT_REPLACE);
            db.setTransactionSuccessful();
        } catch (Exception e) {
            Log.e(TAG, "Error adding staff: " + e.getMessage());
        } finally {
            db.endTransaction();
        }
        
        return id;
    }
    
    // Get all staff members
    public List<StaffModel> getAllStaff() {
        List<StaffModel> staffList = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        
        String query = "SELECT * FROM " + TABLE_STAFF + " ORDER BY " + COLUMN_NAME;
        Cursor cursor = null;
        
        try {
            cursor = db.rawQuery(query, null);
            
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    StaffModel staff = new StaffModel();
                    staff.setId(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ID)));
                    staff.setName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NAME)));
                    staff.setPosition(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_POSITION)));
                    staff.setContact(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CONTACT)));
                    staff.setEmail(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EMAIL)));
                    staff.setAddress(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ADDRESS)));
                    staff.setJoinDate(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_JOIN_DATE)));
                    staff.setStatus(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS)));
                    
                    staffList.add(staff);
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting staff: " + e.getMessage());
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        
        return staffList;
    }
    
    // Get a staff member by ID
    public StaffModel getStaffById(String staffId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        StaffModel staff = null;
        
        String query = "SELECT * FROM " + TABLE_STAFF + " WHERE " + COLUMN_ID + " = ?";
        Cursor cursor = null;
        
        try {
            cursor = db.rawQuery(query, new String[]{staffId});
            
            if (cursor != null && cursor.moveToFirst()) {
                staff = new StaffModel();
                staff.setId(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ID)));
                staff.setName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NAME)));
                staff.setPosition(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_POSITION)));
                staff.setContact(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CONTACT)));
                staff.setEmail(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EMAIL)));
                staff.setAddress(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ADDRESS)));
                staff.setJoinDate(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_JOIN_DATE)));
                staff.setStatus(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS)));
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting staff by ID: " + e.getMessage());
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        
        return staff;
    }
    
    // Update staff member
    public int updateStaff(StaffModel staff) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rowsAffected = 0;
        
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put(COLUMN_NAME, staff.getName());
            values.put(COLUMN_POSITION, staff.getPosition());
            values.put(COLUMN_CONTACT, staff.getContact());
            values.put(COLUMN_EMAIL, staff.getEmail());
            values.put(COLUMN_ADDRESS, staff.getAddress());
            values.put(COLUMN_JOIN_DATE, staff.getJoinDate());
            values.put(COLUMN_STATUS, staff.getStatus());
            
            rowsAffected = db.update(TABLE_STAFF, values, COLUMN_ID + " = ?", new String[]{staff.getId()});
            db.setTransactionSuccessful();
        } catch (Exception e) {
            Log.e(TAG, "Error updating staff: " + e.getMessage());
        } finally {
            db.endTransaction();
        }
        
        return rowsAffected;
    }
    
    // Delete staff member
    public int deleteStaff(String staffId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rowsAffected = 0;
        
        db.beginTransaction();
        try {
            rowsAffected = db.delete(TABLE_STAFF, COLUMN_ID + " = ?", new String[]{staffId});
            db.setTransactionSuccessful();
        } catch (Exception e) {
            Log.e(TAG, "Error deleting staff: " + e.getMessage());
        } finally {
            db.endTransaction();
        }
        
        return rowsAffected;
    }
    
    // Import data from FirebaseHelper
    public void importStaffFromFirebase(List<StaffModel> staffList) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        
        db.beginTransaction();
        try {
            // Clear existing data
            db.delete(TABLE_STAFF, null, null);
            
            // Import new data
            for (StaffModel staff : staffList) {
                ContentValues values = new ContentValues();
                values.put(COLUMN_ID, staff.getId());
                values.put(COLUMN_NAME, staff.getName());
                values.put(COLUMN_POSITION, staff.getPosition());
                values.put(COLUMN_CONTACT, staff.getContact());
                values.put(COLUMN_EMAIL, staff.getEmail());
                values.put(COLUMN_ADDRESS, staff.getAddress());
                values.put(COLUMN_JOIN_DATE, staff.getJoinDate());
                values.put(COLUMN_STATUS, staff.getStatus());
                
                db.insertWithOnConflict(TABLE_STAFF, null, values, SQLiteDatabase.CONFLICT_REPLACE);
            }
            
            db.setTransactionSuccessful();
        } catch (Exception e) {
            Log.e(TAG, "Error importing staff from Firebase: " + e.getMessage());
        } finally {
            db.endTransaction();
        }
    }
    
    // Add sample staff data for testing
    public void addSampleStaffData() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        
        db.beginTransaction();
        try {
            // Clear existing data
            db.delete(TABLE_STAFF, null, null);
            
            // Sample data
            String[][] staffData = {
                {"S001", "John Smith", "Manager", "123-456-7890", "john@hotel.com", "123 Main St", "2020-01-15", "Active"},
                {"S002", "Sarah Johnson", "Receptionist", "234-567-8901", "sarah@hotel.com", "456 Oak Ave", "2021-03-10", "Active"},
                {"S003", "Michael Brown", "Chef", "345-678-9012", "michael@hotel.com", "789 Pine Rd", "2019-11-05", "Active"},
                {"S004", "Emily Davis", "Housekeeper", "456-789-0123", "emily@hotel.com", "321 Elm St", "2022-02-20", "Active"},
                {"S005", "David Wilson", "Maintenance", "567-890-1234", "david@hotel.com", "654 Maple Dr", "2021-07-12", "Active"},
                {"S006", "Lisa Anderson", "Waiter", "678-901-2345", "lisa@hotel.com", "987 Cedar Ln", "2022-05-18", "Active"},
                {"S007", "Robert Martinez", "Bellboy", "789-012-3456", "robert@hotel.com", "246 Birch Blvd", "2023-01-08", "Active"},
                {"S008", "Jennifer Taylor", "Bartender", "890-123-4567", "jennifer@hotel.com", "135 Spruce St", "2021-09-30", "Active"},
                {"S009", "Thomas White", "Security", "901-234-5678", "thomas@hotel.com", "864 Willow Way", "2020-04-25", "Active"},
                {"S010", "Jessica Garcia", "Concierge", "012-345-6789", "jessica@hotel.com", "753 Aspen Ct", "2022-08-14", "Active"}
            };
            
            for (String[] staff : staffData) {
                ContentValues values = new ContentValues();
                values.put(COLUMN_ID, staff[0]);
                values.put(COLUMN_NAME, staff[1]);
                values.put(COLUMN_POSITION, staff[2]);
                values.put(COLUMN_CONTACT, staff[3]);
                values.put(COLUMN_EMAIL, staff[4]);
                values.put(COLUMN_ADDRESS, staff[5]);
                values.put(COLUMN_JOIN_DATE, staff[6]);
                values.put(COLUMN_STATUS, staff[7]);
                
                db.insertWithOnConflict(TABLE_STAFF, null, values, SQLiteDatabase.CONFLICT_REPLACE);
            }
            
            db.setTransactionSuccessful();
        } catch (Exception e) {
            Log.e(TAG, "Error adding sample staff data: " + e.getMessage());
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Clear all staff data from the local database
     * Used to prevent duplicates during synchronization with Firebase
     */
    public void clearAllStaff() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        
        db.beginTransaction();
        try {
            // Clear existing data
            db.delete(TABLE_STAFF, null, null);
            db.setTransactionSuccessful();
            Log.d(TAG, "Cleared all staff data from local database");
        } catch (Exception e) {
            Log.e(TAG, "Error clearing staff data: " + e.getMessage());
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Remove all default staff members (IDs starting with 'S0')
     * @return Number of default staff members removed
     */
    public int removeDefaultStaffMembers() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rowsAffected = 0;
        
        db.beginTransaction();
        try {
            // Delete all staff members with IDs starting with 'S0'
            rowsAffected = db.delete(TABLE_STAFF, COLUMN_ID + " LIKE 'S0%'", null);
            
            db.setTransactionSuccessful();
            Log.d(TAG, "Removed " + rowsAffected + " default staff members");
        } catch (Exception e) {
            Log.e(TAG, "Error removing default staff: " + e.getMessage(), e);
        } finally {
            db.endTransaction();
        }
        
        return rowsAffected;
    }

    /**
     * Delete specific problematic staff members by name
     * This will remove staff with names containing "rushii", "neel", or "shubham"
     * @return Number of staff members removed
     */
    public int removeProblematicStaffByName() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rowsAffected = 0;
        
        db.beginTransaction();
        try {
            // Delete staff members with names containing the problematic names
            rowsAffected += db.delete(TABLE_STAFF, 
                COLUMN_NAME + " LIKE ?", new String[]{"%rushii%"});
            rowsAffected += db.delete(TABLE_STAFF, 
                COLUMN_NAME + " LIKE ?", new String[]{"%neel%"});
            rowsAffected += db.delete(TABLE_STAFF, 
                COLUMN_NAME + " LIKE ?", new String[]{"%shubham%"});
            
            // Also delete any staff with null or empty IDs
            rowsAffected += db.delete(TABLE_STAFF, 
                COLUMN_ID + " IS NULL OR " + COLUMN_ID + " = ''", null);
            
            db.setTransactionSuccessful();
            Log.d(TAG, "Removed " + rowsAffected + " problematic staff members");
        } catch (Exception e) {
            Log.e(TAG, "Error removing problematic staff: " + e.getMessage(), e);
        } finally {
            db.endTransaction();
        }
        
        return rowsAffected;
    }
} 