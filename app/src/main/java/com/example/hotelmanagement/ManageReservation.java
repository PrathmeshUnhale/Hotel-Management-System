package com.example.hotelmanagement;

import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.util.List;

public class        ManageReservation extends AppCompatActivity {
    private Spinner spinnerReservations;
    private TextView textViewReservationDetails;
    private Button buttonDeallocate;
    private Button buttonCancel;
    private ReservationDBHelper dbHelper;
    private List<Reservation> activeReservations;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_reservation);

        initializeViews();
        setupSpinner();
        setupButtons();
        loadActiveReservations();
    }

    private void initializeViews() {
        spinnerReservations = findViewById(R.id.spinnerReservations);
        textViewReservationDetails = findViewById(R.id.textViewReservationDetails);
        buttonDeallocate = findViewById(R.id.buttonDeallocate);
        buttonCancel = findViewById(R.id.buttonCancel);
    }

    private void setupSpinner() {
        spinnerReservations.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateReservationDetails();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                textViewReservationDetails.setText("");
            }
        });
    }

    private void setupButtons() {
        buttonDeallocate.setOnClickListener(v -> handleDeallocate());
        buttonCancel.setOnClickListener(v -> handleCancel());
    }

    private void loadActiveReservations() {
        activeReservations = dbHelper.getActiveReservations();

        ArrayAdapter<Reservation> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, activeReservations);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerReservations.setAdapter(adapter);
    }

    private void updateReservationDetails() {
        if (spinnerReservations.getSelectedItem() == null) {
            textViewReservationDetails.setText("No active reservations");
            return;
        }

        Reservation reservation = (Reservation) spinnerReservations.getSelectedItem();
        String details = String.format(
                "Reservation Details:\n\n" +
                        "Guest Name: %s\n" +
                        "Phone: %s\n" +
                        "Room Number: %d\n" +
                        "Room Type: %s\n" +
                        "Check-in Date: %s\n" +
                        "Check-out Date: %s\n" +
                        "Status: %s\n" +
                        "Payment Status: %s\n" +
                        "Total Price: $%.2f",
                reservation.getGuestName(),
                reservation.getPhoneNumber(),
                reservation.getRoomNumber(),
                reservation.getRoomType(),
                reservation.getCheckInDate(),
                reservation.getCheckOutDate(),
                reservation.getStatus(),
                reservation.getPaymentStatus(),
                reservation.getTotalPrice()
        );
        textViewReservationDetails.setText(details);
    }

    private void handleDeallocate() {
        if (spinnerReservations.getSelectedItem() == null) {
            Toast.makeText(this, "Please select a reservation", Toast.LENGTH_SHORT).show();
            return;
        }

        Reservation reservation = (Reservation) spinnerReservations.getSelectedItem();

        if (!reservation.isCheckedIn()) {
            Toast.makeText(this, "This reservation is not checked in", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Deallocate Room")
                .setMessage("Are you sure you want to deallocate room " + reservation.getRoomNumber() + "?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    if (reservation.deallocateRoom()) {
                        // Update reservation status in database
                        boolean b = dbHelper.updateReservationStatus(reservation.getId(), Reservation.STATUS_CHECKED_OUT);
                        Toast.makeText(this, "Room deallocated successfully", Toast.LENGTH_SHORT).show();
                        loadActiveReservations(); // Refresh the list
                    } else {
                        Toast.makeText(this, "Failed to deallocate room", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("No", null)
                .show();
    }

    private void handleCancel() {
        if (spinnerReservations.getSelectedItem() == null) {
            Toast.makeText(this, "Please select a reservation", Toast.LENGTH_SHORT).show();
            return;
        }

        Reservation reservation = (Reservation) spinnerReservations.getSelectedItem();

        if (!reservation.isActive()) {
            Toast.makeText(this, "This reservation cannot be cancelled", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Cancel Reservation")
                .setMessage("Are you sure you want to cancel this reservation?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    if (reservation.cancelReservation()) {
                        // Update reservation status in database
                        dbHelper.updateReservationStatus(reservation.getId(), Reservation.STATUS_CANCELLED);

                        // Handle refund based on payment status
                        if (reservation.isPaymentCompleted()) {
                            dbHelper.updatePaymentStatus(reservation.getId(), Reservation.PAYMENT_REFUNDED);
                            Toast.makeText(this,
                                    "Reservation cancelled. Payment will be refunded.",
                                    Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(this,
                                    "Reservation cancelled successfully",
                                    Toast.LENGTH_SHORT).show();
                        }

                        loadActiveReservations(); // Refresh the list
                    } else {
                        Toast.makeText(this, "Failed to cancel reservation", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("No", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadActiveReservations(); // Refresh the list when activity resumes
    }
} 