package com.example.hotelmanagement.firebase;

import static android.content.ContentValues.TAG;

import android.content.Context;
import androidx.annotation.NonNull;
import android.util.Log;

import com.example.hotelmanagement.managers.TableRoomManager;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

/**
 * Helper class for table-related Firebase Realtime Database operations
 */
public class TablesRealtimeDBHelper {
    private static final String TABLES_NODE = "tables";
    private final DatabaseReference databaseRef;
    private final Context context;
    
    /**
     * Interface for table data callbacks
     */
    public interface TablesCallback<T> {
        void onSuccess(T result);
        void onError(Exception e);
    }
    
    public TablesRealtimeDBHelper() {
        this.databaseRef = FirebaseDatabase.getInstance().getReference(TABLES_NODE);
        this.context = null;
    }
    
    public TablesRealtimeDBHelper(Context context) {
        this.databaseRef = FirebaseDatabase.getInstance().getReference(TABLES_NODE);
        this.context = context;
    }
    
    /**
     * Get all tables
     * @param callback Callback to handle the result
     */
    public void getAllTables(final TablesCallback<Map<String, Boolean>> callback) {
        databaseRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Map<String, Boolean> tables = new HashMap<>();
                for (DataSnapshot tableSnapshot : snapshot.getChildren()) {
                    String tableNumber = tableSnapshot.getKey();
                    Boolean isOccupied = tableSnapshot.child("occupied").getValue(Boolean.class);
                    if (isOccupied == null) isOccupied = false;
                    tables.put(tableNumber, isOccupied);
                }
                
                // If context is available, sync with TableRoomManager
                if (context != null) {
                    syncWithTableRoomManager(tables);
                }
                
                callback.onSuccess(tables);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.toException());
            }
        });
    }
    
    /**
     * Sync Firebase table data with TableRoomManager
     * @param tables Map of table numbers to occupied status
     */
    private void syncWithTableRoomManager(Map<String, Boolean> tables) {
        TableRoomManager manager = TableRoomManager.getInstance(context);
        
        // Get current allocations from manager
        Map<String, Boolean> managerTables = manager.getAllocatedTables();
        
        // Update Firebase based on manager allocations
        for (Map.Entry<String, Boolean> entry : managerTables.entrySet()) {
            String tableNumber = entry.getKey();
            boolean isAllocated = entry.getValue();
            
            // If status differs from Firebase, update Firebase
            if (!tables.containsKey(tableNumber) || tables.get(tableNumber) != isAllocated) {
                updateTableStatus(tableNumber, isAllocated, new TablesCallback<Void>() {
                    @Override
                    public void onSuccess(Void result) {
                        // Successfully synced
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        // Failed to sync, but we'll try again next time
                    }
                });
            }
        }
    }
    
    /**
     * Update a table's status
     * @param tableNumber Table number
     * @param isOccupied Whether the table is occupied
     * @param callback Callback to handle the result
     */
    public void updateTableStatus(String tableNumber, boolean isOccupied, final TablesCallback<Void> callback) {
        DatabaseReference tableRef = databaseRef.child(tableNumber);
        
        // If we're making a table available (unoccupied), just do it directly
        if (!isOccupied) {
            performTableUpdate(tableNumber, false, callback);
            return;
        }
        
        // For marking as occupied, first verify there are no race conditions
        tableRef.child("occupied").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Boolean currentOccupied = snapshot.getValue(Boolean.class);
                if (currentOccupied != null && currentOccupied) {
                    // Table is already occupied
                    Log.w(TAG, "Table " + tableNumber + " is already marked as occupied");
                    callback.onError(new Exception("Table is already occupied"));
                    return;
                }
                
                // Table is available, proceed with update
                performTableUpdate(tableNumber, true, callback);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error checking table status", error.toException());
                callback.onError(error.toException());
            }
        });
    }
    
    /**
     * Helper to perform the actual update
     */
    private void performTableUpdate(String tableNumber, boolean isOccupied, TablesCallback<Void> callback) {
        DatabaseReference tableRef = databaseRef.child(tableNumber);
        
        Map<String, Object> data = new HashMap<>();
        data.put("occupied", isOccupied);
        data.put("status", isOccupied ? "OCCUPIED" : "AVAILABLE");
        data.put("lastUpdated", System.currentTimeMillis());
        
        // If making available, clear any order reference
        if (!isOccupied) {
            data.put("currentOrderId", "");
        }
        
        tableRef.updateChildren(data)
            .addOnSuccessListener(aVoid -> {
                // Also update TableRoomManager if context is available
                if (context != null) {
                    TableRoomManager manager = TableRoomManager.getInstance(context);
                    if (isOccupied) {
                        manager.allocateTableOrRoom(tableNumber, true);
                    } else {
                        manager.releaseTableOrRoom(tableNumber, true);
                    }
                }
                
                callback.onSuccess(null);
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error updating table status", e);
                callback.onError(e);
            });
    }
    
    /**
     * Check if a table exists and is available
     * @param tableNumber Table number
     * @param callback Callback to handle the result
     */
    public void checkTableAvailability(String tableNumber, final TablesCallback<Boolean> callback) {
        // First check with TableRoomManager if context is available
        if (context != null) {
            TableRoomManager manager = TableRoomManager.getInstance(context);
            if (manager.isTableAllocated(tableNumber)) {
                callback.onSuccess(false);  // Table is occupied
                return;
            }
        }
        
        // Otherwise check with Firebase
        databaseRef.child(tableNumber).child("occupied").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    Boolean isOccupied = snapshot.getValue(Boolean.class);
                    if (isOccupied == null) isOccupied = false;
                    callback.onSuccess(!isOccupied);
                } else {
                    // Table doesn't exist yet, so it's technically available
                    callback.onSuccess(true);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.toException());
            }
        });
    }
    
    /**
     * Cleanup method to release resources
     * Call this method when the helper is no longer needed
     */
    public void cleanup() {
        // Currently no active listeners to remove, but this method is needed for consistency
    }
} 