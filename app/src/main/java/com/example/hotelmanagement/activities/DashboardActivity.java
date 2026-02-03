package com.example.hotelmanagement.activities;

import static android.content.ContentValues.TAG;
import static com.google.firebase.database.ServerValue.TIMESTAMP;

import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.StaffManagementActivity;
import com.example.hotelmanagement.adapters.BillPrintAdapter;
import com.example.hotelmanagement.adapters.BillItemsAdapter;
import com.example.hotelmanagement.firebase.BillFirebaseHelper;
import com.example.hotelmanagement.firebase.FoodOrderFirebaseHelper;
import com.example.hotelmanagement.firebase.StaffFirebaseHelper;
import com.example.hotelmanagement.fragments.FinanceFragment;
import com.example.hotelmanagement.models.BillModel;
import com.example.hotelmanagement.models.FoodOrderModel;
import com.example.hotelmanagement.models.NoticeModel;
import com.example.hotelmanagement.utils.LanguageChangeListener;
import com.example.hotelmanagement.utils.PdfGenerator;
import com.example.hotelmanagement.utils.ThemeHelper;
import com.example.hotelmanagement.utils.LanguageHelper;
import com.example.hotelmanagement.utils.ViewPrintAdapter;
import com.example.hotelmanagement.utils.PdfDocumentAdapter;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.example.hotelmanagement.utils.PdfHelper;
import com.example.hotelmanagement.utils.BillManager;
import com.example.hotelmanagement.utils.InvoiceManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.List;

import android.graphics.pdf.PdfDocument;
import android.print.PrintManager;
import android.print.PrintJob;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PageRange;
import android.app.ProgressDialog;

import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;

import com.example.hotelmanagement.utils.PDFInvoiceGenerator;

import java.util.UUID;
import com.google.firebase.Timestamp;

import com.example.hotelmanagement.managers.TableRoomManager;
import com.example.hotelmanagement.firebase.TablesFirebaseHelper;
import com.example.hotelmanagement.firebase.RoomsFirebaseHelper;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import com.example.hotelmanagement.database.BillsManager;

public class DashboardActivity extends BaseActivity {

    private StaffFirebaseHelper firebaseHelper;
    private BillFirebaseHelper billFirebaseHelper;
    private BillsManager billsManager;
    private FoodOrderFirebaseHelper foodOrderFirebaseHelper;

    // Add this before processPayment method
    private static final int STORAGE_PERMISSION_CODE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        // Initialize Firebase helpers
        firebaseHelper = new StaffFirebaseHelper(this);
        billFirebaseHelper = new BillFirebaseHelper();
        billsManager = BillsManager.getInstance(this);
        foodOrderFirebaseHelper = new FoodOrderFirebaseHelper(this);

