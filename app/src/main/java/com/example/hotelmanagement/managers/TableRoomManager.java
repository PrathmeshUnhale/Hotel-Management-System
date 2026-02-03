package com.example.hotelmanagement.managers;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import com.example.hotelmanagement.database.TableStatusDBHelper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Singleton manager class for handling table and room allocations.
 * Keeps track of which tables and rooms are currently allocated to orders.
 */
public class TableRoomManager {
    private static final String TAG = "TableRoomManager";
    private static final String PREFS_NAME = "hotel_allocations";
    private static final String KEY_TABLES = "allocated_tables";
    private static final String KEY_ROOMS = "allocated_rooms";
    
    private static TableRoomManager instance;
    private final Context context;
    private final SharedPreferences preferences;
    private final TableStatusDBHelper tableStatusDBHelper;
    private final Map<String, Boolean> allocatedTables = new HashMap<>();
    private final Map<String, Boolean> allocatedRooms = new HashMap<>();
    
    /**
     * Interface for sync completion callbacks
     */
    public interface OnSyncCompleteListener {
        void onSyncComplete();
    }
    
    /**
     * Private constructor for singleton pattern
     * @param context Application context
     */
    private TableRoomManager(Context context) {
        this.context = context.getApplicationContext();
        this.preferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.tableStatusDBHelper = TableStatusDBHelper.getInstance(context);
        loadAllocationsFromPreferences();
    }
    
    /**
     * Get singleton instance
     * @param context Context to initialize with if needed
     * @return TableRoomManager instance
     */
    public static synchronized TableRoomManager getInstance(Context context) {
        if (instance == null) {
            instance = new TableRoomManager(context);
        }
        return instance;
    }
    
    /**
     * Load saved allocations from SharedPreferences
     */
    private void loadAllocationsFromPreferences() {
        allocatedTables.clear();
        allocatedRooms.clear();
        
        // Load table allocations - first try SQLite for tables
        List<TableStatusDBHelper.TableStatus> tableStatuses = tableStatusDBHelper.getAllTableStatus();
        if (!tableStatuses.isEmpty()) {
            for (TableStatusDBHelper.TableStatus status : tableStatuses) {
                allocatedTables.put(status.tableNumber, status.isOccupied);
            }
        } else {
            // Fall back to SharedPreferences if SQLite is empty
            String tablesStr = preferences.getString(KEY_TABLES, "");
            if (!tablesStr.isEmpty()) {
                String[] tables = tablesStr.split(",");
                for (String table : tables) {
                    allocatedTables.put(table, true);
                }
            }
        }
        
        // Load room allocations
        String roomsStr = preferences.getString(KEY_ROOMS, "");
        if (!roomsStr.isEmpty()) {
            String[] rooms = roomsStr.split(",");
            for (String room : rooms) {
                allocatedRooms.put(room, true);
            }
        }
    }
    
    /**
     * Save current allocations to SharedPreferences
     */
    private void saveAllocationsToPreferences() {
        SharedPreferences.Editor editor = preferences.edit();
        
        // Save table allocations to both SQLite and SharedPreferences
        for (Map.Entry<String, Boolean> entry : allocatedTables.entrySet()) {
            // Update SQLite
            tableStatusDBHelper.updateTableStatus(entry.getKey(), entry.getValue(), null);
        }
        
        // Still maintain SharedPreferences for backward compatibility
        StringBuilder tablesBuilder = new StringBuilder();
        for (Map.Entry<String, Boolean> entry : allocatedTables.entrySet()) {
            if (entry.getValue()) {
                if (tablesBuilder.length() > 0) {
                    tablesBuilder.append(",");
                }
                tablesBuilder.append(entry.getKey());
            }
        }
        editor.putString(KEY_TABLES, tablesBuilder.toString());
        
        // Save room allocations
        StringBuilder roomsBuilder = new StringBuilder();
        for (Map.Entry<String, Boolean> entry : allocatedRooms.entrySet()) {
            if (entry.getValue()) {
                if (roomsBuilder.length() > 0) {
                    roomsBuilder.append(",");
                }
                roomsBuilder.append(entry.getKey());
            }
        }
        editor.putString(KEY_ROOMS, roomsBuilder.toString());
        
        editor.apply();
    }
    
    /**
     * Synchronizes the manager with Firestore database
     * @param listener Callback for when sync is complete
     */
    public void syncWithFirestore(final OnSyncCompleteListener listener) {
        // Since we're not using Firestore, just call the listener immediately
        if (listener != null) {
            listener.onSyncComplete();
        }
    }
    
    /**
     * Initialize Firebase tables and rooms with default values
     */
    public void initializeFirebaseTablesAndRooms() {
        // Initialize default tables (1-20)
        for (int i = 1; i <= 20; i++) {
            String tableNumber = String.valueOf(i);
            if (!allocatedTables.containsKey(tableNumber)) {
                allocatedTables.put(tableNumber, false);
                // Also initialize in SQLite
                tableStatusDBHelper.updateTableStatus(tableNumber, false, null);
            }
        }
        
        // Initialize default rooms (101-120)
        for (int i = 101; i <= 120; i++) {
            String roomNumber = String.valueOf(i);
            if (!allocatedRooms.containsKey(roomNumber)) {
                allocatedRooms.put(roomNumber, false);
            }
        }
        
        saveAllocationsToPreferences();
    }
    
