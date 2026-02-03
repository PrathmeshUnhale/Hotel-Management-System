package com.example.hotelmanagement.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.Reservation;
import com.example.hotelmanagement.Room;
import com.example.hotelmanagement.database.AdminRoomDBHelper;
import com.example.hotelmanagement.database.BillsManager;
import com.example.hotelmanagement.models.BillModel;
import com.example.hotelmanagement.utils.RoomInvoicePDFGenerator;
import com.example.hotelmanagement.firebase.BillFirebaseHelper;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.IOException;
import java.text.NumberFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Activity for handling room checkouts and payments
 */
public class RoomCheckoutActivity extends AppCompatActivity {

    private static final String TAG = "RoomCheckoutActivity";
    private AdminRoomDBHelper dbHelper;
    private BillsManager billsManager;
    private Reservation reservation;
    private Room room;
    
    // UI Components
    private TextView tvRoomNumber;
    private TextView tvGuestName;
    private TextView tvRoomType;
    private TextView tvCheckInDate;
    private TextView tvCheckOutDate;
    private TextView tvNights;
    private TextView tvRoomRate;
    private TextView tvSubtotal;
    private EditText etDiscount;
    private TextView tvTotal;
    private Spinner spinnerPaymentMethod;
    private Button btnApplyDiscount;
    private Button btnGenerateBill;
    private Button btnProcessPayment;
    
