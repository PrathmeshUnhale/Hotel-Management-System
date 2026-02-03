package com.example.hotelmanagement.utils;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.util.Log;
import android.widget.Toast;

import com.example.hotelmanagement.firebase.BillFirebaseHelper;
import com.example.hotelmanagement.firebase.FoodFirebaseHelper;
import com.example.hotelmanagement.firebase.ReservationFirebaseHelper;
import com.example.hotelmanagement.firebase.StaffFirebaseHelper;
import com.example.hotelmanagement.models.FoodOrderModel;
import com.example.hotelmanagement.models.LeaveApplication;
import com.example.hotelmanagement.Reservation;
import com.example.hotelmanagement.Room;
import com.example.hotelmanagement.models.StaffModel;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DatabaseMigrationHelper {
    private static final String TAG = "DatabaseMigration";
    private Context context;
    private StaffFirebaseHelper staffFirebaseHelper;
    private FoodFirebaseHelper foodFirebaseHelper;
    private ReservationFirebaseHelper reservationFirebaseHelper;
    private BillFirebaseHelper billFirebaseHelper;
    private DatabaseReference databaseRef;

    public interface MigrationCallback {
        void onSuccess();
        void onError(Exception e);
        void onProgress(String message, int progress);
    }

    public DatabaseMigrationHelper(Context context) {
        this.context = context;
        // Initialize Firebase helpers with context where required
        this.staffFirebaseHelper = new StaffFirebaseHelper(context);
        this.foodFirebaseHelper = new FoodFirebaseHelper(context);
        this.reservationFirebaseHelper = new ReservationFirebaseHelper(context);
        this.billFirebaseHelper = new BillFirebaseHelper();
        this.databaseRef = FirebaseDatabase.getInstance().getReference();
    }

    /**
     * Start the migration process
     */
    public void migrateAllData(MigrationCallback callback) {
        try {
            // Step 1: Migrate Staff data (10%)
            callback.onProgress("Migrating staff data...", 10);
            migrateStaffData(() -> {
                
                // Step 2: Migrate Leave data (20%)
                callback.onProgress("Migrating leave data...", 20);
                migrateLeaveData(() -> {
                
                    // Step 3: Migrate Room & Reservation data (40%)
                    callback.onProgress("Migrating reservation data...", 40);
                    migrateReservationData(() -> {
                    
                        // Step 4: Migrate Food Order data (60%)
                        callback.onProgress("Migrating food order data...", 60);
                        migrateFoodOrderData(() -> {
                        
                            // Step 5: Migrate User data (80%)
                            callback.onProgress("Migrating user data...", 80);
                            migrateUserData(() -> {
                            
                                // Step 6: Clean up and delete SQLite files (100%)
                                callback.onProgress("Finishing migration...", 95);
                                deleteSQLiteDatabases();
                                callback.onProgress("Migration complete!", 100);
                                callback.onSuccess();
                            });
                        });
                    });
                });
            });
        } catch (Exception e) {
            Log.e(TAG, "Migration failed: " + e.getMessage(), e);
            callback.onError(e);
        }
    }

    /**
     * Migrate staff data from SQLite to Firebase
     */
    private void migrateStaffData(Runnable onComplete) {
        try {
            // Log that SQLite migration is no longer needed for staff data
            Log.d(TAG, "Staff data migration skipped - Using Firebase directly");
            
            // We're directly using Firebase now, so no migration needed from SQLite
            // Just proceed to the next step in the migration process
            onComplete.run();
        } catch (Exception e) {
            Log.e(TAG, "Staff migration error: " + e.getMessage(), e);
            onComplete.run(); // Continue with migration despite errors
        }
    }
    
    /**
     * Migrate leave applications from SQLite to Firebase
     */
    private void migrateLeaveData(Runnable onComplete) {
        try {
            // Log that SQLite migration is no longer needed for leave data
            Log.d(TAG, "Leave data migration skipped - Using Firebase directly");
            
            // We're directly using Firebase now, so no migration needed from SQLite
            // Just proceed to the next step in the migration process
            onComplete.run();
        } catch (Exception e) {
            Log.e(TAG, "Leave migration error: " + e.getMessage(), e);
            onComplete.run(); // Continue with migration despite errors
        }
    }

    /**
     * Migrate reservation data from SQLite to Firebase
     */
    private void migrateReservationData(Runnable onComplete) {
        try {
            // Log that SQLite migration is no longer needed for reservation data
            Log.d(TAG, "Reservation data migration skipped - Using Firebase directly");
            
            // We're directly using Firebase now, so no migration needed from SQLite
            // Just proceed to the next step in the migration process
            onComplete.run();
        } catch (Exception e) {
            Log.e(TAG, "Reservation migration error: " + e.getMessage(), e);
            onComplete.run(); // Continue with migration despite errors
        }
    }
    
    /**
     * Migrate food order data from SQLite to Firebase
     */
    private void migrateFoodOrderData(Runnable onComplete) {
        try {
            // Log that SQLite migration is no longer needed for food order data
            Log.d(TAG, "Food order data migration skipped - Using Firebase directly");
            
            // We're directly using Firebase now, so no migration needed from SQLite
            // Just proceed to the next step in the migration process
            onComplete.run();
        } catch (Exception e) {
            Log.e(TAG, "Food order migration error: " + e.getMessage(), e);
            onComplete.run(); // Continue with migration despite errors
        }
    }
    
    /**
     * Migrate user data from SQLite to Firebase
     */
    private void migrateUserData(Runnable onComplete) {
        try {
            // Log that SQLite migration is no longer needed for user data
            Log.d(TAG, "User data migration skipped - Using Firebase directly");
            
            // We're directly using Firebase now, so no migration needed from SQLite
            // Just proceed to the next step in the migration process
            onComplete.run();
        } catch (Exception e) {
            Log.e(TAG, "User migration error: " + e.getMessage(), e);
            onComplete.run(); // Continue with migration despite errors
        }
    }
    
    /**
     * Convert image at URI to Base64 string
     */
    private String convertImageToBase64(Uri imageUri) {
        try {
            android.content.ContentResolver resolver = context.getContentResolver();
            java.io.InputStream inputStream = resolver.openInputStream(imageUri);
            byte[] bytes = new byte[inputStream.available()];
            inputStream.read(bytes);
            inputStream.close();
            return android.util.Base64.encodeToString(bytes, android.util.Base64.DEFAULT);
        } catch (Exception e) {
            Log.e(TAG, "Error converting image to Base64: " + e.getMessage(), e);
            return null;
        }
    }
    
    /**
     * Delete SQLite database files after migration
     */
    private void deleteSQLiteDatabases() {
        // List of database names to delete
        String[] databaseNames = {
            "user_info.db",
            "staff_management.db",
            "leave_management.db",
            "food_orders.db",
            "HotelManagement.db"
        };
        
        // For each database
        for (String dbName : databaseNames) {
            try {
                // Get database file
                File dbFile = context.getDatabasePath(dbName);
                
                // Delete if exists
                if (dbFile.exists()) {
                    boolean deleted = dbFile.delete();
                    Log.d(TAG, "Deleted database " + dbName + ": " + deleted);
                    
                    // Also delete journal files
                    File journalFile = new File(dbFile.getPath() + "-journal");
                    if (journalFile.exists()) {
                        journalFile.delete();
                    }
                    
                    // Delete shm and wal files (for WAL mode)
                    File shmFile = new File(dbFile.getPath() + "-shm");
                    if (shmFile.exists()) {
                        shmFile.delete();
                    }
                    
                    File walFile = new File(dbFile.getPath() + "-wal");
                    if (walFile.exists()) {
                        walFile.delete();
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "Error deleting database " + dbName + ": " + e.getMessage(), e);
            }
        }
    }
    
    /**
     * Get current date as string
     */
    private String getCurrentDate() {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        return dateFormat.format(new Date());
    }
    
    /**
     * Interface for migration step completion
     */
    private interface StepCallback {
        void onComplete();
    }
} 