    /**
     * Check if a table is currently allocated
     * @param table Table number/ID
     * @return true if allocated, false otherwise
     */
    public boolean isTableAllocated(String table) {
        // First check SQLite for most up-to-date status
        boolean sqliteStatus = tableStatusDBHelper.isTableOccupied(table);
        
        // If the table exists in SQLite, use that status
        if (sqliteStatus || tableStatusDBHelper.getAllTableStatus().stream()
                .anyMatch(status -> status.tableNumber.equals(table))) {
            return sqliteStatus;
        }
        
        // Fall back to in-memory map
        return allocatedTables.containsKey(table) && allocatedTables.get(table);
    }
    
    /**
     * Check if a room is currently allocated
     * @param room Room number/ID
     * @return true if allocated, false otherwise
     */
    public boolean isRoomAllocated(String room) {
        return allocatedRooms.containsKey(room) && allocatedRooms.get(room);
    }
    
    /**
     * Allocate a table or room for use
     * @param tableOrRoom Table or room number/ID
     * @param isTable true if it's a table, false if room
     * @return true if successful, false if already allocated
     */
    public boolean allocateTableOrRoom(String tableOrRoom, boolean isTable) {
        if (isTable) {
            if (isTableAllocated(tableOrRoom)) {
                return false; // Already allocated
            }
            allocatedTables.put(tableOrRoom, true);
            // Update SQLite directly for immediate consistency
            tableStatusDBHelper.updateTableStatus(tableOrRoom, true, null);
        } else {
            if (isRoomAllocated(tableOrRoom)) {
                return false; // Already allocated
            }
            allocatedRooms.put(tableOrRoom, true);
        }
        
        saveAllocationsToPreferences();
        return true;
    }
    
    /**
     * Release a table or room, making it available for use
     * @param tableOrRoom Table or room number/ID
     * @param isTable true if it's a table, false if room
     */
    public void releaseTableOrRoom(String tableOrRoom, boolean isTable) {
        if (isTable) {
            allocatedTables.put(tableOrRoom, false);
            // Update SQLite directly for immediate consistency
            tableStatusDBHelper.updateTableStatus(tableOrRoom, false, null);
        } else {
            allocatedRooms.put(tableOrRoom, false);
        }
        
        saveAllocationsToPreferences();
    }
    
    /**
     * Get a map of all allocated tables
     * @return Map with table IDs as keys and allocation status as values
     */
    public Map<String, Boolean> getAllocatedTables() {
        // First get any updates from SQLite
        List<TableStatusDBHelper.TableStatus> tableStatuses = tableStatusDBHelper.getAllTableStatus();
        for (TableStatusDBHelper.TableStatus status : tableStatuses) {
            allocatedTables.put(status.tableNumber, status.isOccupied);
        }
        
        return new HashMap<>(allocatedTables);
    }
    
    /**
     * Get a map of all allocated rooms
     * @return Map with room IDs as keys and allocation status as values
     */
    public Map<String, Boolean> getAllocatedRooms() {
        return new HashMap<>(allocatedRooms);
    }
    
    /**
     * Force release a table or room, with additional cleanup
     * This is a more thorough version of releaseTableOrRoom that ensures complete cleanup
     * @param tableOrRoom Table or room number/ID
     * @param isTable true if it's a table, false if room
     */
    public void forceReleaseTableOrRoom(String tableOrRoom, boolean isTable) {
        if (isTable) {
            // Update in-memory map
            allocatedTables.put(tableOrRoom, false);
            
            // Try to update any tables table in SQLite if it exists
            try {
                SQLiteDatabase db = SQLiteDatabase.openDatabase(
                    context.getDatabasePath("hotel_management.db").getPath(), 
                    null, 
                    SQLiteDatabase.OPEN_READWRITE);
                
                ContentValues values = new ContentValues();
                values.put("occupied", 0); // 0 = not occupied
                values.put("current_order_id", (String) null);
                values.put("status", "AVAILABLE");
                
                int affected = db.update("tables", values, "table_number = ?", new String[]{tableOrRoom});
                db.close();
                Log.d(TAG, "Force released table " + tableOrRoom + " in SQLite, " + affected + " rows affected");
            } catch (Exception e) {
                Log.d(TAG, "Note: Table table might not exist in SQLite: " + e.getMessage());
            }
        } else {
            // Update in-memory map
            allocatedRooms.put(tableOrRoom, false);
            
            // Try to update any rooms table in SQLite if it exists
            try {
                SQLiteDatabase db = SQLiteDatabase.openDatabase(
                    context.getDatabasePath("hotel_management.db").getPath(), 
                    null, 
                    SQLiteDatabase.OPEN_READWRITE);
                
                ContentValues values = new ContentValues();
                values.put("occupied", 0); // 0 = not occupied
                values.put("current_order_id", (String) null);
                values.put("current_booking_id", (String) null);
                values.put("status", "AVAILABLE");
                values.put("last_updated", System.currentTimeMillis());
                
                int affected = db.update("rooms", values, "room_number = ?", new String[]{tableOrRoom});
                db.close();
                Log.d(TAG, "Force released room " + tableOrRoom + " in SQLite, " + affected + " rows affected");
            } catch (Exception e) {
                Log.d(TAG, "Note: Room table might not exist in SQLite: " + e.getMessage());
            }
        }
        
        // Update shared preferences
        saveAllocationsToPreferences();
        
        // Log the state after release
        logCurrentState();
    }
    
    /**
     * Log current allocation state for debugging
     */
    private void logCurrentState() {
        Log.d(TAG, "Current allocation state:");
        Log.d(TAG, "Tables: " + allocatedTables.toString());
        Log.d(TAG, "Rooms: " + allocatedRooms.toString());
    }
} 