        // Set title
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(getString(R.string.app_name));
        }

        // Initialize cards
        CardView cardStaffManagement = findViewById(R.id.cardStaffManagement);
        CardView cardFoodManagement = findViewById(R.id.cardFoodManagement);
        CardView cardRoomManagement = findViewById(R.id.cardRoomManagement);
        CardView cardViewReservation = findViewById(R.id.cardViewReservation);
        CardView cardNoticeManagement = findViewById(R.id.cardNoticeManagement);
        CardView cardMenuManagement = findViewById(R.id.cardMenuManagement);
        CardView cardBillManagement = findViewById(R.id.cardBillManagement);
        CardView cardStaffAttendance = findViewById(R.id.cardStaffAttendance);
        
        // Hide Menu Management card as its functionality is the same as Food Management
        cardMenuManagement.setVisibility(View.GONE);
        
        // Hide View Reservation card as requested
        cardViewReservation.setVisibility(View.GONE);
        
        // Set click listeners
        cardStaffManagement.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, StaffManagementActivity.class);
            intent.putExtra("isAdmin", true); // Set to true for admin, false for regular staff
            startActivity(intent);
        });

        cardFoodManagement.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, MenuManagementActivity.class);
            startActivity(intent);
        });

        cardRoomManagement.setOnClickListener(v -> {
            // Navigate to Room Management screen
            Intent intent = new Intent(DashboardActivity.this, RoomManagementActivity.class);
            startActivity(intent);
        });
        
        // Add click listener for Notice Management
        cardNoticeManagement.setOnClickListener(v -> {
            showCreateNoticeDialog();
        });
        
        // Add click listener for Bill Management
        cardBillManagement.setOnClickListener(v -> {
            // Show bill management options dialog
            showBillManagementOptions();
        });
        
        // Add click listener for Staff Attendance
        cardStaffAttendance.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, StaffAttendanceActivity.class);
            startActivity(intent);
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.dashboard_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        
        if (id == R.id.menu_theme_settings) {
            showThemeSettingsDialog();
            return true;
        } else if (id == R.id.menu_language_settings) {
            showLanguageSettingsDialog();
            return true;
        } else if (id == R.id.menu_logout) {
            // Handle logout
            Toast.makeText(this, "Logout option clicked", Toast.LENGTH_SHORT).show();
            return true;
        }
        
        return super.onOptionsItemSelected(item);
    }
    
    /**
     * Shows the theme settings dialog
     */
    private void showThemeSettingsDialog() {
        // Inflate the dialog layout
        android.view.View dialogView = getLayoutInflater().inflate(R.layout.dialog_theme_settings, null);
        
        // Get the radio group
        RadioGroup radioGroupTheme = dialogView.findViewById(R.id.radioGroupTheme);
        RadioButton radioSystemDefault = dialogView.findViewById(R.id.radioSystemDefault);
        RadioButton radioLightTheme = dialogView.findViewById(R.id.radioLightTheme);
        RadioButton radioDarkTheme = dialogView.findViewById(R.id.radioDarkTheme);
        RadioButton radioAutoTime = dialogView.findViewById(R.id.radioAutoTime);
        
        // Set the current selection
        int currentThemeMode = ThemeHelper.getThemeMode(this);
        switch (currentThemeMode) {
            case ThemeHelper.MODE_SYSTEM:
                radioSystemDefault.setChecked(true);
                break;
            case ThemeHelper.MODE_LIGHT:
                radioLightTheme.setChecked(true);
                break;
            case ThemeHelper.MODE_DARK:
                radioDarkTheme.setChecked(true);
                break;
            case ThemeHelper.MODE_AUTO_TIME:
                radioAutoTime.setChecked(true);
                break;
        }
        
        // Create and show the dialog
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.theme_settings)
                .setView(dialogView)
                .setPositiveButton(R.string.apply, (dialogInterface, i) -> {
                    // Get the selected theme mode
                    int selectedThemeMode;
                    int checkedRadioButtonId = radioGroupTheme.getCheckedRadioButtonId();
                    
                    if (checkedRadioButtonId == R.id.radioSystemDefault) {
                        selectedThemeMode = ThemeHelper.MODE_SYSTEM;
                    } else if (checkedRadioButtonId == R.id.radioLightTheme) {
                        selectedThemeMode = ThemeHelper.MODE_LIGHT;
                    } else if (checkedRadioButtonId == R.id.radioDarkTheme) {
                        selectedThemeMode = ThemeHelper.MODE_DARK;
                    } else if (checkedRadioButtonId == R.id.radioAutoTime) {
                        selectedThemeMode = ThemeHelper.MODE_AUTO_TIME;
                    } else {
                        // Default to system mode
                        selectedThemeMode = ThemeHelper.MODE_SYSTEM;
                    }
                    
                    // Apply the theme
                    ThemeHelper.setThemeMode(this, selectedThemeMode);
                })
                .setNegativeButton(R.string.cancel, null)
                .create();
                
        dialog.show();
    }
    
    /**
     * Shows the language settings dialog
     */
    private void showLanguageSettingsDialog() {
        // Inflate the dialog layout
        android.view.View dialogView = getLayoutInflater().inflate(R.layout.dialog_language_settings, null);
        
        // Get the radio group
        RadioGroup radioGroupLanguage = dialogView.findViewById(R.id.radioGroupLanguage);
        RadioButton radioSystemLanguage = dialogView.findViewById(R.id.radioSystemLanguage);
        RadioButton radioEnglish = dialogView.findViewById(R.id.radioEnglish);
        RadioButton radioSpanish = dialogView.findViewById(R.id.radioSpanish);
        RadioButton radioFrench = dialogView.findViewById(R.id.radioFrench);
        RadioButton radioMarathi = dialogView.findViewById(R.id.radioMarathi);
        RadioButton radioHindi = dialogView.findViewById(R.id.radioHindi);
        
        // Set the current selection
        String currentLanguage = LanguageHelper.getLanguageCode(this);
        switch (currentLanguage) {
            case LanguageHelper.LANGUAGE_SYSTEM:
                radioSystemLanguage.setChecked(true);
                break;
            case LanguageHelper.LANGUAGE_ENGLISH:
                radioEnglish.setChecked(true);
                break;
            case LanguageHelper.LANGUAGE_SPANISH:
                radioSpanish.setChecked(true);
                break;
            case LanguageHelper.LANGUAGE_FRENCH:
                radioFrench.setChecked(true);
                break;
            case LanguageHelper.LANGUAGE_MARATHI:
                radioMarathi.setChecked(true);
                break;
            case LanguageHelper.LANGUAGE_HINDI:
                radioHindi.setChecked(true);
                break;
        }
        
        // Create and show the dialog
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.language_settings)
                .setView(dialogView)
                .setPositiveButton(R.string.apply, (dialogInterface, i) -> {
                    // Get the selected language
                    String selectedLanguage;
                    int checkedRadioButtonId = radioGroupLanguage.getCheckedRadioButtonId();
                    
                    if (checkedRadioButtonId == R.id.radioSystemLanguage) {
                        selectedLanguage = LanguageHelper.LANGUAGE_SYSTEM;
                    } else if (checkedRadioButtonId == R.id.radioEnglish) {
                        selectedLanguage = LanguageHelper.LANGUAGE_ENGLISH;
                    } else if (checkedRadioButtonId == R.id.radioSpanish) {
                        selectedLanguage = LanguageHelper.LANGUAGE_SPANISH;
                    } else if (checkedRadioButtonId == R.id.radioFrench) {
                        selectedLanguage = LanguageHelper.LANGUAGE_FRENCH;
                    } else if (checkedRadioButtonId == R.id.radioMarathi) {
                        selectedLanguage = LanguageHelper.LANGUAGE_MARATHI;
                    } else if (checkedRadioButtonId == R.id.radioHindi) {
                        selectedLanguage = LanguageHelper.LANGUAGE_HINDI;
                    } else {
                        // Default to system language
                        selectedLanguage = LanguageHelper.LANGUAGE_SYSTEM;
                    }
                    
                    // Update language using BaseActivity method instead of directly updating UI
                    updateLanguage(selectedLanguage);
                    
                    // Inform the user that the language has been changed
                    Toast.makeText(this, R.string.language_applied, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .create();
                
        dialog.show();
    }
    
    /**
     * Updates the UI elements to reflect the currently selected language
     */
    private void updateUILanguage() {
        // Apply the language to the current context
        Context updatedContext = LanguageHelper.applyLanguage(this);
        
        // Update the action bar title
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(getString(R.string.app_name));
        }
        
        // Recreate all menus to refresh their text
        invalidateOptionsMenu();
        
        // Get updated resources
        Resources resources = updatedContext.getResources();
        
        // Update card titles
        updateCardText(R.id.tvStaffManagement, resources.getString(R.string.staff_management));
        updateCardText(R.id.tvFoodManagement, resources.getString(R.string.food_management));
        updateCardText(R.id.tvRoomManagement, resources.getString(R.string.room_management));
        updateCardText(R.id.tvNoticeManagement, resources.getString(R.string.notice_management));
        updateCardText(R.id.tvMenuManagement, resources.getString(R.string.menu_management));
        updateCardText(R.id.tvBillManagement, resources.getString(R.string.bill_management));
        
        // For fragment-based UI, update all visible fragments
        refreshActiveFragments();
    }
    
    /**
     * Helper method to update text for a specific TextView in a card
     */
    private void updateCardText(int textViewId, String newText) {
        android.widget.TextView textView = findViewById(textViewId);
        if (textView != null) {
            textView.setText(newText);
        }
    }
    
    /**
     * Refreshes all currently active fragments
     */
    private void refreshActiveFragments() {
        // Get the FragmentManager
        androidx.fragment.app.FragmentManager fragmentManager = getSupportFragmentManager();
        
        // Get all active fragments
        for (androidx.fragment.app.Fragment fragment : fragmentManager.getFragments()) {
            if (fragment != null && fragment.isAdded()) {
                // If the fragment implements our custom interface, notify it
                if (fragment instanceof LanguageChangeListener) {
                    ((LanguageChangeListener) fragment).onLanguageChanged();
                }
                // For other fragments, try to refresh their views
                else if (fragment.getView() != null) {
                    fragment.getView().invalidate();
                }
            }
        }
    }
    
    /**
     * Shows the dialog to create a new notice
     */
    private void showCreateNoticeDialog() {
        // Inflate the dialog layout
        android.view.View dialogView = getLayoutInflater().inflate(R.layout.dialog_create_notice, null);
        
        // Get dialog views
        TextInputEditText etNoticeTitle = dialogView.findViewById(R.id.etNoticeTitle);
        TextInputEditText etNoticeMessage = dialogView.findViewById(R.id.etNoticeMessage);
        AutoCompleteTextView spinnerNoticeType = dialogView.findViewById(R.id.spinnerNoticeType);
        
        // Setup notice type dropdown
        String[] noticeTypes = getResources().getStringArray(R.array.notice_types);
        String[] noticeTypeValues = getResources().getStringArray(R.array.notice_types_values);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, 
                android.R.layout.simple_dropdown_item_1line, noticeTypes);
        spinnerNoticeType.setAdapter(adapter);
        spinnerNoticeType.setText(noticeTypes[0], false); // Set default to Holiday
        
        // Build and show the dialog
        new MaterialAlertDialogBuilder(this)
                .setTitle("Create New Notice")
                .setView(dialogView)
                .setPositiveButton(R.string.apply, (dialog, which) -> {
                    // Get user input
                    String noticeTitle = etNoticeTitle.getText().toString().trim();
                    String noticeMessage = etNoticeMessage.getText().toString().trim();
                    String noticeTypeDisplay = spinnerNoticeType.getText().toString();
                    
                    // Validate input
                    if (noticeTitle.isEmpty() || noticeMessage.isEmpty() || noticeTypeDisplay.isEmpty()) {
                        Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    
                    // Map displayed type to value
                    String noticeTypeValue = mapNoticeTypeToValue(noticeTypeDisplay, noticeTypes, noticeTypeValues);
                    
                    // Create notice object
                    NoticeModel notice = new NoticeModel(
                            noticeTitle, 
                            noticeMessage, 
                            noticeTypeValue, 
                            "admin", // Hardcoded for now, should be from user authentication
                            "Admin User" // Hardcoded for now, should be from user authentication
                    );
                    
                    // Save notice to Firebase
                    postNotice(notice);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
    
    /**
     * Maps the display text of notice type to its value
     */
    private String mapNoticeTypeToValue(String displayText, String[] displayTypes, String[] valueTypes) {
        for (int i = 0; i < displayTypes.length; i++) {
            if (displayTypes[i].equals(displayText)) {
                return valueTypes[i];
            }
        }
        return "OTHER"; // Default if not found
    }
    
    /**
     * Posts a notice to Firebase
     * @param notice The notice to post
     */
    private void postNotice(NoticeModel notice) {
        firebaseHelper.postNotice(notice, new StaffFirebaseHelper.FirebaseCallback<String>() {
            @Override
            public void onSuccess(String result) {
                Toast.makeText(DashboardActivity.this, 
                        "Notice posted successfully", 
                        Toast.LENGTH_SHORT).show();
            }
            
            @Override
            public void onError(Exception exception) {
                Toast.makeText(DashboardActivity.this, 
                        "Error posting notice: " + exception.getMessage(), 
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Called when the language is changed
     * Updates all UI elements with the new language
     */
    @Override
    protected void onLanguageChanged() {
        super.onLanguageChanged();
        updateUILanguage();
    }

    /**
     * Handles the completed food order by creating a bill
     * This method will be called when a food order is completed and needs to be billed
     * @param foodOrder The completed food order model
     */
    public void handleCompletedFoodOrder(FoodOrderModel foodOrder) {
        // Show bill details dialog for the completed order
        showBillDetailsDialog(foodOrder);
    }

    /**
     * Shows the bill details dialog for a completed food order
     * @param foodOrder The completed food order
     */
    private void showBillDetailsDialog(FoodOrderModel foodOrder) {
        // Inflate the dialog layout
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_bill_details, null);
        
        // Get references to views
        TextView tvOrderId = dialogView.findViewById(R.id.tvOrderId);
        TextView tvTableNumber = dialogView.findViewById(R.id.tvTableNumber);
        TextView tvRoomNumber = dialogView.findViewById(R.id.tvRoomNumber);
        View roomContainer = dialogView.findViewById(R.id.roomContainer);
        TextView tvStaffName = dialogView.findViewById(R.id.tvStaffName);
        RecyclerView recyclerBillItems = dialogView.findViewById(R.id.recyclerBillItems);
        TextView tvSubtotal = dialogView.findViewById(R.id.tvSubtotal);
        TextView tvDiscountAmount = dialogView.findViewById(R.id.tvDiscountAmount);
        TextView tvTaxAmount = dialogView.findViewById(R.id.tvTaxAmount);
        TextView tvTotalAmount = dialogView.findViewById(R.id.tvTotalAmount);
        
        com.google.android.material.slider.Slider sliderDiscount = dialogView.findViewById(R.id.sliderDiscount);
        RadioGroup radioGroupPayment = dialogView.findViewById(R.id.radioGroupPayment);
        TextInputEditText etNotes = dialogView.findViewById(R.id.etNotes);
        Button btnCancel = dialogView.findViewById(R.id.btnCancel);
        Button btnConfirmPayment = dialogView.findViewById(R.id.btnConfirmPayment);
        
        // Set order details with better formatting
        tvOrderId.setText("Order #" + foodOrder.getOrderId().substring(0, Math.min(6, foodOrder.getOrderId().length())));
        tvTableNumber.setText("Table " + foodOrder.getTableNumber());
        
        // Handle room number if available
        if (foodOrder.getRoomNumber() != null && !foodOrder.getRoomNumber().isEmpty()) {
            roomContainer.setVisibility(View.VISIBLE);
            tvRoomNumber.setText("Room " + foodOrder.getRoomNumber());
        } else {
            roomContainer.setVisibility(View.GONE);
        }
        
        // Set staff name
        tvStaffName.setText(foodOrder.getWaiterName() != null ? foodOrder.getWaiterName() : "Unknown Staff");
        
        // Set up RecyclerView for bill items
        recyclerBillItems.setLayoutManager(new LinearLayoutManager(this));
        
        // Ensure the items are displayed correctly
        if (foodOrder.getItems() != null && !foodOrder.getItems().isEmpty()) {
            BillPrintAdapter billItemAdapter = new BillPrintAdapter(this, foodOrder.getItems());
            recyclerBillItems.setAdapter(billItemAdapter);
        } else {
            // Handle case where items might be missing
            Toast.makeText(this, "No items found in this order", Toast.LENGTH_SHORT).show();
        }
        
        // Set initial amounts
        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance();
        double subtotal = foodOrder.getTotalAmount();
        // Using array to work around lambda variable capture limitation
        final double[] discountPercentageRef = {0.0};
        double discountAmount = 0.0;
        double taxAmount = calculateTaxAmount(subtotal - discountAmount);
        double totalAmount = (subtotal - discountAmount) + taxAmount;
        
        // Set initial display values with currency formatting
        tvSubtotal.setText(currencyFormat.format(subtotal));
        tvDiscountAmount.setText(currencyFormat.format(discountAmount));
        tvTaxAmount.setText(currencyFormat.format(taxAmount));
        tvTotalAmount.setText(currencyFormat.format(totalAmount));
        
        // Configure discount slider
        sliderDiscount.setValueFrom(0);
        sliderDiscount.setValueTo(25); // Maximum 25% discount
        sliderDiscount.setValue(0);
        sliderDiscount.setStepSize(1); // 1% increments
        
        // Set up discount slider listener
        sliderDiscount.addOnChangeListener((slider, value, fromUser) -> {
            discountPercentageRef[0] = value;
            // Instead of updating the TextView directly, just log the value
            Log.d("DashboardActivity", "Discount percentage: " + String.format("%.0f%%", discountPercentageRef[0]));
            
            // Calculate new values based on discount
            double newDiscountAmount = (subtotal * discountPercentageRef[0]) / 100.0;
            double newTaxAmount = calculateTaxAmount(subtotal - newDiscountAmount);
            double newTotalAmount = (subtotal - newDiscountAmount) + newTaxAmount;
            
            // Update UI with formatted values
            tvDiscountAmount.setText(currencyFormat.format(newDiscountAmount));
            tvTaxAmount.setText(currencyFormat.format(newTaxAmount));
            tvTotalAmount.setText(currencyFormat.format(newTotalAmount));
        });
        
        // Ensure a payment method is selected by default
        RadioButton defaultPaymentMethod = dialogView.findViewById(R.id.radioCash);
        defaultPaymentMethod.setChecked(true);
        
        // Create the dialog with title
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Food Order Bill")
                .setView(dialogView)
                .setCancelable(false) // Prevent accidental dismissal
                .create();
        
        // Set button click listeners
        btnCancel.setOnClickListener(v -> {
            dialog.dismiss();
        });
        
        btnConfirmPayment.setOnClickListener(v -> {
            // Get selected payment method
            int selectedId = radioGroupPayment.getCheckedRadioButtonId();
            String paymentMethod;
            
            if (selectedId == R.id.radioCash) {
                paymentMethod = "CASH";
            } else if (selectedId == R.id.radioCard) {
                paymentMethod = "CARD";
            } else if (selectedId == R.id.radioPhonePay) {
                paymentMethod = "PHONEPAY";
            } else if (selectedId == R.id.radioGPay) {
                paymentMethod = "GPAY";
            } else {
                paymentMethod = "CASH"; // Default
            }
            
            // Get notes
            String notes = etNotes.getText() != null ? etNotes.getText().toString() : "";
            
            // Process payment with the current slider value
            processPayment(foodOrder, sliderDiscount.getValue(), paymentMethod, notes, dialog);
        });
        
        dialog.show();
    }
    
    private double calculateTaxAmount(double amountAfterDiscount) {
        // Using GST rate of 12% (6% CGST + 6% SGST)
        double cgstRate = 6.0;  // Changed from 9.0% to 6.0%
        double sgstRate = 6.0;  // Changed from 9.0% to 6.0%
        double cgstAmount = amountAfterDiscount * (cgstRate / 100.0);
        double sgstAmount = amountAfterDiscount * (sgstRate / 100.0);
        return cgstAmount + sgstAmount;
    }
    
    /**
     * Checks if the app has storage permissions and requests them if needed
     * @return true if permission is already granted
     */
    private boolean checkStoragePermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            // For Android 10+ we don't need WRITE_EXTERNAL_STORAGE for app-specific files
            return true;
        } else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            if (checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != 
                    android.content.pm.PackageManager.PERMISSION_GRANTED) {
                // Request permission
                requestPermissions(
                    new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE},
                    STORAGE_PERMISSION_CODE
                );
                return false;
            }
        }
        return true;
    }
    
    @Override
    public void onRequestPermissionsResult(int requestCode, @androidx.annotation.NonNull String[] permissions,
                                          @androidx.annotation.NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        
        if (requestCode == STORAGE_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Storage permission granted", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Storage permission denied - cannot generate PDF", Toast.LENGTH_LONG).show();
            }
        }
    }

    /**
     * Processes the payment for a food order and creates a bill
     * @param order The food order to bill
     * @param discountPercentage The discount percentage to apply
     * @param paymentMethod The payment method (CASH, CARD, ONLINE)
     * @param notes Additional payment notes
     * @param dialog The dialog to dismiss after successful processing
     */
    private void processPayment(FoodOrderModel order, double discountPercentage, String paymentMethod, String notes, AlertDialog dialog) {
        try {
            Log.d("DashboardActivity", "Starting payment processing for order: " + order.getOrderId() + 
                  ", discount: " + discountPercentage + "%, method: " + paymentMethod);
            
            // Show a loading indicator
            ProgressDialog progressDialog = new ProgressDialog(this);
            progressDialog.setMessage("Processing payment...");
            progressDialog.setCancelable(false);
            progressDialog.show();
            
            // Calculate subtotal from items to ensure it's accurate
            double subtotal = calculateSubtotal(order.getItems());
            
            // Ensure subtotal is valid
            if (subtotal <= 0) {
                Log.e("DashboardActivity", "Invalid subtotal: " + subtotal + ". Attempting to recalculate.");
                // Recalculate by iterating through each item again with more detailed logging
                subtotal = 0;
                if (order.getItems() != null) {
                    for (Map<String, Object> item : order.getItems()) {
                        try {
                            Number quantityNum = (Number) item.get("quantity");
                            Number priceNum = (Number) item.get("price");
                            String itemName = (String) item.get("name");
                            
                            if (quantityNum != null && priceNum != null) {
                                double quantity = quantityNum.doubleValue();
                                double price = priceNum.doubleValue();
                                double itemTotal = quantity * price;
                                subtotal += itemTotal;
                                Log.d("DashboardActivity", "Item: " + itemName + ", Qty: " + quantity + 
                                     ", Price: " + price + ", Total: " + itemTotal);
                            } else {
                                Log.e("DashboardActivity", "Invalid item data: " + item);
                            }
                        } catch (Exception e) {
                            Log.e("DashboardActivity", "Error calculating item total: " + e.getMessage(), e);
                        }
                    }
                }
                
                if (subtotal <= 0) {
                    // If still invalid, show error and abort
                    progressDialog.dismiss();
                    Toast.makeText(this, "Error: Cannot process payment with zero subtotal", Toast.LENGTH_LONG).show();
                    return;
                }
            }
            
            // Calculate discount
            double discountAmount = (subtotal * discountPercentage) / 100;
            
            // Apply discount to get the amount before tax
            double amountBeforeTax = subtotal - discountAmount;
            
            // Calculate GST - CGST and SGST components (6% each, total 12%)
            double cgstRate = 6.0;  // Changed from 9.0% to 6.0% to use standard 12% tax rate
            double sgstRate = 6.0;  // Changed from 9.0% to 6.0% to use standard 12% tax rate
            double cgstAmount = (amountBeforeTax * cgstRate) / 100;
            double sgstAmount = (amountBeforeTax * sgstRate) / 100;
            double totalGst = cgstAmount + sgstAmount;
            
            // Calculate final total
            double finalTotal = amountBeforeTax + totalGst;

            // Create a bill model
            BillModel bill = new BillModel();
            bill.setBillId(UUID.randomUUID().toString());
            bill.setOrderId(order.getOrderId());
            bill.setItems(order.getItems());
            bill.setTableNumber(order.getTableNumber());
            bill.setRoomNumber(order.getRoomNumber());
            
            // Explicitly mark as a food bill (not a room bill)
            bill.setRoomBill(false);
            
            bill.setSubtotal(subtotal);
            bill.setDiscountPercentage(discountPercentage);
            bill.setDiscountAmount(discountAmount);
            bill.setTaxAmount(totalGst);
            bill.setTotalAmount(finalTotal);
            bill.setPaymentMethod(paymentMethod);
            bill.setPaymentStatus("COMPLETED");
            
            // Set current timestamps
            Timestamp now = Timestamp.now();
            bill.setBillTime(now);
            bill.setPaymentTime(now);
            bill.setTimestamp(now.toDate().getTime());
            
            // Add notes
            bill.setNotes(notes);
            
            // Set staff info
            bill.setStaffId(order.getWaiterId());
            bill.setStaffName(order.getWaiterName());

            // Double-check the calculation
            Log.d("BillCalculation", "Subtotal: " + subtotal);
            Log.d("BillCalculation", "Discount: " + discountAmount + " (" + discountPercentage + "%)");
            Log.d("BillCalculation", "Amount Before Tax: " + amountBeforeTax);
            Log.d("BillCalculation", "CGST: " + cgstAmount + " (" + cgstRate + "%)");
            Log.d("BillCalculation", "SGST: " + sgstAmount + " (" + sgstRate + "%)");
            Log.d("BillCalculation", "Total Tax: " + totalGst);
            Log.d("BillCalculation", "Final Total: " + finalTotal);

            // Verify final total matches calculation
            double verifiedTotal = (subtotal - discountAmount) + totalGst;
            if (Math.abs(finalTotal - verifiedTotal) > 0.01) {
                Log.e("BillCalculation", "Error in calculation! Final total doesn't match components.");
                finalTotal = verifiedTotal;
                bill.setTotalAmount(finalTotal);
            }

            // Log bill details for debug
            logBillDetails(bill);
            
            // Close the progress dialog
            progressDialog.dismiss();
            
            // Triple-verify all bill values are positive and make sense
            boolean billValid = true;
            StringBuilder errorMessage = new StringBuilder("Invalid bill values: ");
            
            if (bill.getSubtotal() <= 0) {
                billValid = false;
                errorMessage.append("Subtotal is zero or negative. ");
            }
            
            if (bill.getTotalAmount() <= 0) {
                billValid = false;
                errorMessage.append("Total amount is zero or negative. ");
            }
            
            if (bill.getTaxAmount() < 0) {
                billValid = false;
                errorMessage.append("Tax amount is negative. ");
            }
            
            if (!billValid) {
                Log.e("DashboardActivity", errorMessage.toString());
                Toast.makeText(this, errorMessage.toString(), Toast.LENGTH_LONG).show();
                // Try one more time to fix values
                verifyBillValues(bill);
                
                // Check again after fixing
                if (bill.getSubtotal() <= 0 || bill.getTotalAmount() <= 0) {
                    Toast.makeText(this, "Cannot process payment with invalid amounts", Toast.LENGTH_LONG).show();
                    return;
                }
            }

            // Create direct invoice - this displays the invoice in a dialog
            createDirectInvoice(bill, dialog);
            
            // First update food order status to mark it as paid
            // This ensures it gets removed from the completed orders list
            order.setStatus("PAID");
            order.setBillId(bill.getBillId());
            order.setPaymentStatus("COMPLETED");
            order.setPaymentMethod(paymentMethod);
            order.setPaymentTime(Timestamp.now());
            
            foodOrderFirebaseHelper.updateFoodOrder(order, new FoodOrderFirebaseHelper.OnOrderOperationListener() {
                @Override
                public void onSuccess(Void aVoid) {
                    Log.d("DashboardActivity", "Food order marked as PAID successfully: " + order.getOrderId());
                    
                    // Now save the bill to Firebase
                    saveBillToFirebase(bill, order);
                }
                
                @Override
                public void onFailure(@NonNull Exception e) {
                    Log.e("DashboardActivity", "Error updating food order status: " + e.getMessage(), e);
                    // Even if the order update fails, still try to save the bill
                    saveBillToFirebase(bill, order);
                    
                    Toast.makeText(DashboardActivity.this, 
                            "Warning: Order status update failed, but payment processed", 
                            Toast.LENGTH_SHORT).show();
                }
            });
            
        } catch (Exception e) {
            Log.e("DashboardActivity", "Error processing payment: " + e.getMessage(), e);
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    
    // Helper method to save bill to both SQLite and Firebase
    private void saveBillToFirebase(BillModel bill, FoodOrderModel order) {
        // First save to SQLite
        billsManager.addBill(bill, new BillsManager.BillCallback() {
            @Override
            public void onSuccess(String billId) {
                Log.d(TAG, "Bill saved to SQLite database: " + billId);
                
                // Then save to Firebase for backward compatibility
                saveBillToFirebaseOnly(bill, order);
            }
            
            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error saving bill to SQLite database: " + e.getMessage(), e);
                
                // Still try to save to Firebase
                saveBillToFirebaseOnly(bill, order);
                
                runOnUiThread(() -> {
                    Toast.makeText(DashboardActivity.this, 
                            "Warning: Failed to save bill locally, but still trying online storage", 
                            Toast.LENGTH_SHORT).show();
                });
            }
        });
    }
    
    // Save bill to Firebase only
    private void saveBillToFirebaseOnly(BillModel bill, FoodOrderModel order) {
        billFirebaseHelper.saveBill(bill, new BillFirebaseHelper.OnBillOperationListener() {
            @Override
            public void onSuccess(String message) {
                Log.d(TAG, "Bill saved successfully to Finance Dashboard: " + bill.getBillId());
                
                // Release the table/room allocation
                TableRoomManager tableRoomManager = TableRoomManager.getInstance(DashboardActivity.this);
                TablesFirebaseHelper tablesFirebaseHelper = new TablesFirebaseHelper(DashboardActivity.this);
                RoomsFirebaseHelper roomsFirebaseHelper = new RoomsFirebaseHelper(DashboardActivity.this);
                
                // Release table if this order had one
                if (order.getTableNumber() != null && !order.getTableNumber().isEmpty()) {
                    // Update in TableRoomManager with more robust method
                    tableRoomManager.forceReleaseTableOrRoom(order.getTableNumber(), true);
                    
                    // Also explicitly update in Firebase
                    tablesFirebaseHelper.updateTableStatus(order.getTableNumber(), false, new TablesFirebaseHelper.TablesCallback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            Log.d(TAG, "Table " + order.getTableNumber() + " marked as available in Firebase");
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            Log.e(TAG, "Error marking table " + order.getTableNumber() + " as available in Firebase", e);
                        }
                    });
                    
                    Log.d(TAG, "Table " + order.getTableNumber() + " force released");
                }
                
                // Release room if this order had one
                if (order.getRoomNumber() != null && !order.getRoomNumber().isEmpty()) {
                    // Update in TableRoomManager with more robust method
                    tableRoomManager.forceReleaseTableOrRoom(order.getRoomNumber(), false);
                    
                    // Also explicitly update in Firebase
                    roomsFirebaseHelper.updateRoomStatus(order.getRoomNumber(), false, new RoomsFirebaseHelper.RoomsCallback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            Log.d(TAG, "Room " + order.getRoomNumber() + " marked as available in Firebase");
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            Log.e(TAG, "Error marking room " + order.getRoomNumber() + " as available in Firebase", e);
                        }
                    });
                    
                    Log.d(TAG, "Room " + order.getRoomNumber() + " force released");
                }
                
                // Notify kitchen about payment completion for order cleanup
                notifyKitchenAboutPayment(order.getOrderId());
                
                // Also notify hospitality staff about payment so they can remove from their list
                sendPaymentCompletionNotifications(order);
                
                // Update UI or show success message if needed
                runOnUiThread(() -> {
                    Toast.makeText(DashboardActivity.this, 
                            "Payment completed and bill saved successfully", 
                            Toast.LENGTH_SHORT).show();
                });
            }
            
            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error saving bill to Finance Dashboard: " + e.getMessage(), e);
                
                runOnUiThread(() -> {
                    Toast.makeText(DashboardActivity.this, 
                            "Warning: Invoice generated but bill saving failed", 
                            Toast.LENGTH_SHORT).show();
                });
            }
        });
    }
    
    // Send payment completion notifications to all relevant staff
    private void sendPaymentCompletionNotifications(FoodOrderModel order) {
        if (order == null || order.getOrderId() == null) return;
        
        try {
            // Send to kitchen staff
            foodOrderFirebaseHelper.addOrderNotification(
                order.getOrderId(),
                "PAYMENT_COMPLETED",
                "Order #" + order.getOrderId().substring(0, 6) + " payment completed. Remove from kitchen view.",
                "kitchen_staff",
                result -> Log.d("DashboardActivity", "Kitchen staff payment notification sent")
            );
            
            // Send to hospitality staff (waiters)
            foodOrderFirebaseHelper.addOrderNotification(
                order.getOrderId(),
                "PAYMENT_COMPLETED",
                "Order #" + order.getOrderId().substring(0, 6) + " has been paid. Bill ID: " + order.getBillId(),
                "waiters",
                result -> Log.d("DashboardActivity", "Hospitality staff payment notification sent")
            );
            
            // Send specific notification to the waiter who handled this order
            if (order.getWaiterId() != null && !order.getWaiterId().isEmpty()) {
                foodOrderFirebaseHelper.addOrderNotification(
                    order.getOrderId(),
                    "PAYMENT_COMPLETED",
                    "Your order #" + order.getOrderId().substring(0, 6) + " has been paid. Thank you!",
                    order.getWaiterId(),
                    result -> Log.d("DashboardActivity", "Waiter-specific payment notification sent")
                );
            }
        } catch (Exception e) {
            Log.e("DashboardActivity", "Error sending payment notifications: " + e.getMessage(), e);
        }
    }

    /**
     * Sends a notification to the kitchen about payment completion
     */
    private void notifyKitchenAboutPayment(String orderId) {
        // Send notification to kitchen staff
        Map<String, Object> notification = new HashMap<>();
        notification.put("type", "PAYMENT_COMPLETED");
        notification.put("orderId", orderId);
        notification.put("timestamp", ServerValue.TIMESTAMP);
        
        FirebaseDatabase.getInstance().getReference()
                .child("kitchen_notifications")
                .push()
                .setValue(notification);
    }

    /**
     * Shows the invoice and provides options to share
     */
    private void showInvoice(BillModel bill) {
        // Generate and share the PDF invoice
        generateAndShareInvoice(bill);
    }

    /**
     * Shows a dialog with bill management options
     */
    private void showBillManagementOptions() {
        try {
            // Create options
            final String[] options = new String[] {
                "Process Food Order Payment",
                "Finance Dashboard"
                // Removed "View All Bills" option to prevent crashes
            };
            
            // Show a dialog with options
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Select Action")
                    .setItems(options, (dialog, which) -> {
                        try {
                            switch (which) {
                                case 0:
                                    // Process Food Order Payment
                                    showCompletedOrders();
                                    break;
                                case 1:
                                    // Show Finance Dashboard - using the improved method
                                    showFinanceFragment();
                                    break;
                                // Removed case 2 for "View All Bills" to prevent crashes
                            }
                        } catch (Exception e) {
                            Log.e("DashboardActivity", "Error handling bill management option: " + e.getMessage(), e);
                            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    })
                    .show();
        } catch (Exception e) {
            Log.e("DashboardActivity", "Error showing bill management options: " + e.getMessage(), e);
            Toast.makeText(this, "Error showing bill management options: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            
            // Direct fallback - try to launch ProcessPaymentActivity directly if dialog fails
            try {
                Toast.makeText(this, "Trying alternative approach...", Toast.LENGTH_SHORT).show();
                showFinanceFragment();
            } catch (Exception fallbackError) {
                Log.e("DashboardActivity", "Even fallback approach failed: " + fallbackError.getMessage(), fallbackError);
                Toast.makeText(this, "Unable to open bill management. Please try again later.", Toast.LENGTH_LONG).show();
            }
        }
    }
    
    /**
     * Displays a list of completed orders and allows the user to select one for processing
     */
    private void showCompletedOrders() {
        // Show loading indicator
        android.app.ProgressDialog progressDialog = new android.app.ProgressDialog(this);
        progressDialog.setTitle("Loading Orders");
        progressDialog.setMessage("Please wait while we fetch completed orders...");
        progressDialog.setCancelable(false);
        progressDialog.show();
        
        try {
            // Fetch completed orders from hospitality staff
            foodOrderFirebaseHelper.getCompletedOrdersFromHospitality(new FoodOrderFirebaseHelper.OrderListCallback() {
                @Override
                public void onOrdersLoaded(java.util.List<FoodOrderModel> orders) {
                    // Dismiss the loading dialog
                    progressDialog.dismiss();
                    
                    try {
                        if (orders == null || orders.isEmpty()) {
                            Toast.makeText(DashboardActivity.this, 
                                    "No completed food orders available for billing", 
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        
                        // Filter out orders that have already been paid
                        List<FoodOrderModel> unpaidCompletedOrders = new ArrayList<>();
                        for (FoodOrderModel order : orders) {
                            // Only include orders that are COMPLETED but not yet PAID
                            if (order.getStatus().equals("COMPLETED")) {
                                unpaidCompletedOrders.add(order);
                            }
                        }
                        
                        if (unpaidCompletedOrders.isEmpty()) {
                            Toast.makeText(DashboardActivity.this, 
                                    "No unpaid completed orders available for billing", 
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        
                        // Create dialog items with order details
                        String[] dialogItems = new String[unpaidCompletedOrders.size()];
                        for (int i = 0; i < unpaidCompletedOrders.size(); i++) {
                            FoodOrderModel order = unpaidCompletedOrders.get(i);
                            String orderId = order.getOrderId().substring(0, Math.min(6, order.getOrderId().length()));
                            String tableNo = order.getTableNumber();
                            String roomInfo = order.getRoomNumber() != null && !order.getRoomNumber().isEmpty() 
                                    ? ", Room: " + order.getRoomNumber() : "";
                            double amount = order.getTotalAmount();
                            int itemCount = order.getItems() != null ? order.getItems().size() : 0;
                            
                            // Format the dialog item text
                            dialogItems[i] = String.format(
                                    "Order #%s - Table: %s%s\nAmount: ₹%.2f - Items: %d", 
                                    orderId, tableNo, roomInfo, amount, itemCount);
                        }
                        
                        // Show dialog with order list for selection
                        new androidx.appcompat.app.AlertDialog.Builder(DashboardActivity.this)
                                .setTitle("Select Order to Process")
                                .setItems(dialogItems, (dialog, which) -> {
                                    // Process the selected order
                                    FoodOrderModel selectedOrder = unpaidCompletedOrders.get(which);
                                    
                                    // Verify the order has necessary data
                                    if (selectedOrder.getItems() == null || selectedOrder.getItems().isEmpty()) {
                                        Toast.makeText(DashboardActivity.this, 
                                                "The selected order has no food items to bill", 
                                                Toast.LENGTH_SHORT).show();
                                        return;
                                    }
                                    
                                    // Process the selected order
                                    handleCompletedFoodOrder(selectedOrder);
                                })
                                .setNegativeButton("Cancel", null)
                                .show();
                    } catch (Exception e) {
                        // Handle any exceptions that occur during processing
                        Toast.makeText(DashboardActivity.this, 
                                "Error processing orders: " + e.getMessage(), 
                                Toast.LENGTH_LONG).show();
                        Log.e("DashboardActivity", "Error processing orders: " + e.getMessage(), e);
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    // Dismiss the loading dialog
                    progressDialog.dismiss();
                    
                    // Catch any exceptions thrown during the entire process
                    Toast.makeText(DashboardActivity.this, 
                            "Error fetching orders: " + e.getMessage(), 
                            Toast.LENGTH_LONG).show();
                    Log.e("DashboardActivity", "Error fetching orders: " + e.getMessage(), e);
                }
            });
        } catch (Exception e) {
            // Dismiss the loading dialog
            progressDialog.dismiss();
            
            // Catch any exceptions thrown during the entire process
            Toast.makeText(this, 
                    "Error loading orders: " + e.getMessage(), 
                    Toast.LENGTH_LONG).show();
            Log.e("DashboardActivity", "Error loading orders: " + e.getMessage(), e);
        }
    }

    private void showFinanceFragment() {
        try {
            // Create a simple intent to launch the Finance Dashboard
            Intent intent = new Intent(this, FinanceDashboardActivity.class);
            // Don't use any special flags - keep it simple
            startActivity(intent);
            
            Log.d("DashboardActivity", "Launching Finance Dashboard");
        } catch (Exception e) {
            Log.e("DashboardActivity", "Error launching Finance Dashboard: " + e.getMessage(), e);
            Toast.makeText(this, "Error opening Finance Dashboard: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Debug utility method to dump bill information to the logs
     * This helps diagnose issues with bill generation and processing
     */
    private void logBillDetails(BillModel bill) {
        Log.d("BillDebug", "======= BILL DETAILS =======");
        Log.d("BillDebug", "Bill ID: " + bill.getBillId());
        Log.d("BillDebug", "Order ID: " + bill.getOrderId());
        Log.d("BillDebug", "Table Number: " + bill.getTableNumber());
        Log.d("BillDebug", "Room Number: " + (bill.getRoomNumber() != null ? bill.getRoomNumber() : "N/A"));
        Log.d("BillDebug", "Staff: " + (bill.getStaffName() != null ? bill.getStaffName() : "Unknown"));
        Log.d("BillDebug", "Items Count: " + (bill.getItems() != null ? bill.getItems().size() : 0));
        Log.d("BillDebug", "Subtotal: " + bill.getSubtotal());
        Log.d("BillDebug", "Discount: " + bill.getDiscountAmount() + " (" + bill.getDiscountPercentage() + "%)");
        Log.d("BillDebug", "Tax: " + bill.getTaxAmount() + " (CGST: " + bill.getCgstAmount() + ", SGST: " + bill.getSgstAmount() + ")");
        Log.d("BillDebug", "Total Amount: " + bill.getTotalAmount());
        Log.d("BillDebug", "Payment Method: " + bill.getPaymentMethod());
        Log.d("BillDebug", "Payment Status: " + bill.getPaymentStatus());
        Log.d("BillDebug", "Bill Time: " + (bill.getBillTime() != null ? bill.getBillTime().toDate() : "N/A"));
        Log.d("BillDebug", "Payment Time: " + (bill.getPaymentTime() != null ? bill.getPaymentTime().toDate() : "N/A"));
        Log.d("BillDebug", "===========================");
    }

    // Add this method to calculate subtotal
    private double calculateSubtotal(List<Map<String, Object>> items) {
        double subtotal = 0.0;
        if (items != null) {
            for (Map<String, Object> item : items) {
                try {
                    // Get quantity and price from the item map
                    long quantity = (long) item.get("quantity");
                    double price;
                    Object priceObj = item.get("price");
                    
                    // Handle price which might be stored as Long or Double
                    if (priceObj instanceof Long) {
                        price = ((Long) priceObj).doubleValue();
                    } else if (priceObj instanceof Double) {
                        price = (Double) priceObj;
                    } else {
                        Log.e(TAG, "Invalid price format for item: " + item.get("name"));
                        continue;
                    }

                    // Calculate item total and add to subtotal
                    double itemTotal = quantity * price;
                    subtotal += itemTotal;
                    
                } catch (Exception e) {
                    Log.e(TAG, "Error calculating item total: " + e.getMessage());
                }
            }
        }
        return subtotal;
    }

    // Add after successful payment processing
    private void generateAndShareInvoice(BillModel bill) {
        try {
            ProgressDialog progressDialog = new ProgressDialog(this);
            progressDialog.setMessage("Generating invoice...");
            progressDialog.show();

            // Verify and log values before PDF generation for debugging
            Log.d(TAG, "Generating PDF with values:");
            Log.d(TAG, "Subtotal: " + bill.getSubtotal());
            Log.d(TAG, "Discount: " + bill.getDiscountAmount() + " (" + bill.getDiscountPercentage() + "%)");
            Log.d(TAG, "CGST: " + bill.getCgstAmount() + " (" + bill.getCgstRate() + "%)");
            Log.d(TAG, "SGST: " + bill.getSgstAmount() + " (" + bill.getSgstRate() + "%)");
            Log.d(TAG, "Total Tax: " + bill.getTaxAmount());
            Log.d(TAG, "Final Total: " + bill.getTotalAmount());
            
            // Ensure required fields are set
            if (bill.getBusinessName() == null) bill.setBusinessName("HOTEL MANAGEMENT");
            if (bill.getBusinessAddress() == null) bill.setBusinessAddress("123 Main Street, City, India");
            if (bill.getBusinessPhone() == null) bill.setBusinessPhone("+91-234-567-8901");
            if (bill.getGstNumber() == null) {
                if (bill.getBusinessGSTIN() != null) {
                    bill.setGstNumber(bill.getBusinessGSTIN());
                } else {
                    bill.setGstNumber("22AAAAA0000A1Z5");
                }
            }
            if (bill.getTimestamp() == 0) bill.setTimestamp(System.currentTimeMillis());
            
            // Verify bill values for consistent calculations
            verifyBillValues(bill);

            // Generate PDF
            PDFInvoiceGenerator pdfGenerator = new PDFInvoiceGenerator(this);
            File pdfFile = pdfGenerator.generateInvoice(bill);

            // Share PDF
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("application/pdf");
            Uri uri = androidx.core.content.FileProvider.getUriForFile(
                this,
                getApplicationContext().getPackageName() + ".provider",
                pdfFile
            );
            shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            
            progressDialog.dismiss();
            startActivity(Intent.createChooser(shareIntent, "Share Invoice"));

        } catch (IOException e) {
            Log.e(TAG, "Error generating PDF: I/O exception", e);
            Toast.makeText(this, "Failed to generate invoice: File error", 
                Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e(TAG, "Error generating PDF", e);
            Toast.makeText(this, "Failed to generate invoice: " + e.getMessage(), 
                Toast.LENGTH_SHORT).show();
        }
    }
    
    // Method to verify and fix bill values if needed
    private void verifyBillValues(BillModel bill) {
        // Check for valid subtotal
        if (bill.getSubtotal() <= 0 && bill.getItems() != null && !bill.getItems().isEmpty()) {
            // Calculate subtotal from items
            double subtotal = 0.0;
            for (Map<String, Object> item : bill.getItems()) {
                try {
                    Number quantityNum = (Number) item.get("quantity");
                    Number priceNum = (Number) item.get("price");
                    
                    if (quantityNum != null && priceNum != null) {
                        double quantity = quantityNum.doubleValue();
                        double price = priceNum.doubleValue();
                        subtotal += (quantity * price);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error calculating item total", e);
                }
            }
            bill.setSubtotal(subtotal);
            Log.d(TAG, "Recalculated subtotal: " + subtotal);
        }
        
        // Ensure discount is correctly applied
        double discountAmount = bill.getSubtotal() * (bill.getDiscountPercentage() / 100.0);
        if (Math.abs(bill.getDiscountAmount() - discountAmount) > 0.01) {
            bill.setDiscountAmount(discountAmount);
            Log.d(TAG, "Fixed discount amount: " + discountAmount);
        }
        
        // Verify tax calculation is correct (6% CGST + 6% SGST = 12% total)
        double amountAfterDiscount = bill.getSubtotal() - bill.getDiscountAmount();
        double cgstAmount = amountAfterDiscount * (bill.getCgstRate() / 100.0);
        double sgstAmount = amountAfterDiscount * (bill.getSgstRate() / 100.0);
        
        if (Math.abs(bill.getCgstAmount() - cgstAmount) > 0.01) {
            bill.setCgstAmount(cgstAmount);
            Log.d(TAG, "Fixed CGST amount: " + cgstAmount);
        }
        
        if (Math.abs(bill.getSgstAmount() - sgstAmount) > 0.01) {
            bill.setSgstAmount(sgstAmount);
            Log.d(TAG, "Fixed SGST amount: " + sgstAmount);
        }
        
        double totalTax = cgstAmount + sgstAmount;
        if (Math.abs(bill.getTaxAmount() - totalTax) > 0.01) {
            bill.setTaxAmount(totalTax);
            Log.d(TAG, "Fixed tax amount: " + totalTax);
        }
        
        // Verify total amount
        double finalTotal = amountAfterDiscount + totalTax;
        if (Math.abs(bill.getTotalAmount() - finalTotal) > 0.01) {
            bill.setTotalAmount(finalTotal);
            Log.d(TAG, "Fixed total amount: " + finalTotal);
        }
    }
    
    /**
     * Creates and displays an invoice directly in a dialog
     * @param bill The bill to create invoice for
     * @param dialogToClose Optional dialog to close before showing the invoice
     */
    private void createDirectInvoice(BillModel bill, AlertDialog dialogToClose) {
        try {
            // Dismiss payment dialog if it exists
            if (dialogToClose != null && dialogToClose.isShowing()) {
                dialogToClose.dismiss();
            }
            
            // Create a view for the receipt
            View invoiceView = InvoiceManager.createInvoiceView(this, bill);
            
            // Get the button container
            LinearLayout buttonContainer = invoiceView.findViewById(R.id.buttonContainer);
            if (buttonContainer == null) {
                Log.e("DashboardActivity", "Button container not found in invoice view");
                Toast.makeText(this, "Error: Button container not found", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Get share button from the layout
            Button btnShareInvoice = invoiceView.findViewById(R.id.btnShareInvoice);
            
            // If the button doesn't exist, create it
            if (btnShareInvoice == null) {
                Log.d("DashboardActivity", "Creating new share button");
                btnShareInvoice = new Button(this);
                btnShareInvoice.setId(R.id.btnShareInvoice);
                btnShareInvoice.setText("SHARE INVOICE PDF");
                btnShareInvoice.setTextColor(0xFFFFFFFF); // White text
                btnShareInvoice.setPadding(12, 12, 12, 12);
                
                // Try to apply background drawable if exists
                try {
                    btnShareInvoice.setBackgroundResource(R.drawable.button_share_pdf);
                } catch (Exception e) {
                    btnShareInvoice.setBackgroundColor(0xFF4CAF50); // Green background
                }
                
                // Set layout parameters
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                btnShareInvoice.setLayoutParams(params);
                
                // Add to container
                buttonContainer.addView(btnShareInvoice);
            }
            
            // Make sure the button container is visible
            buttonContainer.setVisibility(View.VISIBLE);
            
            // Set click listener for the share button
            btnShareInvoice.setOnClickListener(v -> {
                try {
                    // Generate and share the PDF invoice
                    generateAndShareInvoice(bill);
                } catch (Exception e) {
                    Log.e("DashboardActivity", "Error sharing invoice: " + e.getMessage(), e);
                    Toast.makeText(this, "Error sharing invoice: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
            
            // Show the invoice in a dialog with scrolling enabled
            AlertDialog.Builder builder = new AlertDialog.Builder(this)
                    .setTitle("Payment Successful")
                    .setView(invoiceView)
                    .setPositiveButton("Close", null);
            
            AlertDialog alertDialog = builder.create();
            alertDialog.show();
            
            // Allow the dialog to be resized for better scrolling
            if (alertDialog.getWindow() != null) {
                alertDialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, 
                                               ViewGroup.LayoutParams.WRAP_CONTENT);
            }
            
        } catch (Exception e) {
            Log.e("DashboardActivity", "Error creating direct invoice: " + e.getMessage(), e);
            Toast.makeText(this, "Error creating invoice: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
} 