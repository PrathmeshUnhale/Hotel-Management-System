package com.example.hotelmanagement.utils;

import android.content.Context;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DatabaseCleanupUtil {
    private static final String TAG = "DatabaseCleanupUtil";
    
    public interface CleanupCallback {
        void onProgressUpdate(int progress, String message);
        void onCleanupComplete(boolean success, String message, List<String> deletedFiles);
        void onError(String errorMessage);
    }
    
    private final Context context;
    private final CleanupCallback callback;
    private final Handler mainHandler;
    private final ExecutorService executorService;
    
    // List of all known SQLite database files in the application
    private static final List<String> KNOWN_DATABASE_FILES = Arrays.asList(
        "food_orders.db",
        "LeaveDB",
        "staff_management.db",
        "hotel_management.db",
        "HotelManagement.db",
        "leave_management.db",
        "USER_INFO"
    );
    
    // List of all database helper source files to list for removal
    private static final List<String> DB_HELPER_SOURCE_FILES = Arrays.asList(
        "FoodOrdersDBHelper.java",
        "LeaveDBHelper.java",
        "StaffDBHelper.java",
        "ReservationDBHelper.java",
        "LeaveRequestDBHelper.java",
        "StaffDatabaseHelper.java",
        "MyDatabaseHelper.java",
        "LeaveDatabaseHelper.java"
    );
    
    // Directory names to check for database files
    private static final List<String> DIRECTORY_NAMES_TO_CHECK = Arrays.asList(
        "databases",
        "files",
        "shared_prefs",
        "app_webview",
        "cache"
    );
    
    public DatabaseCleanupUtil(Context context, CleanupCallback callback) {
        this.context = context.getApplicationContext();
        this.callback = callback;
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.executorService = Executors.newSingleThreadExecutor();
    }
    
    public void startCleanup() {
        executorService.execute(() -> {
            try {
                // Get all database files
                updateProgress(10, "Identifying database files...");
                List<File> dbFiles = findAllDatabaseFiles();
                
                if (dbFiles.isEmpty()) {
                    notifyComplete(true, "No database files found to clean up.", new ArrayList<>());
                    return;
                }
                
                updateProgress(30, "Found " + dbFiles.size() + " database files");
                
                // All database files can be safely deleted since we're using Firebase now
                updateProgress(50, "Preparing to remove " + dbFiles.size() + " database files...");
                
                // Delete the files
                updateProgress(70, "Deleting " + dbFiles.size() + " database files...");
                List<String> deletedFiles = deleteFiles(dbFiles);
                
                // Find database helper source files
                updateProgress(80, "Identifying database helper source files...");
                List<String> dbHelperFiles = findDatabaseHelperSourceFiles();
                
                // Complete
                updateProgress(100, "Cleanup completed");
                
                // Combine the list of deleted database files and the helper source files
                String resultMessage = "Successfully cleaned up " + deletedFiles.size() + " database files.";
                if (!dbHelperFiles.isEmpty()) {
                    resultMessage += "\n\nThe following database helper source files should be manually deleted:";
                    deletedFiles.addAll(dbHelperFiles);
                }
                
                notifyComplete(true, resultMessage, deletedFiles);
                
            } catch (Exception e) {
                Log.e(TAG, "Error during database cleanup", e);
                notifyError("Error during cleanup: " + e.getMessage());
            }
        });
    }
    
    private List<File> findAllDatabaseFiles() {
        List<File> dbFiles = new ArrayList<>();
        
        // Get the app's internal storage directory
        File appDir = context.getFilesDir().getParentFile();
        
        if (appDir != null && appDir.exists()) {
            // Check each directory we want to scan
            for (String dirName : DIRECTORY_NAMES_TO_CHECK) {
                File dirToCheck = new File(appDir, dirName);
                if (dirToCheck.exists() && dirToCheck.isDirectory()) {
                    Log.d(TAG, "Scanning directory: " + dirToCheck.getAbsolutePath());
                    scanDirectoryForDbFiles(dirToCheck, dbFiles);
                }
            }
        }
        
        // Check external storage if available
        if (Environment.getExternalStorageState().equals(Environment.MEDIA_MOUNTED)) {
            File externalDir = Environment.getExternalStorageDirectory();
            if (externalDir != null && externalDir.exists()) {
                File appExternalDir = new File(externalDir, "Android/data/" + context.getPackageName());
                if (appExternalDir.exists() && appExternalDir.isDirectory()) {
                    Log.d(TAG, "Scanning external directory: " + appExternalDir.getAbsolutePath());
                    scanDirectoryForDbFiles(appExternalDir, dbFiles);
                }
            }
        }
        
        return dbFiles;
    }
    
    private List<String> findDatabaseHelperSourceFiles() {
        List<String> helperFiles = new ArrayList<>();
        
        for (String dbHelperFile : DB_HELPER_SOURCE_FILES) {
            helperFiles.add(dbHelperFile + " (Source code file, requires manual removal)");
            Log.d(TAG, "Database helper source file to remove: " + dbHelperFile);
        }
        
        return helperFiles;
    }
    
    private void scanDirectoryForDbFiles(File directory, List<File> dbFiles) {
        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    // Recursively scan subdirectories
                    scanDirectoryForDbFiles(file, dbFiles);
                } else if (isDbFile(file.getName())) {
                    dbFiles.add(file);
                    Log.d(TAG, "Found database file: " + file.getAbsolutePath());
                    
                    // Look for journal, WAL and SHM files
                    File journalFile = new File(file.getPath() + "-journal");
                    if (journalFile.exists()) {
                        dbFiles.add(journalFile);
                        Log.d(TAG, "Found journal file: " + journalFile.getAbsolutePath());
                    }
                    
                    File walFile = new File(file.getPath() + "-wal");
                    if (walFile.exists()) {
                        dbFiles.add(walFile);
                        Log.d(TAG, "Found WAL file: " + walFile.getAbsolutePath());
                    }
                    
                    File shmFile = new File(file.getPath() + "-shm");
                    if (shmFile.exists()) {
                        dbFiles.add(shmFile);
                        Log.d(TAG, "Found SHM file: " + shmFile.getAbsolutePath());
                    }
                }
            }
        }
    }
    
    private boolean isDbFile(String fileName) {
        // Check for standard SQLite extensions
        if (fileName.endsWith(".db") || 
            fileName.endsWith(".sqlite") || 
            fileName.endsWith(".sqlite3") || 
            fileName.endsWith("-journal") ||
            fileName.endsWith("-wal") ||
            fileName.endsWith("-shm")) {
            return true;
        }
        
        // Check against known database names
        for (String knownDb : KNOWN_DATABASE_FILES) {
            if (fileName.equals(knownDb) || fileName.startsWith(knownDb)) {
                return true;
            }
        }
        
        return false;
    }
    
    private List<String> deleteFiles(List<File> filesToDelete) {
        List<String> deletedFiles = new ArrayList<>();
        
        for (File file : filesToDelete) {
            try {
                String fileName = file.getName();
                if (file.delete()) {
                    deletedFiles.add(fileName);
                    Log.d(TAG, "Successfully deleted: " + fileName);
                } else {
                    Log.w(TAG, "Failed to delete: " + fileName);
                }
            } catch (Exception e) {
                Log.e(TAG, "Error deleting file: " + file.getName(), e);
            }
        }
        
        return deletedFiles;
    }
    
    private void updateProgress(int progress, String message) {
        mainHandler.post(() -> callback.onProgressUpdate(progress, message));
    }
    
    private void notifyComplete(boolean success, String message, List<String> deletedFiles) {
        mainHandler.post(() -> callback.onCleanupComplete(success, message, deletedFiles));
    }
    
    private void notifyError(String errorMessage) {
        mainHandler.post(() -> callback.onError(errorMessage));
    }
    
    public void cleanup() {
        executorService.shutdown();
    }
} 