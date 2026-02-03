package com.example.hotelmanagement.activities;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.Reservation;
import com.example.hotelmanagement.ReservationDBHelper;

public class RoomReservation extends AppCompatActivity {
    private EditText editTextName;
    private EditText editTextPhone;
    private EditText editTextCheckIn;
    private EditText editTextCheckOut;
    private Spinner spinnerRoomType;
    private Spinner spinnerRoomNumber;
    private TextView textViewRoomDetails;
    private Button buttonReserve;
    private Button viewReservationsButton;
    private ReservationDBHelper dbHelper;
    private Calendar calendar;
    private SimpleDateFormat dateFormat;
    private List<Integer> availableRoomNumbers;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_room_reservation);

        initializeViews();
        setupDatePickers();
        setupSpinners();
        setupButtons();
    }

    private void initializeViews() {
        editTextName = findViewById(R.id.editTextName);
        editTextPhone = findViewById(R.id.editTextPhone);
        editTextCheckIn = findViewById(R.id.editTextCheckIn);
        editTextCheckOut = findViewById(R.id.editTextCheckOut);
        spinnerRoomType = findViewById(R.id.spinnerRoomType);
        spinnerRoomNumber = findViewById(R.id.spinnerRoomNumber);
        textViewRoomDetails = findViewById(R.id.textViewRoomDetails);
        buttonReserve = findViewById(R.id.buttonReserve);
        viewReservationsButton = findViewById(R.id.buttonViewReservations);

        calendar = Calendar.getInstance();
        dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        availableRoomNumbers = new ArrayList<>();
    }

    private void setupDatePickers() {
        editTextCheckIn.setOnClickListener(v -> showDatePicker(editTextCheckIn));
        editTextCheckOut.setOnClickListener(v -> showDatePicker(editTextCheckOut));
    }

    private void setupSpinners() {
        // Room Type Spinner
        String[] roomTypes = {
                Reservation.ROOM_TYPE_STANDARD,
                Reservation.ROOM_TYPE_DELUXE,
                Reservation.ROOM_TYPE_SUITE
        };
        ArrayAdapter<String> roomTypeAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, roomTypes);
        roomTypeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRoomType.setAdapter(roomTypeAdapter);

        spinnerRoomType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateAvailableRooms();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Room Number Spinner
        spinnerRoomNumber.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateRoomDetails();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void setupButtons() {
        buttonReserve.setOnClickListener(v -> {
            if (validateInputs()) {
                makeReservation();
            }
        });

        viewReservationsButton.setOnClickListener(v -> {
            Intent intent = new Intent(RoomReservation.this, ViewReservation.class);
            startActivity(intent);
        });
    }

    private void showDatePicker(final EditText editText) {
        DatePickerDialog.OnDateSetListener dateSetListener = (view, year, month, dayOfMonth) -> {
            calendar.set(Calendar.YEAR, year);
            calendar.set(Calendar.MONTH, month);
            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
            editText.setText(dateFormat.format(calendar.getTime()));
            updateAvailableRooms();
        };

        new DatePickerDialog(this, dateSetListener,
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void updateAvailableRooms() {
        String selectedRoomType = spinnerRoomType.getSelectedItem().toString();

        // Get available rooms of selected type
        Map<Integer, Reservation.RoomInfo> availableRooms = Reservation.getAvailableRooms(selectedRoomType);
        availableRoomNumbers = new ArrayList<>(availableRooms.keySet());
        Collections.sort(availableRoomNumbers);

        ArrayAdapter<Integer> roomAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, availableRoomNumbers);
        roomAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRoomNumber.setAdapter(roomAdapter);
        
        // Update UI based on available rooms
        if (availableRoomNumbers.isEmpty()) {
            textViewRoomDetails.setText("No rooms available for selected type");
        } else if (spinnerRoomNumber.getSelectedItem() != null) {
            updateRoomDetails();
        }
    }

    private void updateRoomDetails() {
        if (spinnerRoomNumber.getSelectedItem() == null) {
            textViewRoomDetails.setText("No rooms available");
            return;
        }

        int selectedRoomNumber = (Integer) spinnerRoomNumber.getSelectedItem();
        String roomType = Reservation.getRoomTypeByNumber(selectedRoomNumber);
        double price = Reservation.getRoomPrice(selectedRoomNumber);

        String details = String.format("Room Details:\nRoom Number: %d\nType: %s\n" +
                        "Price per night: $%.2f",
                selectedRoomNumber,
                roomType,
                price);
        textViewRoomDetails.setText(details);
    }

    private boolean validateInputs() {
        if (TextUtils.isEmpty(editTextName.getText())) {
            editTextName.setError("Name is required");
            return false;
        }

        if (TextUtils.isEmpty(editTextPhone.getText())) {
            editTextPhone.setError("Phone number is required");
            return false;
        }

        if (editTextPhone.getText().length() != 10) {
            editTextPhone.setError("Enter valid phone number");
            return false;
        }

        if (TextUtils.isEmpty(editTextCheckIn.getText())) {
            editTextCheckIn.setError("Check-in date is required");
            return false;
        }

        if (TextUtils.isEmpty(editTextCheckOut.getText())) {
            editTextCheckOut.setError("Check-out date is required");
            return false;
        }

        try {
            Date checkIn = dateFormat.parse(editTextCheckIn.getText().toString());
            Date checkOut = dateFormat.parse(editTextCheckOut.getText().toString());
            Date today = Calendar.getInstance().getTime();

            if (checkIn.before(today)) {
                editTextCheckIn.setError("Check-in date cannot be in the past");
                return false;
            }

            if (checkOut.before(checkIn)) {
                editTextCheckOut.setError("Check-out date must be after check-in date");
                return false;
            }
        } catch (ParseException e) {
            Toast.makeText(this, "Invalid date format", Toast.LENGTH_SHORT).show();
            return false;
        }

        if (spinnerRoomNumber.getSelectedItem() == null) {
            Toast.makeText(this, "No room available for selected dates",
                    Toast.LENGTH_SHORT).show();
            return false;
        }

        return true;
    }

    private void makeReservation() {
        int selectedRoomNumber = (Integer) spinnerRoomNumber.getSelectedItem();

        Reservation reservation = new Reservation();
        reservation.setGuestName(editTextName.getText().toString());
        reservation.setPhoneNumber(editTextPhone.getText().toString());
        reservation.setRoomNumber(selectedRoomNumber);
        reservation.setRoomType(Reservation.getRoomTypeByNumber(selectedRoomNumber));
        reservation.setCheckInDate(editTextCheckIn.getText().toString());
        reservation.setCheckOutDate(editTextCheckOut.getText().toString());
        reservation.setTotalPrice(Reservation.getRoomPrice(selectedRoomNumber));

        // Occupy the room
        if (reservation.occupyRoom()) {
            long id = dbHelper.addReservation(reservation);
            if (id > 0) {
                Toast.makeText(this, "Reservation successful!", Toast.LENGTH_LONG).show();
                clearInputs();
            } else {
                // If database insert fails, release the room
                reservation.deallocateRoom();
                Toast.makeText(this, "Failed to make reservation", Toast.LENGTH_LONG).show();
            }
        } else {
            Toast.makeText(this, "Failed to occupy room", Toast.LENGTH_LONG).show();
        }
    }

    private void clearInputs() {
        editTextName.setText("");
        editTextPhone.setText("");
        editTextCheckIn.setText("");
        editTextCheckOut.setText("");
        spinnerRoomType.setSelection(0);
        updateAvailableRooms();
    }
}