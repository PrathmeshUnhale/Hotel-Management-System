package com.example.hotelmanagement.firebase;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;

import com.example.hotelmanagement.managers.TableRoomManager;
import com.example.hotelmanagement.models.RoomBookingModel;
import com.example.hotelmanagement.models.RoomModel;
import com.example.hotelmanagement.models.BillModel;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeoutException;

/**
 * Helper class for managing room bookings in Firebase
 */
public class RoomBookingFirebaseHelper {
    private static final String TAG = "RoomBookingFirebase";
    private static final String BOOKINGS_COLLECTION = "room_bookings";
    private static final String ROOMS_COLLECTION = "rooms";
    
    private final FirebaseFirestore db;
    private final Context context;

    /**
     * Interface for booking data callbacks
     */
    public interface BookingCallback<T> {
        void onSuccess(T result);
        void onError(Exception e);
    }

    /**
     * Interface for bill generation callbacks
     */
    public interface OnBillGeneratedListener {
        void onBillGenerated(String billId);
        void onError(Exception e);
    }

    /**
     * Constructor without context (limited functionality)
     */
    public RoomBookingFirebaseHelper() {
        this.db = FirebaseFirestore.getInstance();
        this.context = null;
    }

    /**
     * Constructor with context (full functionality with TableRoomManager integration)
     */
    public RoomBookingFirebaseHelper(Context context) {
        this.db = FirebaseFirestore.getInstance();
        this.context = context;
    }

    /**
     * Create a new booking
     * @param booking The booking to create
     * @param callback Callback with booking ID on success
     */
    public void createBooking(RoomBookingModel booking, final BookingCallback<String> callback) {
        // Validate booking data
        if (booking.getGuestName() == null || booking.getGuestPhone() == null ||
                booking.getRoomNumber() == null || booking.getCheckInDate() == null ||
                booking.getCheckOutDate() == null) {
            callback.onError(new IllegalArgumentException("Missing required booking information"));
            return;
        }

        // Set a timeout for the isRoomAvailableForDates operation
        final long startTime = System.currentTimeMillis();
        final long TIMEOUT_MS = 10000; // 10 seconds timeout

        // Check if room is already booked (overlapping dates)
        isRoomAvailableForDates(booking.getRoomNumber(), booking.getCheckInDate(), 
                booking.getCheckOutDate(), new BookingCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean isAvailable) {
                // Check for timeout
                if (System.currentTimeMillis() - startTime > TIMEOUT_MS) {
                    callback.onError(new Exception("Operation timed out during availability check"));
                    return;
                }

                if (!isAvailable) {
                    callback.onError(new IllegalStateException("Room is not available for the selected dates"));
                    return;
                }

                // Room is available, proceed with booking
                DocumentReference bookingRef = db.collection(BOOKINGS_COLLECTION).document(booking.getBookingId());
                
                // Save the booking with a timeout
                Task<Void> saveTask = bookingRef.set(booking.toMap());
                
                // Add success listener
                saveTask.addOnSuccessListener(aVoid -> {
                    // Check for timeout
                    if (System.currentTimeMillis() - startTime > TIMEOUT_MS) {
                        callback.onError(new Exception("Operation timed out during booking creation"));
                        return;
                    }

                    // Update room status in rooms collection
                    updateRoomStatus(booking.getRoomNumber(), true, new BookingCallback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            // Check for timeout
                            if (System.currentTimeMillis() - startTime > TIMEOUT_MS * 1.5) { // 15 seconds for complete flow
                                callback.onError(new Exception("Operation timed out during status update"));
                                return;
                            }

                            // Update local cache if context available
                            if (context != null) {
                                try {
                                    TableRoomManager manager = TableRoomManager.getInstance(context);
                                    manager.allocateTableOrRoom(booking.getRoomNumber(), false);
                                } catch (Exception e) {
                                    Log.e(TAG, "Error updating local cache: " + e.getMessage(), e);
                                    // Continue anyway since the booking is created in the database
                                }
                            }
                            callback.onSuccess(booking.getBookingId());
                        }

                        @Override
                        public void onError(Exception e) {
                            // Booking saved but room status update failed
                            Log.w(TAG, "Room status update failed, but booking was created", e);
                            callback.onSuccess(booking.getBookingId());
                        }
                    });
                });
                
