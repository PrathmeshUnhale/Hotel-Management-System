package com.example.hotelmanagement;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.Window;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;

public class EditReservationDialog extends Dialog {
    private Context context;
    private ReservationDBHelper dbHelper;
    private HashMap<String, String> reservationData;
    
    private EditText editGuestName;
    private EditText editRoomNumber;
    private EditText editCheckIn;
    private EditText editCheckOut;
    private EditText editAmount;
    private EditText editPhoneNumber;
    private Spinner spinnerStatus;
    
    private Calendar checkInDate = Calendar.getInstance();
    private Calendar checkOutDate = Calendar.getInstance();
    private SimpleDateFormat dateFormatter = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

    public EditReservationDialog(Context context, HashMap<String, String> reservation) {
        super(context);
        this.context = context;
        this.reservationData = reservation;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_edit_reservation);
        
        editGuestName = findViewById(R.id.editGuestName);
        editRoomNumber = findViewById(R.id.editRoomNumber);
        editCheckIn = findViewById(R.id.editCheckIn);
        editCheckOut = findViewById(R.id.editCheckOut);
        editAmount = findViewById(R.id.editAmount);
        editPhoneNumber = findViewById(R.id.editPhoneNumber);
        spinnerStatus = findViewById(R.id.spinnerStatus);
        
        Button btnUpdate = findViewById(R.id.btnUpdate);
        Button btnCancel = findViewById(R.id.btnCancel);
        
        // Setup status spinner
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(context,
                R.array.reservation_statuses, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStatus.setAdapter(adapter);
        
        // Fill fields with reservation data
        editGuestName.setText(reservationData.get("guest_name"));
        editRoomNumber.setText(reservationData.get("room_number"));
        editCheckIn.setText(reservationData.get("check_in"));
        editCheckOut.setText(reservationData.get("check_out"));
        editAmount.setText(reservationData.get("total_price"));
        editPhoneNumber.setText(reservationData.get("phone_number"));
        
        // Set spinner selection based on current status
        String currentStatus = reservationData.get("status");
        for (int i = 0; i < adapter.getCount(); i++) {
            if (adapter.getItem(i).toString().equals(currentStatus)) {
                spinnerStatus.setSelection(i);
                break;
            }
        }
        
        // Setup date pickers
        editCheckIn.setOnClickListener(v -> showDatePicker(true));
        editCheckOut.setOnClickListener(v -> showDatePicker(false));
        
        btnUpdate.setOnClickListener(v -> updateReservation());
        btnCancel.setOnClickListener(v -> dismiss());
        
        // Parse dates for the date pickers
        try {
            if (reservationData.get("check_in") != null) {
                checkInDate.setTime(dateFormatter.parse(reservationData.get("check_in")));
            }
            if (reservationData.get("check_out") != null) {
                checkOutDate.setTime(dateFormatter.parse(reservationData.get("check_out")));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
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
                        editCheckIn.setText(dateFormatter.format(calendar.getTime()));
                    } else {
                        editCheckOut.setText(dateFormatter.format(calendar.getTime()));
                    }
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        
        // Set min date for check-out to be after check-in
        if (!isCheckIn && editCheckIn.getText().length() > 0) {
            try {
                Date checkInParsed = dateFormatter.parse(editCheckIn.getText().toString());
                if (checkInParsed != null) {
                    datePickerDialog.getDatePicker().setMinDate(checkInParsed.getTime());
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        
        datePickerDialog.show();
    }
    
    private void updateReservation() {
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
        reservation.setId(Integer.parseInt(reservationData.get("reservation_id")));
        reservation.setGuestName(guestName);
        reservation.setPhoneNumber(phoneNumber);
        reservation.setRoomNumber(roomNumber);
        reservation.setRoomType(room.getRoomType());
        reservation.setCheckInDate(checkIn);
        reservation.setCheckOutDate(checkOut);
        reservation.setStatus(status);
        reservation.setTotalPrice(amount);
        reservation.setPaymentStatus(reservationData.get("payment_status")); // Preserve existing payment status
        
        // Update in database
        boolean result = dbHelper.updateReservation(reservation);
        
        if (result) {
            Toast.makeText(context, "Reservation updated successfully", Toast.LENGTH_SHORT).show();
            dismiss();
        } else {
            Toast.makeText(context, "Failed to update reservation", Toast.LENGTH_SHORT).show();
        }
    }
} 