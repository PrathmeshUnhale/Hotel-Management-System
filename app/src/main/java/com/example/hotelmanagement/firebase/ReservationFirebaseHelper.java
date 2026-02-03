package com.example.hotelmanagement.firebase;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.example.hotelmanagement.Reservation;
import com.example.hotelmanagement.Room;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Helper class for managing reservations in Firebase Realtime Database
 */
public class ReservationFirebaseHelper {
    private static final String TAG = "ReservationFirebaseHelper";
    private final DatabaseReference databaseRef;
    private final Context context;

    /**
     * Constructor with context
     */
    public ReservationFirebaseHelper(Context context) {
        this.context = context;
        this.databaseRef = FirebaseDatabase.getInstance().getReference();
    }

    /**
     * Constructor without context
     */
    public ReservationFirebaseHelper() {
        this.context = null;
        this.databaseRef = FirebaseDatabase.getInstance().getReference();
    }

    /**
     * Add a new reservation to Firebase
     * @param reservation The reservation to add
     * @param callback Callback for success/failure
     */
    public void addReservation(Reservation reservation, ReservationCallback callback) {
        try {
            DatabaseReference reservationsRef = databaseRef.child("reservations");
            
            // Generate a new key if the reservation ID is null
            String reservationId = reservation.getId() > 0 ? 
                    String.valueOf(reservation.getId()) : 
                    reservationsRef.push().getKey();
            
            // Convert reservation to a map
            Map<String, Object> reservationMap = convertReservationToMap(reservation);
            
            // Save to Firebase
            reservationsRef.child(reservationId).setValue(reservationMap)
                    .addOnSuccessListener(aVoid -> {
                        Log.d(TAG, "Reservation added successfully: " + reservationId);
                        updateRoomStatus(reservation.getRoomNumber(), "OCCUPIED");
                        callback.onSuccess(reservationId);
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error adding reservation: " + e.getMessage());
                        callback.onError(e);
                    });
        } catch (Exception e) {
            Log.e(TAG, "Error in addReservation: " + e.getMessage());
            callback.onError(e);
        }
    }

    /**
     * Update room status in Firebase
     * @param roomNumber Room number to update
     * @param status New status (e.g., "AVAILABLE", "OCCUPIED")
     */
    private void updateRoomStatus(int roomNumber, String status) {
        try {
            DatabaseReference roomRef = databaseRef.child("rooms").child(String.valueOf(roomNumber));
            Map<String, Object> updates = new HashMap<>();
            updates.put("status", status);
            roomRef.updateChildren(updates)
                    .addOnSuccessListener(aVoid -> 
                        Log.d(TAG, "Room status updated: " + roomNumber + " to " + status))
                    .addOnFailureListener(e -> 
                        Log.e(TAG, "Error updating room status: " + e.getMessage()));
        } catch (Exception e) {
            Log.e(TAG, "Error in updateRoomStatus: " + e.getMessage());
        }
    }

