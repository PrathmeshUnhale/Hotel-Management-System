package com.example.hotelmanagement.activities;

import android.app.DatePickerDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.MenuItem;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.Room;
import com.example.hotelmanagement.Reservation;
import com.example.hotelmanagement.database.AdminRoomDBHelper;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Admin-only activity for booking rooms using SQLite
 */
public class AdminRoomBookingActivity extends BaseActivity {
    private static final String TAG = "AdminRoomBookingActivity";
    
    // UI components
    private EditText etGuestName;
    private EditText etGuestPhone;
    private EditText etGuestEmail;
    private EditText etCheckInDate;
    private EditText etCheckOutDate;
    private Spinner spinnerRoomType;
    private Spinner spinnerRoomNumber;
    private TextView tvRoomDetails;
    private TextView tvTotalAmount;
    private Button btnBookNow;
    
    // Model data
    private List<String> roomTypes;
    private List<Room> availableRooms;
    private Calendar checkInCalendar;
    private Calendar checkOutCalendar;
    private SimpleDateFormat dateFormat;
    private String selectedRoomType;
    private int selectedRoomNumber;
    private double roomRate;
    private int numNights;
    private double totalAmount;
    
    // SQLite helper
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
        
        setContentView(R.layout.activity_room_booking);
        
        try {
            // Initialize SQLite helper
            dbHelper = new AdminRoomDBHelper(this);
            
            // Set title
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Admin Room Booking");
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            }
            
            // Initialize UI components
            initializeViews();
            
            // Setup date pickers
            setupDatePickers();
            
            // Setup room type spinner
            setupRoomTypeSpinner();
            
            // Initialize room numbers (empty initially)
            availableRooms = new ArrayList<>();
            setupRoomNumberSpinner();
            
            // Setup book button
            setupBookButton();
            
