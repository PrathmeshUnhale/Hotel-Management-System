package com.example.hotelmanagement.activities;

import android.app.DatePickerDialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.firebase.RoomBookingFirebaseHelper;
import com.example.hotelmanagement.managers.TableRoomManager;
import com.example.hotelmanagement.models.RoomBookingModel;
import com.example.hotelmanagement.models.RoomModel;
import com.example.hotelmanagement.services.BackgroundBookingService;
import com.google.firebase.Timestamp;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

public class RoomBookingActivity extends BaseActivity {
    private static final String TAG = "RoomBookingActivity";
    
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
    private List<String> availableRoomNumbers;
    private Calendar checkInCalendar;
    private Calendar checkOutCalendar;
    private SimpleDateFormat dateFormat;
    private String selectedRoomType;
    private String selectedRoomNumber;
    private double roomRate;
    private int numNights;
    private double totalAmount;
    
    // Firebase helpers
    private RoomBookingFirebaseHelper bookingHelper;
    private TableRoomManager tableRoomManager;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_room_booking);
        
        try {
            // Initialize Firebase helpers
            bookingHelper = new RoomBookingFirebaseHelper(this);
            tableRoomManager = TableRoomManager.getInstance(this);
            
            // Set title
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Room Booking");
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            }
            
            // Initialize UI components
            initializeViews();
            
            // Setup date pickers
            setupDatePickers();
            
            // Setup room type spinner
            setupRoomTypeSpinner();
            
            // Initialize room numbers (empty initially)
            availableRoomNumbers = new ArrayList<>();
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
            
            // Initialize hotel rooms in Firebase (if not already done)
            initializeHotelRooms();
        } catch (Exception e) {
            Log.e(TAG, "Error initializing RoomBookingActivity: " + e.getMessage(), e);
            Toast.makeText(this, "Error initializing booking system. Please try again later.", Toast.LENGTH_LONG).show();
        }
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
        etCheckInDate.setOnClickListener(v -> showDatePicker(true));
        etCheckOutDate.setOnClickListener(v -> showDatePicker(false));
        
        // Initialize date format
        dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        
        // Initialize calendars if not already set
        if (checkInCalendar == null) {
            checkInCalendar = Calendar.getInstance();
        }
        if (checkOutCalendar == null) {
            checkOutCalendar = Calendar.getInstance();
            checkOutCalendar.add(Calendar.DAY_OF_MONTH, 1);  // Default checkout is tomorrow
        }
        
        // Set default dates
        etCheckInDate.setText(dateFormat.format(checkInCalendar.getTime()));
        etCheckOutDate.setText(dateFormat.format(checkOutCalendar.getTime()));
    }
    
    private void showDatePicker(final boolean isCheckIn) {
        final Calendar calendar = isCheckIn ? checkInCalendar : checkOutCalendar;
        
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    // Create a new calendar instance to avoid reference issues
                    Calendar selectedCal = Calendar.getInstance();
                    selectedCal.set(Calendar.YEAR, year);
                    selectedCal.set(Calendar.MONTH, month);
                    selectedCal.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    selectedCal.set(Calendar.HOUR_OF_DAY, 12); // Set to noon to avoid time issues
                    selectedCal.set(Calendar.MINUTE, 0);
                    selectedCal.set(Calendar.SECOND, 0);
                    selectedCal.set(Calendar.MILLISECOND, 0);
                    
                    if (isCheckIn) {
                        // Update check-in calendar
                        checkInCalendar = selectedCal;
                        etCheckInDate.setText(dateFormat.format(checkInCalendar.getTime()));
                        
                        // Ensure checkout is after checkin (at least 1 day later)
                        if (checkOutCalendar.before(checkInCalendar) || 
                            dateFormat.format(checkInCalendar.getTime()).equals(dateFormat.format(checkOutCalendar.getTime()))) {
                            checkOutCalendar = (Calendar) checkInCalendar.clone();
                            checkOutCalendar.add(Calendar.DAY_OF_MONTH, 1);
                            etCheckOutDate.setText(dateFormat.format(checkOutCalendar.getTime()));
                        }
                    } else {
                        // Update check-out calendar
                        checkOutCalendar = selectedCal;
                        etCheckOutDate.setText(dateFormat.format(checkOutCalendar.getTime()));
                    }
                    
                    // Calculate number of nights and update UI
                    calculateNightsAndAmount();
                    
                    // Refresh available rooms for selected dates
                    updateAvailableRooms();
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        
        // Set min date to today for check-in
        if (isCheckIn) {
            Calendar minDate = Calendar.getInstance();
            minDate.set(Calendar.HOUR_OF_DAY, 0);
            minDate.set(Calendar.MINUTE, 0);
            minDate.set(Calendar.SECOND, 0);
            minDate.set(Calendar.MILLISECOND, 0);
            datePickerDialog.getDatePicker().setMinDate(minDate.getTimeInMillis());
        } else {
            // Set min date to check-in date + 1 day for check-out
            Calendar minDate = (Calendar) checkInCalendar.clone();
            minDate.add(Calendar.DAY_OF_MONTH, 1);
            datePickerDialog.getDatePicker().setMinDate(minDate.getTimeInMillis());
        }
        
        datePickerDialog.show();
    }
    
    private void setupRoomTypeSpinner() {
        roomTypes = new ArrayList<>();
        roomTypes.add("Standard Room");
        roomTypes.add("Deluxe Room");
        roomTypes.add("Suite");
        
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, roomTypes);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRoomType.setAdapter(adapter);
        
        spinnerRoomType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // Remember previous selection to detect actual changes
                String previousRoomType = selectedRoomType;
                
                // Update room type based on selection
                switch (position) {
                    case 0:
                        selectedRoomType = RoomModel.TYPE_STANDARD;
                        roomRate = RoomModel.PRICE_STANDARD;
                        break;
                    case 1:
                        selectedRoomType = RoomModel.TYPE_DELUXE;
                        roomRate = RoomModel.PRICE_DELUXE;
                        break;
                    case 2:
                        selectedRoomType = RoomModel.TYPE_SUITE;
                        roomRate = RoomModel.PRICE_SUITE;
                        break;
                    default:
                        selectedRoomType = RoomModel.TYPE_STANDARD;
                        roomRate = RoomModel.PRICE_STANDARD;
                }
                
                // Only update if room type actually changed
                if (previousRoomType == null || !previousRoomType.equals(selectedRoomType)) {
                    Log.d(TAG, "Room type changed from " + previousRoomType + " to " + selectedRoomType);
                    
                    // Update room details
                    updateRoomDetails();
                    
                    // Calculate total amount
                    calculateNightsAndAmount();
                    
                    // Update available rooms for this type
                    updateAvailableRooms();
                }
            }
            
            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Default to Standard if nothing selected
                selectedRoomType = RoomModel.TYPE_STANDARD;
                roomRate = RoomModel.PRICE_STANDARD;
                updateRoomDetails();
            }
        });
    }
    
    private void setupRoomNumberSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, availableRoomNumbers);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRoomNumber.setAdapter(adapter);
        
        spinnerRoomNumber.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (availableRoomNumbers.size() > 0) {
                    selectedRoomNumber = availableRoomNumbers.get(position);
                }
            }
            
            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Do nothing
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
                // If any required data is missing, just use default rooms
                updateRoomNumbersWithDefaults();
                progressDialog.dismiss();
                return;
            }
            
            // Convert dates to Timestamps for Firebase
            Timestamp checkInTimestamp = new Timestamp(checkInCalendar.getTime());
            Timestamp checkOutTimestamp = new Timestamp(checkOutCalendar.getTime());
            
            // Get all rooms of the selected type
            bookingHelper.getAvailableRooms(selectedRoomType, new RoomBookingFirebaseHelper.BookingCallback<List<RoomModel>>() {
                @Override
                public void onSuccess(List<RoomModel> rooms) {
                    Log.d(TAG, "Found " + rooms.size() + " rooms of type " + selectedRoomType);
                    
                    // Clear previous room numbers
                    availableRoomNumbers.clear();
                    
                    // Process each room
                    final AtomicInteger roomsToCheck = new AtomicInteger(rooms.size());
                    if (roomsToCheck.get() == 0) {
                        // No rooms found, update spinner with empty list
                        updateRoomNumberSpinner(progressDialog);
                        return;
                    }
                    
                    // For each room, check availability for selected dates
                    for (RoomModel room : rooms) {
                        final String roomNumber = room.getRoomNumber();
                        
                        // Skip rooms that are not available (maintenance, etc.)
                        if (!room.getStatus().equals(RoomModel.STATUS_AVAILABLE)) {
                            if (roomsToCheck.decrementAndGet() == 0) {
                                // This was the last room to check
                                updateRoomNumberSpinner(progressDialog);
                            }
                            continue;
                        }
                        
                        // Check if this room is available for the selected dates
                        bookingHelper.isRoomAvailableForDates(
                                roomNumber, 
                                checkInTimestamp, 
                                checkOutTimestamp, 
                                new RoomBookingFirebaseHelper.BookingCallback<Boolean>() {
                                    @Override
                                    public void onSuccess(Boolean isAvailable) {
                                        if (isAvailable) {
                                            // Room is available, add to list
                                            availableRoomNumbers.add(roomNumber);
                                            Log.d(TAG, "Room " + roomNumber + " is available");
                                        } else {
                                            Log.d(TAG, "Room " + roomNumber + " is not available");
                                        }
                                        
                                        // Decrement counter and update UI if all rooms checked
                                        if (roomsToCheck.decrementAndGet() == 0) {
                                            // This was the last room to check
                                            updateRoomNumberSpinner(progressDialog);
                                        }
                                    }
                                    
                                    @Override
                                    public void onError(Exception e) {
                                        Log.e(TAG, "Error checking room availability: " + e.getMessage(), e);
                                        
                                        // Decrement counter and update UI if all rooms checked
                                        if (roomsToCheck.decrementAndGet() == 0) {
                                            // This was the last room to check
                                            updateRoomNumberSpinner(progressDialog);
                                        }
                                    }
                                });
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    Log.e(TAG, "Error fetching rooms: " + e.getMessage(), e);
                    Toast.makeText(RoomBookingActivity.this, 
                            "Failed to fetch rooms: " + e.getMessage(), 
                            Toast.LENGTH_SHORT).show();
                    
                    // Use default room numbers
                    updateRoomNumbersWithDefaults();
                    
                    // Dismiss progress dialog
                    progressDialog.dismiss();
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error in updateAvailableRooms: " + e.getMessage(), e);
            
            // Use default room numbers
            updateRoomNumbersWithDefaults();
            
            // Dismiss progress dialog
            progressDialog.dismiss();
        }
    }
    
    private void updateRoomNumberSpinner(ProgressDialog progressDialog) {
        runOnUiThread(() -> {
            try {
                // Sort room numbers
                if (availableRoomNumbers.size() > 0) {
                    availableRoomNumbers.sort((s1, s2) -> {
                        try {
                            int n1 = Integer.parseInt(s1);
                            int n2 = Integer.parseInt(s2);
                            return Integer.compare(n1, n2);
                        } catch (NumberFormatException e) {
                            return s1.compareTo(s2);
                        }
                    });
                    
                    // Save the selected room number for restoration
                    String previousSelected = selectedRoomNumber;
                    
                    // Update adapter with new room numbers
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(
                            RoomBookingActivity.this, 
                            android.R.layout.simple_spinner_item, 
                            availableRoomNumbers);
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    spinnerRoomNumber.setAdapter(adapter);
                    
                    // Restore selected room if possible
                    if (previousSelected != null && availableRoomNumbers.contains(previousSelected)) {
                        int position = availableRoomNumbers.indexOf(previousSelected);
                        spinnerRoomNumber.setSelection(position);
                    } else if (availableRoomNumbers.size() > 0) {
                        // Select first available room
                        selectedRoomNumber = availableRoomNumbers.get(0);
                        spinnerRoomNumber.setSelection(0);
                    }
                    
                    // Enable the spinner and Book Now button
                    spinnerRoomNumber.setEnabled(true);
                    btnBookNow.setEnabled(true);
                } else {
                    // No rooms available
                    availableRoomNumbers.add("No rooms available");
                    
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(
                            RoomBookingActivity.this, 
                            android.R.layout.simple_spinner_item, 
                            availableRoomNumbers);
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    spinnerRoomNumber.setAdapter(adapter);
                    
                    // Disable the spinner and Book Now button
                    spinnerRoomNumber.setEnabled(false);
                    btnBookNow.setEnabled(false);
                    
                    selectedRoomNumber = null;
                    
                    Toast.makeText(RoomBookingActivity.this, 
                            "No rooms available for the selected dates", 
                            Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Log.e(TAG, "Error updating room spinner: " + e.getMessage(), e);
            }
            
            // Dismiss progress dialog
            if (progressDialog != null && progressDialog.isShowing()) {
                progressDialog.dismiss();
            }
        });
    }
    
    private void updateRoomNumbersWithDefaults() {
        try {
            // Clear and repopulate with defaults based on room type
            availableRoomNumbers.clear();
            
            if (selectedRoomType == null) {
                // Default to standard room type if not set
                selectedRoomType = RoomModel.TYPE_STANDARD;
            }
            
            // Add default room numbers based on type
            switch (selectedRoomType) {
                case RoomModel.TYPE_STANDARD:
                    // Add standard room numbers (101-110)
                    for (int i = 1; i <= 10; i++) {
                        availableRoomNumbers.add("10" + i);
                    }
                    break;
                case RoomModel.TYPE_DELUXE:
                    // Add deluxe room numbers (201-205)
                    for (int i = 1; i <= 5; i++) {
                        availableRoomNumbers.add("20" + i);
                    }
                    break;
                case RoomModel.TYPE_SUITE:
                    // Add suite room numbers (301-305)
                    for (int i = 1; i <= 5; i++) {
                        availableRoomNumbers.add("30" + i);
                    }
                    break;
            }
            
            // Save selected room number for restoration
            String previousSelected = selectedRoomNumber;
            
            // Update adapter
            ArrayAdapter<String> adapter = new ArrayAdapter<>(
                    this, android.R.layout.simple_spinner_item, availableRoomNumbers);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerRoomNumber.setAdapter(adapter);
            
            // Restore selection if possible
            if (previousSelected != null && availableRoomNumbers.contains(previousSelected)) {
                int position = availableRoomNumbers.indexOf(previousSelected);
                spinnerRoomNumber.setSelection(position);
            } else if (!availableRoomNumbers.isEmpty()) {
                selectedRoomNumber = availableRoomNumbers.get(0);
                spinnerRoomNumber.setSelection(0);
            }
            
            // Update room details based on selected room and type
            updateRoomDetails();
            
            // Enable the spinner and Book Now button if rooms are available
            spinnerRoomNumber.setEnabled(!availableRoomNumbers.isEmpty());
            btnBookNow.setEnabled(!availableRoomNumbers.isEmpty());
            
            // Show a note indicating these are tentative options
            Toast.makeText(this, 
                    "Showing default room options. Actual availability may vary.", 
                    Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e(TAG, "Error setting default room numbers: " + e.getMessage(), e);
        }
    }
    
    private void updateRoomDetails() {
        if (selectedRoomType == null) return;
        
        String details = "";
        
        switch (selectedRoomType) {
            case RoomModel.TYPE_STANDARD:
                details = "Standard Room:\n" +
                        "- Rate: ₹" + RoomModel.PRICE_STANDARD + " per night\n" +
                        "- Max Occupancy: 2 persons\n" +
                        "- Amenities: TV, AC, Wi-Fi, Attached Bathroom\n" +
                        "- Room Size: 250 sq. ft.";
                break;
            case RoomModel.TYPE_DELUXE:
                details = "Deluxe Room:\n" +
                        "- Rate: ₹" + RoomModel.PRICE_DELUXE + " per night\n" +
                        "- Max Occupancy: 3 persons\n" +
                        "- Amenities: TV, AC, Wi-Fi, Mini Refrigerator, Tea/Coffee Maker, Attached Bathroom\n" +
                        "- Room Size: 350 sq. ft.";
                break;
            case RoomModel.TYPE_SUITE:
                details = "Suite:\n" +
                        "- Rate: ₹" + RoomModel.PRICE_SUITE + " per night\n" +
                        "- Max Occupancy: 4 persons\n" +
                        "- Amenities: TV, AC, Wi-Fi, Mini Refrigerator, Tea/Coffee Maker, Kitchenette, Living Area, Dining Area, Attached Bathroom with Bathtub\n" +
                        "- Room Size: 500 sq. ft.";
                break;
        }
        
        tvRoomDetails.setText(details);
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
        
        if (availableRoomNumbers.isEmpty()) {
            Toast.makeText(this, "No rooms available for the selected dates", Toast.LENGTH_SHORT).show();
            return false;
        }
        
        if (selectedRoomNumber == null) {
            Toast.makeText(this, "Please select a room", Toast.LENGTH_SHORT).show();
            return false;
        }
        
        return true;
    }
    
    private void confirmBooking() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Confirm Booking");
        builder.setMessage("Guest: " + etGuestName.getText().toString() + "\n" +
                "Room Type: " + roomTypes.get(spinnerRoomType.getSelectedItemPosition()) + "\n" +
                "Room Number: " + selectedRoomNumber + "\n" +
                "Check-in: " + etCheckInDate.getText().toString() + "\n" +
                "Check-out: " + etCheckOutDate.getText().toString() + "\n" +
                "Nights: " + numNights + "\n" +
                "Total Amount: ₹" + totalAmount);
        
        builder.setPositiveButton("Confirm", (dialog, which) -> createBooking());
        builder.setNegativeButton("Cancel", null);
        
        builder.create().show();
    }
    
    private void createBooking() {
        // Show loading dialog
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Creating booking...");
        progressDialog.setCancelable(false);
        progressDialog.show();
        
        try {
            // Create booking model
            Timestamp checkIn = new Timestamp(checkInCalendar.getTime());
            Timestamp checkOut = new Timestamp(checkOutCalendar.getTime());
            
            RoomBookingModel booking = new RoomBookingModel(
                    etGuestName.getText().toString(),
                    etGuestPhone.getText().toString(),
                    selectedRoomNumber,
                    selectedRoomType,
                    checkIn,
                    checkOut
            );
            
            // Set additional details
            booking.setGuestEmail(etGuestEmail.getText().toString());
            booking.setRoomRate(roomRate);
            booking.setNumNights(numNights);
            booking.setTotalAmount(totalAmount);
            
            // Add a timeout handler to dismiss dialog if operation takes too long
            final Handler timeoutHandler = new Handler();
            final Runnable timeoutRunnable = () -> {
                if (progressDialog.isShowing()) {
                    progressDialog.dismiss();
                    // Try background booking when timeout occurs
                    startBackgroundBooking(booking);
                    Toast.makeText(RoomBookingActivity.this, 
                            "Booking process is taking longer than expected. We'll notify you when it's complete.", 
                            Toast.LENGTH_LONG).show();
                }
            };
            
            // Set a 10-second timeout
            timeoutHandler.postDelayed(timeoutRunnable, 10000);
            
            // Track retry attempts
            final AtomicInteger retryCount = new AtomicInteger(0);
            final int MAX_RETRIES = 2;
            
            // Create a recursive retry function
            final RoomBookingFirebaseHelper.BookingCallback<String> bookingCallback = new RoomBookingFirebaseHelper.BookingCallback<String>() {
                @Override
                public void onSuccess(String bookingId) {
                    // Cancel timeout
                    timeoutHandler.removeCallbacks(timeoutRunnable);
                    
                    // Safely dismiss dialog
                    if (progressDialog != null && progressDialog.isShowing()) {
                        progressDialog.dismiss();
                    }
                    
                    // Show success dialog
                    runOnUiThread(() -> {
                        AlertDialog.Builder builder = new AlertDialog.Builder(RoomBookingActivity.this);
                        builder.setTitle("Booking Successful");
                        builder.setMessage("Your booking has been confirmed!\n\n" +
                                "Booking ID: " + bookingId + "\n" +
                                "Room Number: " + selectedRoomNumber + "\n" +
                                "Check-in: " + etCheckInDate.getText().toString());
                        
                        builder.setPositiveButton("View Bookings", (dialog, which) -> {
                            // Navigate to ViewReservation activity
                            Intent intent = new Intent(RoomBookingActivity.this, ViewReservation.class);
                            startActivity(intent);
                            finish();
                        });
                        
                        builder.setNegativeButton("Back to Room Management", (dialog, which) -> {
                            finish();
                        });
                        
                        builder.setCancelable(false);
                        builder.create().show();
                    });
                }
                
                @Override
                public void onError(Exception e) {
                    // Log the error
                    Log.e(TAG, "Error creating booking (attempt " + retryCount.get() + "): " + e.getMessage(), e);
                    
                    // Check if we should retry
                    if (retryCount.incrementAndGet() <= MAX_RETRIES) {
                        Log.d(TAG, "Retrying booking creation (attempt " + retryCount.get() + ")");
                        // Short delay before retry
                        new Handler().postDelayed(() -> 
                            bookingHelper.createBooking(booking, this), 1000);
                        return;
                    }
                    
                    // Cancel timeout
                    timeoutHandler.removeCallbacks(timeoutRunnable);
                    
                    // Safely dismiss dialog
                    if (progressDialog != null && progressDialog.isShowing()) {
                        progressDialog.dismiss();
                    }
                    
                    // Try background booking
                    startBackgroundBooking(booking);
                    
                    // Show error to user
                    runOnUiThread(() -> {
                        Toast.makeText(RoomBookingActivity.this, 
                                "Couldn't complete booking immediately. We'll process your booking in the background and notify you when complete.", 
                                Toast.LENGTH_LONG).show();
                    });
                }
            };
            
            // Start the booking process
            bookingHelper.createBooking(booking, bookingCallback);
        } catch (Exception e) {
            // Handle any exceptions during the booking creation process
            Log.e(TAG, "Error in createBooking: " + e.getMessage(), e);
            
            // Safely dismiss dialog
            if (progressDialog != null && progressDialog.isShowing()) {
                progressDialog.dismiss();
            }
            
            // Show error to user
            Toast.makeText(this, 
                    "Failed to create booking: " + e.getMessage(), 
                    Toast.LENGTH_LONG).show();
        }
    }
    
    /**
     * Start a background booking process when the main one fails or times out
     */
    private void startBackgroundBooking(RoomBookingModel booking) {
        try {
            // Create or get a WorkManager instance
            Intent serviceIntent = new Intent(this, BackgroundBookingService.class);
            serviceIntent.putExtra("booking_data", booking.toMap().toString());
            serviceIntent.putExtra("guest_name", booking.getGuestName());
            serviceIntent.putExtra("room_number", booking.getRoomNumber());
            startService(serviceIntent);
            
            // Show a notification that booking will be processed in background
            Toast.makeText(this, 
                    "Your booking will be processed in the background. You'll receive a notification when complete.", 
                    Toast.LENGTH_LONG).show();
                
            // Go back to previous screen
            finish();
        } catch (Exception e) {
            Log.e(TAG, "Error starting background booking: " + e.getMessage(), e);
            Toast.makeText(this, 
                    "Could not start background booking process. Please try again later.", 
                    Toast.LENGTH_LONG).show();
        }
    }
    
    private void initializeHotelRooms() {
        try {
            bookingHelper.initializeHotelRooms(new RoomBookingFirebaseHelper.BookingCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    Log.d(TAG, "Hotel rooms initialized successfully");
                    // Update available rooms with default room type
                    updateAvailableRooms();
                }
                
                @Override
                public void onError(Exception e) {
                    Log.e(TAG, "Error initializing hotel rooms: " + e.getMessage(), e);
                    // Try to use default rooms anyway
                    updateRoomNumbersWithDefaults();
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error in initializeHotelRooms: " + e.getMessage(), e);
            updateRoomNumbersWithDefaults();
        }
    }
    
    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
} 