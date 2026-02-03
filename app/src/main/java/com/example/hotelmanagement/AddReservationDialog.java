package com.example.hotelmanagement;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;
import android.widget.ArrayAdapter;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.ArrayList;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.example.hotelmanagement.firebase.StaffFirebaseHelper.FirebaseCallback;

public class AddReservationDialog extends Dialog {
    private Context context;
    private ReservationDBHelper dbHelper;
    
    private EditText editGuestName;
    private EditText editRoomNumber;
    private EditText editCheckIn;
    private EditText editCheckOut;
    private EditText editAmount;
    private EditText editPhoneNumber;
    private Spinner spinnerStatus;
    
    private Calendar checkInDate = Calendar.getInstance();
    private Calendar checkOutDate = Calendar.getInstance();
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

    private final CollectionReference attendance;

    public AddReservationDialog(Context context) {
        super(context);
        this.context = context;
        // Initialize Firestore references
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        attendance = firestore.collection("attendance");
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_add_reservation);
        
        editGuestName = findViewById(R.id.editGuestName);
        editRoomNumber = findViewById(R.id.editRoomNumber);
        editCheckIn = findViewById(R.id.editCheckIn);
        editCheckOut = findViewById(R.id.editCheckOut);
        editAmount = findViewById(R.id.editAmount);
        editPhoneNumber = findViewById(R.id.editPhoneNumber);
        spinnerStatus = findViewById(R.id.spinnerStatus);
        
        Button btnSave = findViewById(R.id.btnSave);
        Button btnCancel = findViewById(R.id.btnCancel);
        
        // Setup status spinner
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(context,
                R.array.reservation_statuses, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStatus.setAdapter(adapter);
        
        // Setup date pickers
        editCheckIn.setOnClickListener(v -> showDatePicker(true));
        editCheckOut.setOnClickListener(v -> showDatePicker(false));
        
        btnSave.setOnClickListener(v -> saveReservation());
        btnCancel.setOnClickListener(v -> dismiss());
    }
    
    private void showDatePicker(final boolean isCheckIn) {
        Calendar calendar = isCheckIn ? checkInDate : checkOutDate;
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                context,
                (view, year, month, dayOfMonth) -> {
                    calendar.set(Calendar.YEAR, year);
                    calendar.set(Calendar.MONTH, month);
                    calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    
                    if (isCheckIn) {
                        editCheckIn.setText(DATE_FORMAT.format(calendar.getTime()));
                    } else {
                        editCheckOut.setText(DATE_FORMAT.format(calendar.getTime()));
                    }
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        
        // Set min date for check-out to be after check-in
        if (!isCheckIn && editCheckIn.getText().length() > 0) {
            datePickerDialog.getDatePicker().setMinDate(checkInDate.getTimeInMillis());
        }
        
        datePickerDialog.show();
    }
    
    private void saveReservation() {
        String guestName = editGuestName.getText().toString().trim();
        String roomNumberStr = editRoomNumber.getText().toString().trim();
        String checkIn = editCheckIn.getText().toString().trim();
        String checkOut = editCheckOut.getText().toString().trim();
        String amountStr = editAmount.getText().toString().trim();
        String phoneNumber = editPhoneNumber.getText().toString().trim();
        String status = spinnerStatus.getSelectedItem().toString();
        
        // Validate input
        if (guestName.isEmpty() || roomNumberStr.isEmpty() || checkIn.isEmpty() || 
            checkOut.isEmpty() || amountStr.isEmpty() || phoneNumber.isEmpty()) {
            Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }
        
        double amount;
        int roomNumber;
        try {
            amount = Double.parseDouble(amountStr);
            roomNumber = Integer.parseInt(roomNumberStr);
        } catch (NumberFormatException e) {
            Toast.makeText(context, "Invalid amount or room number", Toast.LENGTH_SHORT).show();
            return;
        }

        // Get room type from database
        Room room = dbHelper.getRoomDetails(roomNumber);
        if (room == null) {
            Toast.makeText(context, "Invalid room number", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Create Reservation object
        Reservation reservation = new Reservation();
        reservation.setGuestName(guestName);
        reservation.setPhoneNumber(phoneNumber);
        reservation.setRoomNumber(roomNumber);
        reservation.setRoomType(room.getRoomType());
        reservation.setCheckInDate(checkIn);
        reservation.setCheckOutDate(checkOut);
        reservation.setStatus(status);
        reservation.setTotalPrice(amount);
        reservation.setPaymentStatus("Pending");
        
        // Save to database
        long result = dbHelper.addReservation(reservation);
        
        if (result > 0) {
            Toast.makeText(context, "Reservation added successfully", Toast.LENGTH_SHORT).show();
            dismiss();
        } else {
            Toast.makeText(context, "Failed to add reservation", Toast.LENGTH_SHORT).show();
        }
    }
} 