    /**
     * Get all reservations from Firebase
     * @param callback Callback for success/failure
     */
    public void getAllReservations(ReservationsListCallback callback) {
        DatabaseReference reservationsRef = databaseRef.child("reservations");
        reservationsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<Reservation> reservations = new ArrayList<>();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    try {
                        Reservation reservation = snapshotToReservation(snapshot);
                        if (reservation != null) {
                            reservations.add(reservation);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing reservation: " + e.getMessage());
                    }
                }
                
                callback.onSuccess(reservations);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Error getting reservations: " + databaseError.getMessage());
                callback.onError(new Exception(databaseError.getMessage()));
            }
        });
    }

    /**
     * Get active reservations
     * @param callback Callback for success/failure
     */
    public void getActiveReservations(ReservationsListCallback callback) {
        getAllReservations(new ReservationsListCallback() {
            @Override
            public void onSuccess(List<Reservation> reservations) {
                List<Reservation> activeReservations = new ArrayList<>();
                for (Reservation reservation : reservations) {
                    if (Reservation.STATUS_CONFIRMED.equals(reservation.getStatus()) || 
                        Reservation.STATUS_CHECKED_IN.equals(reservation.getStatus())) {
                        activeReservations.add(reservation);
                    }
                }
                callback.onSuccess(activeReservations);
            }

            @Override
            public void onError(Exception e) {
                callback.onError(e);
            }
        });
    }

    /**
     * Update reservation status
     * @param reservationId ID of the reservation to update
     * @param status New status
     * @param callback Callback for success/failure
     */
    public void updateReservationStatus(String reservationId, String status, ReservationCallback callback) {
        DatabaseReference reservationRef = databaseRef.child("reservations").child(reservationId);
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", status);
        
        reservationRef.updateChildren(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Reservation status updated: " + reservationId + " to " + status);
                    callback.onSuccess(reservationId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating reservation status: " + e.getMessage());
                    callback.onError(e);
                });
    }

    /**
     * Update payment status
     * @param reservationId ID of the reservation to update
     * @param paymentStatus New payment status
     * @param callback Callback for success/failure
     */
    public void updatePaymentStatus(String reservationId, String paymentStatus, ReservationCallback callback) {
        DatabaseReference reservationRef = databaseRef.child("reservations").child(reservationId);
        Map<String, Object> updates = new HashMap<>();
        updates.put("paymentStatus", paymentStatus);
        
        reservationRef.updateChildren(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Payment status updated: " + reservationId + " to " + paymentStatus);
                    callback.onSuccess(reservationId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating payment status: " + e.getMessage());
                    callback.onError(e);
                });
    }

    /**
     * Convert a reservation object to a map for Firebase
     * @param reservation Reservation to convert
     * @return Map representation of the reservation
     */
    private Map<String, Object> convertReservationToMap(Reservation reservation) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", reservation.getId());
        map.put("guestName", reservation.getGuestName());
        map.put("phoneNumber", reservation.getPhoneNumber());
        map.put("roomNumber", reservation.getRoomNumber());
        map.put("roomType", reservation.getRoomType());
        map.put("checkInDate", reservation.getCheckInDate());
        map.put("checkOutDate", reservation.getCheckOutDate());
        map.put("status", reservation.getStatus());
        map.put("totalPrice", reservation.getTotalPrice());
        map.put("paymentStatus", reservation.getPaymentStatus());
        return map;
    }

    /**
     * Convert a Firebase snapshot to a Reservation object
     * @param snapshot DataSnapshot from Firebase
     * @return Reservation object
     */
    private Reservation snapshotToReservation(DataSnapshot snapshot) {
        Reservation reservation = new Reservation();
        
        // Get ID from key if available
        String id = snapshot.getKey();
        if (id != null) {
            try {
                reservation.setId(Integer.parseInt(id));
            } catch (NumberFormatException e) {
                // Use a default value if conversion fails
                reservation.setId(0);
            }
        }
        
        // Get individual fields
        if (snapshot.hasChild("guestName")) {
            reservation.setGuestName(snapshot.child("guestName").getValue(String.class));
        }
        
        if (snapshot.hasChild("phoneNumber")) {
            reservation.setPhoneNumber(snapshot.child("phoneNumber").getValue(String.class));
        }
        
        if (snapshot.hasChild("roomNumber")) {
            Object roomObj = snapshot.child("roomNumber").getValue();
            if (roomObj instanceof Long) {
                reservation.setRoomNumber(((Long) roomObj).intValue());
            } else if (roomObj instanceof Integer) {
                reservation.setRoomNumber((Integer) roomObj);
            } else if (roomObj instanceof String) {
                try {
                    reservation.setRoomNumber(Integer.parseInt((String) roomObj));
                } catch (NumberFormatException e) {
                    Log.e(TAG, "Error parsing room number: " + e.getMessage());
                }
            }
        }
        
        if (snapshot.hasChild("roomType")) {
            reservation.setRoomType(snapshot.child("roomType").getValue(String.class));
        }
        
        if (snapshot.hasChild("checkInDate")) {
            reservation.setCheckInDate(snapshot.child("checkInDate").getValue(String.class));
        }
        
        if (snapshot.hasChild("checkOutDate")) {
            reservation.setCheckOutDate(snapshot.child("checkOutDate").getValue(String.class));
        }
        
        if (snapshot.hasChild("status")) {
            reservation.setStatus(snapshot.child("status").getValue(String.class));
        }
        
        if (snapshot.hasChild("totalPrice")) {
            Object priceObj = snapshot.child("totalPrice").getValue();
            if (priceObj instanceof Double) {
                reservation.setTotalPrice((Double) priceObj);
            } else if (priceObj instanceof Long) {
                reservation.setTotalPrice(((Long) priceObj).doubleValue());
            } else if (priceObj instanceof String) {
                try {
                    reservation.setTotalPrice(Double.parseDouble((String) priceObj));
                } catch (NumberFormatException e) {
                    Log.e(TAG, "Error parsing total price: " + e.getMessage());
                }
            }
        }
        
        if (snapshot.hasChild("paymentStatus")) {
            reservation.setPaymentStatus(snapshot.child("paymentStatus").getValue(String.class));
        }
        
        return reservation;
    }
    
    /**
     * Callback for reservation operations
     */
    public interface ReservationCallback {
        void onSuccess(String reservationId);
        void onError(Exception e);
    }
    
    /**
     * Callback for getting a list of reservations
     */
    public interface ReservationsListCallback {
        void onSuccess(List<Reservation> reservations);
        void onError(Exception e);
    }
} 