    // Variables for calculations
    private double roomRatePerNight;
    private int numberOfNights;
    private double subtotal;
    private double discountAmount;
    private double totalAmount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_room_checkout);
        
        // Set up action bar
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Room Checkout");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        
        // Initialize DB helpers
        dbHelper = new AdminRoomDBHelper(this);
        billsManager = BillsManager.getInstance(this);
        
        // Get reservation and room details from intent
        int reservationId = getIntent().getIntExtra("RESERVATION_ID", 0);
        int roomNumber = getIntent().getIntExtra("ROOM_NUMBER", 0);
        
        if (reservationId <= 0 || roomNumber <= 0) {
            Toast.makeText(this, "Error: Invalid reservation or room", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        
        // Load data
        loadReservationAndRoom(reservationId, roomNumber);
        
        // Initialize UI
        initializeViews();
        setupListeners();
        populateUI();
    }
    
    private void loadReservationAndRoom(int reservationId, int roomNumber) {
        // Load reservation by ID
        reservation = dbHelper.getReservationById(reservationId);
        
        // Load room by number
        room = dbHelper.getRoomByNumber(roomNumber);
        
        if (reservation == null || room == null) {
            Toast.makeText(this, "Error: Could not find reservation or room details", Toast.LENGTH_SHORT).show();
            finish();
        }
    }
    
    private void initializeViews() {
        tvRoomNumber = findViewById(R.id.tvRoomNumber);
        tvGuestName = findViewById(R.id.tvGuestName);
        tvRoomType = findViewById(R.id.tvRoomType);
        tvCheckInDate = findViewById(R.id.tvCheckInDate);
        tvCheckOutDate = findViewById(R.id.tvCheckOutDate);
        tvNights = findViewById(R.id.tvNights);
        tvRoomRate = findViewById(R.id.tvRoomRate);
        tvSubtotal = findViewById(R.id.tvSubtotal);
        etDiscount = findViewById(R.id.etDiscount);
        tvTotal = findViewById(R.id.tvTotal);
        spinnerPaymentMethod = findViewById(R.id.spinnerPaymentMethod);
        btnApplyDiscount = findViewById(R.id.btnApplyDiscount);
        btnGenerateBill = findViewById(R.id.btnGenerateBill);
        btnProcessPayment = findViewById(R.id.btnProcessPayment);
        
        // Set up payment method spinner
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.payment_methods, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPaymentMethod.setAdapter(adapter);
    }
    
    private void setupListeners() {
        btnApplyDiscount.setOnClickListener(v -> applyDiscount());
        btnGenerateBill.setOnClickListener(v -> generateBill());
        btnProcessPayment.setOnClickListener(v -> processPayment());
    }
    
    private void populateUI() {
        if (reservation == null || room == null) return;
        
        tvRoomNumber.setText("Room " + room.getRoomNumber());
        tvGuestName.setText(reservation.getGuestName());
        tvRoomType.setText(room.getRoomType());
        tvCheckInDate.setText(reservation.getCheckInDate());
        tvCheckOutDate.setText(reservation.getCheckOutDate());
        
        // Calculate number of nights
        numberOfNights = calculateNights(reservation.getCheckInDate(), reservation.getCheckOutDate());
        tvNights.setText(String.valueOf(numberOfNights));
        
        // Get room rate
        roomRatePerNight = room.getPricePerNight();
        tvRoomRate.setText(String.format("$%.2f", roomRatePerNight));
        
        // Calculate subtotal
        subtotal = roomRatePerNight * numberOfNights;
        tvSubtotal.setText(String.format("$%.2f", subtotal));
        
        // Initial total (no discount yet)
        totalAmount = subtotal;
        tvTotal.setText(String.format("$%.2f", totalAmount));
    }
    
    private int calculateNights(String checkInDate, String checkOutDate) {
        try {
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Date dateIn = dateFormat.parse(checkInDate);
            Date dateOut = dateFormat.parse(checkOutDate);
            
            if (dateIn != null && dateOut != null) {
                long diffInMillis = dateOut.getTime() - dateIn.getTime();
                return (int) TimeUnit.DAYS.convert(diffInMillis, TimeUnit.MILLISECONDS);
            }
        } catch (ParseException e) {
            e.printStackTrace();
        }
        
        // Default to 1 night if we can't calculate
        return 1;
    }
    
    private void applyDiscount() {
        try {
            double discountPercent = Double.parseDouble(etDiscount.getText().toString());
            
            if (discountPercent < 0 || discountPercent > 100) {
                Toast.makeText(this, "Discount must be between 0 and 100", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Calculate discount amount
            discountAmount = (discountPercent / 100) * subtotal;
            
            // Calculate new total
            totalAmount = subtotal - discountAmount;
            tvTotal.setText(String.format("$%.2f", totalAmount));
            
            Toast.makeText(this, "Discount applied", Toast.LENGTH_SHORT).show();
            
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Please enter a valid discount percentage", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void generateBill() {
        StringBuilder billContent = new StringBuilder();
        
        // Format bill
        billContent.append("======= HOTEL INVOICE =======\n\n");
        billContent.append("Room: ").append(room.getRoomNumber()).append(" (").append(room.getRoomType()).append(")\n");
        billContent.append("Guest: ").append(reservation.getGuestName()).append("\n");
        billContent.append("Phone: ").append(reservation.getPhoneNumber()).append("\n\n");
        
        billContent.append("Check-in Date: ").append(reservation.getCheckInDate()).append("\n");
        billContent.append("Check-out Date: ").append(reservation.getCheckOutDate()).append("\n");
        billContent.append("Number of Nights: ").append(numberOfNights).append("\n\n");
        
        billContent.append("Room Rate per Night: $").append(String.format("%.2f", roomRatePerNight)).append("\n");
        billContent.append("Subtotal: $").append(String.format("%.2f", subtotal)).append("\n");
        
        if (discountAmount > 0) {
            billContent.append("Discount: $").append(String.format("%.2f", discountAmount)).append("\n");
        }
        
        billContent.append("\nTotal Amount: $").append(String.format("%.2f", totalAmount)).append("\n\n");
        billContent.append("Payment Method: ").append(spinnerPaymentMethod.getSelectedItem().toString()).append("\n");
        billContent.append("Date: ").append(new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date())).append("\n\n");
        billContent.append("Thank you for staying with us!");
        
        // Show bill in dialog
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Room Invoice");
        builder.setMessage(billContent.toString());
        builder.setPositiveButton("OK", null);
        builder.show();
    }
    
    private void processPayment() {
        String paymentMethod = spinnerPaymentMethod.getSelectedItem().toString();
        
        // Create a BillModel for the room checkout
        BillModel bill = createRoomBill(paymentMethod);
        
        // Update reservation payment status
        reservation.setPaymentStatus("PAID");
        dbHelper.updateReservationPaymentStatus(reservation.getId(), "PAID");
        
        // Save to SQLite database for offline access using BillsManager
        billsManager.addBill(bill, new BillsManager.BillCallback() {
            @Override
            public void onSuccess(String billId) {
                Log.d(TAG, "Bill saved to SQLite database: " + billId);
                
                // Show success message with options to view invoice and share as PDF
                showPaymentSuccessDialog(bill, paymentMethod);
            }
            
            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Failed to save bill to SQLite database", e);
                Toast.makeText(RoomCheckoutActivity.this, 
                    "There was an issue saving the bill data locally. Some finance data might be unavailable offline.", 
                    Toast.LENGTH_SHORT).show();
                
                // Still show success dialog as the payment was processed
                showPaymentSuccessDialog(bill, paymentMethod);
            }
        });
        
        // Also save to Firebase for backward compatibility
        BillFirebaseHelper billFirebaseHelper = new BillFirebaseHelper();
        billFirebaseHelper.saveBill(bill, new BillFirebaseHelper.OnBillOperationListener() {
            @Override
            public void onSuccess(String message) {
                Log.d(TAG, "Bill saved to Firebase Realtime Database: " + bill.getBillId());
            }
            
            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Failed to save bill to Firebase Realtime Database", e);
                Toast.makeText(RoomCheckoutActivity.this, 
                    "Bill may not appear correctly in the online Finance Dashboard", 
                    Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    /**
     * Shows success dialog after payment processing
     */
    private void showPaymentSuccessDialog(BillModel bill, String paymentMethod) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Payment Processed");
        builder.setMessage("Payment of $" + String.format("%.2f", totalAmount) + 
                " has been processed via " + paymentMethod + ".\n\nThank you!");
        
        // Add buttons for invoice actions
        builder.setPositiveButton("View Invoice", (dialog, which) -> {
            // Show detailed invoice
            showInvoiceDialog(bill);
        });
        
        builder.setNegativeButton("Back to Rooms", (dialog, which) -> {
            // Return to room management
            setResult(RESULT_OK);
            finish();
        });
        
        builder.setNeutralButton("Share as PDF", (dialog, which) -> {
            // Generate and share PDF
            generateAndSharePdf(bill);
        });
        
        builder.setCancelable(false);
        builder.show();
    }
    
    /**
     * Creates a BillModel object from the room checkout data
     */
    private BillModel createRoomBill(String paymentMethod) {
        BillModel bill = new BillModel();
        
        // Set unique bill ID
        bill.setBillId(java.util.UUID.randomUUID().toString());
        
        // Set room information
        bill.setRoomBill(true);
        bill.setRoomNumber(String.valueOf(room.getRoomNumber()));
        bill.setRoomType(room.getRoomType());
        
        // Set guest information
        bill.setGuestName(reservation.getGuestName());
        
        // Set booking ID if available
        bill.setBookingId(String.valueOf(reservation.getId()));
        
        // Set dates and duration
        try {
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Date checkInDate = dateFormat.parse(reservation.getCheckInDate());
            Date checkOutDate = dateFormat.parse(reservation.getCheckOutDate());
            
            if (checkInDate != null && checkOutDate != null) {
                bill.setCheckInDate(new com.google.firebase.Timestamp(checkInDate));
                bill.setCheckOutDate(new com.google.firebase.Timestamp(checkOutDate));
                
                // Calculate days stayed
                long diffInMillies = Math.abs(checkOutDate.getTime() - checkInDate.getTime());
                int days = (int) TimeUnit.DAYS.convert(diffInMillies, TimeUnit.MILLISECONDS);
                // Ensure minimum 1 day
                bill.setDaysStayed(Math.max(1, days));
            }
        } catch (ParseException e) {
            Log.e("RoomCheckout", "Error parsing dates: " + e.getMessage());
            // Default to 1 day if calculation fails
            bill.setDaysStayed(1);
        }
        
        // Set bill amounts
        bill.setSubtotal(subtotal);
        bill.setDiscountPercentage(discountAmount > 0 ? (discountAmount / subtotal) * 100 : 0);
        bill.setDiscountAmount(discountAmount);
        bill.setTotalAmount(totalAmount);
        
        // Standardize payment method name to match what finance dashboard expects
        String standardizedPaymentMethod;
        if (paymentMethod.toUpperCase().contains("CASH")) {
            standardizedPaymentMethod = "CASH";
        } else if (paymentMethod.toUpperCase().contains("CARD") || 
                  paymentMethod.toUpperCase().contains("CREDIT") || 
                  paymentMethod.toUpperCase().contains("DEBIT")) {
            standardizedPaymentMethod = "CARD";
        } else if (paymentMethod.toUpperCase().contains("MOBILE") || 
                  paymentMethod.toUpperCase().contains("ONLINE") ||
                  paymentMethod.toUpperCase().contains("UPI")) {
            standardizedPaymentMethod = "ONLINE";
        } else {
            standardizedPaymentMethod = "CASH"; // Default to CASH if not recognized
        }
        
        // Set payment information
        bill.setPaymentMethod(standardizedPaymentMethod);
        bill.setPaymentStatus("COMPLETED");
        bill.setTimestamp(System.currentTimeMillis());
        bill.setBillTime(com.google.firebase.Timestamp.now());
        bill.setPaymentTime(com.google.firebase.Timestamp.now());
        
        // Set business information
        bill.setBusinessName("HOTEL MANAGEMENT");
        bill.setBusinessAddress("123 Main Street, City, India");
        bill.setBusinessGSTIN("22AAAAA0000A1Z5");
        bill.setBusinessPhone("+91-234-567-8901");
        bill.setBusinessEmail("info@hotelmanagement.com");
        
        // Set standard GST rates (you can adjust as needed)
        bill.setCgstRate(6.0);
        bill.setSgstRate(6.0);
        
        // Calculate GST amounts (if applicable)
        double amountAfterDiscount = subtotal - discountAmount;
        double cgstAmount = amountAfterDiscount * (bill.getCgstRate() / 100.0);
        double sgstAmount = amountAfterDiscount * (bill.getSgstRate() / 100.0);
        bill.setCgstAmount(cgstAmount);
        bill.setSgstAmount(sgstAmount);
        bill.setTaxAmount(cgstAmount + sgstAmount);
        
        // Create items list similar to food items
        java.util.List<java.util.Map<String, Object>> items = new java.util.ArrayList<>();
        java.util.Map<String, Object> roomItem = new java.util.HashMap<>();
        roomItem.put("name", room.getRoomType() + " Room: " + room.getRoomNumber());
        roomItem.put("quantity", (double) numberOfNights);
        roomItem.put("price", roomRatePerNight);
        items.add(roomItem);
        bill.setItems(items);
        
        // Add to Firebase directly to ensure it appears in the Room Bills section
        com.google.firebase.firestore.FirebaseFirestore.getInstance()
            .collection("bills")
            .document(bill.getBillId())
            .set(bill)
            .addOnSuccessListener(aVoid -> {
                Log.d("RoomCheckout", "Room bill added to Firestore: " + bill.getBillId());
            })
            .addOnFailureListener(e -> {
                Log.e("RoomCheckout", "Error adding room bill to Firestore", e);
            });
        
        return bill;
    }
    
    /**
     * Shows a detailed invoice dialog with options to print or share
     */
    private void showInvoiceDialog(BillModel bill) {
        // Create a formatted invoice
        StringBuilder invoiceText = new StringBuilder();
        
        // Header
        invoiceText.append(bill.getBusinessName()).append("\n");
        invoiceText.append(bill.getBusinessAddress()).append("\n");
        invoiceText.append("GSTIN: ").append(bill.getBusinessGSTIN()).append("\n");
        invoiceText.append("Tel: ").append(bill.getBusinessPhone()).append("\n\n");
        
        // Invoice details
        String billId = bill.getBillId() != null ? bill.getBillId() : "Unknown";
        if (billId.length() > 8) billId = billId.substring(0, 8);
        
        invoiceText.append("INVOICE #").append(billId).append("\n");
        
        // Format date
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault());
        String dateText = dateFormat.format(new Date(bill.getTimestamp()));
        invoiceText.append("Date: ").append(dateText).append("\n\n");
        
        // Guest Details
        invoiceText.append("Guest: ").append(bill.getGuestName()).append("\n");
        if (reservation.getPhoneNumber() != null) {
            invoiceText.append("Phone: ").append(reservation.getPhoneNumber()).append("\n");
        }
        invoiceText.append("\n");
        
        // Room Details
        invoiceText.append("Room: ").append(bill.getRoomNumber()).append(" (").append(bill.getRoomType()).append(")\n");
        invoiceText.append("Check-in: ").append(reservation.getCheckInDate()).append("\n");
        invoiceText.append("Check-out: ").append(reservation.getCheckOutDate()).append("\n");
        invoiceText.append("Nights: ").append(numberOfNights).append("\n\n");
        
        // Items header
        invoiceText.append("ITEM                       QTY   PRICE     TOTAL\n");
        invoiceText.append("---------------------------------------------\n");
        
        // Items
        if (bill.getItems() != null) {
            java.text.NumberFormat currencyFormat = java.text.NumberFormat.getCurrencyInstance(new java.util.Locale("en", "IN"));
            for (java.util.Map<String, Object> item : bill.getItems()) {
                String name = (String) item.get("name");
                Double quantity = ((Number) item.get("quantity")).doubleValue();
                Double price = ((Number) item.get("price")).doubleValue();
                Double total = price * quantity;
                
                // Format each line
                invoiceText.append(String.format("%-25s %3.0f   %-8s %s\n",
                        truncateString(name, 25),
                        quantity,
                        currencyFormat.format(price),
                        currencyFormat.format(total)));
            }
        }
        
        invoiceText.append("---------------------------------------------\n\n");
        
        // Totals
        java.text.NumberFormat currencyFormat = java.text.NumberFormat.getCurrencyInstance(new java.util.Locale("en", "IN"));
        invoiceText.append(String.format("%-33s %s\n", "Subtotal:", currencyFormat.format(bill.getSubtotal())));
        
        if (bill.getDiscountAmount() > 0) {
            invoiceText.append(String.format("%-33s %s (%.1f%%)\n", "Discount:",
                    currencyFormat.format(bill.getDiscountAmount()),
                    bill.getDiscountPercentage()));
        }
        
        // Tax details
        invoiceText.append(String.format("%-33s %s\n", "CGST (" + bill.getCgstRate() + "%):",
                currencyFormat.format(bill.getCgstAmount())));
        invoiceText.append(String.format("%-33s %s\n", "SGST (" + bill.getSgstRate() + "%):",
                currencyFormat.format(bill.getSgstAmount())));
        
        invoiceText.append("---------------------------------------------\n");
        invoiceText.append(String.format("%-33s %s\n\n", "TOTAL:", currencyFormat.format(bill.getTotalAmount())));
        
        // Payment info
        invoiceText.append("Payment Method: ").append(bill.getPaymentMethod()).append("\n");
        invoiceText.append("Payment Status: ").append(bill.getPaymentStatus()).append("\n\n");
        
        // Footer
        invoiceText.append("Thank you for staying with us!\n");
        invoiceText.append("We hope to see you again soon.");
        
        // Create a custom dialog with buttons
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_invoice_detail, null);
        TextView tvInvoice = dialogView.findViewById(R.id.tvInvoiceDetail);
        Button btnPrint = dialogView.findViewById(R.id.btnPrintInvoice);
        Button btnShare = dialogView.findViewById(R.id.btnShareInvoice);
        
        tvInvoice.setText(invoiceText.toString());
        
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Room Invoice")
                .setView(dialogView)
                .setPositiveButton("Close", null)
                .create();
        
        dialog.show();
        
        // Set button click listeners
        btnPrint.setOnClickListener(v -> {
            try {
                // Generate PDF and print
                RoomInvoicePDFGenerator generator = new RoomInvoicePDFGenerator(this);
                generator.generatePdfInvoice(bill, true);
            } catch (Exception e) {
                Toast.makeText(this, "Error generating invoice: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
        
        btnShare.setOnClickListener(v -> {
            // Generate and share PDF
            generateAndSharePdf(bill);
        });
    }
    
    /**
     * Generate and share a PDF invoice
     */
    private void generateAndSharePdf(BillModel bill) {
        try {
            // Show progress dialog
            android.app.ProgressDialog progressDialog = new android.app.ProgressDialog(this);
            progressDialog.setMessage("Generating room invoice...");
            progressDialog.show();
            
            // Generate PDF
            RoomInvoicePDFGenerator pdfGenerator = 
                    new RoomInvoicePDFGenerator(this);
            pdfGenerator.generatePdfInvoice(bill, false);
            
            progressDialog.dismiss();
        } catch (Exception e) {
            Toast.makeText(this, "Error generating PDF: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * Helper method to truncate strings with ellipsis
     */
    private String truncateString(String str, int maxLength) {
        if (str.length() <= maxLength) {
            return str;
        }
        return str.substring(0, maxLength - 3) + "...";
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