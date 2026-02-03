package com.example.hotelmanagement.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SQLite Database Helper for Staff Authentication
 * Handles authentication for both admin and regular staff members
 */
public class StaffAuthDBHelper extends SQLiteOpenHelper {
    private static final String TAG = "StaffAuthDBHelper";
    
    // Database Info
    private static final String DATABASE_NAME = "staff_auth.db";
    private static final int DATABASE_VERSION = 1;

    // Table Names
    private static final String TABLE_USERS = "users";

    // User Table Columns
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_PASSWORD = "password";
    private static final String KEY_USER_ROLE = "user_role"; // "admin" or "staff"
    private static final String KEY_FULL_NAME = "full_name";
    private static final String KEY_EMAIL = "email";
    
    // User Roles
    public static final String ROLE_ADMIN = "admin";
    public static final String ROLE_STAFF = "staff";

    // Singleton instance
    private static StaffAuthDBHelper instance;
    
    // Get singleton instance
    public static synchronized StaffAuthDBHelper getInstance(Context context) {
        if (instance == null) {
            instance = new StaffAuthDBHelper(context.getApplicationContext());
        }
        return instance;
    }

    public StaffAuthDBHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Create Users table
        String CREATE_USERS_TABLE = "CREATE TABLE " + TABLE_USERS + "("
                + KEY_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + KEY_USERNAME + " TEXT UNIQUE NOT NULL,"
                + KEY_PASSWORD + " TEXT NOT NULL,"
                + KEY_USER_ROLE + " TEXT NOT NULL,"
                + KEY_FULL_NAME + " TEXT,"
                + KEY_EMAIL + " TEXT"
                + ")";

        db.execSQL(CREATE_USERS_TABLE);
        
        // Insert default admin and staff users
        ContentValues adminValues = new ContentValues();
        adminValues.put(KEY_USERNAME, "admin");
        adminValues.put(KEY_PASSWORD, "admin123"); // In a production app, you should hash this
        adminValues.put(KEY_USER_ROLE, ROLE_ADMIN);
        adminValues.put(KEY_FULL_NAME, "System Administrator");
        adminValues.put(KEY_EMAIL, "admin@hotel.com");
        db.insert(TABLE_USERS, null, adminValues);
        
        ContentValues staffValues = new ContentValues();
        staffValues.put(KEY_USERNAME, "staff");
        staffValues.put(KEY_PASSWORD, "staff123"); // In a production app, you should hash this
        staffValues.put(KEY_USER_ROLE, ROLE_STAFF);
        staffValues.put(KEY_FULL_NAME, "Kitchen Staff");
        staffValues.put(KEY_EMAIL, "kitchen@hotel.com");
        db.insert(TABLE_USERS, null, staffValues);
        
