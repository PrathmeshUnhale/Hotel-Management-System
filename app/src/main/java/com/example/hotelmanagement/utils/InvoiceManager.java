package com.example.hotelmanagement.utils;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.print.PrintJob;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.BillItemAdapter;
import com.example.hotelmanagement.adapters.BillPrintAdapter;
import com.example.hotelmanagement.models.BillModel;
import com.example.hotelmanagement.utils.CurrencyUtils;
import com.example.hotelmanagement.utils.PdfDocumentAdapter;
import com.example.hotelmanagement.utils.ViewPrintAdapter;

import java.io.File;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.Map;

/**
 * Utility class for managing invoice generation and sharing
 * This replaces the PDF generation with a simpler approach to create printable/shareable invoice slips
 */
public class InvoiceManager {
    private static final String TAG = "InvoiceManager";

    /**
     * Interface for callback after invoice operations
     */
    public interface OnInvoiceActionListener {
        void onSuccess(BillModel bill, View invoiceView);
        void onError(Exception e);
    }

    /**
     * Create and populate an invoice view from a bill model
     *
     * @param context Activity context
     * @param bill The bill model containing all data
     * @return The populated view
     */
    public static View createInvoiceView(Context context, BillModel bill) {
        try {
            Log.d(TAG, "Creating invoice view for bill: " + bill.getBillId());
            
            // Inflate the invoice layout
            View invoiceView = LayoutInflater.from(context).inflate(R.layout.layout_bill_print, null);
            
            // Check button container early
            LinearLayout buttonContainer = invoiceView.findViewById(R.id.buttonContainer);
            if (buttonContainer == null) {
                Log.e(TAG, "Button container not found in layout_bill_print.xml");
            } else {
                Log.d(TAG, "Button container found in layout with " + buttonContainer.getChildCount() + " children");
            }
            
            // Fill in the invoice details
            setupInvoiceView(invoiceView, bill);
            
            // Verify again after setup
            buttonContainer = invoiceView.findViewById(R.id.buttonContainer);
            if (buttonContainer == null) {
                Log.e(TAG, "Button container lost after setupInvoiceView");
            } else {
                Log.d(TAG, "Button container after setup has " + buttonContainer.getChildCount() + " children");
                Button btnShareInvoice = invoiceView.findViewById(R.id.btnShareInvoice);
                if (btnShareInvoice == null) {
                    Log.d(TAG, "Share button not found, creating it");
                    // If needed, create the share button
                    btnShareInvoice = new Button(context);
                    btnShareInvoice.setId(R.id.btnShareInvoice);
                    btnShareInvoice.setText("SHARE INVOICE PDF");
                    btnShareInvoice.setLayoutParams(new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT));
                    buttonContainer.addView(btnShareInvoice);
                    Log.d(TAG, "Share button created and added to container");
                } else {
                    Log.d(TAG, "Share button found in view");
                }
            }
            
            Log.d(TAG, "Invoice view created successfully!");
            return invoiceView;
        } catch (Exception e) {
            Log.e(TAG, "Error creating invoice view: " + e.getMessage(), e);
            throw e;
        }
    }
    
    /**
     * Setup the invoice view with bill data
     * 
     * @param invoiceView The view to set up
     * @param bill The bill model containing the data
     */
    public static void setupInvoiceView(View invoiceView, BillModel bill) {
        try {
            // Business details
            TextView tvBusinessName = invoiceView.findViewById(R.id.tvPrintBusinessName);
            TextView tvBusinessAddress = invoiceView.findViewById(R.id.tvPrintBusinessAddress);
            TextView tvGstin = invoiceView.findViewById(R.id.tvPrintGSTIN);
            TextView tvBusinessPhone = invoiceView.findViewById(R.id.tvPrintBusinessPhone);
            TextView tvBusinessEmail = invoiceView.findViewById(R.id.tvPrintBusinessEmail);
            
            tvBusinessName.setText(bill.getBusinessName());
            tvBusinessAddress.setText(bill.getBusinessAddress());
            tvGstin.setText("GSTIN: " + bill.getBusinessGSTIN());
            tvBusinessPhone.setText("Tel: " + bill.getBusinessPhone());
            tvBusinessEmail.setText("Email: " + bill.getBusinessEmail());
            
            // Bill info
            TextView tvBillNumber = invoiceView.findViewById(R.id.tvPrintBillNumber);
            TextView tvDate = invoiceView.findViewById(R.id.tvPrintDate);
            TextView tvTable = invoiceView.findViewById(R.id.tvPrintTable);
            TextView tvRoom = invoiceView.findViewById(R.id.tvPrintRoom);
            TextView tvServer = invoiceView.findViewById(R.id.tvPrintServer);
            LinearLayout layoutRoom = invoiceView.findViewById(R.id.layoutPrintRoom);
            
            String billId = bill.getBillId() != null ? bill.getBillId() : "Unknown";
            if (billId.length() > 8) billId = billId.substring(0, 8);
            tvBillNumber.setText("INV-" + billId);
            
            // Format date
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault());
            String dateText = bill.getBillTime() != null ? dateFormat.format(bill.getBillTime().toDate()) : "N/A";
            tvDate.setText(dateText);
            
            // Table or room
            tvTable.setText(bill.getTableNumber() != null ? "Table " + bill.getTableNumber() : "N/A");
            if (bill.getRoomNumber() != null && !bill.getRoomNumber().isEmpty()) {
                layoutRoom.setVisibility(View.VISIBLE);
                tvRoom.setText("Room " + bill.getRoomNumber());
            } else {
                layoutRoom.setVisibility(View.GONE);
            }
            
            // Server/staff
            tvServer.setText(bill.getStaffName() != null ? bill.getStaffName() : "N/A");
            
            // Items
            RecyclerView recyclerItems = invoiceView.findViewById(R.id.recyclerPrintItems);
            recyclerItems.setLayoutManager(new LinearLayoutManager(invoiceView.getContext()));
            BillPrintAdapter adapter = new BillPrintAdapter(invoiceView.getContext(), bill.getItems());
            recyclerItems.setAdapter(adapter);
            
            // Format amounts with CurrencyUtils instead of NumberFormat
            // NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
            
            // Totals
            TextView tvSubtotal = invoiceView.findViewById(R.id.tvPrintSubtotal);
            TextView tvDiscount = invoiceView.findViewById(R.id.tvPrintDiscount);
            TextView tvCGST = invoiceView.findViewById(R.id.tvPrintCGST);
            TextView tvSGST = invoiceView.findViewById(R.id.tvPrintSGST);
            TextView tvTax = invoiceView.findViewById(R.id.tvPrintTax);
            TextView tvTotal = invoiceView.findViewById(R.id.tvPrintTotal);
            
            tvSubtotal.setText(CurrencyUtils.formatToRupees(bill.getSubtotal()));
            tvDiscount.setText(CurrencyUtils.formatToRupees(bill.getDiscountAmount()) + 
                    " (" + String.format("%.1f%%", bill.getDiscountPercentage()) + ")");
            tvCGST.setText(CurrencyUtils.formatToRupees(bill.getCgstAmount()));
            tvSGST.setText(CurrencyUtils.formatToRupees(bill.getSgstAmount()));
            tvTax.setText(CurrencyUtils.formatToRupees(bill.getTaxAmount()));
            tvTotal.setText(CurrencyUtils.formatToRupees(bill.getTotalAmount()));
            
            // Payment info
            TextView tvPaymentMethod = invoiceView.findViewById(R.id.tvPrintPaymentMethod);
            TextView tvStatus = invoiceView.findViewById(R.id.tvPrintStatus);
            
            tvPaymentMethod.setText(formatPaymentMethod(bill.getPaymentMethod()));
            tvStatus.setText(bill.getPaymentStatus());
            
            // Set color for payment status
            if ("COMPLETED".equals(bill.getPaymentStatus()) || "PAID".equals(bill.getPaymentStatus())) {
                tvStatus.setTextColor(0xFF2E7D32); // Green
            } else {
                tvStatus.setTextColor(0xFFD32F2F); // Red
            }
            
            // Make sure the button container is visible but don't remove buttons
            LinearLayout buttonContainer = invoiceView.findViewById(R.id.buttonContainer);
            if (buttonContainer != null) {
                buttonContainer.setVisibility(View.VISIBLE);
                Log.d(TAG, "Button container found and set to visible");
            } else {
                Log.e(TAG, "Button container is null in setupInvoiceView");
            }
            
        } catch (Exception e) {
            Log.e(TAG, "Error setting up invoice view: " + e.getMessage(), e);
            throw e;
        }
    }
    
    /**
     * Generate invoice for printing
     * 
     * @param activity Activity context
     * @param bill The bill model to generate invoice from
     * @param listener Callback for success/failure
     */
    public static void generateInvoiceForPrinting(Activity activity, BillModel bill, OnInvoiceActionListener listener) {
        try {
            // Create the invoice view
            View invoiceView = createInvoiceView(activity, bill);
            
            if (listener != null) {
                listener.onSuccess(bill, invoiceView);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error generating invoice for printing: " + e.getMessage(), e);
            if (listener != null) {
                listener.onError(e);
            }
        }
    }
    
    /**
     * Print the invoice
     * 
     * @param activity Activity context
     * @param invoiceView The invoice view to print
     * @param documentName The document name
     */
    public static void printInvoice(Activity activity, View invoiceView, String documentName) {
        try {
            Log.d(TAG, "Starting print process for document: " + documentName);
            
            PrintManager printManager = (PrintManager) activity.getSystemService(Context.PRINT_SERVICE);
            if (printManager == null) {
                Log.e(TAG, "PrintManager is null");
                Toast.makeText(activity, "Printing service not available", Toast.LENGTH_SHORT).show();
                return;
            }

            // Create the print adapter with the correct parameters - just pass the view and document name
            PrintDocumentAdapter printAdapter = new ViewPrintAdapter(invoiceView, documentName);
            
            // Create and start the print job
            String jobName = "Invoice_" + System.currentTimeMillis();
            PrintJob printJob = printManager.print(jobName, printAdapter, new PrintAttributes.Builder().build());
            
            Log.d(TAG, "Print job sent to system print service: " + jobName);
            Toast.makeText(activity, "Preparing document for printing...", Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Log.e(TAG, "Error in printInvoice", e);
            Toast.makeText(activity, "Error printing invoice: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * Share the invoice as text/html
     * 
     * @param activity Activity context
     * @param bill The bill model
     */
    public static void shareInvoice(Activity activity, BillModel bill) {
        try {
            // Create formatted text
            StringBuilder invoiceText = new StringBuilder();
            
            // Header
            invoiceText.append(bill.getBusinessName()).append("\n\n");
            invoiceText.append(bill.getBusinessAddress()).append("\n");
            invoiceText.append("GSTIN: ").append(bill.getBusinessGSTIN()).append("\n");
            invoiceText.append("Tel: ").append(bill.getBusinessPhone()).append("\n");
            invoiceText.append("Email: ").append(bill.getBusinessEmail()).append("\n\n");
            
            // Invoice details
            String billId = bill.getBillId() != null ? bill.getBillId() : "Unknown";
            if (billId.length() > 8) billId = billId.substring(0, 8);
            
            invoiceText.append("INVOICE ").append("INV-").append(billId).append("\n");
            
            // Format date
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault());
            String dateText = bill.getBillTime() != null ? dateFormat.format(bill.getBillTime().toDate()) : "N/A";
            invoiceText.append("Date: ").append(dateText).append("\n");
            
            // Table/Room
            invoiceText.append("Table: ").append(bill.getTableNumber()).append("\n");
            if (bill.getRoomNumber() != null && !bill.getRoomNumber().isEmpty()) {
                invoiceText.append("Room: ").append(bill.getRoomNumber()).append("\n");
            }
            
            invoiceText.append("Server: ").append(bill.getStaffName()).append("\n\n");
            
            // Items header
            invoiceText.append("ITEM                       QTY   PRICE     TOTAL\n");
            invoiceText.append("---------------------------------------------\n");
            
            // Items
            NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
            if (bill.getItems() != null) {
                for (Map<String, Object> item : bill.getItems()) {
                    String name = (String) item.get("name");
                    Double quantity = ((Number) item.get("quantity")).doubleValue();
                    Double price = ((Number) item.get("price")).doubleValue();
                    Double total = price * quantity;
                    
                    // Format each line
                    invoiceText.append(String.format("%-25s %3.0f   %-8s %s\n",
                            truncateWithEllipsis(name, 25),
                            quantity,
                            currencyFormat.format(price),
                            currencyFormat.format(total)));
                }
            }
            
            invoiceText.append("---------------------------------------------\n\n");
            
            // Totals
            invoiceText.append(String.format("%-33s %s\n", "Subtotal:", currencyFormat.format(bill.getSubtotal())));
            invoiceText.append(String.format("%-33s %s (%s%%)\n", "Discount:",
                    currencyFormat.format(bill.getDiscountAmount()),
                    String.format("%.1f", bill.getDiscountPercentage())));
            
            invoiceText.append(String.format("%-33s %s\n", "CGST (" + bill.getCgstRate() + "%):",
                    currencyFormat.format(bill.getCgstAmount())));
            invoiceText.append(String.format("%-33s %s\n", "SGST (" + bill.getSgstRate() + "%):",
                    currencyFormat.format(bill.getSgstAmount())));
            
            invoiceText.append("---------------------------------------------\n");
            invoiceText.append(String.format("%-33s %s\n\n", "TOTAL:", currencyFormat.format(bill.getTotalAmount())));
            
            // Payment info
            invoiceText.append(String.format("%-33s %s\n", "Payment Method:", formatPaymentMethod(bill.getPaymentMethod())));
            invoiceText.append(String.format("%-33s %s\n\n", "Status:", bill.getPaymentStatus()));
            
            // Footer
            invoiceText.append("Thank you for dining with us!\n");
            
            // Create sharing intent
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Invoice #" + billId);
            shareIntent.putExtra(Intent.EXTRA_TEXT, invoiceText.toString());
            
            activity.startActivity(Intent.createChooser(shareIntent, "Share Invoice via"));
            
        } catch (Exception e) {
            Log.e(TAG, "Error sharing invoice: " + e.getMessage(), e);
            Toast.makeText(activity, "Unable to share invoice: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * Format payment method for display
     */
    private static String formatPaymentMethod(String method) {
        if (method == null || method.isEmpty()) {
            return "Cash";
        }
        
        switch (method.toUpperCase()) {
            case "CASH":
                return "Cash";
            case "CARD":
                return "Card";
            case "PHONEPAY":
                return "PhonePay";
            case "GPAY":
                return "Google Pay";
            case "UPI":
                return "UPI";
            default:
                return method;
        }
    }
    
    /**
     * Truncate a string with ellipsis if too long
     */
    private static String truncateWithEllipsis(String text, int maxLength) {
        if (text == null || text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength - 3) + "...";
    }
    
    /**
     * Share a PDF file using Android's share intent
     * 
     * @param context Activity context
     * @param pdfFile PDF file to share
     */
    public static void sharePDF(Context context, File pdfFile) {
        try {
            if (pdfFile == null || !pdfFile.exists()) {
                Toast.makeText(context, "PDF file not found", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Get print manager
            PrintManager printManager = (PrintManager) context.getSystemService(Context.PRINT_SERVICE);
            
            // Convert file path to Uri using FileProvider
            Uri pdfUri = FileProvider.getUriForFile(
                context,
                context.getApplicationContext().getPackageName() + ".provider",
                pdfFile
            );
            
            // Create print adapter
            PrintDocumentAdapter printAdapter = new PdfDocumentAdapter(context, pdfUri);
            
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("application/pdf");
            intent.putExtra(Intent.EXTRA_STREAM, pdfUri);
            intent.putExtra(Intent.EXTRA_SUBJECT, "Invoice " + pdfFile.getName());
            intent.putExtra(Intent.EXTRA_TEXT, "Please find the attached invoice.");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            
            context.startActivity(Intent.createChooser(intent, "Share Invoice via"));
        } catch (Exception e) {
            Log.e(TAG, "Error sharing PDF: " + e.getMessage(), e);
            Toast.makeText(context, "Error sharing PDF: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * Print a PDF file using Android's printing framework
     * 
     * @param context Activity context
     * @param pdfFile PDF file to print
     */
    public static void printPDF(Context context, File pdfFile) {
        try {
            if (pdfFile == null || !pdfFile.exists()) {
                Toast.makeText(context, "PDF file not found", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Get print manager
            PrintManager printManager = (PrintManager) context.getSystemService(Context.PRINT_SERVICE);
            
            // Convert file path to Uri using FileProvider
            Uri pdfUri = FileProvider.getUriForFile(
                context,
                context.getApplicationContext().getPackageName() + ".provider",
                pdfFile
            );
            
            // Create print adapter
            PrintDocumentAdapter printAdapter = new PdfDocumentAdapter(context, pdfUri);
            
            // Create and start a print job
            String jobName = "Invoice_" + pdfFile.getName();
            PrintJob printJob = printManager.print(jobName, printAdapter, new PrintAttributes.Builder().build());
            
            // Optional: Monitor the printing status
            if (printJob.isCompleted()) {
                Toast.makeText(context, "Print completed", Toast.LENGTH_SHORT).show();
            } else if (printJob.isFailed()) {
                Toast.makeText(context, "Print failed", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error printing PDF: " + e.getMessage(), e);
            Toast.makeText(context, "Error printing PDF: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Share bill as PDF
     * Generates a PDF for the bill and shares it
     * 
     * @param activity The calling activity
     * @param bill The bill model to share
     */
    public static void shareBillAsPdf(Activity activity, BillModel bill) {
        try {
            if (bill == null) {
                Toast.makeText(activity, "Cannot share: Invalid bill data", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Show progress dialog
            android.app.ProgressDialog progressDialog = new android.app.ProgressDialog(activity);
            progressDialog.setMessage("Preparing invoice for sharing...");
            progressDialog.setCancelable(false);
            progressDialog.show();
            
            try {
                // Generate and share PDF using PDFInvoiceGenerator
                PDFInvoiceGenerator pdfGenerator = new PDFInvoiceGenerator(activity);
                pdfGenerator.generatePdfInvoice(bill, false); // false for share instead of print
                
                // Dismiss progress dialog after a short delay
                new android.os.Handler().postDelayed(progressDialog::dismiss, 1000);
            } catch (Exception e) {
                Log.e(TAG, "Error sharing bill as PDF", e);
                progressDialog.dismiss();
                Toast.makeText(activity, "Error sharing bill: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error initiating bill sharing", e);
            Toast.makeText(activity, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Print bill as PDF
     * Generates a PDF for the bill and prints it
     * 
     * @param activity The calling activity
     * @param bill The bill model to print
     */
    public static void printBillAsPdf(Activity activity, BillModel bill) {
        try {
            if (bill == null) {
                Toast.makeText(activity, "Cannot print: Invalid bill data", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Show progress dialog
            android.app.ProgressDialog progressDialog = new android.app.ProgressDialog(activity);
            progressDialog.setMessage("Preparing invoice for printing...");
            progressDialog.setCancelable(false);
            progressDialog.show();
            
            try {
                // Generate and print PDF using PDFInvoiceGenerator
                PDFInvoiceGenerator pdfGenerator = new PDFInvoiceGenerator(activity);
                pdfGenerator.generatePdfInvoice(bill, true); // true for print
                
                // Dismiss progress dialog after a short delay
                new android.os.Handler().postDelayed(progressDialog::dismiss, 1000);
            } catch (Exception e) {
                Log.e(TAG, "Error printing bill as PDF", e);
                progressDialog.dismiss();
                Toast.makeText(activity, "Error printing bill: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error initiating bill printing", e);
            Toast.makeText(activity, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
} 