            // Initialize model data
            checkInCalendar = Calendar.getInstance();
            checkOutCalendar = Calendar.getInstance();
            checkOutCalendar.add(Calendar.DAY_OF_MONTH, 1);  // Default checkout is tomorrow
            dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            
            // Set initial dates
            etCheckInDate.setText(dateFormat.format(checkInCalendar.getTime()));
            etCheckOutDate.setText(dateFormat.format(checkOutCalendar.getTime()));
            
        } catch (Exception e) {
            Log.e(TAG, "Error initializing activity", e);
            Toast.makeText(this, "Error initializing booking form: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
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
                "Room booking requires admin authentication", 
                Toast.LENGTH_LONG).show();
        finish();
    }
    
    private void initializeViews() {
        etGuestName = findViewById(R.id.etGuestName);
        etGuestPhone = findViewById(R.id.etGuestPhone);
        etGuestEmail = findViewById(R.id.etGuestEmail);
        etCheckInDate = findViewById(R.id.etCheckInDate);
        etCheckOutDate = findViewById(R.id.etCheckOutDate);
        spinnerRoomType = findViewById(R.id.spinnerRoomType);
        spinnerRoomNumber = findViewById(R.id.spinnerRoomNumber);
        tvRoomDetails = findViewById(R.id.tvRoomDetails);
        tvTotalAmount = findViewById(R.id.tvTotalAmount);
        btnBookNow = findViewById(R.id.btnBookNow);
    }
    
    private void setupDatePickers() {
        // Setup check-in date picker
        etCheckInDate.setOnClickListener(v -> {
            final Calendar c = Calendar.getInstance();
            int year = c.get(Calendar.YEAR);
            int month = c.get(Calendar.MONTH);
            int day = c.get(Calendar.DAY_OF_MONTH);
            
            DatePickerDialog datePickerDialog = new DatePickerDialog(this, (view, selectedYear, selectedMonth, selectedDay) -> {
                checkInCalendar.set(Calendar.YEAR, selectedYear);
                checkInCalendar.set(Calendar.MONTH, selectedMonth);
                checkInCalendar.set(Calendar.DAY_OF_MONTH, selectedDay);
                
                etCheckInDate.setText(dateFormat.format(checkInCalendar.getTime()));
                
                // Ensure check-out date is after check-in date
                if (checkOutCalendar.before(checkInCalendar)) {
                    checkOutCalendar.setTimeInMillis(checkInCalendar.getTimeInMillis());
                    checkOutCalendar.add(Calendar.DAY_OF_MONTH, 1);
                    etCheckOutDate.setText(dateFormat.format(checkOutCalendar.getTime()));
                }
                
                // Update available rooms
                updateAvailableRooms();
                calculateNightsAndAmount();
            }, year, month, day);
            
            // Set minimum date to today
            datePickerDialog.getDatePicker().setMinDate(c.getTimeInMillis());
            datePickerDialog.show();
        });
        
        // Setup check-out date picker
        etCheckOutDate.setOnClickListener(v -> {
            final Calendar c = Calendar.getInstance();
            int year = c.get(Calendar.YEAR);
            int month = c.get(Calendar.MONTH);
            int day = c.get(Calendar.DAY_OF_MONTH);
            
            DatePickerDialog datePickerDialog = new DatePickerDialog(this, (view, selectedYear, selectedMonth, selectedDay) -> {
                checkOutCalendar.set(Calendar.YEAR, selectedYear);
                checkOutCalendar.set(Calendar.MONTH, selectedMonth);
                checkOutCalendar.set(Calendar.DAY_OF_MONTH, selectedDay);
                
                etCheckOutDate.setText(dateFormat.format(checkOutCalendar.getTime()));
                
                // Ensure check-out date is after check-in date
                if (checkOutCalendar.before(checkInCalendar)) {
                    Toast.makeText(this, "Check-out date must be after check-in date", Toast.LENGTH_SHORT).show();
                    checkOutCalendar.setTimeInMillis(checkInCalendar.getTimeInMillis());
                    checkOutCalendar.add(Calendar.DAY_OF_MONTH, 1);
                    etCheckOutDate.setText(dateFormat.format(checkOutCalendar.getTime()));
                }
                
                // Update available rooms
                updateAvailableRooms();
                calculateNightsAndAmount();
            }, year, month, day);
            
            // Set minimum date to check-in date
            datePickerDialog.getDatePicker().setMinDate(checkInCalendar.getTimeInMillis());
            datePickerDialog.show();
        });
    }
    
    private void setupRoomTypeSpinner() {
        // Initialize room types
        roomTypes = new ArrayList<>();
        roomTypes.add("Single");
        roomTypes.add("Double");
        roomTypes.add("Deluxe");
        roomTypes.add("Suite");
        
        // Create adapter
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, roomTypes);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRoomType.setAdapter(adapter);
        
        // Setup selection listener
        spinnerRoomType.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
                selectedRoomType = roomTypes.get(position);
                updateAvailableRooms();
            }
            
            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
                selectedRoomType = null;
            }
        });
    }
    
    private void setupRoomNumberSpinner() {
        // Room number adapter (initially empty)
        List<String> roomNumbers = new ArrayList<>();
        roomNumbers.add("Select a room");
        
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, roomNumbers);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRoomNumber.setAdapter(adapter);
        
        // Setup selection listener
        spinnerRoomNumber.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
                if (position > 0 && availableRooms.size() >= position) {
                    Room room = availableRooms.get(position - 1);
                    selectedRoomNumber = room.getRoomNumber();
                    roomRate = room.getPricePerNight();
                    
                    // Update room details and total amount
                    tvRoomDetails.setText(String.format(Locale.getDefault(), 
                            "Room %d: %s (Capacity: %d, Rate: ₹%.2f per night)",
                            room.getRoomNumber(), room.getRoomType(), 
                            room.getCapacity(), room.getPricePerNight()));
                    
                    calculateNightsAndAmount();
                } else {
                    tvRoomDetails.setText("");
                    tvTotalAmount.setText("");
                    selectedRoomNumber = 0;
                    roomRate = 0;
                }
            }
            
            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
                selectedRoomNumber = 0;
                roomRate = 0;
                tvRoomDetails.setText("");
                tvTotalAmount.setText("");
            }
        });
    }
    
    private void updateAvailableRooms() {
        // Show progress dialog
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Checking room availability...");
        progressDialog.setCancelable(false);
        progressDialog.show();
        
        try {
            if (selectedRoomType == null || checkInCalendar == null || checkOutCalendar == null) {
                progressDialog.dismiss();
                return;
            }
            
            // Get available rooms from SQLite
            availableRooms = dbHelper.getAvailableRoomsByType(selectedRoomType);
            
            // Convert to room numbers for spinner
            List<String> roomNumbers = new ArrayList<>();
            roomNumbers.add("Select a room");
            
            for (Room room : availableRooms) {
                roomNumbers.add(String.valueOf(room.getRoomNumber()));
            }
            
            // Update spinner
            ArrayAdapter<String> adapter = new ArrayAdapter<>(
                    this, android.R.layout.simple_spinner_item, roomNumbers);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerRoomNumber.setAdapter(adapter);
            
            if (availableRooms.isEmpty()) {
                // No rooms available
                Toast.makeText(this, 
                        "No " + selectedRoomType + " rooms available for the selected dates", 
                        Toast.LENGTH_SHORT).show();
                btnBookNow.setEnabled(false);
            } else {
                btnBookNow.setEnabled(true);
            }
            
        } catch (Exception e) {
            Log.e(TAG, "Error updating available rooms", e);
            Toast.makeText(this, "Error checking room availability: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        } finally {
            progressDialog.dismiss();
        }
    }
    
    private void calculateNightsAndAmount() {
        if (checkInCalendar == null || checkOutCalendar == null) return;
        
        // Calculate number of nights
        long diffInMillis = checkOutCalendar.getTimeInMillis() - checkInCalendar.getTimeInMillis();
        numNights = (int) (diffInMillis / (24 * 60 * 60 * 1000));
        if (numNights < 1) numNights = 1; // Minimum 1 night
        
        // Calculate total amount
        totalAmount = roomRate * numNights;
        
        // Update UI
        tvTotalAmount.setText(String.format(Locale.getDefault(), 
                "Total: ₹%.2f (₹%.2f x %d nights)", totalAmount, roomRate, numNights));
    }
    
    private void setupBookButton() {
        btnBookNow.setOnClickListener(v -> {
            if (validateInputs()) {
                confirmBooking();
            }
        });
    }
    
    private boolean validateInputs() {
        if (TextUtils.isEmpty(etGuestName.getText())) {
            etGuestName.setError("Guest name is required");
            return false;
        }
        
        if (TextUtils.isEmpty(etGuestPhone.getText())) {
            etGuestPhone.setError("Phone number is required");
            return false;
        }
        
        if (etGuestPhone.getText().length() < 10) {
            etGuestPhone.setError("Enter a valid phone number");
            return false;
        }
        
        if (selectedRoomNumber == 0) {
            Toast.makeText(this, "Please select a room", Toast.LENGTH_SHORT).show();
            return false;
        }
        
        return true;
    }
    
    private void confirmBooking() {
        new AlertDialog.Builder(this)
                .setTitle("Confirm Booking")
                .setMessage("Book room " + selectedRoomNumber + " for " + etGuestName.getText() + "?\n\n" +
                        "Check-in: " + etCheckInDate.getText() + "\n" +
                        "Check-out: " + etCheckOutDate.getText() + "\n" +
                        "Total: ₹" + String.format(Locale.getDefault(), "%.2f", totalAmount))
                .setPositiveButton("Book Now", (dialog, which) -> {
                    createBooking();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
    
    private void createBooking() {
        // Show loading dialog
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Creating booking...");
        progressDialog.setCancelable(false);
        progressDialog.show();
        
        try {
            // Create reservation object
            Reservation reservation = new Reservation();
            reservation.setGuestName(etGuestName.getText().toString());
            reservation.setPhoneNumber(etGuestPhone.getText().toString());
            reservation.setRoomNumber(selectedRoomNumber);
            reservation.setRoomType(selectedRoomType);
            reservation.setCheckInDate(etCheckInDate.getText().toString());
            reservation.setCheckOutDate(etCheckOutDate.getText().toString());
            reservation.setStatus("CONFIRMED");
            reservation.setTotalPrice(totalAmount);
            reservation.setPaymentStatus("PENDING");
            
            // Add reservation to SQLite database
            long reservationId = dbHelper.addReservation(reservation);
            
            if (reservationId != -1) {
                // Update room status to occupied
                dbHelper.updateRoomStatus(selectedRoomNumber, "OCCUPIED");
                
                // Show success message
                progressDialog.dismiss();
                
                new AlertDialog.Builder(this)
                        .setTitle("Booking Successful")
                        .setMessage("Room " + selectedRoomNumber + " has been booked successfully.\n\n" +
                                "Reservation ID: " + reservationId)
                        .setPositiveButton("Done", (dialog, which) -> {
                            finish();
                        })
                        .setCancelable(false)
                        .show();
            } else {
                // Show error message
                progressDialog.dismiss();
                
                new AlertDialog.Builder(this)
                        .setTitle("Booking Failed")
                        .setMessage("Failed to create booking. Please try again.")
                        .setPositiveButton("OK", null)
                        .show();
            }
            
        } catch (Exception e) {
            Log.e(TAG, "Error creating booking", e);
            progressDialog.dismiss();
            
            new AlertDialog.Builder(this)
                    .setTitle("Booking Error")
                    .setMessage("An error occurred: " + e.getMessage())
                    .setPositiveButton("OK", null)
                    .show();
        }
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