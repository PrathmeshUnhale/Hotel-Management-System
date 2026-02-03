package com.example.hotelmanagement;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

public class MyDatabaseHelper extends SQLiteOpenHelper {
    private static final String TAG = "MyDatabaseHelper";
    private static MyDatabaseHelper sInstance;
    
    // Database and table info
    public static final String DATABASE_NAME = "USER_INFO";
    public static final int DATABASE_VERSION = 1;
    public static final String COLUMN_USERNAME = "username";
    public static final String COLUMN_PASSWORD = "password";
    public static final String COLUMN_PHONE = "phone_no";
    public static final String TABLE_NAME = "login_table";
    
    // Singleton pattern to prevent multiple database connections
    public static synchronized MyDatabaseHelper getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new MyDatabaseHelper(context.getApplicationContext());
        }
        return sInstance;
    }

    private MyDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Create login table with PRIMARY KEY constraint
        String createLoginTable = "CREATE TABLE " + TABLE_NAME + " (" +
                COLUMN_USERNAME + " TEXT PRIMARY KEY, " +
                COLUMN_PASSWORD + " TEXT NOT NULL, " + 
                COLUMN_PHONE + " TEXT)";
        db.execSQL(createLoginTable);

        // Create reservations table with proper constraints
        String createReservationsTable = "CREATE TABLE IF NOT EXISTS reservations (" +
                   "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                   "guest_name TEXT NOT NULL, " +
                   "room_number TEXT NOT NULL, " +
                   "check_in_date TEXT NOT NULL, " +
                   "check_out_date TEXT NOT NULL, " +
                   "status TEXT DEFAULT 'Active', " +
                   "created_at DATETIME DEFAULT CURRENT_TIMESTAMP)";
        db.execSQL(createReservationsTable);
        
        // Create staff attendance table
        String createAttendanceTable = "CREATE TABLE IF NOT EXISTS staff_attendance (" +
                   "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                   "staff_id TEXT NOT NULL, " +
                   "staff_name TEXT NOT NULL, " +
                   "date TEXT NOT NULL, " +
                   "check_in_time TEXT, " +
                   "check_out_time TEXT, " +
                   "status TEXT NOT NULL, " +
                   "notes TEXT, " +
                   "created_at DATETIME DEFAULT CURRENT_TIMESTAMP, " +
                   "UNIQUE(staff_id, date) ON CONFLICT REPLACE)";
        db.execSQL(createAttendanceTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Handle database version upgrade logic
        if (oldVersion < 2) {
            // Add any new tables or columns needed for version 2
            // Example: db.execSQL("ALTER TABLE " + TABLE_NAME + " ADD COLUMN new_column TEXT");
        }
    }

    // Method to insert a user with transaction support
    public boolean insertUser(String username, String password, String phone) {
        if (username == null || password == null) {
            Log.e(TAG, "Username and password cannot be null");
            return false;
        }
        
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put(COLUMN_USERNAME, username);
            values.put(COLUMN_PASSWORD, password);
            values.put(COLUMN_PHONE, phone);
            
            // Insert or replace if username already exists
            long result = db.insertWithOnConflict(TABLE_NAME, null, values, 
                    SQLiteDatabase.CONFLICT_REPLACE);
            
            if (result == -1) {
                Log.e(TAG, "Failed to insert user: " + username);
                return false;
            }
            
            db.setTransactionSuccessful();
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Error inserting user", e);
            return false;
        } finally {
            db.endTransaction();
        }
    }

    // Method to get all user data (for testing purposes)
    public List<UserData> getAllUsers() {
        List<UserData> userList = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        
        String query = "SELECT * FROM " + TABLE_NAME;
        
        Cursor cursor = null;
        try {
            cursor = db.rawQuery(query, null);
            if (cursor.moveToFirst()) {
                do {
                    UserData user = new UserData();
                    user.username = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_USERNAME));
                    user.password = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PASSWORD));
                    user.phone = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PHONE));
                    userList.add(user);
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting users", e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        
        return userList;
    }
    
    // Simple data class to hold user information
    public static class UserData {
        public String username;
        public String password;
        public String phone;
    }

    // Method to authenticate user with username, password, and phone number
    public boolean authenticateUser(String username, String password, String phone) {
        if (username == null || password == null) {
            return false;
        }
        
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;
        
        try {
            // Use parameterized query to prevent SQL injection
            String query = "SELECT " + COLUMN_PASSWORD + ", " + COLUMN_PHONE + 
                           " FROM " + TABLE_NAME + " WHERE " + COLUMN_USERNAME + " = ?";
            cursor = db.rawQuery(query, new String[]{username});

            // Check if user exists
            if (cursor.moveToFirst()) {
                String storedPassword = cursor.getString(0);
                String storedPhone = cursor.getString(1);

                // Validate password and phone number
                return (storedPassword != null && storedPassword.equals(password)) &&
                       (phone == null || storedPhone == null || storedPhone.equals(phone));
            }
        } catch (Exception e) {
            Log.e(TAG, "Error authenticating user", e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        
        return false;  // Invalid credentials or error
    }

    // Method to clear the user data table (for testing purposes)
    public boolean truncateTable() {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABLE_NAME, null, null);
            db.execSQL("VACUUM");
            db.setTransactionSuccessful();
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Error truncating table", e);
            return false;
        } finally {
            db.endTransaction();
        }
    }

    // Method to update reservation with transaction support
    public boolean updateReservation(String reservationId, String guestName, String roomNumber, 
                                  String checkIn, String checkOut) {
        if (reservationId == null) {
            Log.e(TAG, "Reservation ID cannot be null");
            return false;
        }
        
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            
            if (guestName != null) values.put("guest_name", guestName);
            if (roomNumber != null) values.put("room_number", roomNumber);
            if (checkIn != null) values.put("check_in_date", checkIn);
            if (checkOut != null) values.put("check_out_date", checkOut);

            int rowsAffected = db.update("reservations", values, "id = ?", new String[]{reservationId});
            db.setTransactionSuccessful();
            return rowsAffected > 0;
        } catch (Exception e) {
            Log.e(TAG, "Error updating reservation", e);
            return false;
        } finally {
            db.endTransaction();
        }
    }

    // Method to update reservation status with transaction support
    public boolean updateReservationStatus(String reservationId, String status) {
        if (reservationId == null || status == null) {
            Log.e(TAG, "Reservation ID and status cannot be null");
            return false;
        }
        
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put("status", status);
            
            int rowsAffected = db.update("reservations", values, "id = ?", new String[]{reservationId});
            db.setTransactionSuccessful();
            return rowsAffected > 0;
        } catch (Exception e) {
            Log.e(TAG, "Error updating reservation status", e);
            return false;
        } finally {
            db.endTransaction();
        }
    }

    // Method to delete reservation with transaction support
    public boolean deleteReservation(String reservationId) {
        if (reservationId == null) {
            Log.e(TAG, "Reservation ID cannot be null");
            return false;
        }
        
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            int rowsAffected = db.delete("reservations", "id = ?", new String[]{reservationId});
            db.setTransactionSuccessful();
            return rowsAffected > 0;
        } catch (Exception e) {
            Log.e(TAG, "Error deleting reservation", e);
            return false;
        } finally {
            db.endTransaction();
        }
    }

    // Method to get all reservations with proper resource management
    public Cursor getAllReservations() {
        SQLiteDatabase db = getReadableDatabase();
        return db.query("reservations", null, null, null, null, null, "check_in_date DESC");
    }
    
    // Close the database properly
    @Override
    public synchronized void close() {
        super.close();
        if (sInstance != null) {
            sInstance = null;
        }
    }
}
