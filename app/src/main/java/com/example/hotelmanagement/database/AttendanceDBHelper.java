package com.example.hotelmanagement.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.example.hotelmanagement.models.AttendanceModel;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AttendanceDBHelper extends SQLiteOpenHelper {
    private static final String TAG = "AttendanceDBHelper";
    private static AttendanceDBHelper instance;

    // Database info
    private static final String DATABASE_NAME = "hotel_attendance.db";
    private static final int DATABASE_VERSION = 1;

    // Table name
    public static final String TABLE_ATTENDANCE = "staff_attendance";

    // Common column names
    public static final String COLUMN_ID = "id";
    public static final String COLUMN_STAFF_ID = "staff_id";
    public static final String COLUMN_STAFF_NAME = "staff_name";
    public static final String COLUMN_DATE = "date";
    public static final String COLUMN_CHECK_IN_TIME = "check_in_time";
    public static final String COLUMN_CHECK_OUT_TIME = "check_out_time";
    public static final String COLUMN_STATUS = "status";
    public static final String COLUMN_NOTES = "notes";
    public static final String COLUMN_CREATED_AT = "created_at";

    // Singleton pattern
    public static synchronized AttendanceDBHelper getInstance(Context context) {
        if (instance == null) {
            instance = new AttendanceDBHelper(context.getApplicationContext());
        }
        return instance;
    }

    private AttendanceDBHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Create attendance table
        String CREATE_ATTENDANCE_TABLE = "CREATE TABLE " + TABLE_ATTENDANCE + "("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_STAFF_ID + " TEXT NOT NULL, "
                + COLUMN_STAFF_NAME + " TEXT NOT NULL, "
                + COLUMN_DATE + " TEXT NOT NULL, "
                + COLUMN_CHECK_IN_TIME + " TEXT, "
                + COLUMN_CHECK_OUT_TIME + " TEXT, "
                + COLUMN_STATUS + " TEXT NOT NULL, "
                + COLUMN_NOTES + " TEXT, "
                + COLUMN_CREATED_AT + " DATETIME DEFAULT CURRENT_TIMESTAMP, "
                + "UNIQUE(" + COLUMN_STAFF_ID + ", " + COLUMN_DATE + ") ON CONFLICT REPLACE"
                + ")";
        db.execSQL(CREATE_ATTENDANCE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Drop older table if existed
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ATTENDANCE);
        
        // Create tables again
        onCreate(db);
    }

    // Mark staff attendance
    public long markAttendance(String staffId, String staffName, String date, String status, 
                              String checkInTime, String checkOutTime, String notes) {
        SQLiteDatabase db = this.getWritableDatabase();
        long id = -1;
        
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put(COLUMN_STAFF_ID, staffId);
            values.put(COLUMN_STAFF_NAME, staffName);
            values.put(COLUMN_DATE, date);
            values.put(COLUMN_STATUS, status);
            values.put(COLUMN_CHECK_IN_TIME, checkInTime);
            values.put(COLUMN_CHECK_OUT_TIME, checkOutTime);
            values.put(COLUMN_NOTES, notes);
            
            // Insert or update attendance record (using UNIQUE constraint)
            id = db.insertWithOnConflict(TABLE_ATTENDANCE, null, values, 
                    SQLiteDatabase.CONFLICT_REPLACE);
            
            db.setTransactionSuccessful();
        } catch (Exception e) {
            Log.e(TAG, "Error in markAttendance: " + e.getMessage());
        } finally {
            db.endTransaction();
        }
        
        return id;
    }
    
    // Update check-in time for an existing attendance record
    public boolean updateCheckInTime(String staffId, String date, String checkInTime) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rowsAffected = 0;
        
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put(COLUMN_CHECK_IN_TIME, checkInTime);
            values.put(COLUMN_STATUS, "PRESENT"); // Update status to present
            
            rowsAffected = db.update(TABLE_ATTENDANCE, values, 
                    COLUMN_STAFF_ID + " = ? AND " + COLUMN_DATE + " = ?", 
                    new String[]{staffId, date});
            
            // If no record exists, create a new one
            if (rowsAffected == 0) {
                return false;
            }
            
            db.setTransactionSuccessful();
        } catch (Exception e) {
            Log.e(TAG, "Error in updateCheckInTime: " + e.getMessage());
            return false;
        } finally {
            db.endTransaction();
        }
        
        return rowsAffected > 0;
    }
    
    // Update check-out time for an existing attendance record
    public boolean updateCheckOutTime(String staffId, String date, String checkOutTime) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rowsAffected = 0;
        
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put(COLUMN_CHECK_OUT_TIME, checkOutTime);
            
            rowsAffected = db.update(TABLE_ATTENDANCE, values, 
                    COLUMN_STAFF_ID + " = ? AND " + COLUMN_DATE + " = ?", 
                    new String[]{staffId, date});
            
            // If no record exists, create a new one
            if (rowsAffected == 0) {
                return false;
            }
            
            db.setTransactionSuccessful();
        } catch (Exception e) {
            Log.e(TAG, "Error in updateCheckOutTime: " + e.getMessage());
            return false;
        } finally {
            db.endTransaction();
        }
        
        return rowsAffected > 0;
    }
    
    // Get attendance for a specific staff member and date
    public AttendanceModel getAttendance(String staffId, String date) {
        SQLiteDatabase db = this.getReadableDatabase();
        AttendanceModel attendance = null;
        
        String query = "SELECT * FROM " + TABLE_ATTENDANCE + 
                       " WHERE " + COLUMN_STAFF_ID + " = ? AND " + COLUMN_DATE + " = ?";
        
        Cursor cursor = null;
        try {
            cursor = db.rawQuery(query, new String[]{staffId, date});
            
            if (cursor != null && cursor.moveToFirst()) {
                attendance = new AttendanceModel();
                attendance.setId(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ID)));
                attendance.setStaffId(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STAFF_ID)));
                attendance.setStaffName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STAFF_NAME)));
                attendance.setDate(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DATE)));
                attendance.setCheckInTime(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CHECK_IN_TIME)));
                attendance.setCheckOutTime(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CHECK_OUT_TIME)));
                attendance.setStatus(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS)));
                attendance.setNotes(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NOTES)));
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in getAttendance: " + e.getMessage());
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        
        return attendance;
    }
    
    // Get all attendance records for a specific date
    public List<AttendanceModel> getAttendanceByDate(String date) {
        List<AttendanceModel> attendanceList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        String query = "SELECT * FROM " + TABLE_ATTENDANCE + 
                       " WHERE " + COLUMN_DATE + " = ? ORDER BY " + COLUMN_STAFF_NAME + " ASC";
        
        Cursor cursor = null;
        try {
            cursor = db.rawQuery(query, new String[]{date});
            
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    AttendanceModel attendance = new AttendanceModel();
                    attendance.setId(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ID)));
                    attendance.setStaffId(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STAFF_ID)));
                    attendance.setStaffName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STAFF_NAME)));
                    attendance.setDate(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DATE)));
                    attendance.setCheckInTime(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CHECK_IN_TIME)));
                    attendance.setCheckOutTime(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CHECK_OUT_TIME)));
                    attendance.setStatus(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS)));
                    attendance.setNotes(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NOTES)));
                    attendanceList.add(attendance);
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in getAttendanceByDate: " + e.getMessage());
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        
        return attendanceList;
    }
    
    // Get all attendance records for a specific staff member
    public List<AttendanceModel> getAttendanceByStaff(String staffId) {
        List<AttendanceModel> attendanceList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        String query = "SELECT * FROM " + TABLE_ATTENDANCE + 
                       " WHERE " + COLUMN_STAFF_ID + " = ? ORDER BY " + COLUMN_DATE + " DESC";
        
        Cursor cursor = null;
        try {
            cursor = db.rawQuery(query, new String[]{staffId});
            
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    AttendanceModel attendance = new AttendanceModel();
                    attendance.setId(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ID)));
                    attendance.setStaffId(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STAFF_ID)));
                    attendance.setStaffName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STAFF_NAME)));
                    attendance.setDate(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DATE)));
                    attendance.setCheckInTime(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CHECK_IN_TIME)));
                    attendance.setCheckOutTime(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CHECK_OUT_TIME)));
                    attendance.setStatus(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS)));
                    attendance.setNotes(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NOTES)));
                    attendanceList.add(attendance);
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in getAttendanceByStaff: " + e.getMessage());
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        
        return attendanceList;
    }
    
    // Get all attendance records
    public List<AttendanceModel> getAllAttendance() {
        List<AttendanceModel> attendanceList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        String query = "SELECT * FROM " + TABLE_ATTENDANCE + 
                       " ORDER BY " + COLUMN_DATE + " DESC, " + COLUMN_STAFF_NAME + " ASC";
        
        Cursor cursor = null;
        try {
            cursor = db.rawQuery(query, null);
            
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    AttendanceModel attendance = new AttendanceModel();
                    attendance.setId(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ID)));
                    attendance.setStaffId(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STAFF_ID)));
                    attendance.setStaffName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STAFF_NAME)));
                    attendance.setDate(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DATE)));
                    attendance.setCheckInTime(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CHECK_IN_TIME)));
                    attendance.setCheckOutTime(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CHECK_OUT_TIME)));
                    attendance.setStatus(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS)));
                    attendance.setNotes(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NOTES)));
                    attendanceList.add(attendance);
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in getAllAttendance: " + e.getMessage());
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        
        return attendanceList;
    }
    
    // Get current date formatted as "yyyy-MM-dd"
    public static String getCurrentDate() {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        return dateFormat.format(new Date());
    }
    
    // Get current time formatted as "HH:mm:ss"
    public static String getCurrentTime() {
        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
        return timeFormat.format(new Date());
    }
    
    // Get all attendance records for a date range
    public List<AttendanceModel> getAttendanceByDateRange(String startDate, String endDate) {
        List<AttendanceModel> attendanceList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        String query = "SELECT * FROM " + TABLE_ATTENDANCE + 
                       " WHERE " + COLUMN_DATE + " >= ? AND " + COLUMN_DATE + " <= ? " +
                       " ORDER BY " + COLUMN_DATE + " DESC, " + COLUMN_STAFF_NAME + " ASC";
        
        Cursor cursor = null;
        try {
            cursor = db.rawQuery(query, new String[]{startDate, endDate});
            
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    AttendanceModel attendance = new AttendanceModel();
                    attendance.setId(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ID)));
                    attendance.setStaffId(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STAFF_ID)));
                    attendance.setStaffName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STAFF_NAME)));
                    attendance.setDate(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DATE)));
                    attendance.setCheckInTime(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CHECK_IN_TIME)));
                    attendance.setCheckOutTime(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CHECK_OUT_TIME)));
                    attendance.setStatus(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS)));
                    attendance.setNotes(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NOTES)));
                    attendanceList.add(attendance);
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in getAttendanceByDateRange: " + e.getMessage());
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        
        return attendanceList;
    }
    
    // Get all attendance records for a specific staff member and date range
    public List<AttendanceModel> getAttendanceByStaffAndDateRange(String staffId, String startDate, String endDate) {
        List<AttendanceModel> attendanceList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        String query = "SELECT * FROM " + TABLE_ATTENDANCE + 
                       " WHERE " + COLUMN_STAFF_ID + " = ? AND " +
                       COLUMN_DATE + " >= ? AND " + COLUMN_DATE + " <= ? " +
                       " ORDER BY " + COLUMN_DATE + " DESC";
        
        Cursor cursor = null;
        try {
            cursor = db.rawQuery(query, new String[]{staffId, startDate, endDate});
            
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    AttendanceModel attendance = new AttendanceModel();
                    attendance.setId(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ID)));
                    attendance.setStaffId(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STAFF_ID)));
                    attendance.setStaffName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STAFF_NAME)));
                    attendance.setDate(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DATE)));
                    attendance.setCheckInTime(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CHECK_IN_TIME)));
                    attendance.setCheckOutTime(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CHECK_OUT_TIME)));
                    attendance.setStatus(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS)));
                    attendance.setNotes(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NOTES)));
                    attendanceList.add(attendance);
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in getAttendanceByStaffAndDateRange: " + e.getMessage());
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        
        return attendanceList;
    }

    /**
     * Get all attendance records for a specific staff member in a given month
     * @param staffId Staff ID
     * @param month Month (1-12)
     * @param year Year
     * @return List of attendance records for the staff member
     */
    public List<AttendanceModel> getMonthlyAttendanceForStaff(String staffId, int month, int year) {
        List<AttendanceModel> attendanceList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        // Create date pattern for the month
        String monthPattern = String.format("%04d-%02d-%%", year, month);
        
        String query = "SELECT * FROM " + TABLE_ATTENDANCE + 
                " WHERE " + COLUMN_STAFF_ID + " = ? AND " + 
                COLUMN_DATE + " LIKE ? ORDER BY " + COLUMN_DATE + " ASC";
        
        Cursor cursor = null;
        
        try {
            cursor = db.rawQuery(query, new String[]{staffId, monthPattern});
            
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    AttendanceModel attendance = new AttendanceModel();
                    attendance.setId(String.valueOf(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID))));
                    attendance.setStaffId(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STAFF_ID)));
                    attendance.setStaffName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STAFF_NAME)));
                    attendance.setDate(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DATE)));
                    attendance.setStatus(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS)));
                    attendance.setCheckInTime(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CHECK_IN_TIME)));
                    attendance.setCheckOutTime(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CHECK_OUT_TIME)));
                    attendance.setNotes(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NOTES)));
                    
                    attendanceList.add(attendance);
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting monthly attendance for staff: " + e.getMessage());
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        
        return attendanceList;
    }

    /**
     * Delete all attendance records for a specific staff member
     * @param staffId ID of the staff member
     * @return Number of records deleted
     */
    public int deleteAttendanceByStaffId(String staffId) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rowsDeleted = 0;
        
        if (staffId == null || staffId.isEmpty()) {
            Log.e(TAG, "Invalid staff ID provided for deletion");
            return 0;
        }
        
        db.beginTransaction();
        try {
            rowsDeleted = db.delete(TABLE_ATTENDANCE, 
                COLUMN_STAFF_ID + " = ?", 
                new String[]{staffId});
                
            db.setTransactionSuccessful();
            Log.d(TAG, "Deleted " + rowsDeleted + " attendance records for staff ID: " + staffId);
        } catch (Exception e) {
            Log.e(TAG, "Error deleting attendance records: " + e.getMessage(), e);
        } finally {
            db.endTransaction();
        }
        
        return rowsDeleted;
    }
    
    /**
     * Update staff name in all attendance records when staff details are edited
     * @param staffId ID of the staff member
     * @param newStaffName New staff name
     * @return Number of records updated
     */
    public int updateStaffNameInAttendance(String staffId, String newStaffName) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rowsUpdated = 0;
        
        if (staffId == null || staffId.isEmpty() || newStaffName == null) {
            Log.e(TAG, "Invalid parameters: staffId=" + staffId + ", newStaffName=" + newStaffName);
            return 0;
        }
        
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put(COLUMN_STAFF_NAME, newStaffName);
            
            // Update only where staff ID matches, to prevent corrupting other records
            rowsUpdated = db.update(TABLE_ATTENDANCE, 
                values, 
                COLUMN_STAFF_ID + " = ?", 
                new String[]{staffId});
                
            db.setTransactionSuccessful();
            Log.d(TAG, "Updated " + rowsUpdated + " attendance records for staff ID: " + staffId);
        } catch (Exception e) {
            Log.e(TAG, "Error updating staff name in attendance: " + e.getMessage(), e);
        } finally {
            db.endTransaction();
        }
        
        return rowsUpdated;
    }
} 