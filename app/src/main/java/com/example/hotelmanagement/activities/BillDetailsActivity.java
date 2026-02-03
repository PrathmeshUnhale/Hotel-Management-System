package com.example.hotelmanagement.activities;

import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.BillItemsAdapter;
import com.example.hotelmanagement.firebase.BillFirebaseHelper;
import com.example.hotelmanagement.firebase.BillFirebaseHelper.OnBillFetchedListener;
import com.example.hotelmanagement.models.BillModel;
import com.example.hotelmanagement.utils.CurrencyUtils;
import com.example.hotelmanagement.utils.PDFInvoiceGenerator;
import com.google.android.material.progressindicator.CircularProgressIndicator;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class BillDetailsActivity extends AppCompatActivity {

    private static final String TAG = "BillDetailsActivity";
    
    // UI Components
    private TextView tvBillId, tvBillDate, tvTableNumber, tvRoomNumber, tvWaiterName;
    private TextView tvSubtotal, tvDiscount, tvTaxRate, tvTaxAmount, tvTotal;
    private TextView tvPaymentMethod, tvPaymentStatus, tvCGST, tvSGST;
    private RecyclerView recyclerViewItems;
    private Button btnPrint, btnShare;
    private CircularProgressIndicator progressIndicator;
    private CardView cardBillDetails, cardBillItems, cardPaymentDetails;
    
    // Data
    private BillFirebaseHelper billFirebaseHelper;
    private BillModel currentBill;
    private String billId;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bill_details);
        
        // Initialize Firebase helper
        billFirebaseHelper = new BillFirebaseHelper();
        
        // Set up toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setTitle("Bill Details");
        }
        
        // Get bill ID from intent
        if (getIntent() != null && getIntent().hasExtra("bill_id")) {
            billId = getIntent().getStringExtra("bill_id");
        }
        
        if (billId == null || billId.isEmpty()) {
            Toast.makeText(this, "Invalid bill ID", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        
        // Initialize UI components
        initializeViews();
        
        // Load bill details
        loadBillDetails();
    }
    
    private void initializeViews() {
        // Bill details
        tvBillId = findViewById(R.id.tvBillId);
        tvBillDate = findViewById(R.id.tvBillDate);
        tvTableNumber = findViewById(R.id.tvTableNumber);
        tvRoomNumber = findViewById(R.id.tvRoomNumber);
        tvWaiterName = findViewById(R.id.tvWaiterName);
        
        // Bill amounts
        tvSubtotal = findViewById(R.id.tvSubtotal);
        tvDiscount = findViewById(R.id.tvDiscount);
        tvTaxRate = findViewById(R.id.tvTaxRate);
        tvTaxAmount = findViewById(R.id.tvTaxAmount);
        tvTotal = findViewById(R.id.tvTotal);
        tvCGST = findViewById(R.id.tvCGST);
        tvSGST = findViewById(R.id.tvSGST);
        
        // Payment details
        tvPaymentMethod = findViewById(R.id.tvPaymentMethod);
        tvPaymentStatus = findViewById(R.id.tvPaymentStatus);
        
        // Items recycler view
        recyclerViewItems = findViewById(R.id.recyclerViewBillItems);
        recyclerViewItems.setLayoutManager(new LinearLayoutManager(this));
        
        // Buttons
        btnPrint = findViewById(R.id.btnPrint);
        btnShare = findViewById(R.id.btnShare);
        
        // Progress indicator
        progressIndicator = findViewById(R.id.progressIndicator);
        
        // Cards
        cardBillDetails = findViewById(R.id.cardBillDetails);
        cardBillItems = findViewById(R.id.cardBillItems);
        cardPaymentDetails = findViewById(R.id.cardPaymentDetails);
        
        // Hide content initially
        cardBillDetails.setVisibility(View.GONE);
        cardBillItems.setVisibility(View.GONE);
        cardPaymentDetails.setVisibility(View.GONE);
        
        // Set button click listeners
        btnPrint.setOnClickListener(v -> printBill());
        btnShare.setOnClickListener(v -> shareBill());
    }
    
    private void loadBillDetails() {
        progressIndicator.setVisibility(View.VISIBLE);
        
        billFirebaseHelper.getBillById(billId, new BillFirebaseHelper.OnBillFetchedListener() {
            @Override
            public void onBillFetched(BillModel bill) {
                progressIndicator.setVisibility(View.GONE);
                
                if (bill != null) {
                    currentBill = bill;
                    displayBillDetails();
                } else {
                    Toast.makeText(BillDetailsActivity.this, "Bill not found", Toast.LENGTH_SHORT).show();
                    finish();
                }
            }

            @Override
            public void onError(Exception e) {
                progressIndicator.setVisibility(View.GONE);
                Toast.makeText(BillDetailsActivity.this, "Error loading bill: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                Log.e(TAG, "Error loading bill: " + e.getMessage(), e);
                finish();
            }
        });
    }
    
    private void displayBillDetails() {
        if (currentBill == null) return;
        
        // Format date
        String billDate = "N/A";
        if (currentBill.getBillTime() != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
            billDate = sdf.format(currentBill.getBillTime().toDate());
        }
        
        // Set bill details
        tvBillId.setText(currentBill.getBillId());
        tvBillDate.setText(billDate);
        tvTableNumber.setText(currentBill.getTableNumber() != null ? currentBill.getTableNumber() : "N/A");
        tvRoomNumber.setText(currentBill.getRoomNumber() != null ? currentBill.getRoomNumber() : "N/A");
        tvWaiterName.setText(currentBill.getStaffName() != null ? currentBill.getStaffName() : "N/A");
        
        // Set bill amounts
        tvSubtotal.setText(CurrencyUtils.formatToRupees(currentBill.getSubtotal()));
        tvDiscount.setText(CurrencyUtils.formatToRupees(currentBill.getDiscountAmount()));
        
        // Tax details
        double taxRate = currentBill.getCgstRate() + currentBill.getSgstRate();
        tvTaxRate.setText(String.format(Locale.getDefault(), "%.2f%%", taxRate));
        tvTaxAmount.setText(CurrencyUtils.formatToRupees(currentBill.getTaxAmount()));
        tvCGST.setText(String.format(Locale.getDefault(), "CGST (%.1f%%): %s", 
                currentBill.getCgstRate(), CurrencyUtils.formatToRupees(currentBill.getCgstAmount())));
        tvSGST.setText(String.format(Locale.getDefault(), "SGST (%.1f%%): %s", 
                currentBill.getSgstRate(), CurrencyUtils.formatToRupees(currentBill.getSgstAmount())));
        
        // Total
        tvTotal.setText(CurrencyUtils.formatToRupees(currentBill.getTotalAmount()));
        
        // Set payment details
        tvPaymentMethod.setText(currentBill.getPaymentMethod() != null ? currentBill.getPaymentMethod() : "N/A");
        tvPaymentStatus.setText(currentBill.getPaymentStatus() != null ? currentBill.getPaymentStatus() : "N/A");
        
        // Set items
        if (currentBill.getItems() != null && !currentBill.getItems().isEmpty()) {
            BillItemsAdapter adapter = new BillItemsAdapter(this, currentBill.getItems());
            recyclerViewItems.setAdapter(adapter);
            cardBillItems.setVisibility(View.VISIBLE);
        } else {
            cardBillItems.setVisibility(View.GONE);
        }
        
        // Show all cards
        cardBillDetails.setVisibility(View.VISIBLE);
        cardPaymentDetails.setVisibility(View.VISIBLE);
    }
    
    private void printBill() {
        if (currentBill == null) {
            Toast.makeText(this, "Bill not available", Toast.LENGTH_SHORT).show();
            return;
        }
        
        try {
            PDFInvoiceGenerator generator = new PDFInvoiceGenerator(this);
            generator.generatePdfInvoice(currentBill, true);
        } catch (Exception e) {
            Toast.makeText(this, "Error generating invoice: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            Log.e(TAG, "Error generating invoice: " + e.getMessage(), e);
        }
    }
    
    private void shareBill() {
        if (currentBill == null) {
            Toast.makeText(this, "Bill not available", Toast.LENGTH_SHORT).show();
            return;
        }
        
        try {
            PDFInvoiceGenerator generator = new PDFInvoiceGenerator(this);
            generator.generatePdfInvoice(currentBill, false);
        } catch (Exception e) {
            Toast.makeText(this, "Error generating invoice: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            Log.e(TAG, "Error generating invoice: " + e.getMessage(), e);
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