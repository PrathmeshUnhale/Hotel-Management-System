package com.example.hotelmanagement.database;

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

/**
 * SQLite Database Helper for Room Management (Admin Only Access)
 * This class handles room data that should only be accessible to administrators
 */
public class AdminRoomDBHelper extends SQLiteOpenHelper {
    private static final String TAG = "AdminRoomDBHelper";
    
    // Database Info
    private static final String DATABASE_NAME = "admin_room_management.db";
    private static final int DATABASE_VERSION = 1;

    // Table Names
    private static final String TABLE_ROOMS = "rooms";
    private static final String TABLE_ADMINS = "admins";
    private static final String TABLE_RESERVATIONS = "reservations";

    // Rooms Table Columns
    private static final String KEY_ROOM_ID = "id";
    private static final String KEY_ROOM_NUMBER = "room_number";
    private static final String KEY_ROOM_TYPE = "room_type";
    private static final String KEY_CAPACITY = "capacity";
    private static final String KEY_PRICE = "price_per_night";
    private static final String KEY_STATUS = "status";

    // Admin Table Columns
    private static final String KEY_ADMIN_ID = "admin_id";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_PASSWORD = "password";
    
    // Reservations table columns
    private static final String KEY_RESERVATION_ID = "id";
    private static final String KEY_GUEST_NAME = "guest_name";
    private static final String KEY_PHONE = "phone_number";
    private static final String KEY_CHECK_IN = "check_in_date";
    private static final String KEY_CHECK_OUT = "check_out_date";
    private static final String KEY_RESERVATION_STATUS = "status";
    private static final String KEY_TOTAL_PRICE = "total_price";
    private static final String KEY_PAYMENT_STATUS = "payment_status";

    public AdminRoomDBHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Create Rooms table
        String CREATE_ROOMS_TABLE = "CREATE TABLE " + TABLE_ROOMS + "("
                + KEY_ROOM_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + KEY_ROOM_NUMBER + " INTEGER UNIQUE,"
                + KEY_ROOM_TYPE + " TEXT NOT NULL,"
                + KEY_CAPACITY + " INTEGER NOT NULL,"
                + KEY_PRICE + " REAL NOT NULL,"
                + KEY_STATUS + " TEXT NOT NULL"
                + ")";

        // Create Admins table
        String CREATE_ADMINS_TABLE = "CREATE TABLE " + TABLE_ADMINS + "("
                + KEY_ADMIN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + KEY_USERNAME + " TEXT UNIQUE NOT NULL,"
                + KEY_PASSWORD + " TEXT NOT NULL"
                + ")";
                
        // Create Reservations table
        String CREATE_RESERVATIONS_TABLE = "CREATE TABLE " + TABLE_RESERVATIONS + "("
                + KEY_RESERVATION_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + KEY_GUEST_NAME + " TEXT NOT NULL,"
                + KEY_PHONE + " TEXT NOT NULL,"
                + KEY_ROOM_NUMBER + " INTEGER NOT NULL,"
                + KEY_ROOM_TYPE + " TEXT NOT NULL,"
                + KEY_CHECK_IN + " TEXT NOT NULL,"
                + KEY_CHECK_OUT + " TEXT NOT NULL,"
                + KEY_RESERVATION_STATUS + " TEXT NOT NULL,"
                + KEY_TOTAL_PRICE + " REAL,"
                + KEY_PAYMENT_STATUS + " TEXT,"
                + "FOREIGN KEY(" + KEY_ROOM_NUMBER + ") REFERENCES "
                + TABLE_ROOMS + "(" + KEY_ROOM_NUMBER + ") ON DELETE RESTRICT"
                + ")";

        db.execSQL(CREATE_ROOMS_TABLE);
        db.execSQL(CREATE_ADMINS_TABLE);
        db.execSQL(CREATE_RESERVATIONS_TABLE);
        
        // Insert default admin
        ContentValues adminValues = new ContentValues();
        adminValues.put(KEY_USERNAME, "admin");
        adminValues.put(KEY_PASSWORD, "admin123"); // In a real app, you should hash this
        db.insert(TABLE_ADMINS, null, adminValues);
        
        // Insert default rooms
        insertDefaultRooms(db);
        
