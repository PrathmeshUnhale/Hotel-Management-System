package com.example.hotelmanagement.services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.util.Log;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.activities.ViewReservation;
import com.example.hotelmanagement.firebase.RoomBookingFirebaseHelper;
import com.example.hotelmanagement.models.RoomBookingModel;
import com.google.firebase.Timestamp;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Service to handle room bookings in the background when the UI process fails
 */
public class BackgroundBookingService extends Service {
    private static final String TAG = "BookingService";
    private static final String CHANNEL_ID = "booking_channel";
    private static final int NOTIFICATION_ID = 1;
    private static final int MAX_RETRY_COUNT = 5;
    
    private Handler handler;
    private boolean isProcessing = false;
    
    @Override
    public void onCreate() {
        super.onCreate();
        handler = new Handler();
        createNotificationChannel();
        Log.d(TAG, "Background booking service created");
    }
    
    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
    
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            Log.e(TAG, "Received null intent, stopping service");
            stopSelf();
            return START_NOT_STICKY;
        }
        
        if (isProcessing) {
            Log.d(TAG, "Already processing a booking, queuing request");
            return START_STICKY;
        }
        
        isProcessing = true;
        String bookingData = intent.getStringExtra("booking_data");
        String guestName = intent.getStringExtra("guest_name");
        String roomNumber = intent.getStringExtra("room_number");
        
        if (bookingData != null) {
            Log.d(TAG, "Starting background booking process for room " + roomNumber);
            
            // Show ongoing notification
            showOngoingNotification(guestName, roomNumber);
            
            // Process booking in background
            processBookingInBackground(bookingData, guestName, roomNumber, startId);
            
            return START_STICKY;
        } else {
            Log.e(TAG, "No booking data provided, stopping service");
            stopSelf(startId);
            return START_NOT_STICKY;
        }
    }
    
    private void processBookingInBackground(String bookingDataString, String guestName, 
            String roomNumber, int startId) {
        try {
            // Convert booking data string to map
            Gson gson = new Gson();
            Type type = new TypeToken<Map<String, Object>>(){}.getType();
            Map<String, Object> bookingDataMap = gson.fromJson(bookingDataString, type);
            
            // Create the booking model from map
            final RoomBookingModel booking = RoomBookingModel.fromMap(bookingDataMap);
            
            // Initialize retry counter
            final AtomicInteger retryCount = new AtomicInteger(0);
            
            // Define the booking attempt runnable as a field to avoid initialization issues
            final BookingAttemptRunnable bookingRunnable = new BookingAttemptRunnable(
                    booking, guestName, roomNumber, retryCount, startId);
            
            // Start the first attempt after a short delay
            handler.postDelayed(bookingRunnable, 2000);
            
        } catch (Exception e) {
            Log.e(TAG, "Error processing background booking: " + e.getMessage(), e);
            showFailureNotification(guestName, roomNumber);
            isProcessing = false;
            stopSelf(startId);
        }
    }
    
    /**
     * Inner class to handle booking attempts with proper recursion
     */
    private class BookingAttemptRunnable implements Runnable {
        private final RoomBookingModel booking;
        private final String guestName;
        private final String roomNumber;
        private final AtomicInteger retryCount;
        private final int startId;
        
        BookingAttemptRunnable(RoomBookingModel booking, String guestName, 
                String roomNumber, AtomicInteger retryCount, int startId) {
            this.booking = booking;
            this.guestName = guestName;
            this.roomNumber = roomNumber;
            this.retryCount = retryCount;
            this.startId = startId;
        }
        
        @Override
        public void run() {
            Log.d(TAG, "Background booking attempt #" + (retryCount.get() + 1) 
                    + " for room " + roomNumber);
            
            RoomBookingFirebaseHelper bookingHelper = new RoomBookingFirebaseHelper(getApplicationContext());
            bookingHelper.createBooking(booking, new RoomBookingFirebaseHelper.BookingCallback<String>() {
                @Override
                public void onSuccess(String bookingId) {
                    Log.d(TAG, "Background booking successful for room " + roomNumber 
                            + " with ID " + bookingId);
                    
                    // Show success notification
                    showSuccessNotification(guestName, roomNumber, bookingId);
                    
                    // Mark processing as complete
                    isProcessing = false;
                    
                    // Stop service
                    stopSelf(startId);
                }
                
                @Override
                public void onError(Exception e) {
                    // Check if we should retry
                    if (retryCount.incrementAndGet() < MAX_RETRY_COUNT) {
                        Log.d(TAG, "Retrying background booking (attempt " 
                                + retryCount.get() + ") after failure: " + e.getMessage());
                        
                        // Exponential backoff delay
                        int delayMs = 5000 * (int)Math.pow(2, retryCount.get() - 1);
                        
                        // Schedule the next retry with this runnable
                        handler.postDelayed(BookingAttemptRunnable.this, delayMs);
                        
                        // Update notification with retry info
                        showRetryNotification(guestName, roomNumber, retryCount.get());
                    } else {
                        Log.e(TAG, "Background booking failed after " 
                                + MAX_RETRY_COUNT + " attempts: " + e.getMessage());
                        
                        // Show failure notification
                        showFailureNotification(guestName, roomNumber);
                        
                        // Mark processing as complete
                        isProcessing = false;
                        
                        // Stop service
                        stopSelf(startId);
                    }
                }
            });
        }
    }
    
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Booking Notifications",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription("Room booking notifications");
            
            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            notificationManager.createNotificationChannel(channel);
        }
    }
    
    private void showOngoingNotification(String guestName, String roomNumber) {
        Intent intent = new Intent(this, ViewReservation.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, intent, PendingIntent.FLAG_IMMUTABLE);
        
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Processing Booking")
                .setContentText("Processing booking for " + guestName + " (Room " + roomNumber + ")")
                .setSmallIcon(R.drawable.ic_notification)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build();
        
        startForeground(NOTIFICATION_ID, notification);
    }
    
    private void showRetryNotification(String guestName, String roomNumber, int attemptCount) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Booking in Progress")
                .setContentText("Retrying booking for " + guestName + " (Attempt " + attemptCount + ")")
                .setSmallIcon(R.drawable.ic_notification)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);
        
        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(this);
        notificationManager.notify(NOTIFICATION_ID, builder.build());
    }
    
    private void showSuccessNotification(String guestName, String roomNumber, String bookingId) {
        Intent intent = new Intent(this, ViewReservation.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, intent, PendingIntent.FLAG_IMMUTABLE);
        
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Booking Confirmed")
                .setContentText("Room " + roomNumber + " booked successfully for " + guestName)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);
        
        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(this);
        notificationManager.notify(NOTIFICATION_ID, builder.build());
    }
    
    private void showFailureNotification(String guestName, String roomNumber) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Booking Failed")
                .setContentText("Could not book Room " + roomNumber + " for " + guestName)
                .setSmallIcon(R.drawable.ic_notification)
                .setPriority(NotificationCompat.PRIORITY_HIGH);
        
        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(this);
        notificationManager.notify(NOTIFICATION_ID, builder.build());
    }
    
    @Override
    public void onDestroy() {
        Log.d(TAG, "Background booking service destroyed");
        super.onDestroy();
    }
} 