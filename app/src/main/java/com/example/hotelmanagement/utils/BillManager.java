package com.example.hotelmanagement.utils;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Environment;
import android.util.Log;

import androidx.core.content.FileProvider;

import com.example.hotelmanagement.firebase.BillFirebaseHelper;
import com.example.hotelmanagement.models.BillModel;
import com.example.hotelmanagement.models.FoodOrderModel;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.Map;

/**
 * Utility class for managing bills and PDF generation
 * This provides a central place for all bill-related functionality
 */
public class BillManager {
    private static final String TAG = "BillManager";
    private static final String PDF_DIRECTORY = "HotelManagementBills";
    
    public interface OnBillActionListener {
        void onSuccess(BillModel bill, Uri pdfUri, File pdfFile);
        void onError(Exception e);
    }
    
    /**
     * Process a payment for a food order
     * This will create a bill, save it to Firebase, and generate a PDF
     * 
     * @param context Activity context
     * @param foodOrder The food order to process
     * @param discountPercentage Discount percentage to apply
     * @param paymentMethod Payment method (CASH, CARD, etc.)
     * @param notes Additional notes
     * @param listener Callback for success/failure
     */
    public static void processPayment(Activity context, FoodOrderModel foodOrder, 
                                     double discountPercentage, String paymentMethod, 
                                     String notes, OnBillActionListener listener) {
        if (foodOrder == null) {
            if (listener != null) {
                listener.onError(new IllegalArgumentException("Food order cannot be null"));
            }
            return;
        }
        
        // Create bill model
        BillModel bill = new BillModel(foodOrder, discountPercentage, paymentMethod);
        
        // Add notes if provided
        if (notes != null && !notes.isEmpty()) {
            bill.setNotes(notes);
        }
        
        // Mark bill as completed
        bill.completePayment();
        
        // Update food order status
        foodOrder.setStatus("PAID");
        
        // Log the operation
        Log.d(TAG, "Processing payment for order: " + foodOrder.getOrderId());
        
        // Get Firebase helper
        BillFirebaseHelper billFirebaseHelper = new BillFirebaseHelper();
        
        // Save bill to Firebase
        billFirebaseHelper.saveBill(bill, new BillFirebaseHelper.OnBillOperationListener() {
            @Override
            public void onSuccess(String message) {
                Log.d(TAG, "Bill saved successfully: " + bill.getBillId());
                
                // Generate PDF for the bill
                generatePdf(context, bill, listener);
            }
            
            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error saving bill: " + e.getMessage(), e);
                if (listener != null) {
                    listener.onError(e);
                }
            }
        });
    }
    
    /**
     * Generate a PDF receipt for a bill
     * 
     * @param context Activity context
     * @param bill The bill to generate a PDF for
     * @param listener Callback for success/failure
     */
    public static void generatePdf(Activity context, BillModel bill, OnBillActionListener listener) {
        if (bill == null) {
            if (listener != null) {
                listener.onError(new IllegalArgumentException("Bill cannot be null"));
            }
            return;
        }
        
        // Create a file name
        String fileName = "Bill_" + bill.getBillId() + ".pdf";
        
        // Log the operation
        Log.d(TAG, "Generating PDF for bill: " + bill.getBillId());
        
        // Run in background
        new Thread(() -> {
            File pdfFile = null;
            FileOutputStream outputStream = null;
            
            try {
                // Create directory for PDFs
                File pdfDir = new File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), PDF_DIRECTORY);
                if (!pdfDir.exists()) {
                    boolean success = pdfDir.mkdirs();
                    if (!success) {
                        // Try with internal storage as fallback
                        pdfDir = new File(context.getFilesDir(), PDF_DIRECTORY);
                        if (!pdfDir.exists()) {
                            pdfDir.mkdirs();
                        }
                    }
                }
                
                // Check if directory exists
                if (!pdfDir.exists()) {
                    throw new IOException("Could not create directory for PDF files");
                }
                
                // Create the PDF file
                pdfFile = new File(pdfDir, fileName);
                
                // Delete if exists
                if (pdfFile.exists()) {
                    pdfFile.delete();
                }
                
                // Create PDF document
                PdfDocument document = new PdfDocument();
                
                // A4 size in portrait
                int pageWidth = 595;
                int pageHeight = 842;
                
                // Create page
                PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create();
                PdfDocument.Page page = document.startPage(pageInfo);
                Canvas canvas = page.getCanvas();
                
                // Paint objects
                android.graphics.Paint titlePaint = createPaint(android.graphics.Typeface.DEFAULT_BOLD, android.graphics.Color.BLACK, 18);
                android.graphics.Paint headerPaint = createPaint(android.graphics.Typeface.DEFAULT_BOLD, android.graphics.Color.BLACK, 14);
                android.graphics.Paint normalPaint = createPaint(android.graphics.Typeface.DEFAULT, android.graphics.Color.BLACK, 12);
                android.graphics.Paint smallPaint = createPaint(android.graphics.Typeface.DEFAULT, android.graphics.Color.DKGRAY, 10);
                android.graphics.Paint dividerPaint = new android.graphics.Paint();
                dividerPaint.setColor(android.graphics.Color.GRAY);
                dividerPaint.setStrokeWidth(1);
                
                // Margins and positioning
                int margin = 40;
                int currentY = margin;
                int lineHeight = 20;
                
                // Draw business header
                String businessName = getValidString(bill.getBusinessName(), "HOTEL MANAGEMENT");
                canvas.drawText(businessName, margin, currentY, titlePaint);
                currentY += lineHeight + 5;
                
                // Business address
                String businessAddress = getValidString(bill.getBusinessAddress(), "123 Main Street, City, India");
                String[] addressLines = businessAddress.split("\\n");
                for (String line : addressLines) {
                    canvas.drawText(line, margin, currentY, normalPaint);
                    currentY += lineHeight;
                }
                
                // Business details
                String gstin = getValidString(bill.getBusinessGSTIN(), "22AAAAA0000A1Z5");
                canvas.drawText("GSTIN: " + gstin, margin, currentY, normalPaint);
                currentY += lineHeight;
                
                // Divider
                currentY += lineHeight/2;
                canvas.drawLine(margin, currentY, pageWidth - margin, currentY, dividerPaint);
                currentY += lineHeight;
                
                // Invoice title
                String invoiceTitle = "INVOICE";
                float titleWidth = titlePaint.measureText(invoiceTitle);
                canvas.drawText(invoiceTitle, (pageWidth - titleWidth) / 2, currentY, titlePaint);
                currentY += lineHeight * 2;
                
                // Invoice details
                canvas.drawText("Invoice #:", margin, currentY, headerPaint);
                String billId = bill.getBillId() != null ? bill.getBillId() : "Unknown";
                if (billId.length() > 8) billId = billId.substring(0, 8);
                canvas.drawText(billId, margin + 100, currentY, normalPaint);
                
                // Date
                String dateLabel = "Date:";
                String dateText = "N/A";
                if (bill.getBillTime() != null) {
                    SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
                    dateText = dateFormat.format(bill.getBillTime().toDate());
                }
                canvas.drawText(dateLabel, pageWidth - margin - 200, currentY, headerPaint);
                canvas.drawText(dateText, pageWidth - margin - 150, currentY, normalPaint);
                currentY += lineHeight;
                
                // Table/Room info
                String tableText = "Table: " + getValidString(bill.getTableNumber(), "N/A");
                canvas.drawText(tableText, margin, currentY, normalPaint);
                
                String roomNumber = bill.getRoomNumber();
                if (roomNumber != null && !roomNumber.isEmpty()) {
                    String roomText = "Room: " + roomNumber;
                    float roomWidth = normalPaint.measureText(roomText);
                    canvas.drawText(roomText, pageWidth - margin - roomWidth, currentY, normalPaint);
                }
                currentY += lineHeight;
                
                // Server info
                String staffName = getValidString(bill.getStaffName(), "Staff");
                String staffText = "Server: " + staffName;
                canvas.drawText(staffText, margin, currentY, normalPaint);
                
                // Payment method
                String paymentMethod = formatPaymentMethod(bill.getPaymentMethod());
                String paymentText = "Payment: " + paymentMethod;
                float paymentWidth = normalPaint.measureText(paymentText);
                canvas.drawText(paymentText, pageWidth - margin - paymentWidth, currentY, normalPaint);
                currentY += lineHeight * 2;
                
                // Items table header
                canvas.drawText("ITEMS", margin, currentY, headerPaint);
                currentY += lineHeight;
                canvas.drawLine(margin, currentY, pageWidth - margin, currentY, dividerPaint);
                currentY += lineHeight;
                
                // Column headers
                int col1 = margin; // Sr.
                int col2 = margin + 50; // Item
                int col3 = pageWidth - margin - 200; // Qty
                int col4 = pageWidth - margin - 130; // Price
                int col5 = pageWidth - margin - 60; // Total
                
                canvas.drawText("Sr.", col1, currentY, headerPaint);
                canvas.drawText("Item", col2, currentY, headerPaint);
                canvas.drawText("Qty", col3, currentY, headerPaint);
                canvas.drawText("Price", col4, currentY, headerPaint);
                canvas.drawText("Total", col5, currentY, headerPaint);
                currentY += lineHeight;
                
                // Divider
                canvas.drawLine(margin, currentY, pageWidth - margin, currentY, dividerPaint);
                currentY += lineHeight;
                
                // Items
                NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
                if (bill.getItems() != null && !bill.getItems().isEmpty()) {
                    int itemIndex = 1;
                    
                    for (Map<String, Object> item : bill.getItems()) {
                        // Extract item details
                        String itemName = getItemStringValue(item, "name", "Item " + itemIndex);
                        int quantity = getItemIntValue(item, "quantity", 1);
                        double unitPrice = getItemDoubleValue(item, "price", 0.0);
                        double itemTotal = getItemDoubleValue(item, "totalPrice", quantity * unitPrice);
                        
                        // Draw item row
                        canvas.drawText(String.valueOf(itemIndex), col1, currentY, normalPaint);
                        
                        // Trim long item names
                        if (itemName.length() > 30) {
                            itemName = itemName.substring(0, 27) + "...";
                        }
                        canvas.drawText(itemName, col2, currentY, normalPaint);
                        
                        canvas.drawText(String.valueOf(quantity), col3, currentY, normalPaint);
                        canvas.drawText(currencyFormat.format(unitPrice), col4, currentY, normalPaint);
                        canvas.drawText(currencyFormat.format(itemTotal), col5, currentY, normalPaint);
                        
                        currentY += lineHeight;
                        itemIndex++;
                        
                        // Check for page overflow
                        if (currentY > pageHeight - 250) {
                            // Finish current page
                            document.finishPage(page);
                            
                            // Start new page
                            pageInfo = new PdfDocument.PageInfo.Builder(pageWidth, pageHeight, document.getPages().size() + 1).create();
                            page = document.startPage(pageInfo);
                            canvas = page.getCanvas();
                            
                            // Reset position
                            currentY = margin;
                            
                            // Add header
                            canvas.drawText("Invoice #" + billId + " (continued)", margin, currentY, headerPaint);
                            currentY += lineHeight * 2;
                            
                            // Redraw column headers
                            canvas.drawText("Sr.", col1, currentY, headerPaint);
                            canvas.drawText("Item", col2, currentY, headerPaint);
                            canvas.drawText("Qty", col3, currentY, headerPaint);
                            canvas.drawText("Price", col4, currentY, headerPaint);
                            canvas.drawText("Total", col5, currentY, headerPaint);
                            currentY += lineHeight;
                            
                            // Divider
                            canvas.drawLine(margin, currentY, pageWidth - margin, currentY, dividerPaint);
                            currentY += lineHeight;
                        }
                    }
                } else {
                    canvas.drawText("No items in this bill", margin, currentY, normalPaint);
                    currentY += lineHeight;
                }
                
                // Bottom divider
                canvas.drawLine(margin, currentY, pageWidth - margin, currentY, dividerPaint);
                currentY += lineHeight * 2;
                
                // Financial summary
                int summaryLeftCol = pageWidth - margin - 200;
                int summaryRightCol = pageWidth - margin;
                
                // Subtotal
                canvas.drawText("Subtotal:", summaryLeftCol, currentY, normalPaint);
                String subtotalText = currencyFormat.format(bill.getSubtotal());
                float textWidth = normalPaint.measureText(subtotalText);
                canvas.drawText(subtotalText, summaryRightCol - textWidth, currentY, normalPaint);
                currentY += lineHeight;
                
                // Discount
                if (bill.getDiscountPercentage() > 0) {
                    String discountLabel = String.format(Locale.getDefault(), "Discount (%.1f%%):", bill.getDiscountPercentage());
                    canvas.drawText(discountLabel, summaryLeftCol, currentY, normalPaint);
                    String discountText = "-" + currencyFormat.format(bill.getDiscountAmount());
                    textWidth = normalPaint.measureText(discountText);
                    canvas.drawText(discountText, summaryRightCol - textWidth, currentY, normalPaint);
                    currentY += lineHeight;
                }
                
                // Taxes
                if (bill.getCgstRate() > 0) {
                    String cgstLabel = String.format(Locale.getDefault(), "CGST (%.1f%%):", bill.getCgstRate());
                    canvas.drawText(cgstLabel, summaryLeftCol, currentY, normalPaint);
                    String cgstText = currencyFormat.format(bill.getCgstAmount());
                    textWidth = normalPaint.measureText(cgstText);
                    canvas.drawText(cgstText, summaryRightCol - textWidth, currentY, normalPaint);
                    currentY += lineHeight;
                }
                
                if (bill.getSgstRate() > 0) {
                    String sgstLabel = String.format(Locale.getDefault(), "SGST (%.1f%%):", bill.getSgstRate());
                    canvas.drawText(sgstLabel, summaryLeftCol, currentY, normalPaint);
                    String sgstText = currencyFormat.format(bill.getSgstAmount());
                    textWidth = normalPaint.measureText(sgstText);
                    canvas.drawText(sgstText, summaryRightCol - textWidth, currentY, normalPaint);
                    currentY += lineHeight;
                }
                
                // Divider
                canvas.drawLine(summaryLeftCol, currentY, summaryRightCol, currentY, dividerPaint);
                currentY += lineHeight;
                
                // Total
                canvas.drawText("Total:", summaryLeftCol, currentY, headerPaint);
                String totalText = currencyFormat.format(bill.getTotalAmount());
                textWidth = headerPaint.measureText(totalText);
                canvas.drawText(totalText, summaryRightCol - textWidth, currentY, headerPaint);
                currentY += lineHeight * 2;
                
                // Payment status
                String statusLabel = "Status:";
                canvas.drawText(statusLabel, summaryLeftCol, currentY, headerPaint);
                
                String status = getValidString(bill.getPaymentStatus(), "PENDING");
                android.graphics.Paint statusPaint = new android.graphics.Paint(headerPaint);
                if ("COMPLETED".equalsIgnoreCase(status) || "PAID".equalsIgnoreCase(status)) {
                    statusPaint.setColor(android.graphics.Color.rgb(0, 128, 0)); // Green
                    status = "PAID";
                } else {
                    statusPaint.setColor(android.graphics.Color.rgb(255, 140, 0)); // Orange
                    status = "PENDING";
                }
                
                canvas.drawText(status, summaryLeftCol + 80, currentY, statusPaint);
                currentY += lineHeight * 2;
                
                // Footer
                String thankYouText = "Thank you for your business!";
                canvas.drawText(thankYouText, (pageWidth - normalPaint.measureText(thankYouText)) / 2, currentY, normalPaint);
                currentY += lineHeight;
                
                String footerText = "This is a computer generated invoice and does not require signature.";
                canvas.drawText(footerText, (pageWidth - smallPaint.measureText(footerText)) / 2, currentY, smallPaint);
                
                // Finish page
                document.finishPage(page);
                
                // Write to file
                outputStream = new FileOutputStream(pdfFile);
                document.writeTo(outputStream);
                document.close();
                
                // Get URI
                Uri pdfUri = FileProvider.getUriForFile(
                        context,
                        context.getPackageName() + ".provider",
                        pdfFile);
                
                // Success
                Log.d(TAG, "PDF generated successfully: " + pdfFile.getAbsolutePath());
                
                // Return on main thread
                final File finalPdfFile = pdfFile;
                final Uri finalPdfUri = pdfUri;
                context.runOnUiThread(() -> {
                    if (listener != null) {
                        listener.onSuccess(bill, finalPdfUri, finalPdfFile);
                    }
                });
                
            } catch (Exception e) {
                Log.e(TAG, "Error generating PDF: " + e.getMessage(), e);
                
                // Clean up
                try {
                    if (outputStream != null) {
                        outputStream.close();
                    }
                } catch (IOException ignored) {
                }
                
                if (pdfFile != null && pdfFile.exists()) {
                    pdfFile.delete();
                }
                
                // Return on main thread
                context.runOnUiThread(() -> {
                    if (listener != null) {
                        listener.onError(e);
                    }
                });
            }
        }).start();
    }
    
    /**
     * Opens a PDF file with the system PDF viewer
     */
    public static void viewPdf(Context context, Uri pdfUri) {
        if (context == null || pdfUri == null) {
            throw new IllegalArgumentException("Context and PDF URI cannot be null");
        }
        
        try {
            // Use system PDF viewer
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(pdfUri, "application/pdf");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception e) {
            Log.e(TAG, "Failed to open PDF viewer: " + e.getMessage(), e);
            throw new RuntimeException("Cannot open PDF: No compatible PDF viewer app found", e);
        }
    }
    
    /**
     * Share a bill PDF
     * 
     * @param context Activity context
     * @param pdfUri URI of the PDF file
     * @param subject Email subject if shared via email
     * @param text Email body if shared via email
     */
    public static void sharePdf(Context context, Uri pdfUri, String subject, String text) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("application/pdf");
        intent.putExtra(Intent.EXTRA_STREAM, pdfUri);
        
        if (subject != null && !subject.isEmpty()) {
            intent.putExtra(Intent.EXTRA_SUBJECT, subject);
        }
        
        if (text != null && !text.isEmpty()) {
            intent.putExtra(Intent.EXTRA_TEXT, text);
        }
        
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        context.startActivity(Intent.createChooser(intent, "Share Invoice"));
    }
    
    // Helper methods
    
    private static android.graphics.Paint createPaint(android.graphics.Typeface typeface, int color, float textSize) {
        android.graphics.Paint paint = new android.graphics.Paint();
        paint.setTypeface(typeface);
        paint.setColor(color);
        paint.setTextSize(textSize);
        return paint;
    }
    
    private static String getValidString(String value, String defaultValue) {
        return (value != null && !value.isEmpty()) ? value : defaultValue;
    }
    
    private static String formatPaymentMethod(String method) {
        if (method == null || method.isEmpty()) {
            return "Cash";
        }
        
        switch (method) {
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
    
    private static String getItemStringValue(Map<String, Object> item, String key, String defaultValue) {
        if (item == null || !item.containsKey(key)) {
            return defaultValue;
        }
        
        Object value = item.get(key);
        return value != null ? value.toString() : defaultValue;
    }
    
    private static int getItemIntValue(Map<String, Object> item, String key, int defaultValue) {
        if (item == null || !item.containsKey(key)) {
            return defaultValue;
        }
        
        Object value = item.get(key);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        } else if (value instanceof String) {
            try {
                return Integer.parseInt((String) value);
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }
        
        return defaultValue;
    }
    
    private static double getItemDoubleValue(Map<String, Object> item, String key, double defaultValue) {
        if (item == null || !item.containsKey(key)) {
            return defaultValue;
        }
        
        Object value = item.get(key);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        } else if (value instanceof String) {
            try {
                return Double.parseDouble((String) value);
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }
        
        return defaultValue;
    }
} 