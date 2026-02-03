package com.example.hotelmanagement.activities;

import android.app.ProgressDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.SearchView;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import android.widget.ArrayAdapter;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.firebase.RoomBookingFirebaseHelper;
import com.example.hotelmanagement.models.RoomBookingModel;
import com.example.hotelmanagement.models.RoomModel;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeoutException;
import java.util.HashMap;

public class ViewReservation extends BaseActivity {
    private static final String TAG = "ViewReservation";
    
    private LinearLayout reservationsContainer;
    private SearchView searchView;
    private TextView tvEmptyMessage;
    private Button btnAddReservation;
    
    private RoomBookingFirebaseHelper bookingHelper;
    private SimpleDateFormat dateFormat;
    private List<RoomBookingModel> allBookings;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_reservation);
        
        // Set title
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Room Reservations");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        
        // Initialize Firebase helper
        bookingHelper = new RoomBookingFirebaseHelper(this);
        
        // Initialize date formatter
        dateFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.US);
        
        // Initialize views
        initializeViews();
        
        // Setup search view
        setupSearchView();
        
        // Setup add reservation button
        btnAddReservation.setOnClickListener(v -> {
            // Navigate to room booking activity
            startActivity(new android.content.Intent(this, RoomBookingActivity.class));
        });
        
        // Add option to view checked-out reservations
        Button btnViewHistory = findViewById(R.id.btnViewHistory);
        if (btnViewHistory != null) {
            btnViewHistory.setOnClickListener(v -> {
                showReservationHistoryDialog();
            });
        } else {
            Log.w(TAG, "History button not found in layout");
        }
        
        // Load all reservations
        loadAllReservations();
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        
        // CRITICAL FIX: Update all bookings in Firebase to ensure consistency 
        // between payment status and booking status
        if (allBookings != null) {
            for (RoomBookingModel booking : allBookings) {
                // If payment is completed, ensure booking is also checked out
                if (RoomBookingModel.PAYMENT_COMPLETED.equals(booking.getPaymentStatus()) &&
                    !RoomBookingModel.STATUS_CHECKED_OUT.equals(booking.getBookingStatus())) {
                    
                    Log.d(TAG, "onResume: Fixing inconsistent booking " + booking.getBookingId() + 
                          " with PAYMENT_COMPLETED but not CHECKED_OUT");
                    
                    // Update the booking in Firebase
                    bookingHelper.updateBookingStatus(booking.getBookingId(), 
                            RoomBookingModel.STATUS_CHECKED_OUT, null);
                    
                    // Also ensure room is available
                    FirebaseFirestore.getInstance()
                        .collection("rooms")
                        .document(booking.getRoomNumber())
                        .update("status", "AVAILABLE");
                }
            }
        }
        
        // Reload reservations when activity resumes - with a small delay to ensure DB sync
        new Handler().postDelayed(() -> {
            if (!isFinishing()) {
                loadAllReservations();
            }
        }, 500); // Small delay to ensure database consistency
    }
    
    private void initializeViews() {
        reservationsContainer = findViewById(R.id.reservationsContainer);
        searchView = findViewById(R.id.searchView);
        tvEmptyMessage = findViewById(R.id.tvEmptyMessage);
        btnAddReservation = findViewById(R.id.btnAddReservation);
    }
    
    private void setupSearchView() {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                filterReservations(query);
                return true;
            }
            
            @Override
            public boolean onQueryTextChange(String newText) {
                filterReservations(newText);
                return true;
            }
        });
    }
    
    private void loadAllReservations() {
        // Show loading indicator
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Loading reservations...");
        progressDialog.setCancelable(false);
        progressDialog.show();
        
        // CRITICAL FIX: First check 'bills' collection for completed payments
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("bills")
            .whereEqualTo("paymentStatus", "COMPLETED")
            .get()
            .addOnSuccessListener(billsSnapshot -> {
                // Create a set of booking IDs with completed payments
                Set<String> completedBookingIds = new HashSet<>();
                for (DocumentSnapshot doc : billsSnapshot) {
                    String bookingId = doc.getString("bookingId");
                    if (bookingId != null && !bookingId.isEmpty()) {
                        completedBookingIds.add(bookingId);
                        Log.d(TAG, "Found completed payment for booking: " + bookingId);
                        
                        // Ensure the booking is marked as checked out in room_bookings collection
                        db.collection("room_bookings").document(bookingId)
                            .update("bookingStatus", RoomBookingModel.STATUS_CHECKED_OUT,
                                   "paymentStatus", RoomBookingModel.PAYMENT_COMPLETED)
                            .addOnSuccessListener(aVoid -> {
                                Log.d(TAG, "Successfully updated booking status: " + bookingId);
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Failed to update booking status: " + e.getMessage());
                            });
                    }
                }
                
                // Now proceed with loading all bookings
                bookingHelper.getAllBookings(new RoomBookingFirebaseHelper.BookingCallback<List<RoomBookingModel>>() {
                    @Override
                    public void onSuccess(List<RoomBookingModel> bookings) {
                        progressDialog.dismiss();
                        
                        // First check for any invalid bookings and filter them out
                        List<RoomBookingModel> validBookings = new ArrayList<>();
                        for (RoomBookingModel booking : bookings) {
                            // Check if we found a completed payment for this booking
                            if (completedBookingIds.contains(booking.getBookingId())) {
                                Log.d(TAG, "Excluding booking with completed payment from bills collection: " + 
                                      booking.getBookingId() + " for room " + booking.getRoomNumber());
                                continue;
                            }
                            
                            // Verify payment status
                            if (RoomBookingModel.PAYMENT_COMPLETED.equals(booking.getPaymentStatus())) {
                                Log.d(TAG, "Excluding booking with PAYMENT_COMPLETED: " + 
                                      booking.getBookingId() + " for room " + booking.getRoomNumber());
                                
                                // Set status to CHECKED_OUT to ensure consistency
                                booking.setBookingStatus(RoomBookingModel.STATUS_CHECKED_OUT);
                                
                                // Update this booking in Firebase to ensure it shows as checked out
                                bookingHelper.updateBookingStatus(booking.getBookingId(), 
                                        RoomBookingModel.STATUS_CHECKED_OUT, null);
                                
                                continue; // Skip this booking
                            }
                            
                            // Also filter out checked-out bookings
                            if (RoomBookingModel.STATUS_CHECKED_OUT.equals(booking.getBookingStatus())) {
                                Log.d(TAG, "Excluding booking with CHECKED_OUT status: " + 
                                      booking.getBookingId() + " for room " + booking.getRoomNumber());
                                continue;
                            }
                            
                            // Include only valid bookings
                            validBookings.add(booking);
                        }
                        
                        // Update the allBookings list with only valid bookings
                        allBookings = validBookings;
                        
                        Log.d(TAG, "loadAllReservations: Filtered to " + validBookings.size() + 
                              " valid bookings out of " + bookings.size() + " total" + 
                              " (" + completedBookingIds.size() + " had completed payments in bills collection)");
                        
                        // Check if there are any valid bookings
                        if (validBookings.isEmpty()) {
                            showEmptyMessage();
                        } else {
                            tvEmptyMessage.setVisibility(View.GONE);
                            
                            // Display only valid active bookings
                            displayBookings(validBookings);
                        }
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        progressDialog.dismiss();
                        Toast.makeText(ViewReservation.this, 
                                "Error loading reservations: " + e.getMessage(), 
                                Toast.LENGTH_SHORT).show();
                        showEmptyMessage();
                    }
                });
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error checking bills collection: " + e.getMessage());
                // Fallback to regular loading
                loadAllReservationsRegular(progressDialog);
            });
    }
    
    /**
     * Fallback method to load reservations if bills check fails
     */
    private void loadAllReservationsRegular(ProgressDialog progressDialog) {
        // Fetch all bookings from Firebase
        bookingHelper.getAllBookings(new RoomBookingFirebaseHelper.BookingCallback<List<RoomBookingModel>>() {
            @Override
            public void onSuccess(List<RoomBookingModel> bookings) {
                progressDialog.dismiss();
                
                // Filter out checked-out bookings and completed payments
                List<RoomBookingModel> validBookings = new ArrayList<>();
                for (RoomBookingModel booking : bookings) {
                    if (!RoomBookingModel.STATUS_CHECKED_OUT.equals(booking.getBookingStatus()) && 
                        !RoomBookingModel.PAYMENT_COMPLETED.equals(booking.getPaymentStatus())) {
                        validBookings.add(booking);
                    }
                }
                
                // Update the allBookings list
                allBookings = validBookings;
                
                // Check if there are any bookings
                if (validBookings.isEmpty()) {
                    showEmptyMessage();
                } else {
                    tvEmptyMessage.setVisibility(View.GONE);
                    displayBookings(validBookings);
                }
            }
            
            @Override
            public void onError(Exception e) {
                progressDialog.dismiss();
                Toast.makeText(ViewReservation.this, 
                        "Error loading reservations: " + e.getMessage(), 
                        Toast.LENGTH_SHORT).show();
                showEmptyMessage();
            }
        });
    }
    
    private void filterReservations(String query) {
        if (allBookings == null || allBookings.isEmpty()) {
            return;
        }
        
        // Clear previous results
        reservationsContainer.removeAllViews();
        
        if (TextUtils.isEmpty(query)) {
            // If query is empty, show all active bookings
            displayBookings(allBookings);
            return;
        }
        
        // Filter bookings based on search query - exclude checked out and completed payments
        List<RoomBookingModel> filteredBookings = new ArrayList<>();
        
        for (RoomBookingModel booking : allBookings) {
            // Skip checked-out bookings or completed payments
            if (RoomBookingModel.STATUS_CHECKED_OUT.equals(booking.getBookingStatus()) ||
                RoomBookingModel.PAYMENT_COMPLETED.equals(booking.getPaymentStatus())) {
                continue;
            }
            
            if (booking.getGuestName().toLowerCase().contains(query.toLowerCase()) ||
                    booking.getGuestPhone().contains(query) ||
                    booking.getRoomNumber().contains(query) ||
                    booking.getBookingId().contains(query)) {
                
                filteredBookings.add(booking);
            }
        }
        
        // Display filtered results
        if (filteredBookings.isEmpty()) {
            TextView tvNoResults = new TextView(this);
            tvNoResults.setText("No results found for \"" + query + "\"");
            tvNoResults.setPadding(16, 16, 16, 16);
            tvNoResults.setTextSize(16);
            reservationsContainer.addView(tvNoResults);
        } else {
            // Use existing addBookingCard method directly instead of calling displayBookings
            for (RoomBookingModel booking : filteredBookings) {
                addBookingCard(booking);
            }
        }
    }
    
    private void displayBookings(List<RoomBookingModel> bookings) {
        // Clear previous results
        reservationsContainer.removeAllViews();
        
        // Log total bookings for debugging
        Log.d(TAG, "displayBookings: Total bookings before filtering: " + (bookings != null ? bookings.size() : 0));
        
        if (bookings == null || bookings.isEmpty()) {
            showEmptyMessage();
            return;
        }
        
        // STRICTLY filter out ALL checked-out bookings and COMPLETED payments
        List<RoomBookingModel> activeBookings = new ArrayList<>();
        for (RoomBookingModel booking : bookings) {
            boolean isCheckedOut = RoomBookingModel.STATUS_CHECKED_OUT.equals(booking.getBookingStatus());
            boolean isPaymentCompleted = RoomBookingModel.PAYMENT_COMPLETED.equals(booking.getPaymentStatus());
            
            // Skip if either checked out OR payment completed
            if (isCheckedOut || isPaymentCompleted) {
                Log.d(TAG, "FILTERING OUT booking: " + booking.getBookingId() + 
                      " for room " + booking.getRoomNumber() + 
                      " | Status: " + booking.getBookingStatus() + 
                      " | Payment: " + booking.getPaymentStatus());
                continue;
            }
            
            // Only include active bookings with pending payments
            activeBookings.add(booking);
            Log.d(TAG, "KEEPING active booking: " + booking.getBookingId() + 
                  " for room " + booking.getRoomNumber() + 
                  " | Status: " + booking.getBookingStatus() + 
                  " | Payment: " + booking.getPaymentStatus());
        }
        
        // Log filtered bookings for debugging
        Log.d(TAG, "displayBookings: Active bookings after filtering: " + activeBookings.size());
        
        // Check if there are any active bookings
        if (activeBookings.isEmpty()) {
            TextView tvNoActiveBookings = new TextView(this);
            tvNoActiveBookings.setText("No active reservations found.");
            tvNoActiveBookings.setPadding(16, 16, 16, 16);
            tvNoActiveBookings.setTextSize(16);
            reservationsContainer.addView(tvNoActiveBookings);
            return;
        }
        
        // Add cards for each active booking
        for (RoomBookingModel booking : activeBookings) {
            addBookingCard(booking);
        }
    }
    
    private void addBookingCard(RoomBookingModel booking) {
        // Create card view
        CardView cardView = new CardView(this);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        cardParams.setMargins(16, 8, 16, 8);
        cardView.setLayoutParams(cardParams);
        cardView.setCardElevation(4);
        cardView.setRadius(8);
        cardView.setUseCompatPadding(true);
        
        // Create content layout
        LinearLayout contentLayout = new LinearLayout(this);
        contentLayout.setOrientation(LinearLayout.VERTICAL);
        contentLayout.setPadding(16, 16, 16, 16);
        
        // Add booking details
        TextView tvBookingId = new TextView(this);
        tvBookingId.setText("Booking ID: " + booking.getBookingId());
        tvBookingId.setTextSize(14);
        tvBookingId.setTextColor(Color.GRAY);
        contentLayout.addView(tvBookingId);
        
        TextView tvGuestName = new TextView(this);
        tvGuestName.setText("Guest: " + booking.getGuestName());
        tvGuestName.setTextSize(18);
        tvGuestName.setTypeface(null, android.graphics.Typeface.BOLD);
        tvGuestName.setPadding(0, 8, 0, 8);
        contentLayout.addView(tvGuestName);
        
        TextView tvRoomInfo = new TextView(this);
        String roomType = getRoomTypeName(booking.getRoomType());
        tvRoomInfo.setText("Room: " + booking.getRoomNumber() + " (" + roomType + ")");
        contentLayout.addView(tvRoomInfo);
        
        TextView tvDates = new TextView(this);
        String checkInDate = booking.getCheckInDate() != null ? 
                dateFormat.format(booking.getCheckInDate().toDate()) : "N/A";
        String checkOutDate = booking.getCheckOutDate() != null ? 
                dateFormat.format(booking.getCheckOutDate().toDate()) : "N/A";
        tvDates.setText("Check-in: " + checkInDate + " | Check-out: " + checkOutDate);
        contentLayout.addView(tvDates);
        
        TextView tvAmount = new TextView(this);
        tvAmount.setText(String.format(Locale.getDefault(), 
                "Amount: ₹%.2f (%d nights)", booking.getTotalAmount(), booking.getNumNights()));
        contentLayout.addView(tvAmount);
        
        TextView tvStatus = new TextView(this);
        tvStatus.setText("Status: " + booking.getBookingStatus());
        tvStatus.setTextSize(16);
        
        // Set status color
        int statusColor;
        switch (booking.getBookingStatus()) {
            case RoomBookingModel.STATUS_CONFIRMED:
                statusColor = Color.parseColor("#2196F3"); // Blue
                break;
            case RoomBookingModel.STATUS_CHECKED_IN:
                statusColor = Color.parseColor("#4CAF50"); // Green
                break;
            case RoomBookingModel.STATUS_CHECKED_OUT:
                statusColor = Color.parseColor("#9E9E9E"); // Gray
                break;
            case RoomBookingModel.STATUS_CANCELLED:
                statusColor = Color.parseColor("#F44336"); // Red
                break;
            default:
                statusColor = Color.BLACK;
        }
        tvStatus.setTextColor(statusColor);
        tvStatus.setPadding(0, 8, 0, 8);
        contentLayout.addView(tvStatus);
        
        TextView tvPaymentStatus = new TextView(this);
        tvPaymentStatus.setText("Payment: " + booking.getPaymentStatus());
        contentLayout.addView(tvPaymentStatus);
        
        // Add action buttons ONLY if booking is CONFIRMED or CHECKED_IN
        // Explicitly check for those states, not just "isActive()"
        boolean showActionButtons = RoomBookingModel.STATUS_CONFIRMED.equals(booking.getBookingStatus()) || 
                                   RoomBookingModel.STATUS_CHECKED_IN.equals(booking.getBookingStatus());
        
        // Never show action buttons for completed payments
        if (RoomBookingModel.PAYMENT_COMPLETED.equals(booking.getPaymentStatus())) {
            Log.d(TAG, "addBookingCard: Not showing action buttons for booking with PAYMENT_COMPLETED: " + 
                      booking.getBookingId() + " | Room: " + booking.getRoomNumber());
            showActionButtons = false;
        }
        
        if (showActionButtons) {
            LinearLayout buttonLayout = new LinearLayout(this);
            buttonLayout.setOrientation(LinearLayout.HORIZONTAL);
            buttonLayout.setPadding(0, 16, 0, 0);
            
            // Add check-in button if status is CONFIRMED
            if (RoomBookingModel.STATUS_CONFIRMED.equals(booking.getBookingStatus())) {
                Button btnCheckIn = new Button(this);
                btnCheckIn.setText("Check In");
                btnCheckIn.setBackgroundColor(Color.parseColor("#4CAF50")); // Green
                btnCheckIn.setTextColor(Color.WHITE);
                
                LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                        0, 
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1.0f);
                btnParams.setMargins(0, 0, 8, 0);
                btnCheckIn.setLayoutParams(btnParams);
                
                btnCheckIn.setOnClickListener(v -> performCheckIn(booking));
                buttonLayout.addView(btnCheckIn);
            }
            
            // Add check-out button if status is CHECKED_IN
            if (RoomBookingModel.STATUS_CHECKED_IN.equals(booking.getBookingStatus())) {
                Button btnCheckOut = new Button(this);
                btnCheckOut.setText("Check Out");
                btnCheckOut.setBackgroundColor(Color.parseColor("#FF9800")); // Orange
                btnCheckOut.setTextColor(Color.WHITE);
                
                LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                        0, 
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1.0f);
                btnParams.setMargins(0, 0, 8, 0);
                btnCheckOut.setLayoutParams(btnParams);
                
                btnCheckOut.setOnClickListener(v -> {
                    // Directly redirect to bill management with default payment method
                    redirectToBillManagementWithBooking(booking);
                });
                buttonLayout.addView(btnCheckOut);
            }
            
            // Only add cancel button if not checked out
            if (!RoomBookingModel.STATUS_CHECKED_OUT.equals(booking.getBookingStatus())) {
            Button btnCancel = new Button(this);
            btnCancel.setText("Cancel");
            btnCancel.setBackgroundColor(Color.parseColor("#F44336")); // Red
            btnCancel.setTextColor(Color.WHITE);
            
            LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                    0, 
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1.0f);
            btnCancel.setLayoutParams(btnParams);
            
            btnCancel.setOnClickListener(v -> cancelBooking(booking));
            buttonLayout.addView(btnCancel);
            }
            
            contentLayout.addView(buttonLayout);
        } else if (RoomBookingModel.STATUS_CHECKED_OUT.equals(booking.getBookingStatus())) {
            // Add a "Checked Out" badge for completed bookings
            TextView tvCompletedBadge = new TextView(this);
            tvCompletedBadge.setText("✓ COMPLETED");
            tvCompletedBadge.setTextColor(Color.parseColor("#4CAF50")); // Green
            tvCompletedBadge.setTypeface(null, android.graphics.Typeface.BOLD);
            tvCompletedBadge.setTextSize(14);
            tvCompletedBadge.setPadding(0, 16, 0, 0);
            contentLayout.addView(tvCompletedBadge);
        }
        
        // Add to card and container
        cardView.addView(contentLayout);
        reservationsContainer.addView(cardView);
    }
    
    private void performCheckIn(RoomBookingModel booking) {
        // Show confirmation dialog
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Check In Guest");
        builder.setMessage("Are you sure you want to check in " + booking.getGuestName() + 
                " for Room " + booking.getRoomNumber() + "?");
        
        builder.setPositiveButton("Check In", (dialog, which) -> {
            // Create an improved progress dialog with more details
            ProgressDialog progressDialog = new ProgressDialog(this);
            progressDialog.setTitle("Processing Check-In");
            progressDialog.setMessage("Preparing check-in for " + booking.getGuestName() + "...");
            progressDialog.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
            progressDialog.setIndeterminate(false);
            progressDialog.setCancelable(false);
            progressDialog.setMax(100);
            progressDialog.setProgress(0);
            progressDialog.show();
            
            // Create a handler for updating progress and handling timeouts
            final Handler progressHandler = new Handler();
            
            // Update progress message periodically to give feedback to user
            Runnable progressRunnable = new Runnable() {
                private int progressStep = 0;
                private final String[] progressMessages = {
                    "Retrieving booking details...",
                    "Processing room availability...",
                    "Updating booking status...",
                    "Finalizing check-in process..."
                };
                
                @Override
                public void run() {
                    if (progressStep < progressMessages.length) {
                        int progress = (progressStep + 1) * 25;
                        progressDialog.setProgress(progress);
                        progressDialog.setMessage(progressMessages[progressStep]);
                        progressStep++;
                        progressHandler.postDelayed(this, 800);
                    }
                }
            };
            
            // Start progress updates
            progressHandler.post(progressRunnable);
            
            // Set a timeout for the whole operation
            Runnable timeoutRunnable = () -> {
                if (!isFinishing() && progressDialog.isShowing()) {
                    progressDialog.dismiss();
                    progressHandler.removeCallbacksAndMessages(null);
                    
                    // Show timeout message and retry option
                    new AlertDialog.Builder(ViewReservation.this)
                        .setTitle("Check-in Timeout")
                        .setMessage("The check-in process is taking longer than expected. Would you like to retry?")
                        .setPositiveButton("Retry", (d, w) -> performCheckIn(booking))
                        .setNegativeButton("Cancel", null)
                        .show();
                }
            };
            
            // Schedule the timeout after 16 seconds (slightly longer than backend timeout)
            progressHandler.postDelayed(timeoutRunnable, 16000);
            
            // Perform check-in in Firebase
            bookingHelper.checkIn(booking.getBookingId(), new RoomBookingFirebaseHelper.BookingCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    // Remove scheduled callbacks
                    progressHandler.removeCallbacksAndMessages(null);
                    
                    // Update progress to 100% before dismissing
                    runOnUiThread(() -> {
                        try {
                            if (!isFinishing() && progressDialog.isShowing()) {
                                progressDialog.setProgress(100);
                                progressDialog.setMessage("Check-in completed successfully!");
                                
                                // Delay dismissal slightly to show completion
                                new Handler().postDelayed(() -> {
                                    try {
                                        if (!isFinishing() && progressDialog.isShowing()) {
                                            progressDialog.dismiss();
                                            
                                            // Show success message
                                            Toast.makeText(ViewReservation.this, 
                                                    "Guest checked in successfully", 
                                                    Toast.LENGTH_SHORT).show();
                                            
                                            // Reload reservations
                                            loadAllReservations();
                                        }
                                    } catch (Exception e) {
                                        Log.e(TAG, "Error dismissing dialog: " + e.getMessage());
                                    }
                                }, 500);
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error updating UI after successful check-in: " + e.getMessage());
                        }
                    });
                }
                
                @Override
                public void onError(Exception e) {
                    // Remove scheduled callbacks
                    progressHandler.removeCallbacksAndMessages(null);
                    
                    // Log the error
                    Log.e(TAG, "Check-in error: " + e.getMessage(), e);
                    
                    runOnUiThread(() -> {
                        try {
                            if (!isFinishing() && progressDialog.isShowing()) {
                                progressDialog.dismiss();
                                
                                // Show error message with retry option
                                String errorMsg = e.getMessage();
                                String displayMessage = "Error during check-in process.";
                                
                                if (errorMsg != null && (errorMsg.contains("timed out") || e instanceof TimeoutException)) {
                                    displayMessage = "The check-in operation timed out. This might be due to slow network connection.";
                                }
                                
                                new AlertDialog.Builder(ViewReservation.this)
                                    .setTitle("Check-in Failed")
                                    .setMessage(displayMessage + " Would you like to retry?")
                                    .setPositiveButton("Retry", (dialog, which) -> performCheckIn(booking))
                                    .setNegativeButton("Cancel", null)
                                    .show();
                            }
                        } catch (Exception dialogError) {
                            Log.e(TAG, "Error showing error dialog: " + dialogError.getMessage());
                            Toast.makeText(ViewReservation.this, 
                                "Check-in failed: " + e.getMessage(), 
                                Toast.LENGTH_LONG).show();
                        }
                    });
                }
            });
        });
        
        builder.setNegativeButton("Cancel", null);
        builder.create().show();
    }
    
    private void performCheckOut(RoomBookingModel booking) {
        // CRITICAL FIX: Immediately mark the booking as checked out in Firebase to prevent double checkout
        booking.setBookingStatus(RoomBookingModel.STATUS_CHECKED_OUT);
        booking.setPaymentStatus(RoomBookingModel.PAYMENT_COMPLETED);
        
        // Update the database FIRST to ensure this booking can't be checked out again
        bookingHelper.updatePaymentStatus(booking.getBookingId(), RoomBookingModel.PAYMENT_COMPLETED, 
            new RoomBookingFirebaseHelper.BookingCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    Log.d(TAG, "Successfully marked booking " + booking.getBookingId() + 
                         " as CHECKED_OUT with PAYMENT_COMPLETED");
                    
                    // Reload all reservations to update the UI
                    loadAllReservations();
                }
                
                @Override
                public void onError(Exception e) {
                    Log.e(TAG, "Failed to update booking status: " + e.getMessage());
                }
            });
        
        // Show payment method options dialog
        new AlertDialog.Builder(this)
            .setTitle("Select Payment Method")
            .setItems(new String[]{"Cash", "Credit Card", "Debit Card", "UPI", "PhonePay", "GPay"}, (dialog, which) -> {
                // Map selection to payment method
                String paymentMethod;
                switch (which) {
                    case 0: paymentMethod = "CASH"; break;
                    case 1:
                    case 2: paymentMethod = "CARD"; break;
                    default: paymentMethod = "ONLINE"; break;
                }
                
                // Create progress dialog
                final ProgressDialog progressDialog = new ProgressDialog(ViewReservation.this);
                progressDialog.setTitle("Processing Check-out");
                progressDialog.setMessage("Initializing check-out process...");
                progressDialog.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
                progressDialog.setMax(100);
                progressDialog.setCancelable(false);
                progressDialog.show();
                
                // Set up a handler to update progress
                final Handler progressHandler = new Handler();
                final String[] progressMessages = {
                    "Retrieving booking details...",
                    "Processing payment information...",
                    "Generating bill with 12% tax...",
                    "Updating room status...",
                    "Finalizing check-out process..."
                };
                
                // Update progress periodically
                Runnable progressRunnable = new Runnable() {
                    int progressValue = 0;
                    int messageIndex = 0;
                    
                    @Override
                    public void run() {
                        if (progressValue < 100) {
                            progressValue += 20;
                            progressDialog.setProgress(progressValue);
                            
                            if (messageIndex < progressMessages.length) {
                                progressDialog.setMessage(progressMessages[messageIndex]);
                                messageIndex++;
                            }
                            
                            progressHandler.postDelayed(this, 800);
                        }
                    }
                };
                
                // Start progress updates
                progressHandler.post(progressRunnable);
                
                // Set a timeout for the operation
                final Handler timeoutHandler = new Handler();
                final Runnable timeoutRunnable = () -> {
                    progressHandler.removeCallbacksAndMessages(null);
                    if (!isFinishing() && progressDialog.isShowing()) {
                        progressDialog.dismiss();
                        new AlertDialog.Builder(ViewReservation.this)
                            .setTitle("Check-out Timeout")
                            .setMessage("The check-out process is taking longer than expected. Would you like to retry?")
                            .setPositiveButton("Retry", (d, w) -> performCheckOut(booking))
                            .setNegativeButton("Cancel", null)
                            .show();
                    }
                };
                
                // Set 25 second timeout (longer than the backend timeout)
                timeoutHandler.postDelayed(timeoutRunnable, 25000);
                
                // Perform the checkout operation
                bookingHelper.checkOut(booking.getBookingId(), paymentMethod, new RoomBookingFirebaseHelper.BookingCallback<String>() {
                    @Override
                    public void onSuccess(String billId) {
                        // Stop timeout and progress updates
                        timeoutHandler.removeCallbacks(timeoutRunnable);
                        progressHandler.removeCallbacksAndMessages(null);
                        
                        // Ensure dialog gets dismissed on the UI thread
                        runOnUiThread(() -> {
                            try {
                                // Complete the progress animation
                                if (!isFinishing() && progressDialog.isShowing()) {
                                    progressDialog.setProgress(100);
                                    progressDialog.setMessage("Check-out completed successfully!");
                                    
                                    // Delay dismissal to show success state briefly
                                    new Handler().postDelayed(() -> {
                                        try {
                                            if (!isFinishing() && progressDialog.isShowing()) {
                                                progressDialog.dismiss();
                                                
                                                // Show success toast
                                                Toast.makeText(ViewReservation.this, 
                                                    "Check-out completed successfully. Redirecting to billing...", 
                                                    Toast.LENGTH_LONG).show();
                                                
                                                // Navigate to Bill Management with the bill ID for proper invoice generation
                                                redirectToBillManagement(billId);
                                            }
                                        } catch (Exception e) {
                                            Log.e(TAG, "Error in checkout success handling: " + e.getMessage());
                                            redirectToBillManagement(billId);
                                        }
                                    }, 1000);
                                } else {
                                    // If dialog is not showing, still redirect
                                    redirectToBillManagement(billId);
                                }
                            } catch (Exception e) {
                                Log.e(TAG, "Exception in checkout success: " + e.getMessage());
                                redirectToBillManagement(billId);
                            }
                        });
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        // Stop timeout and progress updates
                        timeoutHandler.removeCallbacks(timeoutRunnable);
                        progressHandler.removeCallbacksAndMessages(null);
                        
                        // Handle error on UI thread
                        runOnUiThread(() -> {
                            try {
                                if (!isFinishing() && progressDialog.isShowing()) {
                                    progressDialog.dismiss();
                                    
                                    // Show appropriate error message based on the exception
                                    String errorMessage = "Failed to complete check-out. ";
                                    if (e instanceof TimeoutException || (e.getMessage() != null && e.getMessage().contains("timed out"))) {
                                        errorMessage = "The check-out process timed out. This might be due to slow network connection. ";
                                    } else if (e.getMessage() != null && !e.getMessage().isEmpty()) {
                                        errorMessage += e.getMessage();
                                    } else {
                                        errorMessage += "Please try again.";
                                    }
                                    
                                    new AlertDialog.Builder(ViewReservation.this)
                                        .setTitle("Check-out Error")
                                        .setMessage(errorMessage + " Would you like to retry?")
                                        .setPositiveButton("Retry", (dialog, which) -> performCheckOut(booking))
                                        .setNegativeButton("Cancel", null)
                                        .show();
                                }
                            } catch (Exception dialogError) {
                                Log.e(TAG, "Error showing error dialog: " + dialogError.getMessage());
                                Toast.makeText(ViewReservation.this, 
                                    "Check-out failed: " + e.getMessage(), 
                                    Toast.LENGTH_LONG).show();
                            }
                        });
                    }
                });
            })
            .show();
    }
    
    /**
     * Directly redirect to bill management with the booking
     * This bypasses the payment method selection dialog for faster checkout process
     * @param booking The booking to process checkout for
     */
    private void redirectToBillManagementWithBooking(RoomBookingModel booking) {
        // CRITICAL FIX: Immediately mark booking as checked out
        booking.setBookingStatus(RoomBookingModel.STATUS_CHECKED_OUT);
        booking.setPaymentStatus(RoomBookingModel.PAYMENT_COMPLETED);
        
        // Force update in Firebase to prevent this booking from appearing in the list again
        Map<String, Object> updates = new HashMap<>();
        updates.put("bookingStatus", RoomBookingModel.STATUS_CHECKED_OUT);
        updates.put("paymentStatus", RoomBookingModel.PAYMENT_COMPLETED);
        
        FirebaseFirestore.getInstance()
            .collection("room_bookings")
            .document(booking.getBookingId())
            .update(updates)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "Successfully updated booking " + booking.getBookingId() + 
                      " directly in redirectToBillManagementWithBooking");
                
                // Also update room status
                FirebaseFirestore.getInstance()
                    .collection("rooms")
                    .document(booking.getRoomNumber())
                    .update("status", "AVAILABLE")
                    .addOnSuccessListener(aVoid2 -> {
                        Log.d(TAG, "Room " + booking.getRoomNumber() + " marked as AVAILABLE");
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Failed to update room status: " + e.getMessage());
                    });
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Failed to update booking status: " + e.getMessage());
            });
        
        // Show dialog with payment options
        showPaymentOptionsDialog(booking);
    }
    
    /**
     * Show dialog for selecting payment method and discount before generating bill
     * @param booking The booking to process
     */
    private void showPaymentOptionsDialog(RoomBookingModel booking) {
        // Inflate custom layout for payment options
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_payment_options, null);
        
        // CRITICAL FIX: First, remove this booking from the reservation list UI
        Log.d(TAG, "showPaymentOptionsDialog: Removing booking " + booking.getBookingId() + 
              " from reservation list UI");
        
        if (allBookings != null) {
            // Create a new list without this booking
            List<RoomBookingModel> filteredBookings = new ArrayList<>();
            for (RoomBookingModel b : allBookings) {
                if (!b.getBookingId().equals(booking.getBookingId())) {
                    filteredBookings.add(b);
                } else {
                    Log.d(TAG, "Filtering out booking being processed: " + b.getBookingId() + 
                          " for room " + b.getRoomNumber());
                }
            }
            
            // Update the allBookings list and refresh UI
            allBookings = filteredBookings;
            displayBookings(allBookings);
        }
        
        // Force a reload after a delay to ensure the booking is removed server-side
        new Handler().postDelayed(() -> {
            if (!isFinishing()) {
                loadAllReservations();
            }
        }, 500);
        
        // Find views
        Spinner paymentMethodSpinner = dialogView.findViewById(R.id.spinnerPaymentMethod);
        TextView tvOriginalAmount = dialogView.findViewById(R.id.tvOriginalAmount);
        TextView tvDiscountAmount = dialogView.findViewById(R.id.tvDiscountAmount);
        TextView tvFinalAmount = dialogView.findViewById(R.id.tvFinalAmount);
        EditText etDiscount = dialogView.findViewById(R.id.etDiscount);
        RadioGroup radioGroupDiscountType = dialogView.findViewById(R.id.radioGroupDiscountType);
        Button btnCalculate = dialogView.findViewById(R.id.btnCalculate);
        
        // Calculate original amount
        long checkInTime = booking.getCheckInDate().toDate().getTime();
        long checkOutTime = booking.getCheckOutDate().toDate().getTime();
        long daysDiff = (checkOutTime - checkInTime) / (1000 * 60 * 60 * 24);
        int daysStayed = (int) Math.max(1, daysDiff); // Minimum 1 day
        double roomRate = booking.getRoomRate();
        final double originalAmount = roomRate * daysStayed;
        
        // Use array containers to make variables effectively final
        final double[] discountAmountRef = {0.0};
        final double[] finalAmountRef = {originalAmount};
        
        // Set initial values
        tvOriginalAmount.setText(String.format(Locale.getDefault(), "₹%.2f", originalAmount));
        tvDiscountAmount.setText(String.format(Locale.getDefault(), "₹%.2f", discountAmountRef[0]));
        tvFinalAmount.setText(String.format(Locale.getDefault(), "₹%.2f", finalAmountRef[0]));
        
        // Set up calculate button
        btnCalculate.setOnClickListener(v -> {
            try {
                String discountStr = etDiscount.getText().toString().trim();
                if (discountStr.isEmpty()) {
                    discountStr = "0";
                }
                
                double discountValue = Double.parseDouble(discountStr);
                boolean isPercent = radioGroupDiscountType.getCheckedRadioButtonId() == R.id.radioPercent;
                
                if (isPercent) {
                    // Limit percentage to 100%
                    discountValue = Math.min(discountValue, 100.0);
                    discountAmountRef[0] = originalAmount * (discountValue / 100.0);
                } else {
                    // Limit fixed discount to original amount
                    discountAmountRef[0] = Math.min(discountValue, originalAmount);
                }
                
                finalAmountRef[0] = originalAmount - discountAmountRef[0];
                
                // Update UI
                tvDiscountAmount.setText(String.format(Locale.getDefault(), "₹%.2f", discountAmountRef[0]));
                tvFinalAmount.setText(String.format(Locale.getDefault(), "₹%.2f", finalAmountRef[0]));
                
            } catch (NumberFormatException e) {
                Toast.makeText(ViewReservation.this, "Please enter a valid discount", Toast.LENGTH_SHORT).show();
            }
        });
        
        // Create the AlertDialog.Builder
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Payment Options");
        builder.setView(dialogView);
        builder.setPositiveButton("Proceed", (dialog, which) -> {
            // Process the payment
            String paymentMethod = paymentMethodSpinner.getSelectedItem().toString();
            
            // Show progress dialog
            ProgressDialog progressDialog = new ProgressDialog(this);
            progressDialog.setMessage("Processing payment...");
            progressDialog.setCancelable(false);
            progressDialog.show();
            
            // Generate bill and process checkout
            bookingHelper.checkOut(booking.getBookingId(), paymentMethod, new RoomBookingFirebaseHelper.BookingCallback<String>() {
                @Override
                public void onSuccess(String billId) {
                    if (progressDialog.isShowing()) {
                        progressDialog.dismiss();
                    }
                    
                    // Now that we have the bill ID, update the amount if needed
                    FirebaseFirestore db = FirebaseFirestore.getInstance();
                    if (finalAmountRef[0] != originalAmount) {
                        // Calculate adjusted tax
                        double taxRate = 12.0; // 6% CGST + 6% SGST
                        double taxAmount = finalAmountRef[0] * (taxRate / 100.0);
                        double totalAmount = finalAmountRef[0] + taxAmount;
                        double cgstAmount = finalAmountRef[0] * 0.06;
                        double sgstAmount = finalAmountRef[0] * 0.06;
                        
                        Map<String, Object> updates = new HashMap<>();
                        updates.put("subtotal", finalAmountRef[0]);
                        updates.put("taxAmount", taxAmount);
                        updates.put("cgstAmount", cgstAmount);
                        updates.put("sgstAmount", sgstAmount);
                        updates.put("totalAmount", totalAmount);
                        updates.put("discountAmount", discountAmountRef[0]);
                        
                        db.collection("bills").document(billId)
                            .update(updates)
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(ViewReservation.this, "Discount applied successfully", Toast.LENGTH_SHORT).show();
                                redirectToBillManagement(billId);
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(ViewReservation.this, "Error applying discount: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                redirectToBillManagement(billId);
                            });
                    } else {
                        redirectToBillManagement(billId);
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    if (progressDialog.isShowing()) {
                        progressDialog.dismiss();
                    }
                    Toast.makeText(ViewReservation.this, "Error processing payment: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        });
        builder.setNegativeButton("Cancel", null);
        
        // Show dialog
        AlertDialog dialog = builder.create();
        dialog.show();
    }
    
    /**
     * Show a dialog displaying the history of checked-out reservations
     */
    private void showReservationHistoryDialog() {
        // Show loading indicator
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Loading reservation history...");
        progressDialog.setCancelable(false);
        progressDialog.show();
        
        // Get all checked-out bookings from Firebase
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("room_bookings")
            .whereEqualTo("bookingStatus", RoomBookingModel.STATUS_CHECKED_OUT)
            .get()
            .addOnSuccessListener(snapshot -> {
                progressDialog.dismiss();
                
                List<RoomBookingModel> historyBookings = new ArrayList<>();
                for (DocumentSnapshot doc : snapshot.getDocuments()) {
                    RoomBookingModel booking = doc.toObject(RoomBookingModel.class);
                    if (booking != null) {
                        historyBookings.add(booking);
                    }
                }
                
                if (historyBookings.isEmpty()) {
                    Toast.makeText(this, "No reservation history found", Toast.LENGTH_SHORT).show();
                    return;
                }
                
                // Sort bookings by check-out date (most recent first)
                Collections.sort(historyBookings, (b1, b2) -> {
                    if (b1.getCheckOutDate() == null || b2.getCheckOutDate() == null) {
                        return 0;
                    }
                    // Reverse order for most recent first
                    return b2.getCheckOutDate().compareTo(b1.getCheckOutDate());
                });
                
                // Create dialog
                AlertDialog.Builder builder = new AlertDialog.Builder(this);
                builder.setTitle("Reservation History");
                
                // Create scrollable container
                ScrollView scrollView = new ScrollView(this);
                LinearLayout historyContainer = new LinearLayout(this);
                historyContainer.setOrientation(LinearLayout.VERTICAL);
                int padding = 16; // Using a default padding of 16dp
                historyContainer.setPadding(padding, padding, padding, padding);
                scrollView.addView(historyContainer);
                
                // SimpleDateFormat for dates
                SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
                
                // Add booking items to container
                for (RoomBookingModel booking : historyBookings) {
                    View bookingView = LayoutInflater.from(this).inflate(R.layout.item_history_booking, historyContainer, false);
                    
                    TextView tvGuestName = bookingView.findViewById(R.id.tvGuestName);
                    TextView tvRoomInfo = bookingView.findViewById(R.id.tvRoomInfo);
                    TextView tvDates = bookingView.findViewById(R.id.tvDates);
                    TextView tvAmount = bookingView.findViewById(R.id.tvAmount);
                    
                    // Set data
                    tvGuestName.setText(booking.getGuestName());
                    tvRoomInfo.setText("Room: " + booking.getRoomNumber() + " (" + getRoomTypeName(booking.getRoomType()) + ")");
                    
                    String checkIn = booking.getCheckInDate() != null ? 
                            dateFormat.format(booking.getCheckInDate().toDate()) : "N/A";
                    String checkOut = booking.getCheckOutDate() != null ? 
                            dateFormat.format(booking.getCheckOutDate().toDate()) : "N/A";
                    tvDates.setText("Check-in: " + checkIn + " | Check-out: " + checkOut);
                    
                    tvAmount.setText(String.format(Locale.getDefault(), 
                            "₹%.2f (%d nights)", booking.getTotalAmount(), booking.getNumNights()));
                    
                    // Add to container
                    historyContainer.addView(bookingView);
                    
                    // Add separator
                    View separator = new View(this);
                    separator.setBackgroundColor(Color.LTGRAY);
                    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, 1);
                    params.setMargins(0, 8, 0, 8);
                    separator.setLayoutParams(params);
                    historyContainer.addView(separator);
                }
                
                // Set the view and buttons
                builder.setView(scrollView);
                builder.setPositiveButton("Close", null);
                
                // Show dialog
                AlertDialog dialog = builder.create();
                dialog.show();
            })
            .addOnFailureListener(e -> {
                progressDialog.dismiss();
                Toast.makeText(this, "Error loading reservation history: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
    }
    
    /**
     * Helper method to get the room type name from its code
     */
    private String getRoomTypeName(String roomType) {
        if (roomType == null) return "Unknown";
        
        switch (roomType) {
            case "STANDARD":
                return "Standard";
            case "DELUXE":
                return "Deluxe";
            case "SUITE":
                return "Suite";
            case "EXECUTIVE":
                return "Executive";
            default:
                return roomType;
        }
    }
    
    /**
     * Shows a message when no reservations are found
     */
    private void showEmptyMessage() {
        tvEmptyMessage.setVisibility(View.VISIBLE);
        tvEmptyMessage.setText("No active reservations found.");
        reservationsContainer.removeAllViews();
    }
    
    /**
     * Cancel a room booking
     * @param booking The booking to cancel
     */
    private void cancelBooking(RoomBookingModel booking) {
        // Show confirmation dialog
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Cancel Reservation");
        builder.setMessage("Are you sure you want to cancel the reservation for " + booking.getGuestName() + 
                "?\nRoom: " + booking.getRoomNumber() + "\nThis action cannot be undone.");
        
        builder.setPositiveButton("Cancel Reservation", (dialog, which) -> {
            // Show progress dialog
            ProgressDialog progressDialog = new ProgressDialog(this);
            progressDialog.setMessage("Cancelling reservation...");
            progressDialog.setCancelable(false);
            progressDialog.show();
            
            // Cancel booking in Firebase
            bookingHelper.cancelBooking(booking.getBookingId(), new RoomBookingFirebaseHelper.BookingCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    // Dismiss progress dialog
                    progressDialog.dismiss();
                    
                    // Show success message
                    Toast.makeText(ViewReservation.this, 
                            "Reservation cancelled successfully", 
                            Toast.LENGTH_SHORT).show();
                    
                    // Reload reservations
                    loadAllReservations();
                }
                
                @Override
                public void onError(Exception e) {
                    // Dismiss progress dialog
                    progressDialog.dismiss();
                    
                    // Show error message
                    Toast.makeText(ViewReservation.this, 
                            "Error cancelling reservation: " + e.getMessage(), 
                            Toast.LENGTH_LONG).show();
                }
            });
        });
        
        builder.setNegativeButton("Keep Reservation", null);
        builder.create().show();
    }
    
    /**
     * Navigate to Bill Management activity with the bill ID
     * @param billId The ID of the bill to display
     */
    private void redirectToBillManagement(String billId) {
        try {
            // Create intent to navigate to BillManagementActivity
            Intent intent = new Intent(this, BillManagementActivity.class);
            
            // Pass bill ID as an extra
            intent.putExtra("BILL_ID", billId);
            
            // Add flags to clear the back stack
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            
            // Start the activity
            startActivity(intent);
            
            // Log navigation
            Log.d(TAG, "Redirecting to BillManagementActivity with bill ID: " + billId);
            
            // Force reload of reservations on return
            loadAllReservations();
        } catch (Exception e) {
            Log.e(TAG, "Error redirecting to bill management: " + e.getMessage(), e);
            Toast.makeText(this, "Error opening bill: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}