                // Add failure listener
                saveTask.addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating booking: " + e.getMessage(), e);
                    callback.onError(e);
                });
            }

            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error checking room availability: " + e.getMessage(), e);
                callback.onError(e);
            }
        });
    }

    /**
     * Check if a room is available for specified dates
     * @param roomNumber Room number
     * @param checkIn Check-in date
     * @param checkOut Check-out date
     * @param callback Callback with availability result
     */
    public void isRoomAvailableForDates(String roomNumber, Timestamp checkIn, Timestamp checkOut,
                                        final BookingCallback<Boolean> callback) {
        if (roomNumber == null || checkIn == null || checkOut == null) {
            Log.e(TAG, "Room availability check failed: missing parameters");
            callback.onError(new IllegalArgumentException("Room number and dates are required"));
            return;
        }

        // First check if room exists and is valid
        if (!RoomModel.isValidRoomNumber(roomNumber)) {
            Log.e(TAG, "Room availability check failed: invalid room number " + roomNumber);
            callback.onError(new IllegalArgumentException("Invalid room number"));
            return;
        }

        Log.d(TAG, "Checking availability for room " + roomNumber + 
              " from " + checkIn.toDate() + " to " + checkOut.toDate());

        // First check if the room is generally available (not in maintenance, etc.)
        Task<DocumentSnapshot> roomCheckTask = db.collection(ROOMS_COLLECTION).document(roomNumber).get();
        
        roomCheckTask.addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                // Check room status
                String status = documentSnapshot.getString("status");
                if (status != null && !status.equals(RoomModel.STATUS_AVAILABLE)) {
                    Log.d(TAG, "Room " + roomNumber + " is not available (status: " + status + ")");
                    callback.onSuccess(false);
                    return;
                }
            } else {
                Log.e(TAG, "Room " + roomNumber + " does not exist in database");
                // Create the room if it doesn't exist
                if (RoomModel.isValidRoomNumber(roomNumber)) {
                    createRoomIfNotExists(roomNumber);
                }
            }

            // Check for overlapping bookings
            db.collection(BOOKINGS_COLLECTION)
                .whereEqualTo("roomNumber", roomNumber)
                .whereEqualTo("bookingStatus", RoomBookingModel.STATUS_CONFIRMED)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    boolean isAvailable = true;
                    
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        try {
                            RoomBookingModel existingBooking = RoomBookingModel.fromMap(doc.getData());
                            
                            // Check for date overlap
                            if (existingBooking.getCheckInDate() != null && existingBooking.getCheckOutDate() != null) {
                                if (!(checkOut.compareTo(existingBooking.getCheckInDate()) <= 0 || 
                                      checkIn.compareTo(existingBooking.getCheckOutDate()) >= 0)) {
                                    isAvailable = false;
                                    Log.d(TAG, "Room " + roomNumber + " has overlapping booking with ID " + 
                                          existingBooking.getBookingId());
                                    break;
                                }
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error processing booking data: " + e.getMessage(), e);
                        }
                    }
                    
                    Log.d(TAG, "Room " + roomNumber + " availability result: " + isAvailable);
                    callback.onSuccess(isAvailable);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error checking booking overlaps: " + e.getMessage(), e);
                    callback.onError(e);
                });
        });
        
        roomCheckTask.addOnFailureListener(e -> {
            Log.e(TAG, "Error checking room status: " + e.getMessage(), e);
            callback.onError(e);
        });
    }

    /**
     * Create a room if it doesn't exist in the database
     */
    private void createRoomIfNotExists(String roomNumber) {
        try {
            String roomType = RoomModel.getRoomTypeFromNumber(roomNumber);
            RoomModel roomModel = new RoomModel(roomNumber, roomType);
            db.collection(ROOMS_COLLECTION).document(roomNumber)
                .set(roomModel.toMap())
                .addOnSuccessListener(aVoid -> 
                    Log.d(TAG, "Room " + roomNumber + " created successfully"))
                .addOnFailureListener(e -> 
                    Log.e(TAG, "Failed to create room " + roomNumber + ": " + e.getMessage()));
        } catch (Exception e) {
            Log.e(TAG, "Error creating room " + roomNumber + ": " + e.getMessage(), e);
        }
    }

    /**
     * Get a specific booking by ID
     * @param bookingId Booking ID
     * @param callback Callback with booking data
     */
    public void getBookingById(String bookingId, final BookingCallback<RoomBookingModel> callback) {
        db.collection(BOOKINGS_COLLECTION).document(bookingId).get()
            .addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    callback.onSuccess(RoomBookingModel.fromMap(documentSnapshot.getData()));
                } else {
                    callback.onError(new Exception("Booking not found"));
                }
            })
            .addOnFailureListener(e -> callback.onError(e));
    }

    /**
     * Get all bookings
     * @param callback Callback with list of bookings
     */
    public void getAllBookings(final BookingCallback<List<RoomBookingModel>> callback) {
        db.collection(BOOKINGS_COLLECTION)
            .orderBy("bookingDate", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<RoomBookingModel> bookings = new ArrayList<>();
                for (DocumentSnapshot doc : queryDocumentSnapshots) {
                    bookings.add(RoomBookingModel.fromMap(doc.getData()));
                }
                callback.onSuccess(bookings);
            })
            .addOnFailureListener(e -> callback.onError(e));
    }

    /**
     * Get active bookings (confirmed or checked-in)
     * @param callback Callback with list of active bookings
     */
    public void getActiveBookings(final BookingCallback<List<RoomBookingModel>> callback) {
        db.collection(BOOKINGS_COLLECTION)
            .whereIn("bookingStatus", 
                    List.of(RoomBookingModel.STATUS_CONFIRMED, RoomBookingModel.STATUS_CHECKED_IN))
            .orderBy("checkInDate", Query.Direction.ASCENDING)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<RoomBookingModel> bookings = new ArrayList<>();
                for (DocumentSnapshot doc : queryDocumentSnapshots) {
                    bookings.add(RoomBookingModel.fromMap(doc.getData()));
                }
                callback.onSuccess(bookings);
            })
            .addOnFailureListener(e -> callback.onError(e));
    }

    /**
     * Get bookings for a specific room
     * @param roomNumber Room number
     * @param callback Callback with list of bookings for the room
     */
    public void getBookingsForRoom(String roomNumber, final BookingCallback<List<RoomBookingModel>> callback) {
        db.collection(BOOKINGS_COLLECTION)
            .whereEqualTo("roomNumber", roomNumber)
            .orderBy("checkInDate", Query.Direction.ASCENDING)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<RoomBookingModel> bookings = new ArrayList<>();
                for (DocumentSnapshot doc : queryDocumentSnapshots) {
                    bookings.add(RoomBookingModel.fromMap(doc.getData()));
                }
                callback.onSuccess(bookings);
            })
            .addOnFailureListener(e -> callback.onError(e));
    }

    /**
     * Update an existing booking
     * @param booking Updated booking data
     * @param callback Callback on success or failure
     */
    public void updateBooking(RoomBookingModel booking, final BookingCallback<Void> callback) {
        if (booking.getBookingId() == null) {
            callback.onError(new IllegalArgumentException("Booking ID is required for updates"));
            return;
        }

        db.collection(BOOKINGS_COLLECTION).document(booking.getBookingId())
            .set(booking.toMap(), SetOptions.merge())
            .addOnSuccessListener(aVoid -> callback.onSuccess(null))
            .addOnFailureListener(e -> callback.onError(e));
    }

    /**
     * Cancel a booking with improved performance
     * @param bookingId Booking ID to cancel
     * @param callback Callback on success or failure
     */
    public void cancelBooking(String bookingId, final BookingCallback<Void> callback) {
        if (bookingId == null || bookingId.isEmpty()) {
            Log.e(TAG, "Cancel booking failed: Missing booking ID");
            callback.onError(new IllegalArgumentException("Booking ID is required for cancellation"));
            return;
        }
        
        // Set a timeout for the operation
        final long startTime = System.currentTimeMillis();
        final long TIMEOUT_MS = 8000; // 8 seconds timeout
        
        // Create a flag to track if callback has been called
        final boolean[] callbackCalled = {false};
        
        // Create a timeout handler
        Handler timeoutHandler = new Handler();
        Runnable timeoutRunnable = () -> {
            if (!callbackCalled[0]) {
                Log.e(TAG, "Cancel booking operation timed out for booking " + bookingId);
                callbackCalled[0] = true;
                callback.onError(new Exception("Cancel booking operation timed out. Please try again."));
            }
        };
        
        // Schedule the timeout
        timeoutHandler.postDelayed(timeoutRunnable, TIMEOUT_MS);

        getBookingById(bookingId, new BookingCallback<RoomBookingModel>() {
            @Override
            public void onSuccess(RoomBookingModel booking) {
                // Check for timeout
                if (System.currentTimeMillis() - startTime > TIMEOUT_MS || callbackCalled[0]) {
                    return; // Already timed out
                }
                
                try {
                    // Update booking status
                    booking.setBookingStatus(RoomBookingModel.STATUS_CANCELLED);
                    
                    // Create a batch for better performance
                    WriteBatch batch = db.batch();
                    
                    // Update the booking document
                    DocumentReference bookingRef = db.collection(BOOKINGS_COLLECTION).document(bookingId);
                    batch.set(bookingRef, booking.toMap(), SetOptions.merge());
                    
                    // Update the room status in the same batch
                    DocumentReference roomRef = db.collection(ROOMS_COLLECTION).document(booking.getRoomNumber());
                    Map<String, Object> roomUpdate = new HashMap<>();
                    roomUpdate.put("status", RoomModel.STATUS_AVAILABLE);
                    roomUpdate.put("lastUpdated", Timestamp.now());
                    batch.set(roomRef, roomUpdate, SetOptions.merge());
                    
                    // Commit the batch operation
                    batch.commit()
                        .addOnSuccessListener(aVoid -> {
                            // Cancel timeout
                            timeoutHandler.removeCallbacks(timeoutRunnable);
                            
                            // Update local cache immediately for better UX
                            if (context != null) {
                                TableRoomManager manager = TableRoomManager.getInstance(context);
                                manager.releaseTableOrRoom(booking.getRoomNumber(), false);
                            }
                            
                            if (!callbackCalled[0]) {
                                callbackCalled[0] = true;
                                callback.onSuccess(null);
                            }
                        })
                        .addOnFailureListener(e -> {
                            // Cancel timeout
                            timeoutHandler.removeCallbacks(timeoutRunnable);
                            
                            Log.e(TAG, "Error during batch operation to cancel booking: " + e.getMessage(), e);
                            
                            if (!callbackCalled[0]) {
                                callbackCalled[0] = true;
                                callback.onError(e);
                            }
                        });
                } catch (Exception e) {
                    // Cancel timeout
                    timeoutHandler.removeCallbacks(timeoutRunnable);
                    
                    Log.e(TAG, "Error preparing cancellation: " + e.getMessage(), e);
                    
                    if (!callbackCalled[0]) {
                        callbackCalled[0] = true;
                        callback.onError(e);
                    }
                }
            }
            
            @Override
            public void onError(Exception e) {
                // Cancel timeout
                timeoutHandler.removeCallbacks(timeoutRunnable);
                
                Log.e(TAG, "Error retrieving booking for cancellation: " + e.getMessage(), e);
                
                if (!callbackCalled[0]) {
                    callbackCalled[0] = true;
                    callback.onError(e);
                }
            }
        });
    }

    /**
     * Check-in a guest for their booking with timeout handling
     * @param bookingId Booking ID
     * @param callback Callback on success or failure
     */
    public void checkIn(String bookingId, final BookingCallback<Void> callback) {
        if (bookingId == null || bookingId.isEmpty()) {
            Log.e(TAG, "Check-in failed: Missing booking ID");
            callback.onError(new IllegalArgumentException("Booking ID is required for check-in"));
            return;
        }
        
        // Set a timeout for the operation
        final long startTime = System.currentTimeMillis();
        final long TIMEOUT_MS = 15000; // Increased from 8 to 15 seconds
        
        // Create a flag to track if callback has been called
        final boolean[] callbackCalled = {false};
        
        // Create a timeout handler
        Handler timeoutHandler = new Handler(Looper.getMainLooper());
        Runnable timeoutRunnable = () -> {
            if (!callbackCalled[0]) {
                Log.e(TAG, "Check-in operation timed out for booking " + bookingId);
                callbackCalled[0] = true;
                callback.onError(new TimeoutException("Check-in operation timed out. Please try again."));
            }
        };
        
        // Schedule the timeout
        timeoutHandler.postDelayed(timeoutRunnable, TIMEOUT_MS);
        
        // First check the local cache for this booking
        if (context != null) {
            // Try to get booking from cache - implementation would be needed
            // This is just a placeholder for now
        }
        
        // Perform the check-in operation
        getBookingById(bookingId, new BookingCallback<RoomBookingModel>() {
            @Override
            public void onSuccess(RoomBookingModel booking) {
                // Check for timeout
                if (System.currentTimeMillis() - startTime > TIMEOUT_MS || callbackCalled[0]) {
                    return; // Already timed out
                }
                
                try {
                    // Update booking status
                    booking.setBookingStatus(RoomBookingModel.STATUS_CHECKED_IN);
                    
                    // Update check-in time if needed
                    if (booking.getCheckInDate() == null) {
                        booking.setCheckInDate(Timestamp.now());
                        booking.calculateNightsAndAmount(); // Recalculate
                    }
                    
                    // Update room status in a separate background task with booking ID
                    Map<String, Object> roomUpdates = new HashMap<>();
                    roomUpdates.put("status", RoomModel.STATUS_OCCUPIED);
                    roomUpdates.put("occupied", true);
                    roomUpdates.put("currentBookingId", booking.getBookingId());
                    roomUpdates.put("lastUpdated", Timestamp.now());
                    roomUpdates.put("checkedInTimestamp", Timestamp.now());
                    roomUpdates.put("guestName", booking.getGuestName());
                    
                    // Update room document directly in the same batch
                    DocumentReference roomRef = db.collection(ROOMS_COLLECTION).document(booking.getRoomNumber());
                    
                    // Save changes using a batched write to improve performance
                    WriteBatch batch = db.batch();
                    DocumentReference bookingRef = db.collection(BOOKINGS_COLLECTION).document(bookingId);
                    batch.set(bookingRef, booking.toMap(), SetOptions.merge());
                    batch.set(roomRef, roomUpdates, SetOptions.merge());
                    
                    batch.commit()
                        .addOnSuccessListener(aVoid -> {
                            // Cancel timeout
                            timeoutHandler.removeCallbacks(timeoutRunnable);
                            
                            // Update local cache if context available
                            if (context != null) {
                                try {
                                    TableRoomManager manager = TableRoomManager.getInstance(context);
                                    manager.allocateTableOrRoom(booking.getRoomNumber(), false);
                                } catch (Exception e) {
                                    Log.w(TAG, "Error updating local cache, but checkin succeeded", e);
                                }
                            }
                            
                            if (!callbackCalled[0]) {
                                callbackCalled[0] = true;
                                callback.onSuccess(null);
                            }
                        })
                        .addOnFailureListener(e -> {
                            // Cancel timeout
                            timeoutHandler.removeCallbacks(timeoutRunnable);
                            
                            Log.e(TAG, "Error during check-in operation: " + e.getMessage(), e);
                            
                            if (!callbackCalled[0]) {
                                callbackCalled[0] = true;
                                callback.onError(e);
                            }
                        });
                } catch (Exception e) {
                    // Cancel timeout
                    timeoutHandler.removeCallbacks(timeoutRunnable);
                    
                    Log.e(TAG, "Error during check-in data preparation: " + e.getMessage(), e);
                    
                    if (!callbackCalled[0]) {
                        callbackCalled[0] = true;
                        callback.onError(e);
                    }
                }
            }
            
            @Override
            public void onError(Exception e) {
                // Cancel timeout
                timeoutHandler.removeCallbacks(timeoutRunnable);
                
                Log.e(TAG, "Error retrieving booking for check-in: " + e.getMessage(), e);
                
                if (!callbackCalled[0]) {
                    callbackCalled[0] = true;
                    callback.onError(e);
                }
            }
        });
    }

    /**
     * Update room status in background without waiting for completion
     * @param roomNumber Room number to update
     * @param isOccupied Whether room is occupied
     */
    private void updateRoomStatusAsync(String roomNumber, boolean isOccupied) {
        try {
            // Use RoomsRealtimeDBHelper instead of direct Firestore operations
            RoomsRealtimeDBHelper roomsHelper = new RoomsRealtimeDBHelper(context);
            
            Log.d(TAG, "Updating room " + roomNumber + " status asynchronously to " + 
                (isOccupied ? "OCCUPIED" : "AVAILABLE"));
            
            roomsHelper.updateRoomStatus(roomNumber, isOccupied, new RoomsRealtimeDBHelper.RoomsCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    Log.d(TAG, "Room " + roomNumber + " status updated to " + 
                        (isOccupied ? "occupied" : "available"));
                    
                    // For critical availability updates, double-check after a delay
                    if (!isOccupied) {
                        new Handler().postDelayed(() -> {
                            verifyRoomAvailability(roomNumber);
                        }, 1500);
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    Log.e(TAG, "Failed to update room " + roomNumber + " status: " + e.getMessage(), e);
                    
                    // Retry once after error for critical availability updates
                    if (!isOccupied) {
                        new Handler().postDelayed(() -> {
                            Log.d(TAG, "Retrying room status update for " + roomNumber);
                            roomsHelper.updateRoomStatus(roomNumber, isOccupied, null); // Silent retry
                        }, 1000);
                    }
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error in updateRoomStatusAsync: " + e.getMessage(), e);
        }
    }
    
    /**
     * Verify that a room has been properly set to available
     */
    private void verifyRoomAvailability(String roomNumber) {
        // Use RoomsRealtimeDBHelper instead of direct Firestore operations
        RoomsRealtimeDBHelper roomsHelper = new RoomsRealtimeDBHelper(context);
        
        roomsHelper.checkRoomAvailability(roomNumber, new RoomsRealtimeDBHelper.RoomsCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean isAvailable) {
                if (!isAvailable) {
                    Log.w(TAG, "Room " + roomNumber + " still not properly available, forcing update.");
                    
                    // Force update to available
                    roomsHelper.updateRoomStatus(roomNumber, false, new RoomsRealtimeDBHelper.RoomsCallback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            Log.d(TAG, "Room " + roomNumber + " status forcibly corrected to available");
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            Log.e(TAG, "Failed to force correct room status: " + e.getMessage(), e);
                        }
                    });
                } else {
                    Log.d(TAG, "Verified room " + roomNumber + " is properly available");
                }
            }
            
            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error verifying room availability: " + e.getMessage(), e);
            }
        });
    }

    /**
     * Generate bill for a room booking
     * @param booking the booking to generate bill for
     * @param listener callback with generated bill ID
     */
    public void generateBill(RoomBookingModel booking, OnBillGeneratedListener listener) {
        try {
            Log.d(TAG, "Starting bill generation for booking: " + (booking != null ? booking.getBookingId() : "null"));
            
            // Validate booking
            if (booking == null || booking.getBookingId() == null || booking.getBookingId().isEmpty()) {
                Log.e(TAG, "Invalid booking data for bill generation");
                if (listener != null) {
                    listener.onError(new IllegalArgumentException("Invalid booking data"));
                }
                return;
            }
            
            // Create bill model
            BillModel bill = new BillModel();
            
            // Set bill ID
            String billId = UUID.randomUUID().toString();
            bill.setBillId(billId);
            Log.d(TAG, "Created new bill with ID: " + billId + " for booking: " + booking.getBookingId());
            
            // Set booking details
            bill.setRoomBill(true); // This is a room bill
            bill.setBookingId(booking.getBookingId());
            bill.setGuestName(booking.getGuestName());
            bill.setRoomNumber(booking.getRoomNumber());
            bill.setRoomType(booking.getRoomType());
            
            // Calculate days stayed
            long checkInTime = booking.getCheckInDate().toDate().getTime();
            long checkOutTime = booking.getCheckOutDate().toDate().getTime();
            long daysDiff = (checkOutTime - checkInTime) / (1000 * 60 * 60 * 24);
            int daysStayed = (int) Math.max(1, daysDiff); // Minimum 1 day
            bill.setDaysStayed(daysStayed);
            
            // Set financial details
            double roomRate = booking.getRoomRate();
            double subtotal = roomRate * daysStayed;
            bill.setSubtotal(subtotal);
            
            // Apply GST (12% - 6% CGST and 6% SGST as per requirements)
            bill.setCgstRate(6.0);
            bill.setSgstRate(6.0);
            bill.setCgstAmount(subtotal * 0.06);
            bill.setSgstAmount(subtotal * 0.06);
            bill.setTaxAmount(bill.getCgstAmount() + bill.getSgstAmount());
            
            // Calculate total
            bill.setTotalAmount(subtotal + bill.getTaxAmount());
            
            // Log financial details for verification
            Log.d(TAG, "Bill financial details - Room rate: " + roomRate + 
                  ", Days: " + daysStayed + 
                  ", Subtotal: " + subtotal + 
                  ", Tax: " + bill.getTaxAmount() + 
                  ", Total: " + bill.getTotalAmount());
            
            // Set timestamps
            bill.setBillTime(Timestamp.now());
            
            // Set payment status (will be updated during checkout)
            bill.setPaymentStatus("PENDING");
            
            // Set business details
            bill.setBusinessName("HOTEL MANAGEMENT");
            bill.setBusinessAddress("123 Main Street, City, India");
            bill.setBusinessGSTIN("22AAAAA0000A1Z5");
            bill.setBusinessPhone("+91-234-567-8901");
            bill.setBusinessEmail("info@hotelmanagement.com");
            
            // Additional verification to ensure room rate is properly set
            if (roomRate <= 0) {
                Log.w(TAG, "Room rate is zero or negative. Using fallback rate");
                // Use a fallback rate based on room type
                double fallbackRate = 1000.0; // Default fallback
                
                String roomType = booking.getRoomType();
                if (roomType != null) {
                    switch (roomType) {
                        case "STANDARD":
                            fallbackRate = 1000.0;
                            break;
                        case "DELUXE":
                            fallbackRate = 2000.0;
                            break;
                        case "SUITE":
                            fallbackRate = 3500.0;
                            break;
                        case "EXECUTIVE":
                            fallbackRate = 5000.0;
                            break;
                    }
                }
                
                // Recalculate everything with the fallback rate
                subtotal = fallbackRate * daysStayed;
                double cgstAmount = subtotal * 0.06;
                double sgstAmount = subtotal * 0.06;
                double taxAmount = cgstAmount + sgstAmount;
                double totalAmount = subtotal + taxAmount;
                
                bill.setSubtotal(subtotal);
                bill.setCgstAmount(cgstAmount);
                bill.setSgstAmount(sgstAmount);
                bill.setTaxAmount(taxAmount);
                bill.setTotalAmount(totalAmount);
                
                Log.d(TAG, "Fallback bill calculation - Rate: " + fallbackRate + 
                      ", Days: " + daysStayed + 
                      ", Subtotal: " + subtotal + 
                      ", Tax: " + taxAmount + 
                      ", Total: " + totalAmount);
            }
            
            // Verify bill data is complete
            if (bill.getTotalAmount() <= 0) {
                Log.w(TAG, "Bill total amount is zero or negative. Recalculating...");
                // Recalculate as a safety measure
                double recalculatedTotal = subtotal + (subtotal * 0.12); // 12% tax
                bill.setTotalAmount(recalculatedTotal);
                Log.d(TAG, "Recalculated total: " + recalculatedTotal);
            }
            
            // Save bill to Firestore
            Log.d(TAG, "Saving bill to Firestore. Bill ID: " + billId);
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            
            // Create a map from the bill model to ensure all fields are properly set
            Map<String, Object> billData = new HashMap<>();
            billData.put("billId", bill.getBillId());
            billData.put("bookingId", bill.getBookingId());
            billData.put("roomNumber", bill.getRoomNumber());
            billData.put("roomType", bill.getRoomType());
            billData.put("guestName", bill.getGuestName());
            billData.put("daysStayed", bill.getDaysStayed());
            billData.put("subtotal", bill.getSubtotal());
            billData.put("cgstRate", bill.getCgstRate());
            billData.put("sgstRate", bill.getSgstRate());
            billData.put("cgstAmount", bill.getCgstAmount());
            billData.put("sgstAmount", bill.getSgstAmount());
            billData.put("taxAmount", bill.getTaxAmount());
            billData.put("totalAmount", bill.getTotalAmount());
            billData.put("paymentStatus", bill.getPaymentStatus());
            billData.put("billTime", bill.getBillTime());
            billData.put("isRoomBill", true);
            billData.put("businessName", bill.getBusinessName());
            billData.put("businessAddress", bill.getBusinessAddress());
            billData.put("businessGSTIN", bill.getBusinessGSTIN());
            billData.put("businessPhone", bill.getBusinessPhone());
            billData.put("businessEmail", bill.getBusinessEmail());
            
            db.collection("bills").document(billId)
                .set(billData)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Bill created successfully with ID: " + billId);
                    if (listener != null) {
                        listener.onBillGenerated(billId);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating bill: " + e.getMessage(), e);
                    if (listener != null) {
                        listener.onError(e);
                    }
                });
        } catch (Exception e) {
            Log.e(TAG, "Error generating bill: " + e.getMessage(), e);
            if (listener != null) {
                listener.onError(e);
            }
        }
    }

    /**
     * Process checkout for a booking
     * @param bookingId ID of the booking to check out
     * @param paymentMethod Method of payment (e.g., "CASH", "CARD", "ONLINE")
     * @param callback Callback for the operation
     */
    public void checkOut(String bookingId, String paymentMethod, final BookingCallback<String> callback) {
        if (bookingId == null || bookingId.isEmpty()) {
            if (callback != null) {
                callback.onError(new IllegalArgumentException("Booking ID cannot be empty"));
            }
            return;
        }
        
        // Set a timeout for the operation
        final Handler timeoutHandler = new Handler(Looper.getMainLooper());
        final boolean[] callbackCalled = {false};
        
        final Runnable timeoutRunnable = () -> {
            if (!callbackCalled[0]) {
                callbackCalled[0] = true;
                Log.e(TAG, "Checkout operation timed out for booking: " + bookingId);
                if (callback != null) {
                    callback.onError(new TimeoutException("Checkout operation timed out"));
                }
            }
        };
        
        // Set 60 second timeout (increased from 35 seconds for better reliability)
        timeoutHandler.postDelayed(timeoutRunnable, 60000);
        
        // Log the start of the checkout process for debugging
        Log.d(TAG, "Starting checkout process for booking: " + bookingId + " with payment method: " + paymentMethod);
        
        // Get the booking details first
        Log.d(TAG, "Getting booking details for checkout: " + bookingId);
        getBookingById(bookingId, new BookingCallback<RoomBookingModel>() {
            @Override
            public void onSuccess(RoomBookingModel booking) {
                if (callbackCalled[0]) return;
                
                if (booking == null) {
                    timeoutHandler.removeCallbacks(timeoutRunnable);
                    callbackCalled[0] = true;
                    Log.e(TAG, "Booking not found for checkout: " + bookingId);
                    if (callback != null) {
                        callback.onError(new IllegalArgumentException("Booking not found"));
                    }
                    return;
                }
                
                Log.d(TAG, "Booking details retrieved for checkout. Room: " + booking.getRoomNumber());
                
                // Generate a bill first
                Log.d(TAG, "Starting bill generation for checkout. Booking ID: " + bookingId);
                generateBill(booking, new OnBillGeneratedListener() {
                    @Override
                    public void onBillGenerated(String billId) {
                        Log.d(TAG, "Bill generated successfully with ID: " + billId);
                        try {
                            // Now that we have the bill, update the bill with payment details
                            Log.d(TAG, "Updating bill with payment details. Bill ID: " + billId);
                            FirebaseFirestore db = FirebaseFirestore.getInstance();
                            DocumentReference billRef = db.collection("bills").document(billId);
                            
                            // Update payment details
                            Map<String, Object> paymentUpdates = new HashMap<>();
                            paymentUpdates.put("paymentMethod", paymentMethod);
                            paymentUpdates.put("paymentStatus", "COMPLETED");
                            paymentUpdates.put("paymentTime", Timestamp.now());
                            
                            billRef.update(paymentUpdates)
                                .addOnSuccessListener(aVoid -> {
                                    Log.d(TAG, "Bill payment details updated successfully. Proceeding with checkout updates.");
                                    // Now update the booking and room status
                                    performCheckoutUpdates(booking, billId, timeoutHandler, timeoutRunnable, callbackCalled, callback);
                                })
                                .addOnFailureListener(e -> {
                                    timeoutHandler.removeCallbacks(timeoutRunnable);
                                    callbackCalled[0] = true;
                                    Log.e(TAG, "Error updating bill payment details", e);
                                    if (callback != null) {
                                        callback.onError(e);
                                    }
                                });
                        } catch (Exception e) {
                            timeoutHandler.removeCallbacks(timeoutRunnable);
                            callbackCalled[0] = true;
                            Log.e(TAG, "Error in checkout process after bill generation", e);
                            if (callback != null) {
                                callback.onError(e);
                            }
                        }
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        timeoutHandler.removeCallbacks(timeoutRunnable);
                        callbackCalled[0] = true;
                        Log.e(TAG, "Error generating bill for checkout: " + e.getMessage(), e);
                        if (callback != null) {
                            callback.onError(e);
                        }
                    }
                });
            }
            
            @Override
            public void onError(Exception e) {
                if (!callbackCalled[0]) {
                    timeoutHandler.removeCallbacks(timeoutRunnable);
                    callbackCalled[0] = true;
                    Log.e(TAG, "Error fetching booking for checkout: " + bookingId, e);
                    if (callback != null) {
                        callback.onError(e);
                    }
                }
            }
        });
    }

    /**
     * Perform the actual checkout updates in Firestore
     */
    private void performCheckoutUpdates(RoomBookingModel booking, String billId, Handler timeoutHandler, 
                                       Runnable timeoutRunnable, boolean[] callbackCalled, 
                                       BookingCallback<String> callback) {
        try {
            Log.d(TAG, "Starting checkout database updates for booking: " + booking.getBookingId());
            
            // Create a batch to update both booking and room status
            WriteBatch batch = db.batch();
            
            // Update booking status
            DocumentReference bookingRef = db.collection(BOOKINGS_COLLECTION).document(booking.getBookingId());
            batch.update(bookingRef, 
                    "status", RoomBookingModel.STATUS_CHECKED_OUT, 
                    "billId", billId,
                    "paymentStatus", RoomBookingModel.PAYMENT_COMPLETED,
                    "checkoutTimestamp", Timestamp.now());
            Log.d(TAG, "Added booking status update to batch. Status: CHECKED_OUT, Payment: COMPLETED, Bill ID: " + billId);
            
            // Update room status to available - with additional flags for reliability
            DocumentReference roomRef = db.collection(ROOMS_COLLECTION).document(booking.getRoomNumber());
            Map<String, Object> roomUpdates = new HashMap<>();
            roomUpdates.put("status", RoomModel.STATUS_AVAILABLE);
            roomUpdates.put("occupied", false);
            roomUpdates.put("currentBookingId", "");
            roomUpdates.put("lastUpdated", Timestamp.now());
            roomUpdates.put("checkedOutTimestamp", Timestamp.now());
            roomUpdates.put("lastBillId", billId);
            batch.set(roomRef, roomUpdates, SetOptions.merge());
            
            Log.d(TAG, "Added room status update to batch. Room: " + booking.getRoomNumber() + ", Status: AVAILABLE");
            
            // Commit the batch
            Log.d(TAG, "Committing batch updates to Firestore...");
            batch.commit()
                .addOnSuccessListener(aVoid -> {
                    timeoutHandler.removeCallbacks(timeoutRunnable);
                    if (!callbackCalled[0]) {
                        callbackCalled[0] = true;
                        Log.d(TAG, "Checkout successful for booking: " + booking.getBookingId() + ". Room is now available.");
                        
                        // Double-check room status update in a separate operation for reliability
                        ensureRoomStatusUpdateAfterCheckout(booking.getRoomNumber());
                        
                        // Also update in TableRoomManager if context is available
                        if (context != null) {
                            try {
                                TableRoomManager manager = TableRoomManager.getInstance(context);
                                manager.releaseTableOrRoom(booking.getRoomNumber(), false);
                                Log.d(TAG, "Room released in TableRoomManager: " + booking.getRoomNumber());
                            } catch (Exception e) {
                                Log.w(TAG, "Failed to update TableRoomManager, but checkout completed: " + e.getMessage());
                                // Continue anyway since the main database update succeeded
                            }
                        }
                        
                        if (callback != null) {
                            callback.onSuccess(billId);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    timeoutHandler.removeCallbacks(timeoutRunnable);
                    if (!callbackCalled[0]) {
                        callbackCalled[0] = true;
                        Log.e(TAG, "Error during checkout batch update: " + e.getMessage(), e);
                        
                        // Even if batch fails, try to update room status directly as a fallback
                        updateRoomStatusAsync(booking.getRoomNumber(), false);
                        
                        if (callback != null) {
                            callback.onError(e);
                        }
                    }
                });
        } catch (Exception e) {
            timeoutHandler.removeCallbacks(timeoutRunnable);
            if (!callbackCalled[0]) {
                callbackCalled[0] = true;
                Log.e(TAG, "Exception during checkout process: " + e.getMessage(), e);
                
                // Even on exception, try to update room status
                updateRoomStatusAsync(booking.getRoomNumber(), false);
                
                if (callback != null) {
                    callback.onError(e);
                }
            }
        }
    }
    
    /**
     * Additional safety check to ensure room status is updated to available after checkout
     */
    private void ensureRoomStatusUpdateAfterCheckout(String roomNumber) {
        // Add a short delay to allow batch to complete
        new Handler().postDelayed(() -> {
            // Get current room status
            db.collection(ROOMS_COLLECTION).document(roomNumber)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String status = documentSnapshot.getString("status");
                        
                        // If still not available, force update
                        if (!RoomModel.STATUS_AVAILABLE.equals(status)) {
                            Log.w(TAG, "Room " + roomNumber + " still not available after checkout, forcing update");
                            updateRoomStatusAsync(roomNumber, false);
                        } else {
                            Log.d(TAG, "Room " + roomNumber + " confirmed available after checkout");
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error checking room status after checkout: " + e.getMessage());
                    // Force an update regardless of error
                    updateRoomStatusAsync(roomNumber, false);
                });
        }, 1000); // 1 second delay
    }

    /**
     * Release a room after checkout or cancellation
     * @param roomNumber Room number to release
     * @param callback Callback on success or failure
     */
    private void releaseRoom(String roomNumber, final BookingCallback<Void> callback) {
        // Update room status in Firebase
        updateRoomStatus(roomNumber, false, new BookingCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                // Also update in TableRoomManager if context is available
                if (context != null) {
                    TableRoomManager manager = TableRoomManager.getInstance(context);
                    manager.forceReleaseTableOrRoom(roomNumber, false);
                    Log.d(TAG, "Room " + roomNumber + " force released via TableRoomManager");
                }
                callback.onSuccess(null);
            }

            @Override
            public void onError(Exception e) {
                // Still try to update TableRoomManager even if Firebase update failed
                if (context != null) {
                    try {
                        TableRoomManager manager = TableRoomManager.getInstance(context);
                        manager.forceReleaseTableOrRoom(roomNumber, false);
                        Log.d(TAG, "Room " + roomNumber + " force released via TableRoomManager despite Firebase error");
                    } catch (Exception ex) {
                        Log.e(TAG, "Error releasing room in TableRoomManager: " + ex.getMessage());
                    }
                }
                callback.onError(e);
            }
        });
    }

    /**
     * Initialize hotel rooms in Firestore
     * @param callback Callback on success or failure
     */
    public void initializeHotelRooms(final BookingCallback<Void> callback) {
        WriteBatch batch = db.batch();
        
        // Create standard rooms (101-110)
        for (int i = 101; i <= 110; i++) {
            RoomModel room = new RoomModel(String.valueOf(i), RoomModel.TYPE_STANDARD);
            DocumentReference roomRef = db.collection(ROOMS_COLLECTION).document(String.valueOf(i));
            batch.set(roomRef, room.toMap(), SetOptions.merge());
        }
        
        // Create deluxe rooms (201-205)
        for (int i = 201; i <= 205; i++) {
            RoomModel room = new RoomModel(String.valueOf(i), RoomModel.TYPE_DELUXE);
            DocumentReference roomRef = db.collection(ROOMS_COLLECTION).document(String.valueOf(i));
            batch.set(roomRef, room.toMap(), SetOptions.merge());
        }
        
        // Create suite rooms (301-305)
        for (int i = 301; i <= 305; i++) {
            RoomModel room = new RoomModel(String.valueOf(i), RoomModel.TYPE_SUITE);
            DocumentReference roomRef = db.collection(ROOMS_COLLECTION).document(String.valueOf(i));
            batch.set(roomRef, room.toMap(), SetOptions.merge());
        }
        
        // Commit the batch
        batch.commit()
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "Successfully initialized hotel rooms");
                callback.onSuccess(null);
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error initializing hotel rooms", e);
                callback.onError(e);
            });
    }

    /**
     * Get all available rooms of a specific type
     * @param roomType Room type to filter by (or null for all types)
     * @param callback Callback with list of available rooms
     */
    public void getAvailableRooms(String roomType, final BookingCallback<List<RoomModel>> callback) {
        db.collection(ROOMS_COLLECTION)
            .whereEqualTo("status", RoomModel.STATUS_AVAILABLE)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<RoomModel> rooms = new ArrayList<>();
                for (DocumentSnapshot doc : queryDocumentSnapshots) {
                    RoomModel room = RoomModel.fromMap(doc.getData());
                    if (roomType == null || roomType.equals(room.getRoomType())) {
                        rooms.add(room);
                    }
                }
                callback.onSuccess(rooms);
            })
            .addOnFailureListener(e -> callback.onError(e));
    }

    /**
     * Get all rooms
     * @param callback Callback with list of all rooms
     */
    public void getAllRooms(final BookingCallback<List<RoomModel>> callback) {
        db.collection(ROOMS_COLLECTION)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<RoomModel> rooms = new ArrayList<>();
                for (DocumentSnapshot doc : queryDocumentSnapshots) {
                    rooms.add(RoomModel.fromMap(doc.getData()));
                }
                callback.onSuccess(rooms);
            })
            .addOnFailureListener(e -> callback.onError(e));
    }

    /**
     * Update just the booking status in Firebase
     * 
     * @param bookingId Booking ID to update
     * @param newStatus New status to set
     * @param callback Optional callback (can be null)
     */
    public void updateBookingStatus(String bookingId, String newStatus, final BookingCallback<Void> callback) {
        if (bookingId == null || newStatus == null) {
            if (callback != null) {
                callback.onError(new IllegalArgumentException("Booking ID and new status are required"));
            }
            return;
        }
        
        DocumentReference bookingRef = db.collection(BOOKINGS_COLLECTION).document(bookingId);
        Map<String, Object> updates = new HashMap<>();
        updates.put("bookingStatus", newStatus);
        updates.put("lastUpdated", Timestamp.now());
        
        Log.d(TAG, "Updating booking " + bookingId + " status to " + newStatus);
        
        bookingRef.update(updates)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "Booking status updated successfully: " + bookingId + " to " + newStatus);
                if (callback != null) {
                    callback.onSuccess(null);
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error updating booking status: " + e.getMessage(), e);
                if (callback != null) {
                    callback.onError(e);
                }
            });
    }

    /**
     * Update the payment status of a booking in Firebase
     * 
     * @param bookingId Booking ID to update
     * @param paymentStatus New payment status to set
     * @param callback Optional callback (can be null)
     */
    public void updatePaymentStatus(String bookingId, String paymentStatus, final BookingCallback<Void> callback) {
        if (bookingId == null || paymentStatus == null) {
            if (callback != null) {
                callback.onError(new IllegalArgumentException("Booking ID and payment status are required"));
            }
            return;
        }
        
        DocumentReference bookingRef = db.collection(BOOKINGS_COLLECTION).document(bookingId);
        Map<String, Object> updates = new HashMap<>();
        updates.put("paymentStatus", paymentStatus);
        updates.put("lastUpdated", Timestamp.now());
        
        // If payment is completed, also set booking status to checked out
        if (RoomBookingModel.PAYMENT_COMPLETED.equals(paymentStatus)) {
            updates.put("bookingStatus", RoomBookingModel.STATUS_CHECKED_OUT);
        }
        
        Log.d(TAG, "Updating booking " + bookingId + " payment status to " + paymentStatus);
        
        bookingRef.update(updates)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "Payment status updated successfully: " + bookingId + " to " + paymentStatus);
                
                // If payment is completed, ensure room is available
                if (RoomBookingModel.PAYMENT_COMPLETED.equals(paymentStatus)) {
                    // Get the booking to update room status
                    getBookingById(bookingId, new BookingCallback<RoomBookingModel>() {
                        @Override
                        public void onSuccess(RoomBookingModel booking) {
                            // Make room available
                            updateRoomStatusAsync(booking.getRoomNumber(), false);
                            if (callback != null) {
                                callback.onSuccess(null);
                            }
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            Log.e(TAG, "Error getting booking for room status update: " + e.getMessage());
                            if (callback != null) {
                                callback.onSuccess(null); // Still consider payment status update a success
                            }
                        }
                    });
                } else if (callback != null) {
                    callback.onSuccess(null);
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error updating payment status: " + e.getMessage(), e);
                if (callback != null) {
                    callback.onError(e);
                }
            });
    }

    /**
     * Update a room's status in Firestore to ensure it's properly available or occupied
     * @param roomNumber Room number to update
     * @param isOccupied Whether the room is occupied
     * @param callback Callback on success or failure
     */
    private void updateRoomStatus(String roomNumber, boolean isOccupied, final BookingCallback<Void> callback) {
        Log.d(TAG, "Updating room " + roomNumber + " status to " + (isOccupied ? "OCCUPIED" : "AVAILABLE"));
        
        // Use RoomsRealtimeDBHelper instead of direct Firestore operations
        RoomsRealtimeDBHelper roomsHelper = new RoomsRealtimeDBHelper(context);
        roomsHelper.updateRoomStatus(roomNumber, isOccupied, new RoomsRealtimeDBHelper.RoomsCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                Log.d(TAG, "Room " + roomNumber + " successfully updated to " + 
                      (isOccupied ? "OCCUPIED" : "AVAILABLE"));
                
                if (callback != null) {
                    callback.onSuccess(null);
                }
            }
            
            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error updating room " + roomNumber + " status: " + e.getMessage(), e);
                if (callback != null) {
                    callback.onError(e);
                }
            }
        });
    }
} 