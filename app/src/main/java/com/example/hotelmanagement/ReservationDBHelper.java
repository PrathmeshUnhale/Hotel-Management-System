package com.example.hotelmanagement;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;
import com.example.hotelmanagement.Room;
import com.example.hotelmanagement.Reservation;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ReservationDBHelper extends SQLiteOpenHelper {
    private static final String TAG = "ReservationDBHelper";
    private static ReservationDBHelper sInstance;
    
    private static final String DATABASE_NAME = "HotelManagement.db";
    private static final int DATABASE_VERSION = 1;

    // Table names
    private static final String TABLE_ROOMS = "rooms";
    private static final String TABLE_RESERVATIONS = "reservations";

    // Common column names
    private static final String KEY_ID = "id";
    private static final String KEY_ROOM_NUMBER = "room_number";
    private static final String KEY_ROOM_TYPE = "room_type";

    // Rooms table columns
    private static final String KEY_CAPACITY = "capacity";
    private static final String KEY_PRICE = "price_per_night";
    private static final String KEY_STATUS = "status";

    // Reservations table columns
    private static final String KEY_GUEST_NAME = "guest_name";
    private static final String KEY_PHONE = "phone_number";
    private static final String KEY_CHECK_IN = "check_in_date";
    private static final String KEY_CHECK_OUT = "check_out_date";
    private static final String KEY_TOTAL_PRICE = "total_price";
    private static final String KEY_PAYMENT_STATUS = "payment_status";
    
    private boolean mIsInTransaction = false;
    
    // Singleton pattern to prevent multiple database connections
    public static synchronized ReservationDBHelper getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new ReservationDBHelper(context.getApplicationContext());
        }
        return sInstance;
    }

    private ReservationDBHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Create Rooms table with NOT NULL constraints
        String CREATE_ROOMS_TABLE = "CREATE TABLE " + TABLE_ROOMS + "("
                + KEY_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + KEY_ROOM_NUMBER + " INTEGER UNIQUE NOT NULL,"
                + KEY_ROOM_TYPE + " TEXT NOT NULL,"
                + KEY_CAPACITY + " INTEGER NOT NULL,"
                + KEY_PRICE + " REAL NOT NULL,"
                + KEY_STATUS + " TEXT NOT NULL"
                + ")";

        // Create Reservations table with proper constraints
        String CREATE_RESERVATIONS_TABLE = "CREATE TABLE " + TABLE_RESERVATIONS + "("
                + KEY_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + KEY_GUEST_NAME + " TEXT NOT NULL,"
                + KEY_PHONE + " TEXT NOT NULL,"
                + KEY_ROOM_NUMBER + " INTEGER NOT NULL,"
                + KEY_ROOM_TYPE + " TEXT NOT NULL,"
                + KEY_CHECK_IN + " TEXT NOT NULL,"
                + KEY_CHECK_OUT + " TEXT NOT NULL,"
                + KEY_STATUS + " TEXT NOT NULL,"
                + KEY_TOTAL_PRICE + " REAL,"
                + KEY_PAYMENT_STATUS + " TEXT,"
                + "FOREIGN KEY(" + KEY_ROOM_NUMBER + ") REFERENCES "
                + TABLE_ROOMS + "(" + KEY_ROOM_NUMBER + ") ON DELETE RESTRICT"
                + ")";

        db.execSQL(CREATE_ROOMS_TABLE);
        db.execSQL(CREATE_RESERVATIONS_TABLE);

        // Create some default rooms
        insertDefaultRooms(db);
    }

    private void insertDefaultRooms(SQLiteDatabase db) {
        // Batch insert with a transaction for better performance
        db.beginTransaction();
        try {
            // Single Rooms (101-105)
            for (int i = 101; i <= 105; i++) {
                addRoom(db, new Room(i, "Single", 1, 100.0));
            }

            // Double Rooms (201-205)
            for (int i = 201; i <= 205; i++) {
                addRoom(db, new Room(i, "Double", 2, 150.0));
            }

            // Deluxe Rooms (301-303)
            for (int i = 301; i <= 303; i++) {
                addRoom(db, new Room(i, "Deluxe", 2, 200.0));
            }

            // Suites (401-402)
            for (int i = 401; i <= 402; i++) {
                addRoom(db, new Room(i, "Suite", 4, 300.0));
            }
            
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private void addRoom(SQLiteDatabase db, Room room) {
        ContentValues values = new ContentValues();
        values.put(KEY_ROOM_NUMBER, room.getRoomNumber());
        values.put(KEY_ROOM_TYPE, room.getRoomType());
        values.put(KEY_CAPACITY, room.getCapacity());
        values.put(KEY_PRICE, room.getPricePerNight());
        values.put(KEY_STATUS, "AVAILABLE");
        db.insertWithOnConflict(TABLE_ROOMS, null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    @SuppressLint("Range")
    public List<Room> getAllRooms() {
        List<Room> rooms = new ArrayList<>();
        String selectQuery = "SELECT * FROM " + TABLE_ROOMS;
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;

        try {
            cursor = db.rawQuery(selectQuery, null);
            if (cursor.moveToFirst()) {
                do {
                    Room room = new Room(
                            cursor.getInt(cursor.getColumnIndex(KEY_ROOM_NUMBER)),
                            cursor.getString(cursor.getColumnIndex(KEY_ROOM_TYPE)),
                            cursor.getInt(cursor.getColumnIndex(KEY_CAPACITY)),
                            cursor.getDouble(cursor.getColumnIndex(KEY_PRICE))
                    );
                    room.setStatus(cursor.getString(cursor.getColumnIndex(KEY_STATUS)));
                    rooms.add(room);
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting all rooms", e);
        } finally {
            if (cursor != null && !cursor.isClosed()) {
                cursor.close();
            }
        }
        return rooms;
    }

    @SuppressLint("Range")
    public List<Room> getAvailableRooms() {
        List<Room> rooms = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;
        
        try {
            String selectQuery = "SELECT * FROM " + TABLE_ROOMS + " WHERE " + KEY_STATUS + " = ?";
            cursor = db.rawQuery(selectQuery, new String[]{"AVAILABLE"});

            if (cursor.moveToFirst()) {
                do {
                    Room room = new Room(
                            cursor.getInt(cursor.getColumnIndex(KEY_ROOM_NUMBER)),
                            cursor.getString(cursor.getColumnIndex(KEY_ROOM_TYPE)),
                            cursor.getInt(cursor.getColumnIndex(KEY_CAPACITY)),
                            cursor.getDouble(cursor.getColumnIndex(KEY_PRICE))
                    );
                    room.setStatus(cursor.getString(cursor.getColumnIndex(KEY_STATUS)));
                    rooms.add(room);
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting available rooms", e);
        } finally {
            if (cursor != null && !cursor.isClosed()) {
                cursor.close();
            }
        }
        return rooms;
    }

    @SuppressLint("Range")
    public List<Room> getAvailableRooms(String selectedRoomType, String checkIn, String checkOut) {
        List<Room> rooms = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;

        try {
            // Using parameterized query for security
            String query = "SELECT * FROM " + TABLE_ROOMS + " r WHERE "
                    + "r." + KEY_ROOM_TYPE + " = ? AND "
                    + "r." + KEY_STATUS + " = 'AVAILABLE' AND "
                    + "r." + KEY_ROOM_NUMBER + " NOT IN ("
                    + "SELECT " + KEY_ROOM_NUMBER + " FROM " + TABLE_RESERVATIONS
                    + " WHERE ((? BETWEEN " + KEY_CHECK_IN + " AND " + KEY_CHECK_OUT + ") OR"
                    + " (? BETWEEN " + KEY_CHECK_IN + " AND " + KEY_CHECK_OUT + ") OR"
                    + " (" + KEY_CHECK_IN + " BETWEEN ? AND ?) OR"
                    + " (" + KEY_CHECK_OUT + " BETWEEN ? AND ?)) AND"
                    + " " + KEY_STATUS + " NOT IN ('CANCELLED', 'CHECKED_OUT')"
                    + ")";

            String[] selectionArgs = {
                    selectedRoomType,
                    checkIn, checkOut,
                    checkIn, checkOut,
                    checkIn, checkOut
            };

            cursor = db.rawQuery(query, selectionArgs);

            if (cursor.moveToFirst()) {
                do {
                    Room room = new Room(
                            cursor.getInt(cursor.getColumnIndex(KEY_ROOM_NUMBER)),
                            cursor.getString(cursor.getColumnIndex(KEY_ROOM_TYPE)),
                            cursor.getInt(cursor.getColumnIndex(KEY_CAPACITY)),
                            cursor.getDouble(cursor.getColumnIndex(KEY_PRICE))
                    );
                    room.setStatus(cursor.getString(cursor.getColumnIndex(KEY_STATUS)));
                    rooms.add(room);
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting available rooms by type and date", e);
        } finally {
            if (cursor != null && !cursor.isClosed()) {
                cursor.close();
            }
        }
        return rooms;
    }

    @SuppressLint("Range")
    public Room getRoomDetails(int roomNumber) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;
        Room room = null;

        try {
            String query = "SELECT * FROM " + TABLE_ROOMS + " WHERE " + KEY_ROOM_NUMBER + " = ?";
            cursor = db.rawQuery(query, new String[]{String.valueOf(roomNumber)});

            if (cursor.moveToFirst()) {
                room = new Room(
                        cursor.getInt(cursor.getColumnIndex(KEY_ROOM_NUMBER)),
                        cursor.getString(cursor.getColumnIndex(KEY_ROOM_TYPE)),
                        cursor.getInt(cursor.getColumnIndex(KEY_CAPACITY)),
                        cursor.getDouble(cursor.getColumnIndex(KEY_PRICE))
                );
                room.setStatus(cursor.getString(cursor.getColumnIndex(KEY_STATUS)));
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting room details for room " + roomNumber, e);
        } finally {
            if (cursor != null && !cursor.isClosed()) {
                cursor.close();
            }
        }
        return room;
    }

    public long addReservation(Reservation reservation) {
        SQLiteDatabase db = getWritableDatabase();
        long reservationId = -1;
        
        // Use a transaction for atomicity
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put(KEY_GUEST_NAME, reservation.getGuestName());
            values.put(KEY_PHONE, reservation.getPhoneNumber());
            values.put(KEY_ROOM_NUMBER, reservation.getRoomNumber());
            values.put(KEY_ROOM_TYPE, reservation.getRoomType());
            values.put(KEY_CHECK_IN, reservation.getCheckInDate());
            values.put(KEY_CHECK_OUT, reservation.getCheckOutDate());
            values.put(KEY_STATUS, reservation.getStatus());
            values.put(KEY_TOTAL_PRICE, reservation.getTotalPrice());
            values.put(KEY_PAYMENT_STATUS, reservation.getPaymentStatus());

            // Insert reservation
            reservationId = db.insert(TABLE_RESERVATIONS, null, values);
            
            // If insertion successful, update room status
            if (reservationId != -1) {
                // Update room status to BOOKED
                updateRoomStatus(reservation.getRoomNumber(), "BOOKED");
                db.setTransactionSuccessful();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error adding reservation", e);
        } finally {
            db.endTransaction();
        }
        
        return reservationId;
    }

    @SuppressLint("Range")
    public List<Reservation> getAllReservations() {
        List<Reservation> reservations = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;

        try {
            String selectQuery = "SELECT * FROM " + TABLE_RESERVATIONS;
            cursor = db.rawQuery(selectQuery, null);

            if (cursor.moveToFirst()) {
                do {
                    Reservation reservation = cursorToReservation(cursor);
                    reservations.add(reservation);
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting all reservations", e);
        } finally {
            if (cursor != null && !cursor.isClosed()) {
                cursor.close();
            }
        }
        
        return reservations;
    }

    public int getTotalRoomsCount() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;
        int count = 0;
        
        try {
            cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_ROOMS, null);
            if (cursor.moveToFirst()) {
                count = cursor.getInt(0);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting total room count", e);
        } finally {
            if (cursor != null && !cursor.isClosed()) {
                cursor.close();
            }
        }
        
        return count;
    }

    public int getOccupiedRoomsCount() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;
        int count = 0;
        
        try {
            cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_ROOMS + " WHERE " + KEY_STATUS + " != 'AVAILABLE'", null);
            if (cursor.moveToFirst()) {
                count = cursor.getInt(0);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting occupied room count", e);
        } finally {
            if (cursor != null && !cursor.isClosed()) {
                cursor.close();
            }
        }
        
        return count;
    }

    public int getTodayCheckoutsCount() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;
        int count = 0;
        
        try {
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            String today = dateFormat.format(new Date());
            
            cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_RESERVATIONS + 
                    " WHERE " + KEY_CHECK_OUT + " = ? AND " + KEY_STATUS + " = 'ACTIVE'", 
                    new String[]{today});
                    
            if (cursor.moveToFirst()) {
                count = cursor.getInt(0);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting today's checkout count", e);
        } finally {
            if (cursor != null && !cursor.isClosed()) {
                cursor.close();
            }
        }
        
        return count;
    }

    public int getTodayBookingsCount() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;
        int count = 0;
        
        try {
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            String today = dateFormat.format(new Date());
            
            cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_RESERVATIONS + 
                    " WHERE " + KEY_CHECK_IN + " = ?", new String[]{today});
                    
            if (cursor.moveToFirst()) {
                count = cursor.getInt(0);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting today's booking count", e);
        } finally {
            if (cursor != null && !cursor.isClosed()) {
                cursor.close();
            }
        }
        
        return count;
    }

    @SuppressLint("Range")
    public Reservation getActiveReservationByRoom(int roomNumber) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;
        Reservation reservation = null;
        
        try {
            String query = "SELECT * FROM " + TABLE_RESERVATIONS + 
                    " WHERE " + KEY_ROOM_NUMBER + " = ? AND " + 
                    KEY_STATUS + " = 'ACTIVE' ORDER BY " + KEY_ID + " DESC LIMIT 1";
                    
            cursor = db.rawQuery(query, new String[]{String.valueOf(roomNumber)});
            
            if (cursor.moveToFirst()) {
                reservation = cursorToReservation(cursor);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting active reservation for room " + roomNumber, e);
        } finally {
            if (cursor != null && !cursor.isClosed()) {
                cursor.close();
            }
        }
        
        return reservation;
    }
    
    public boolean updateRoomStatus(int roomNumber, String status) {
        SQLiteDatabase db = getWritableDatabase();
        
        try {
            ContentValues values = new ContentValues();
            values.put(KEY_STATUS, status);
            
            // Update room status
            int rowsAffected = db.update(TABLE_ROOMS, values, KEY_ROOM_NUMBER + " = ?", 
                    new String[]{String.valueOf(roomNumber)});
                    
            return rowsAffected > 0;
        } catch (Exception e) {
            Log.e(TAG, "Error updating room status for room " + roomNumber, e);
            return false;
        }
    }

    public boolean updateReservationStatus(int id, String newStatus) {
        SQLiteDatabase db = getWritableDatabase();
        
        try {
            ContentValues values = new ContentValues();
            values.put(KEY_STATUS, newStatus);
            
            // Update reservation status
            int rowsAffected = db.update(TABLE_RESERVATIONS, values, KEY_ID + " = ?", 
                    new String[]{String.valueOf(id)});
                    
            return rowsAffected > 0;
        } catch (Exception e) {
            Log.e(TAG, "Error updating reservation status for ID " + id, e);
            return false;
        }
    }

    public void beginTransaction() {
        if (!mIsInTransaction) {
            SQLiteDatabase db = getWritableDatabase();
            db.beginTransaction();
            mIsInTransaction = true;
        }
    }

    public void setTransactionSuccessful() {
        if (mIsInTransaction) {
            SQLiteDatabase db = getWritableDatabase();
            db.setTransactionSuccessful();
        }
    }

    public void endTransaction() {
        if (mIsInTransaction) {
            SQLiteDatabase db = getWritableDatabase();
            db.endTransaction();
            mIsInTransaction = false;
        }
    }

    @Override
    public synchronized void close() {
        if (mIsInTransaction) {
            endTransaction();
        }
        
        super.close();
        if (sInstance != null) {
            sInstance = null;
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Handle database version upgrades when needed
        if (oldVersion < 2) {
            // Example upgrade to version 2: Add new column or table
            // db.execSQL("ALTER TABLE " + TABLE_RESERVATIONS + " ADD COLUMN notes TEXT");
        }
    }

    public List<Reservation> getActiveReservations() {
        List<Reservation> reservations = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;

        try {
            String query = "SELECT * FROM " + TABLE_RESERVATIONS + 
                    " WHERE " + KEY_STATUS + " = 'ACTIVE' OR " + KEY_STATUS + " = 'CHECKED_IN'";
                    
            cursor = db.rawQuery(query, null);

            if (cursor.moveToFirst()) {
                do {
                    Reservation reservation = cursorToReservation(cursor);
                    reservations.add(reservation);
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting active reservations", e);
        } finally {
            if (cursor != null && !cursor.isClosed()) {
                cursor.close();
            }
        }
        
        return reservations;
    }

    @SuppressLint("Range")
    private Reservation cursorToReservation(Cursor cursor) {
        Reservation reservation = new Reservation();
        reservation.setId(cursor.getInt(cursor.getColumnIndex(KEY_ID)));
        reservation.setGuestName(cursor.getString(cursor.getColumnIndex(KEY_GUEST_NAME)));
        reservation.setPhoneNumber(cursor.getString(cursor.getColumnIndex(KEY_PHONE)));
        reservation.setRoomNumber(cursor.getInt(cursor.getColumnIndex(KEY_ROOM_NUMBER)));
        reservation.setRoomType(cursor.getString(cursor.getColumnIndex(KEY_ROOM_TYPE)));
        reservation.setCheckInDate(cursor.getString(cursor.getColumnIndex(KEY_CHECK_IN)));
        reservation.setCheckOutDate(cursor.getString(cursor.getColumnIndex(KEY_CHECK_OUT)));
        reservation.setStatus(cursor.getString(cursor.getColumnIndex(KEY_STATUS)));
        
        // Handle possible null values
        if (!cursor.isNull(cursor.getColumnIndex(KEY_TOTAL_PRICE))) {
            reservation.setTotalPrice(cursor.getDouble(cursor.getColumnIndex(KEY_TOTAL_PRICE)));
        }
        
        if (!cursor.isNull(cursor.getColumnIndex(KEY_PAYMENT_STATUS))) {
            reservation.setPaymentStatus(cursor.getString(cursor.getColumnIndex(KEY_PAYMENT_STATUS)));
        }
        
        return reservation;
    }

    public boolean updatePaymentStatus(int id, String paymentStatus) {
        SQLiteDatabase db = getWritableDatabase();
        
        try {
            ContentValues values = new ContentValues();
            values.put(KEY_PAYMENT_STATUS, paymentStatus);
            
            // Update payment status
            int rowsAffected = db.update(TABLE_RESERVATIONS, values, KEY_ID + " = ?", 
                    new String[]{String.valueOf(id)});
                    
            return rowsAffected > 0;
        } catch (Exception e) {
            Log.e(TAG, "Error updating payment status for reservation ID " + id, e);
            return false;
        }
    }

    public boolean deleteReservation(String reservationId) {
        if (reservationId == null) {
            return false;
        }
        
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        
        try {
            // Get reservation details to release the room
            Cursor cursor = db.query(TABLE_RESERVATIONS, new String[]{KEY_ROOM_NUMBER},
                    KEY_ID + " = ?", new String[]{reservationId}, null, null, null);
                    
            if (cursor.moveToFirst()) {
                @SuppressLint("Range") int roomNumber = cursor.getInt(cursor.getColumnIndex(KEY_ROOM_NUMBER));
                cursor.close();
                
                // Mark the room as available
                updateRoomStatus(roomNumber, "AVAILABLE");
            } else {
                cursor.close();
            }
            
            // Delete the reservation
            int rowsDeleted = db.delete(TABLE_RESERVATIONS, KEY_ID + " = ?", new String[]{reservationId});
            
            if (rowsDeleted > 0) {
                db.setTransactionSuccessful();
                return true;
            } else {
                return false;
            }
        } catch (Exception e) {
            Log.e(TAG, "Error deleting reservation ID " + reservationId, e);
            return false;
        } finally {
            db.endTransaction();
        }
    }

    public boolean updateReservation(Reservation reservation) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        
        try {
            ContentValues values = new ContentValues();
            values.put(KEY_GUEST_NAME, reservation.getGuestName());
            values.put(KEY_PHONE, reservation.getPhoneNumber());
            values.put(KEY_ROOM_NUMBER, reservation.getRoomNumber());
            values.put(KEY_ROOM_TYPE, reservation.getRoomType());
            values.put(KEY_CHECK_IN, reservation.getCheckInDate());
            values.put(KEY_CHECK_OUT, reservation.getCheckOutDate());
            values.put(KEY_STATUS, reservation.getStatus());
            values.put(KEY_TOTAL_PRICE, reservation.getTotalPrice());
            values.put(KEY_PAYMENT_STATUS, reservation.getPaymentStatus());

            int rowsAffected = db.update(TABLE_RESERVATIONS, values, KEY_ID + " = ?", 
                    new String[]{String.valueOf(reservation.getId())});
                    
            db.setTransactionSuccessful();
            return rowsAffected > 0;
        } catch (Exception e) {
            Log.e(TAG, "Error updating reservation ID " + reservation.getId(), e);
            return false;
        } finally {
            db.endTransaction();
        }
    }
}