        Log.d(TAG, "Created admin room management database tables");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion != newVersion) {
            // Drop older tables if they exist
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_RESERVATIONS);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_ROOMS);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_ADMINS);
            
            // Recreate database
            onCreate(db);
        }
    }

    private void insertDefaultRooms(SQLiteDatabase db) {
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
    }

    private void addRoom(SQLiteDatabase db, Room room) {
        ContentValues values = new ContentValues();
        values.put(KEY_ROOM_NUMBER, room.getRoomNumber());
        values.put(KEY_ROOM_TYPE, room.getRoomType());
        values.put(KEY_CAPACITY, room.getCapacity());
        values.put(KEY_PRICE, room.getPricePerNight());
        values.put(KEY_STATUS, "AVAILABLE");
        db.insert(TABLE_ROOMS, null, values);
    }

    /**
     * Authenticate an admin user
     * @param username Admin username
     * @param password Admin password
     * @return true if authentication successful, false otherwise
     */
    public boolean authenticateAdmin(String username, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT " + KEY_PASSWORD + " FROM " + TABLE_ADMINS +
                       " WHERE " + KEY_USERNAME + " = ?";
        
        Cursor cursor = db.rawQuery(query, new String[]{username});
        boolean authenticated = false;
        
        if (cursor.moveToFirst()) {
            String storedPassword = cursor.getString(0);
            authenticated = storedPassword.equals(password);
        }
        
        cursor.close();
        return authenticated;
    }

    /**
     * Add a new admin user
     * @param username Admin username
     * @param password Admin password
     * @return true if added successfully, false otherwise
     */
    public boolean addAdmin(String username, String password) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        
        values.put(KEY_USERNAME, username);
        values.put(KEY_PASSWORD, password);
        
        long result = db.insert(TABLE_ADMINS, null, values);
        return result != -1;
    }

    /**
     * Add a new room
     * @param room Room object with details
     * @return true if added successfully, false otherwise
     */
    public boolean addRoom(Room room) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        
        values.put(KEY_ROOM_NUMBER, room.getRoomNumber());
        values.put(KEY_ROOM_TYPE, room.getRoomType());
        values.put(KEY_CAPACITY, room.getCapacity());
        values.put(KEY_PRICE, room.getPricePerNight());
        values.put(KEY_STATUS, room.getStatus());
        
        long result = db.insert(TABLE_ROOMS, null, values);
        return result != -1;
    }
    
    /**
     * Add a new reservation
     * @param reservation Reservation object to add
     * @return reservationId if successful, -1 if failed
     */
    public long addReservation(Reservation reservation) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        
        values.put(KEY_GUEST_NAME, reservation.getGuestName());
        values.put(KEY_PHONE, reservation.getPhoneNumber());
        values.put(KEY_ROOM_NUMBER, reservation.getRoomNumber());
        values.put(KEY_ROOM_TYPE, reservation.getRoomType());
        values.put(KEY_CHECK_IN, reservation.getCheckInDate());
        values.put(KEY_CHECK_OUT, reservation.getCheckOutDate());
        values.put(KEY_RESERVATION_STATUS, reservation.getStatus());
        values.put(KEY_TOTAL_PRICE, reservation.getTotalPrice());
        values.put(KEY_PAYMENT_STATUS, reservation.getPaymentStatus());
        
        // Start transaction
        db.beginTransaction();
        try {
            // Insert reservation
            long reservationId = db.insert(TABLE_RESERVATIONS, null, values);
            
            // Update room status
            if (reservationId != -1) {
                ContentValues roomValues = new ContentValues();
                roomValues.put(KEY_STATUS, "OCCUPIED");
                int roomUpdateResult = db.update(TABLE_ROOMS, roomValues,
                        KEY_ROOM_NUMBER + " = ?",
                        new String[]{String.valueOf(reservation.getRoomNumber())});
                
                if (roomUpdateResult > 0) {
                    db.setTransactionSuccessful();
                    return reservationId;
                } else {
                    // If room update fails, delete the reservation
                    db.delete(TABLE_RESERVATIONS, KEY_RESERVATION_ID + " = ?",
                            new String[]{String.valueOf(reservationId)});
                    return -1;
                }
            }
            return -1;
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Update room details
     * @param room Room object with updated details
     * @return true if updated successfully, false otherwise
     */
    public boolean updateRoom(Room room) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        
        values.put(KEY_ROOM_TYPE, room.getRoomType());
        values.put(KEY_CAPACITY, room.getCapacity());
        values.put(KEY_PRICE, room.getPricePerNight());
        values.put(KEY_STATUS, room.getStatus());
        
        int result = db.update(TABLE_ROOMS, values, 
                KEY_ROOM_NUMBER + " = ?", 
                new String[]{String.valueOf(room.getRoomNumber())});
        
        return result > 0;
    }

    /**
     * Delete a room
     * @param roomNumber Room number to delete
     * @return true if deleted successfully, false otherwise
     */
    public boolean deleteRoom(int roomNumber) {
        SQLiteDatabase db = this.getWritableDatabase();
        int result = db.delete(TABLE_ROOMS, 
                KEY_ROOM_NUMBER + " = ?", 
                new String[]{String.valueOf(roomNumber)});
        
        return result > 0;
    }

    /**
     * Get all rooms
     * @return List of all rooms
     */
    @SuppressLint("Range")
    public List<Room> getAllRooms() {
        List<Room> rooms = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        String query = "SELECT * FROM " + TABLE_ROOMS;
        Cursor cursor = db.rawQuery(query, null);
        
        if (cursor.moveToFirst()) {
            do {
                Room room = new Room();
                room.setRoomNumber(cursor.getInt(cursor.getColumnIndex(KEY_ROOM_NUMBER)));
                room.setRoomType(cursor.getString(cursor.getColumnIndex(KEY_ROOM_TYPE)));
                room.setCapacity(cursor.getInt(cursor.getColumnIndex(KEY_CAPACITY)));
                room.setPricePerNight(cursor.getDouble(cursor.getColumnIndex(KEY_PRICE)));
                room.setStatus(cursor.getString(cursor.getColumnIndex(KEY_STATUS)));
                
                rooms.add(room);
            } while (cursor.moveToNext());
        }
        
        cursor.close();
        return rooms;
    }
    
    /**
     * Get available rooms by room type
     * @param roomType Type of room to get
     * @return List of available rooms of the specified type
     */
    @SuppressLint("Range")
    public List<Room> getAvailableRoomsByType(String roomType) {
        List<Room> rooms = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        String query = "SELECT * FROM " + TABLE_ROOMS + 
                       " WHERE " + KEY_ROOM_TYPE + " = ? AND " + 
                       KEY_STATUS + " = 'AVAILABLE'";
        
        Cursor cursor = db.rawQuery(query, new String[]{roomType});
        
        if (cursor.moveToFirst()) {
            do {
                Room room = new Room();
                room.setRoomNumber(cursor.getInt(cursor.getColumnIndex(KEY_ROOM_NUMBER)));
                room.setRoomType(cursor.getString(cursor.getColumnIndex(KEY_ROOM_TYPE)));
                room.setCapacity(cursor.getInt(cursor.getColumnIndex(KEY_CAPACITY)));
                room.setPricePerNight(cursor.getDouble(cursor.getColumnIndex(KEY_PRICE)));
                room.setStatus(cursor.getString(cursor.getColumnIndex(KEY_STATUS)));
                
                rooms.add(room);
            } while (cursor.moveToNext());
        }
        
        cursor.close();
        return rooms;
    }
    
    /**
     * Get a specific room by room number
     * @param roomNumber Room number to find
     * @return Room object if found, null otherwise
     */
    @SuppressLint("Range")
    public Room getRoomByNumber(int roomNumber) {
        SQLiteDatabase db = this.getReadableDatabase();
        
        String query = "SELECT * FROM " + TABLE_ROOMS + 
                       " WHERE " + KEY_ROOM_NUMBER + " = ?";
        
        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(roomNumber)});
        Room room = null;
        
        if (cursor.moveToFirst()) {
            room = new Room();
            room.setRoomNumber(cursor.getInt(cursor.getColumnIndex(KEY_ROOM_NUMBER)));
            room.setRoomType(cursor.getString(cursor.getColumnIndex(KEY_ROOM_TYPE)));
            room.setCapacity(cursor.getInt(cursor.getColumnIndex(KEY_CAPACITY)));
            room.setPricePerNight(cursor.getDouble(cursor.getColumnIndex(KEY_PRICE)));
            room.setStatus(cursor.getString(cursor.getColumnIndex(KEY_STATUS)));
        }
        
        cursor.close();
        return room;
    }
    
    /**
     * Update room status
     * @param roomNumber Room number to update
     * @param status New room status
     * @return true if updated successfully, false otherwise
     */
    public boolean updateRoomStatus(int roomNumber, String status) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        
        values.put(KEY_STATUS, status);
        
        int result = db.update(TABLE_ROOMS, values, 
                KEY_ROOM_NUMBER + " = ?", 
                new String[]{String.valueOf(roomNumber)});
        
        return result > 0;
    }
    
    /**
     * Get all reservations
     * @return List of all reservations
     */
    @SuppressLint("Range")
    public List<Reservation> getAllReservations() {
        List<Reservation> reservations = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        String query = "SELECT * FROM " + TABLE_RESERVATIONS + " ORDER BY " + KEY_CHECK_IN + " DESC";
        Cursor cursor = db.rawQuery(query, null);
        
        if (cursor.moveToFirst()) {
            do {
                Reservation reservation = new Reservation();
                reservation.setId(cursor.getInt(cursor.getColumnIndex(KEY_RESERVATION_ID)));
                reservation.setGuestName(cursor.getString(cursor.getColumnIndex(KEY_GUEST_NAME)));
                reservation.setPhoneNumber(cursor.getString(cursor.getColumnIndex(KEY_PHONE)));
                reservation.setRoomNumber(cursor.getInt(cursor.getColumnIndex(KEY_ROOM_NUMBER)));
                reservation.setRoomType(cursor.getString(cursor.getColumnIndex(KEY_ROOM_TYPE)));
                reservation.setCheckInDate(cursor.getString(cursor.getColumnIndex(KEY_CHECK_IN)));
                reservation.setCheckOutDate(cursor.getString(cursor.getColumnIndex(KEY_CHECK_OUT)));
                reservation.setStatus(cursor.getString(cursor.getColumnIndex(KEY_RESERVATION_STATUS)));
                reservation.setTotalPrice(cursor.getDouble(cursor.getColumnIndex(KEY_TOTAL_PRICE)));
                reservation.setPaymentStatus(cursor.getString(cursor.getColumnIndex(KEY_PAYMENT_STATUS)));
                
                reservations.add(reservation);
            } while (cursor.moveToNext());
        }
        
        cursor.close();
        return reservations;
    }
    
    /**
     * Get active reservations (CONFIRMED or CHECKED_IN)
     * @return List of active reservations
     */
    @SuppressLint("Range")
    public List<Reservation> getActiveReservations() {
        List<Reservation> reservations = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        String query = "SELECT * FROM " + TABLE_RESERVATIONS + 
                       " WHERE " + KEY_RESERVATION_STATUS + " IN (?, ?)" +
                       " ORDER BY " + KEY_CHECK_IN + " DESC";
        
        Cursor cursor = db.rawQuery(query, 
                new String[]{Reservation.STATUS_CONFIRMED, Reservation.STATUS_CHECKED_IN});
        
        if (cursor.moveToFirst()) {
            do {
                Reservation reservation = new Reservation();
                reservation.setId(cursor.getInt(cursor.getColumnIndex(KEY_RESERVATION_ID)));
                reservation.setGuestName(cursor.getString(cursor.getColumnIndex(KEY_GUEST_NAME)));
                reservation.setPhoneNumber(cursor.getString(cursor.getColumnIndex(KEY_PHONE)));
                reservation.setRoomNumber(cursor.getInt(cursor.getColumnIndex(KEY_ROOM_NUMBER)));
                reservation.setRoomType(cursor.getString(cursor.getColumnIndex(KEY_ROOM_TYPE)));
                reservation.setCheckInDate(cursor.getString(cursor.getColumnIndex(KEY_CHECK_IN)));
                reservation.setCheckOutDate(cursor.getString(cursor.getColumnIndex(KEY_CHECK_OUT)));
                reservation.setStatus(cursor.getString(cursor.getColumnIndex(KEY_RESERVATION_STATUS)));
                reservation.setTotalPrice(cursor.getDouble(cursor.getColumnIndex(KEY_TOTAL_PRICE)));
                reservation.setPaymentStatus(cursor.getString(cursor.getColumnIndex(KEY_PAYMENT_STATUS)));
                
                reservations.add(reservation);
            } while (cursor.moveToNext());
        }
        
        cursor.close();
        return reservations;
    }
    
    /**
     * Update reservation status
     * @param reservationId ID of the reservation to update
     * @param status New status
     * @return true if updated successfully, false otherwise
     */
    public boolean updateReservationStatus(int reservationId, String status) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        
        values.put(KEY_RESERVATION_STATUS, status);
        
        // Start transaction
        db.beginTransaction();
        try {
            // Update reservation status
            int result = db.update(TABLE_RESERVATIONS, values, 
                    KEY_RESERVATION_ID + " = ?", 
                    new String[]{String.valueOf(reservationId)});
            
            if (result > 0) {
                // If status is CHECKED_OUT or CANCELLED, update room status to AVAILABLE
                if (status.equals(Reservation.STATUS_CHECKED_OUT) || 
                    status.equals(Reservation.STATUS_CANCELLED)) {
                    
                    // Get room number from reservation
                    Cursor cursor = db.query(TABLE_RESERVATIONS,
                            new String[]{KEY_ROOM_NUMBER},
                            KEY_RESERVATION_ID + " = ?",
                            new String[]{String.valueOf(reservationId)},
                            null, null, null);
                    
                    if (cursor.moveToFirst()) {
                        int roomNumber = cursor.getInt(0);
                        cursor.close();
                        
                        // Update room status
                        ContentValues roomValues = new ContentValues();
                        roomValues.put(KEY_STATUS, "AVAILABLE");
                        int roomUpdateResult = db.update(TABLE_ROOMS, roomValues,
                                KEY_ROOM_NUMBER + " = ?",
                                new String[]{String.valueOf(roomNumber)});
                        
                        if (roomUpdateResult > 0) {
                            db.setTransactionSuccessful();
                            return true;
                        }
                    }
                } else {
                    db.setTransactionSuccessful();
                    return true;
                }
            }
            return false;
        } finally {
            db.endTransaction();
        }
    }
    
    /**
     * Get total room count
     * @return Total number of rooms
     */
    public int getTotalRoomsCount() {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT COUNT(*) FROM " + TABLE_ROOMS;
        Cursor cursor = db.rawQuery(query, null);
        
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        
        cursor.close();
        return count;
    }
    
    /**
     * Get count of rooms with a specific status
     * @param status Room status to count
     * @return Number of rooms with the given status
     */
    public int getRoomsCountByStatus(String status) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT COUNT(*) FROM " + TABLE_ROOMS + 
                       " WHERE " + KEY_STATUS + " = ?";
        
        Cursor cursor = db.rawQuery(query, new String[]{status});
        
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        
        cursor.close();
        return count;
    }
    
    /**
     * Get count of occupied rooms
     * @return Number of occupied rooms
     */
    public int getOccupiedRoomsCount() {
        return getRoomsCountByStatus("OCCUPIED");
    }
    
    /**
     * Get count of available rooms
     * @return Number of available rooms
     */
    public int getAvailableRoomsCount() {
        return getRoomsCountByStatus("AVAILABLE");
    }
    
    /**
     * Get today's check-ins count
     * @return Number of reservations checking in today
     */
    public int getTodayCheckInsCount() {
        SQLiteDatabase db = this.getReadableDatabase();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String today = dateFormat.format(new Date());
        
        String query = "SELECT COUNT(*) FROM " + TABLE_RESERVATIONS + 
                       " WHERE " + KEY_CHECK_IN + " = ? AND " +
                       KEY_RESERVATION_STATUS + " = ?";
        
        Cursor cursor = db.rawQuery(query, 
                new String[]{today, Reservation.STATUS_CONFIRMED});
        
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        
        cursor.close();
        return count;
    }
    
    /**
     * Get today's check-outs count
     * @return Number of reservations checking out today
     */
    public int getTodayCheckOutsCount() {
        SQLiteDatabase db = this.getReadableDatabase();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String today = dateFormat.format(new Date());
        
        String query = "SELECT COUNT(*) FROM " + TABLE_RESERVATIONS + 
                       " WHERE " + KEY_CHECK_OUT + " = ? AND " +
                       KEY_RESERVATION_STATUS + " = ?";
        
        Cursor cursor = db.rawQuery(query, 
                new String[]{today, Reservation.STATUS_CHECKED_IN});
        
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        
        cursor.close();
        return count;
    }

    /**
     * Get active reservation for a specific room
     * @param roomNumber The room number to check
     * @return The active reservation for the room, or null if none exists
     */
    @SuppressLint("Range")
    public Reservation getActiveReservationByRoomNumber(int roomNumber) {
        SQLiteDatabase db = this.getReadableDatabase();
        
        String query = "SELECT * FROM " + TABLE_RESERVATIONS + 
                       " WHERE " + KEY_ROOM_NUMBER + " = ? AND " +
                       KEY_RESERVATION_STATUS + " IN (?, ?)" +
                       " ORDER BY " + KEY_RESERVATION_ID + " DESC LIMIT 1";
        
        Cursor cursor = db.rawQuery(query, 
                new String[]{
                    String.valueOf(roomNumber),
                    Reservation.STATUS_CONFIRMED,
                    Reservation.STATUS_CHECKED_IN
                });
        
        Reservation reservation = null;
        if (cursor.moveToFirst()) {
            reservation = new Reservation();
            reservation.setId(cursor.getInt(cursor.getColumnIndex(KEY_RESERVATION_ID)));
            reservation.setGuestName(cursor.getString(cursor.getColumnIndex(KEY_GUEST_NAME)));
            reservation.setPhoneNumber(cursor.getString(cursor.getColumnIndex(KEY_PHONE)));
            reservation.setRoomNumber(cursor.getInt(cursor.getColumnIndex(KEY_ROOM_NUMBER)));
            reservation.setRoomType(cursor.getString(cursor.getColumnIndex(KEY_ROOM_TYPE)));
            reservation.setCheckInDate(cursor.getString(cursor.getColumnIndex(KEY_CHECK_IN)));
            reservation.setCheckOutDate(cursor.getString(cursor.getColumnIndex(KEY_CHECK_OUT)));
            reservation.setStatus(cursor.getString(cursor.getColumnIndex(KEY_RESERVATION_STATUS)));
            reservation.setTotalPrice(cursor.getDouble(cursor.getColumnIndex(KEY_TOTAL_PRICE)));
            reservation.setPaymentStatus(cursor.getString(cursor.getColumnIndex(KEY_PAYMENT_STATUS)));
        }
        
        cursor.close();
        return reservation;
    }

    /**
     * Get a reservation by ID
     * @param reservationId The reservation ID to find
     * @return The reservation if found, null otherwise
     */
    @SuppressLint("Range")
    public Reservation getReservationById(int reservationId) {
        SQLiteDatabase db = this.getReadableDatabase();
        
        String query = "SELECT * FROM " + TABLE_RESERVATIONS + 
                       " WHERE " + KEY_RESERVATION_ID + " = ?";
        
        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(reservationId)});
        
        Reservation reservation = null;
        if (cursor.moveToFirst()) {
            reservation = new Reservation();
            reservation.setId(cursor.getInt(cursor.getColumnIndex(KEY_RESERVATION_ID)));
            reservation.setGuestName(cursor.getString(cursor.getColumnIndex(KEY_GUEST_NAME)));
            reservation.setPhoneNumber(cursor.getString(cursor.getColumnIndex(KEY_PHONE)));
            reservation.setRoomNumber(cursor.getInt(cursor.getColumnIndex(KEY_ROOM_NUMBER)));
            reservation.setRoomType(cursor.getString(cursor.getColumnIndex(KEY_ROOM_TYPE)));
            reservation.setCheckInDate(cursor.getString(cursor.getColumnIndex(KEY_CHECK_IN)));
            reservation.setCheckOutDate(cursor.getString(cursor.getColumnIndex(KEY_CHECK_OUT)));
            reservation.setStatus(cursor.getString(cursor.getColumnIndex(KEY_RESERVATION_STATUS)));
            reservation.setTotalPrice(cursor.getDouble(cursor.getColumnIndex(KEY_TOTAL_PRICE)));
            reservation.setPaymentStatus(cursor.getString(cursor.getColumnIndex(KEY_PAYMENT_STATUS)));
        }
        
        cursor.close();
        return reservation;
    }
    
    /**
     * Update reservation payment status
     * @param reservationId The reservation ID to update
     * @param paymentStatus The new payment status
     * @return true if updated successfully, false otherwise
     */
    public boolean updateReservationPaymentStatus(int reservationId, String paymentStatus) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        
        values.put(KEY_PAYMENT_STATUS, paymentStatus);
        
        int result = db.update(TABLE_RESERVATIONS, values, 
                KEY_RESERVATION_ID + " = ?", 
                new String[]{String.valueOf(reservationId)});
        
        return result > 0;
    }
} 