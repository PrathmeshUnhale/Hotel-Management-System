package com.example.hotelmanagement.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.Room;
import com.example.hotelmanagement.Reservation;
import com.example.hotelmanagement.database.AdminRoomDBHelper;

import java.util.List;

/**
 * Activity for managing all room-related operations
 */
public class RoomManagementActivity extends BaseActivity {

    private Button btnBookRoom;
    private Button btnRoomStatus;
    private AdminRoomDBHelper dbHelper;
    
    // Shared preferences constants for admin login
    private static final String PREF_NAME = "AdminLoginPrefs";
    private static final String KEY_IS_LOGGED_IN = "isAdminLoggedIn";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Check if admin is authenticated
        if (!isAdminLoggedIn()) {
            // Redirect to admin login
            redirectToAdminLogin();
            return;
        }
        
        setContentView(R.layout.activity_room_management);

        // Set up action bar
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Room Management");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // Initialize database helper
        dbHelper = new AdminRoomDBHelper(this);

        // Initialize UI components
        initializeViews();
        setupListeners();
    }
    
    /**
     * Check if admin is logged in
     * @return true if admin is logged in, false otherwise
     */
    private boolean isAdminLoggedIn() {
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false);
    }
    
    /**
     * Redirect to admin login activity
     */
    private void redirectToAdminLogin() {
        Intent intent = new Intent(this, AdminLoginActivity.class);
        startActivity(intent);
        // Show a toast message about the redirect
        Toast.makeText(this, 
                "Room management requires admin authentication", 
                Toast.LENGTH_LONG).show();
        finish();
    }

    private void initializeViews() {
        btnBookRoom = findViewById(R.id.btnBookRoom);
        btnRoomStatus = findViewById(R.id.btnRoomStatus);
    }

    private void setupListeners() {
        // Book new room
        btnBookRoom.setOnClickListener(v -> {
            Intent intent = new Intent(RoomManagementActivity.this, AdminRoomBookingActivity.class);
            startActivity(intent);
        });

        // Room status dashboard
        btnRoomStatus.setOnClickListener(v -> {
            showRoomStatusDialog();
        });
    }

    private void showRoomStatusDialog() {
        // Inflate the dialog layout
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_room_status, null);
        GridLayout roomsGrid = dialogView.findViewById(R.id.roomsGrid);

        // Get all rooms from the database
        List<Room> rooms = dbHelper.getAllRooms();

        // Create buttons for each room
        for (Room room : rooms) {
            Button roomButton = new Button(this);
            roomButton.setText(String.valueOf(room.getRoomNumber()));
            roomButton.setGravity(android.view.Gravity.CENTER);
            roomButton.setPadding(8, 8, 8, 8);

            // Set width and height
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = GridLayout.LayoutParams.WRAP_CONTENT;
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            params.setMargins(8, 8, 8, 8);
            roomButton.setLayoutParams(params);

            // Set background color based on room status
            if ("OCCUPIED".equals(room.getStatus())) {
                roomButton.setBackgroundColor(getResources().getColor(android.R.color.holo_red_light));
                roomButton.setTextColor(getResources().getColor(android.R.color.white));
                
                // Set click listener for occupied rooms
                final int roomNumber = room.getRoomNumber();
                roomButton.setOnClickListener(v -> {
                    showCheckoutDialog(roomNumber);
                });
            } else {
                roomButton.setBackgroundColor(getResources().getColor(android.R.color.holo_green_light));
                roomButton.setTextColor(getResources().getColor(android.R.color.white));
            }

            // Add room type and status as tooltip
            String tooltip = String.format("Room %d\nType: %s\nStatus: %s",
                    room.getRoomNumber(), room.getRoomType(), room.getStatus());
            roomButton.setTooltipText(tooltip);

            roomsGrid.addView(roomButton);
        }

        // Create and show the dialog
        new AlertDialog.Builder(this)
                .setTitle("Room Status Dashboard")
                .setView(dialogView)
                .setPositiveButton("Close", null)
                .show();
    }

    /**
     * Show checkout dialog for an occupied room
     * @param roomNumber The room number to checkout
     */
    private void showCheckoutDialog(int roomNumber) {
        // Get room and active reservation
        Room room = dbHelper.getRoomByNumber(roomNumber);
        Reservation reservation = dbHelper.getActiveReservationByRoomNumber(roomNumber);
        
        if (room == null || reservation == null) {
            Toast.makeText(this, "Error: Could not find room or reservation", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Create dialog with room info
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Room " + roomNumber + " - Checkout");
        
        // Create the view for the dialog
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_room_checkout, null);
        TextView guestNameTV = dialogView.findViewById(R.id.tvGuestName);
        TextView checkInDateTV = dialogView.findViewById(R.id.tvCheckInDate);
        TextView checkOutDateTV = dialogView.findViewById(R.id.tvCheckOutDate);
        TextView roomTypeTV = dialogView.findViewById(R.id.tvRoomType);
        TextView totalPriceTV = dialogView.findViewById(R.id.tvTotalPrice);
        
        // Fill in reservation details
        guestNameTV.setText("Guest: " + reservation.getGuestName());
        checkInDateTV.setText("Check-in: " + reservation.getCheckInDate());
        checkOutDateTV.setText("Check-out: " + reservation.getCheckOutDate());
        roomTypeTV.setText("Room Type: " + room.getRoomType());
        totalPriceTV.setText("Total: $" + String.format("%.2f", reservation.getTotalPrice()));
        
        builder.setView(dialogView);
        
        // Add buttons
        builder.setPositiveButton("Proceed to Payment", (dialog, which) -> {
            // Mark reservation as checked out
            dbHelper.updateReservationStatus(reservation.getId(), Reservation.STATUS_CHECKED_OUT);
            
            // Add to payment list
            addToPaymentList(reservation, room);
        });
        
        builder.setNegativeButton("Cancel", null);
        
        // Show dialog
        builder.create().show();
    }

    /**
     * Add a reservation to the payment list
     * @param reservation The reservation to add
     * @param room The room associated with the reservation
     */
    private void addToPaymentList(Reservation reservation, Room room) {
        Intent intent = new Intent(this, RoomCheckoutActivity.class);
        intent.putExtra("RESERVATION_ID", reservation.getId());
        intent.putExtra("ROOM_NUMBER", room.getRoomNumber());
        startActivity(intent);
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        
        // Check if admin is still authenticated
        if (!isAdminLoggedIn()) {
            redirectToAdminLogin();
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
} 