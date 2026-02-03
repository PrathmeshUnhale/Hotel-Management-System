package com.example.hotelmanagement.firebase;

import static android.content.ContentValues.TAG;

import android.content.Context;
import android.util.Log;
import androidx.annotation.NonNull;

import com.example.hotelmanagement.managers.TableRoomManager;
import java.util.HashMap;
import java.util.Map;

/**
 * Helper class for room-related Firebase operations
 * Now serves as an adapter that delegates to RoomsRealtimeDBHelper
 */
public class RoomsFirebaseHelper {
    private static final String ROOMS_COLLECTION = "rooms";
    private final RoomsRealtimeDBHelper realtimeHelper;
    private final Context context;
    
    /**
     * Interface for room data callbacks
     */
    public interface RoomsCallback<T> {
        void onSuccess(T result);
        void onError(Exception e);
    }
    
    public RoomsFirebaseHelper() {
        this.realtimeHelper = new RoomsRealtimeDBHelper();
        this.context = null;
    }
    
    public RoomsFirebaseHelper(Context context) {
        this.realtimeHelper = new RoomsRealtimeDBHelper(context);
        this.context = context;
    }
    
    /**
     * Get all rooms
     * @param callback Callback to handle the result
     */
    public void getAllRooms(final RoomsCallback<Map<String, Boolean>> callback) {
        realtimeHelper.getAllRooms(new RoomsRealtimeDBHelper.RoomsCallback<Map<String, Boolean>>() {
            @Override
            public void onSuccess(Map<String, Boolean> result) {
                callback.onSuccess(result);
            }
            
            @Override
            public void onError(Exception e) {
                callback.onError(e);
            }
        });
    }
    
    /**
     * Update a room's status with stronger consistency guarantees
     * @param roomNumber Room number
     * @param isOccupied Whether the room is occupied
     * @param callback Callback to handle the result
     */
    public void updateRoomStatus(String roomNumber, boolean isOccupied, final RoomsCallback<Void> callback) {
        realtimeHelper.updateRoomStatus(roomNumber, isOccupied, new RoomsRealtimeDBHelper.RoomsCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                callback.onSuccess(result);
            }
            
            @Override
            public void onError(Exception e) {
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
        realtimeHelper.checkRoomAvailability(roomNumber, new RoomsRealtimeDBHelper.RoomsCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean result) {
                callback.onSuccess(result);
            }
            
            @Override
            public void onError(Exception e) {
                callback.onError(e);
            }
        });
    }
    
    /**
     * Cleanup method to release resources
     * Call this method when the helper is no longer needed
     */
    public void cleanup() {
        realtimeHelper.cleanup();
    }
} 