package com.example.hotelmanagement.firebase;

import static android.content.ContentValues.TAG;

import android.content.Context;
import android.util.Log;
import androidx.annotation.NonNull;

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
 * Helper class for room-related Firebase Realtime Database operations
 */
public class RoomsRealtimeDBHelper {
    private static final String ROOMS_NODE = "rooms";
    private final DatabaseReference databaseRef;
    private final Context context;
    
    /**
     * Interface for room data callbacks
     */
    public interface RoomsCallback<T> {
        void onSuccess(T result);
        void onError(Exception e);
    }
    
    public RoomsRealtimeDBHelper() {
        this.databaseRef = FirebaseDatabase.getInstance().getReference(ROOMS_NODE);
        this.context = null;
    }
    
    public RoomsRealtimeDBHelper(Context context) {
        this.databaseRef = FirebaseDatabase.getInstance().getReference(ROOMS_NODE);
        this.context = context;
    }
    
    /**
     * Get all rooms
     * @param callback Callback to handle the result
     */
    public void getAllRooms(final RoomsCallback<Map<String, Boolean>> callback) {
        databaseRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Map<String, Boolean> rooms = new HashMap<>();
                for (DataSnapshot roomSnapshot : snapshot.getChildren()) {
                    String roomNumber = roomSnapshot.getKey();
                    Boolean isOccupied = roomSnapshot.child("occupied").getValue(Boolean.class);
                    if (isOccupied == null) isOccupied = false;
                    rooms.put(roomNumber, isOccupied);
                }
                
                // If context is available, sync with TableRoomManager
                if (context != null) {
                    syncWithTableRoomManager(rooms);
                }
                
                callback.onSuccess(rooms);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.toException());
            }
        });
    }
    
    /**
     * Sync Firebase room data with TableRoomManager
     * @param rooms Map of room numbers to occupied status
     */
    private void syncWithTableRoomManager(Map<String, Boolean> rooms) {
        TableRoomManager manager = TableRoomManager.getInstance(context);
        
        // Get current allocations from manager
        Map<String, Boolean> managerRooms = manager.getAllocatedRooms();
        
        // Update Firebase based on manager allocations
        for (Map.Entry<String, Boolean> entry : managerRooms.entrySet()) {
            String roomNumber = entry.getKey();
            boolean isAllocated = entry.getValue();
            
            // If status differs from Firebase, update Firebase
            if (!rooms.containsKey(roomNumber) || rooms.get(roomNumber) != isAllocated) {
                updateRoomStatus(roomNumber, isAllocated, new RoomsCallback<Void>() {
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
     * Update a room's status
     * @param roomNumber Room number
     * @param isOccupied Whether the room is occupied
     * @param callback Callback to handle the result
     */
    public void updateRoomStatus(String roomNumber, boolean isOccupied, final RoomsCallback<Void> callback) {
        DatabaseReference roomRef = databaseRef.child(roomNumber);
        
        // If we're making a room available (unoccupied), just do it directly
        if (!isOccupied) {
            performRoomUpdate(roomNumber, false, callback);
            return;
        }
        
        // For marking as occupied, first verify there are no race conditions
        roomRef.child("occupied").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Boolean currentOccupied = snapshot.getValue(Boolean.class);
                if (currentOccupied != null && currentOccupied) {
                    // Room is already occupied
                    Log.w(TAG, "Room " + roomNumber + " is already marked as occupied");
                    if (callback != null) {
                        callback.onError(new Exception("Room is already occupied"));
                    }
                    return;
                }
                
                // Room is available, proceed with update
                performRoomUpdate(roomNumber, true, callback);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error checking room status", error.toException());
                if (callback != null) {
                    callback.onError(error.toException());
                }
            }
        });
    }
    
    /**
     * Helper to perform the actual update
     */
    private void performRoomUpdate(String roomNumber, boolean isOccupied, RoomsCallback<Void> callback) {
        DatabaseReference roomRef = databaseRef.child(roomNumber);
        
        Map<String, Object> data = new HashMap<>();
        data.put("occupied", isOccupied);
        data.put("status", isOccupied ? "OCCUPIED" : "AVAILABLE");
        data.put("lastUpdated", System.currentTimeMillis());
        
        // If making available, clear any booking and order references
        if (!isOccupied) {
            data.put("currentBookingId", "");
            data.put("currentOrderId", "");
            data.put("checkedOutTimestamp", System.currentTimeMillis());
        }
        
        roomRef.updateChildren(data)
            .addOnSuccessListener(aVoid -> {
                // Also update TableRoomManager if context is available
                if (context != null) {
                    TableRoomManager manager = TableRoomManager.getInstance(context);
                    if (isOccupied) {
                        manager.allocateTableOrRoom(roomNumber, false);
                    } else {
                        manager.releaseTableOrRoom(roomNumber, false);
                    }
                }
                
                if (callback != null) {
                    callback.onSuccess(null);
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error updating room status", e);
                if (callback != null) {
                    callback.onError(e);
                }
            });
    }
    
    /**
     * Check if a room exists and is available
     * @param roomNumber Room number
     * @param callback Callback to handle the result
     */
    public void checkRoomAvailability(String roomNumber, final RoomsCallback<Boolean> callback) {
        // First check with TableRoomManager if context is available
        if (context != null) {
            TableRoomManager manager = TableRoomManager.getInstance(context);
            if (manager.isRoomAllocated(roomNumber)) {
                callback.onSuccess(false);  // Room is occupied
                return;
            }
        }
        
        // Otherwise check with Firebase
        databaseRef.child(roomNumber).child("occupied").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    Boolean isOccupied = snapshot.getValue(Boolean.class);
                    if (isOccupied == null) isOccupied = false;
                    callback.onSuccess(!isOccupied);
                } else {
                    // Room doesn't exist yet, so it's technically available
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