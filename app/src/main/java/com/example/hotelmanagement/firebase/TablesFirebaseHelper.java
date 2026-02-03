package com.example.hotelmanagement.firebase;

import static android.content.ContentValues.TAG;

import android.content.Context;
import androidx.annotation.NonNull;
import android.util.Log;

import com.example.hotelmanagement.managers.TableRoomManager;
import java.util.HashMap;
import java.util.Map;

/**
 * Helper class for table-related Firebase operations
 * Now serves as an adapter that delegates to TablesRealtimeDBHelper
 */
public class TablesFirebaseHelper {
    private static final String TABLES_COLLECTION = "tables";
    private final TablesRealtimeDBHelper realtimeHelper;
    private final Context context;
    
    /**
     * Interface for table data callbacks
     */
    public interface TablesCallback<T> {
        void onSuccess(T result);
        void onError(Exception e);
    }
    
    public TablesFirebaseHelper() {
        this.realtimeHelper = new TablesRealtimeDBHelper();
        this.context = null;
    }
    
    public TablesFirebaseHelper(Context context) {
        this.realtimeHelper = new TablesRealtimeDBHelper(context);
        this.context = context;
    }
    
    /**
     * Get all tables
     * @param callback Callback to handle the result
     */
    public void getAllTables(final TablesCallback<Map<String, Boolean>> callback) {
        realtimeHelper.getAllTables(new TablesRealtimeDBHelper.TablesCallback<Map<String, Boolean>>() {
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
     * Update a table's status with stronger consistency guarantees
     * @param tableNumber Table number
     * @param isOccupied Whether the table is occupied
     * @param callback Callback to handle the result
     */
    public void updateTableStatus(String tableNumber, boolean isOccupied, final TablesCallback<Void> callback) {
        realtimeHelper.updateTableStatus(tableNumber, isOccupied, new TablesRealtimeDBHelper.TablesCallback<Void>() {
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
     * Check if a table exists and is available
     * @param tableNumber Table number
     * @param callback Callback to handle the result
     */
    public void checkTableAvailability(String tableNumber, final TablesCallback<Boolean> callback) {
        realtimeHelper.checkTableAvailability(tableNumber, new TablesRealtimeDBHelper.TablesCallback<Boolean>() {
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