        Log.d(TAG, "Created staff authentication database table");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion != newVersion) {
            // Drop older table if it exists
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
            
            // Recreate database
            onCreate(db);
        }
    }

    /**
     * Authenticate a user based on username and password
     * @param username User's username
     * @param password User's password
     * @return User role if authentication successful, null otherwise
     */
    public String authenticateUser(String username, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT " + KEY_USER_ROLE + ", " + KEY_PASSWORD + " FROM " + TABLE_USERS +
                " WHERE " + KEY_USERNAME + " = ?";
        
        Cursor cursor = db.rawQuery(query, new String[]{username});
        String userRole = null;
        
        if (cursor.moveToFirst()) {
            String storedPassword = cursor.getString(1);
            // In a production app, you should compare hashed passwords
            if (storedPassword.equals(password)) {
                userRole = cursor.getString(0);
            }
        }
        
        cursor.close();
        return userRole;
    }

    /**
     * Check if a user is an admin
     * @param username User's username
     * @param password User's password
     * @return true if user is an admin, false otherwise
     */
    public boolean isAdmin(String username, String password) {
        String userRole = authenticateUser(username, password);
        return ROLE_ADMIN.equals(userRole);
    }

    /**
     * Check if a user is a staff member
     * @param username User's username
     * @param password User's password
     * @return true if user is a staff member, false otherwise
     */
    public boolean isStaff(String username, String password) {
        String userRole = authenticateUser(username, password);
        return ROLE_STAFF.equals(userRole);
    }

    /**
     * Add a new user
     * @param username User's username
     * @param password User's password
     * @param userRole User's role (admin or staff)
     * @param fullName User's full name
     * @param email User's email address
     * @return true if added successfully, false otherwise
     */
    public boolean addUser(String username, String password, String userRole, 
                          String fullName, String email) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        
        values.put(KEY_USERNAME, username);
        values.put(KEY_PASSWORD, password); // In a production app, you should hash this
        values.put(KEY_USER_ROLE, userRole);
        values.put(KEY_FULL_NAME, fullName);
        values.put(KEY_EMAIL, email);
        
        long result = db.insert(TABLE_USERS, null, values);
        return result != -1;
    }
    
    /**
     * Get all users from the database
     * @return List of user maps containing user data
     */
    public List<Map<String, String>> getAllUsers() {
        List<Map<String, String>> userList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        String query = "SELECT * FROM " + TABLE_USERS;
        Cursor cursor = db.rawQuery(query, null);
        
        if (cursor.moveToFirst()) {
            do {
                Map<String, String> user = new HashMap<>();
                user.put("id", cursor.getString(cursor.getColumnIndexOrThrow(KEY_USER_ID)));
                user.put("username", cursor.getString(cursor.getColumnIndexOrThrow(KEY_USERNAME)));
                user.put("password", cursor.getString(cursor.getColumnIndexOrThrow(KEY_PASSWORD)));
                user.put("role", cursor.getString(cursor.getColumnIndexOrThrow(KEY_USER_ROLE)));
                user.put("fullName", cursor.getString(cursor.getColumnIndexOrThrow(KEY_FULL_NAME)));
                user.put("email", cursor.getString(cursor.getColumnIndexOrThrow(KEY_EMAIL)));
                
                userList.add(user);
            } while (cursor.moveToNext());
        }
        
        cursor.close();
        return userList;
    }
    
    /**
     * Get all staff users (excluding admin)
     * @return List of staff user maps
     */
    public List<Map<String, String>> getAllStaffUsers() {
        List<Map<String, String>> staffList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        String query = "SELECT * FROM " + TABLE_USERS + " WHERE " + KEY_USER_ROLE + " = ?";
        Cursor cursor = db.rawQuery(query, new String[]{ROLE_STAFF});
        
        if (cursor.moveToFirst()) {
            do {
                Map<String, String> user = new HashMap<>();
                user.put("id", cursor.getString(cursor.getColumnIndexOrThrow(KEY_USER_ID)));
                user.put("username", cursor.getString(cursor.getColumnIndexOrThrow(KEY_USERNAME)));
                user.put("password", cursor.getString(cursor.getColumnIndexOrThrow(KEY_PASSWORD)));
                user.put("role", cursor.getString(cursor.getColumnIndexOrThrow(KEY_USER_ROLE)));
                user.put("fullName", cursor.getString(cursor.getColumnIndexOrThrow(KEY_FULL_NAME)));
                user.put("email", cursor.getString(cursor.getColumnIndexOrThrow(KEY_EMAIL)));
                
                staffList.add(user);
            } while (cursor.moveToNext());
        }
        
        cursor.close();
        return staffList;
    }
    
    /**
     * Get user by ID
     * @param userId ID of the user to retrieve
     * @return User map containing user data
     */
    public Map<String, String> getUserById(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Map<String, String> user = new HashMap<>();
        
        String query = "SELECT * FROM " + TABLE_USERS + " WHERE " + KEY_USER_ID + " = ?";
        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(userId)});
        
        if (cursor.moveToFirst()) {
            user.put("id", cursor.getString(cursor.getColumnIndexOrThrow(KEY_USER_ID)));
            user.put("username", cursor.getString(cursor.getColumnIndexOrThrow(KEY_USERNAME)));
            user.put("password", cursor.getString(cursor.getColumnIndexOrThrow(KEY_PASSWORD)));
            user.put("role", cursor.getString(cursor.getColumnIndexOrThrow(KEY_USER_ROLE)));
            user.put("fullName", cursor.getString(cursor.getColumnIndexOrThrow(KEY_FULL_NAME)));
            user.put("email", cursor.getString(cursor.getColumnIndexOrThrow(KEY_EMAIL)));
        }
        
        cursor.close();
        return user;
    }
    
    /**
     * Get user by username
     * @param username Username of the user to retrieve
     * @return User map containing user data
     */
    public Map<String, String> getUserByUsername(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        Map<String, String> user = new HashMap<>();
        
        String query = "SELECT * FROM " + TABLE_USERS + " WHERE " + KEY_USERNAME + " = ?";
        Cursor cursor = db.rawQuery(query, new String[]{username});
        
        if (cursor.moveToFirst()) {
            user.put("id", cursor.getString(cursor.getColumnIndexOrThrow(KEY_USER_ID)));
            user.put("username", cursor.getString(cursor.getColumnIndexOrThrow(KEY_USERNAME)));
            user.put("password", cursor.getString(cursor.getColumnIndexOrThrow(KEY_PASSWORD)));
            user.put("role", cursor.getString(cursor.getColumnIndexOrThrow(KEY_USER_ROLE)));
            user.put("fullName", cursor.getString(cursor.getColumnIndexOrThrow(KEY_FULL_NAME)));
            user.put("email", cursor.getString(cursor.getColumnIndexOrThrow(KEY_EMAIL)));
        }
        
        cursor.close();
        return user;
    }
    
    /**
     * Check if a username already exists
     * @param username Username to check
     * @return true if username exists, false otherwise
     */
    public boolean usernameExists(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        
        String query = "SELECT COUNT(*) FROM " + TABLE_USERS + " WHERE " + KEY_USERNAME + " = ?";
        Cursor cursor = db.rawQuery(query, new String[]{username});
        
        cursor.moveToFirst();
        int count = cursor.getInt(0);
        cursor.close();
        
        return count > 0;
    }
    
    /**
     * Update user credentials
     * @param userId ID of the user to update
     * @param username New username
     * @param password New password
     * @param fullName New full name
     * @param email New email
     * @return true if updated successfully, false otherwise
     */
    public boolean updateUser(int userId, String username, String password, 
                             String fullName, String email) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        
        // Only update non-null values
        if (username != null && !username.isEmpty()) {
            values.put(KEY_USERNAME, username);
        }
        
        if (password != null && !password.isEmpty()) {
            values.put(KEY_PASSWORD, password);
        }
        
        if (fullName != null && !fullName.isEmpty()) {
            values.put(KEY_FULL_NAME, fullName);
        }
        
        if (email != null && !email.isEmpty()) {
            values.put(KEY_EMAIL, email);
        }
        
        // Update the user
        int rowsAffected = db.update(TABLE_USERS, values, KEY_USER_ID + " = ?", 
                                    new String[]{String.valueOf(userId)});
        return rowsAffected > 0;
    }
    
    /**
     * Update admin password
     * @param newPassword New admin password
     * @return true if updated successfully, false otherwise
     */
    public boolean updateAdminPassword(String newPassword) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        
        values.put(KEY_PASSWORD, newPassword);
        
        // Update the admin user (assuming admin is the only one with ROLE_ADMIN)
        int rowsAffected = db.update(TABLE_USERS, values, 
                                    KEY_USER_ROLE + " = ?", 
                                    new String[]{ROLE_ADMIN});
        return rowsAffected > 0;
    }
    
    /**
     * Delete a user by ID
     * @param userId ID of the user to delete
     * @return true if deleted successfully, false otherwise
     */
    public boolean deleteUser(int userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        
        // First check if this is an admin user
        String query = "SELECT " + KEY_USER_ROLE + " FROM " + TABLE_USERS + 
                      " WHERE " + KEY_USER_ID + " = ?";
        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(userId)});
        
        boolean isAdmin = false;
        if (cursor.moveToFirst()) {
            String role = cursor.getString(0);
            isAdmin = ROLE_ADMIN.equals(role);
        }
        cursor.close();
        
        // Don't delete the admin user
        if (isAdmin) {
            return false;
        }
        
        // Delete the user
        int result = db.delete(TABLE_USERS, KEY_USER_ID + " = ?", 
                             new String[]{String.valueOf(userId)});
        return result > 0;
    }
    
    /**
     * Count the number of admin users
     * @return Number of admin users
     */
    public int countAdminUsers() {
        SQLiteDatabase db = this.getReadableDatabase();
        
        String query = "SELECT COUNT(*) FROM " + TABLE_USERS + 
                      " WHERE " + KEY_USER_ROLE + " = ?";
        Cursor cursor = db.rawQuery(query, new String[]{ROLE_ADMIN});
        
        cursor.moveToFirst();
        int count = cursor.getInt(0);
        cursor.close();
        
        return count;
    }
} 