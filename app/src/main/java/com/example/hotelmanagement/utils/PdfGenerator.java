package com.example.hotelmanagement.utils;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Environment;
import android.util.Log;

import androidx.core.content.FileProvider;

import com.example.hotelmanagement.models.BillModel;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.Map;

/**
 * Utility class for generating PDF bills using Android's native PdfDocument
 * This avoids using the external iText library which was causing compatibility issues
 */
public class PdfGenerator {
    private static final String TAG = "PdfGenerator";
    private static final String PDF_DIRECTORY = "HotelManagementBills";
    
    // PDF page configuration
    private static final int PAGE_WIDTH = 595; // A4 width in points (72 points = 1 inch)
    private static final int PAGE_HEIGHT = 842; // A4 height in points
    private static final int MARGIN = 40;
    private static final int TEXT_SIZE_TITLE = 18;
    private static final int TEXT_SIZE_HEADER = 14;
    private static final int TEXT_SIZE_NORMAL = 12;
    private static final int TEXT_SIZE_SMALL = 10;
    private static final int LINE_HEIGHT = 20;
    
    // Colors for the PDF
    private static final int COLOR_BLACK = Color.rgb(0, 0, 0);
    private static final int COLOR_GRAY = Color.rgb(128, 128, 128);

    public interface OnPdfGeneratedListener {
        void onPdfGenerated(Uri pdfUri, File pdfFile);
        void onError(Exception e);
    }
    
    /**
     * Generates a PDF from a BillModel and returns the URI to the PDF file
     */
    public static void generateBillPdf(Context context, BillModel bill, OnPdfGeneratedListener listener) {
        // Use a background thread for PDF generation
        new Thread(() -> {
            FileOutputStream outputStream = null;
            
            try {
                // Get app-specific directory for PDFs
                File pdfDir = new File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), PDF_DIRECTORY);
                
                Log.d(TAG, "PDF Directory: " + pdfDir.getAbsolutePath());
                
                // Create directory if needed
                if (!pdfDir.exists()) {
                    boolean created = pdfDir.mkdirs();
                    Log.d(TAG, "Created PDF directory: " + created);
                    if (!created) {
                        throw new IOException("Failed to create PDF directory");
                    }
                }
                
                // Create file with unique name based on bill ID
                String fileName = "Bill_" + bill.getBillId().substring(0, Math.min(8, bill.getBillId().length())) + ".pdf";
                final File pdfFile = new File(pdfDir, fileName);
                
                // Delete existing file if it exists
                if (pdfFile.exists()) {
                    pdfFile.delete();
                }
                
                Log.d(TAG, "Creating PDF file at: " + pdfFile.getAbsolutePath());
                
                // Create a PDF document using Android's native PdfDocument
                PdfDocument document = new PdfDocument();
                
                // Create a page with A4 dimensions
                PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create();
                PdfDocument.Page page = document.startPage(pageInfo);
                
                // Get the canvas for drawing on the page
                Canvas canvas = page.getCanvas();
                
                // Set up paint for drawing text
                Paint paint = new Paint();
                paint.setColor(COLOR_BLACK);
                paint.setTextSize(TEXT_SIZE_NORMAL);
                
                // Create a formatter for currency
                NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
                
                // Date formatter
                SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault());
                
                // Start Y position for drawing
                int y = MARGIN;
                
                // HEADER SECTION
                // Business name
                paint.setTextSize(TEXT_SIZE_TITLE);
                paint.setFakeBoldText(true);
                String businessName = bill.getBusinessName();
                float titleWidth = paint.measureText(businessName);
                canvas.drawText(businessName, (PAGE_WIDTH - titleWidth) / 2, y, paint);
                y += LINE_HEIGHT + 5;
                
                // Business address
                paint.setTextSize(TEXT_SIZE_NORMAL);
                paint.setFakeBoldText(false);
                String businessAddress = bill.getBusinessAddress();
                float addressWidth = paint.measureText(businessAddress);
                canvas.drawText(businessAddress, (PAGE_WIDTH - addressWidth) / 2, y, paint);
                y += LINE_HEIGHT;
                
                // GSTIN
                String gstin = "GSTIN: " + bill.getBusinessGSTIN();
                float gstinWidth = paint.measureText(gstin);
                canvas.drawText(gstin, (PAGE_WIDTH - gstinWidth) / 2, y, paint);
                y += LINE_HEIGHT;
                
                // Contact info
                paint.setTextSize(TEXT_SIZE_SMALL);
                String contact = "Tel: " + bill.getBusinessPhone() + " | Email: " + bill.getBusinessEmail();
                float contactWidth = paint.measureText(contact);
                canvas.drawText(contact, (PAGE_WIDTH - contactWidth) / 2, y, paint);
                y += LINE_HEIGHT * 2;
                
                // BILL INFO SECTION
                paint.setTextSize(TEXT_SIZE_NORMAL);
                
                // Invoice number
                String invoiceLabel = "Invoice No:";
                String invoiceValue = "INV-" + bill.getBillId().substring(0, Math.min(6, bill.getBillId().length()));
                canvas.drawText(invoiceLabel, MARGIN, y, paint);
                canvas.drawText(invoiceValue, PAGE_WIDTH - MARGIN - paint.measureText(invoiceValue), y, paint);
                y += LINE_HEIGHT;
                
                // Date
                String dateLabel = "Date:";
                String dateValue = bill.getBillTime() != null ? dateFormat.format(bill.getBillTime().toDate()) : "N/A";
                canvas.drawText(dateLabel, MARGIN, y, paint);
                canvas.drawText(dateValue, PAGE_WIDTH - MARGIN - paint.measureText(dateValue), y, paint);
                y += LINE_HEIGHT;
                
                // Table number
                String tableLabel = "Table:";
                String tableValue = "Table " + bill.getTableNumber();
                canvas.drawText(tableLabel, MARGIN, y, paint);
                canvas.drawText(tableValue, PAGE_WIDTH - MARGIN - paint.measureText(tableValue), y, paint);
                y += LINE_HEIGHT;
                
                // Room number if applicable
                if (bill.getRoomNumber() != null && !bill.getRoomNumber().isEmpty()) {
                    String roomLabel = "Room:";
                    String roomValue = "Room " + bill.getRoomNumber();
                    canvas.drawText(roomLabel, MARGIN, y, paint);
                    canvas.drawText(roomValue, PAGE_WIDTH - MARGIN - paint.measureText(roomValue), y, paint);
                    y += LINE_HEIGHT;
                }
                
                // Server
                String serverLabel = "Server:";
                String serverValue = bill.getStaffName() != null ? bill.getStaffName() : "Staff";
                canvas.drawText(serverLabel, MARGIN, y, paint);
                canvas.drawText(serverValue, PAGE_WIDTH - MARGIN - paint.measureText(serverValue), y, paint);
                y += LINE_HEIGHT * 2;
                
                // ITEMS TABLE HEADER
                paint.setFakeBoldText(true);
                int col1 = MARGIN;
                int col2 = 400;
                int col3 = 450;
                int col4 = 515;
                
                canvas.drawText("ITEM", col1, y, paint);
                canvas.drawText("QTY", col2, y, paint);
                canvas.drawText("PRICE", col3, y, paint);
                canvas.drawText("TOTAL", col4, y, paint);
                y += LINE_HEIGHT;
                
                // Draw line under header
                paint.setStrokeWidth(1);
                canvas.drawLine(MARGIN, y - 5, PAGE_WIDTH - MARGIN, y - 5, paint);
                
                // ITEMS 
                paint.setFakeBoldText(false);
                if (bill.getItems() != null) {
                    for (Map<String, Object> item : bill.getItems()) {
                        String name = (String) item.get("name");
                        int qty = getIntValue(item.get("quantity"));
                        double price = getDoubleValue(item.get("price"));
                        double total = price * qty;
                        
                        // Make sure name fits in the column
                        if (paint.measureText(name) > 300) {
                            name = name.substring(0, 30) + "...";
                        }
                        
                        canvas.drawText(name, col1, y, paint);
                        canvas.drawText(String.valueOf(qty), col2, y, paint);
                        canvas.drawText(currencyFormat.format(price), col3, y, paint);
                        canvas.drawText(currencyFormat.format(total), col4, y, paint);
                        
                        y += LINE_HEIGHT;
                        
                        // Check if we need a new page
                        if (y > PAGE_HEIGHT - 200) {
                            // Finish this page
                            document.finishPage(page);
                            
                            // Start a new page
                            pageInfo = new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, document.getPages().size() + 1).create();
                            page = document.startPage(pageInfo);
                            canvas = page.getCanvas();
                            y = MARGIN;
                        }
                    }
                }
                
                // Draw line under items
                paint.setStrokeWidth(1);
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, paint);
                y += LINE_HEIGHT;
                
                // TOTALS SECTION
                // Subtotal
                String subtotalLabel = "Subtotal:";
                String subtotalValue = currencyFormat.format(bill.getSubtotal());
                canvas.drawText(subtotalLabel, col1, y, paint);
                canvas.drawText(subtotalValue, col4, y, paint);
                y += LINE_HEIGHT;
                
                // Discount
                String discountLabel = "Discount:";
                String discountValue = currencyFormat.format(bill.getDiscountAmount()) + 
                        " (" + String.format("%.1f%%", bill.getDiscountPercentage()) + ")";
                canvas.drawText(discountLabel, col1, y, paint);
                canvas.drawText(discountValue, col4, y, paint);
                y += LINE_HEIGHT;
                
                // CGST
                String cgstLabel = "CGST (" + bill.getCgstRate() + "%):";
                String cgstValue = currencyFormat.format(bill.getCgstAmount());
                canvas.drawText(cgstLabel, col1, y, paint);
                canvas.drawText(cgstValue, col4, y, paint);
                y += LINE_HEIGHT;
                
                // SGST
                String sgstLabel = "SGST (" + bill.getSgstRate() + "%):";
                String sgstValue = currencyFormat.format(bill.getSgstAmount());
                canvas.drawText(sgstLabel, col1, y, paint);
                canvas.drawText(sgstValue, col4, y, paint);
                y += LINE_HEIGHT;
                
                // Draw line above total
                paint.setStrokeWidth(1);
                canvas.drawLine(col1, y, PAGE_WIDTH - MARGIN, y, paint);
                y += LINE_HEIGHT;
                
                // Total
                paint.setFakeBoldText(true);
                String totalLabel = "TOTAL:";
                String totalValue = currencyFormat.format(bill.getTotalAmount());
                canvas.drawText(totalLabel, col1, y, paint);
                canvas.drawText(totalValue, col4, y, paint);
                y += LINE_HEIGHT;
                
                // Payment method and status
                paint.setFakeBoldText(false);
                String paymentMethodLabel = "Payment Method:";
                String paymentMethod;
                switch(bill.getPaymentMethod()) {
                    case "CASH": paymentMethod = "Cash Payment"; break;
                    case "CARD": paymentMethod = "Credit/Debit Card"; break;
                    case "PHONEPAY": paymentMethod = "PhonePay"; break;
                    case "GPAY": paymentMethod = "Google Pay"; break;
                    default: paymentMethod = bill.getPaymentMethod();
                }
                canvas.drawText(paymentMethodLabel, col1, y, paint);
                canvas.drawText(paymentMethod, col4, y, paint);
                y += LINE_HEIGHT;
                
                // Status
                String statusLabel = "Status:";
                String status = bill.getPaymentStatus();
                canvas.drawText(statusLabel, col1, y, paint);
                paint.setFakeBoldText(true);
                canvas.drawText(status, col4, y, paint);
                y += LINE_HEIGHT * 2;
                
                // FOOTER
                paint.setFakeBoldText(false);
                paint.setTextSize(TEXT_SIZE_SMALL);
                paint.setColor(COLOR_GRAY);
                
                // Footer text
                String footer1 = "This is a computer-generated invoice";
                String footer2 = "Thank you for dining with us!";
                
                float footer1Width = paint.measureText(footer1);
                float footer2Width = paint.measureText(footer2);
                
                canvas.drawText(footer1, (PAGE_WIDTH - footer1Width) / 2, PAGE_HEIGHT - 70, paint);
                canvas.drawText(footer2, (PAGE_WIDTH - footer2Width) / 2, PAGE_HEIGHT - 50, paint);
                
                // Finish the page
                document.finishPage(page);
                
                // Write the PDF document to a file
                outputStream = new FileOutputStream(pdfFile);
                document.writeTo(outputStream);
                document.close();
                
                Log.d(TAG, "PDF created successfully: " + pdfFile.getAbsolutePath() + ", size: " + pdfFile.length());
                
                // Verify file exists and has content
                if (!pdfFile.exists() || pdfFile.length() == 0) {
                    throw new IOException("PDF file was not created properly");
                }
                
                // Get the Uri through FileProvider
                final Uri pdfUri = FileProvider.getUriForFile(
                        context,
                        context.getPackageName() + ".provider",
                        pdfFile
                );
                
                Log.d(TAG, "PDF Uri created: " + pdfUri.toString());
                
                // Return result on main thread
                android.os.Handler mainHandler = new android.os.Handler(context.getMainLooper());
                mainHandler.post(() -> {
                    if (listener != null) {
                        listener.onPdfGenerated(pdfUri, pdfFile);
                    }
                });
                
            } catch (Exception e) {
                Log.e(TAG, "Error generating PDF: " + e.getMessage(), e);
                
                // Clean up resources
                try {
                    if (outputStream != null) {
                        outputStream.close();
                    }
                } catch (Exception closeEx) {
                    Log.e(TAG, "Error closing resources", closeEx);
                }
                
                // Return error on main thread
                android.os.Handler mainHandler = new android.os.Handler(context.getMainLooper());
                mainHandler.post(() -> {
                    if (listener != null) {
                        listener.onError(e);
                    }
                });
            }
        }).start();
    }
    
    // Helper methods to get values safely
    private static int getIntValue(Object value) {
        if (value == null) return 0;
        if (value instanceof Integer) return (Integer) value;
        if (value instanceof Long) return ((Long) value).intValue();
        if (value instanceof Double) return ((Double) value).intValue();
        if (value instanceof String) {
            try {
                return Integer.parseInt((String) value);
            } catch (NumberFormatException e) {
                return 0;
            }
        }
        return 0;
    }
    
    private static double getDoubleValue(Object value) {
        if (value == null) return 0.0;
        if (value instanceof Double) return (Double) value;
        if (value instanceof Integer) return ((Integer) value).doubleValue();
        if (value instanceof Long) return ((Long) value).doubleValue();
        if (value instanceof String) {
            try {
                return Double.parseDouble((String) value);
            } catch (NumberFormatException e) {
                return 0.0;
            }
        }
        return 0.0;
    }

    /**
     * Creates a very simple one-page PDF bill as a fallback method
     * This is a simpler implementation with fewer features but higher reliability
     */
    public static void generateSimpleBillPdf(Context context, BillModel bill, OnPdfGeneratedListener listener) {
        new Thread(() -> {
            FileOutputStream outputStream = null;
            
            try {
                // Create directory
                File pdfDir = new File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), PDF_DIRECTORY);
                if (!pdfDir.exists()) {
                    boolean mkdirResult = pdfDir.mkdirs();
                    Log.d(TAG, "Created PDF directory: " + mkdirResult);
                }
                
                // Create file
                String fileName = "SimpleBill_" + System.currentTimeMillis() + ".pdf";
                File pdfFile = new File(pdfDir, fileName);
                
                // Log path for debugging
                Log.d(TAG, "Creating PDF at: " + pdfFile.getAbsolutePath());
                
                // Create PDF
                PdfDocument document = new PdfDocument();
                PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
                PdfDocument.Page page = document.startPage(pageInfo);
                
                Canvas canvas = page.getCanvas();
                Paint paint = new Paint();
                
                // Basic bill content
                paint.setColor(Color.BLACK);
                paint.setTextSize(20);
                paint.setFakeBoldText(true);
                canvas.drawText(bill.getBusinessName(), 40, 40, paint);
                
                paint.setTextSize(14);
                paint.setFakeBoldText(false);
                canvas.drawText("Invoice: " + bill.getBillId(), 40, 70, paint);
                canvas.drawText("Date: " + new java.util.Date().toString(), 40, 90, paint);
                canvas.drawText("Table: " + bill.getTableNumber(), 40, 110, paint);
                
                // Draw line
                paint.setStrokeWidth(1);
                canvas.drawLine(40, 130, 550, 130, paint);
                
                // Items header
                paint.setFakeBoldText(true);
                canvas.drawText("Item", 40, 150, paint);
                canvas.drawText("Qty", 300, 150, paint);
                canvas.drawText("Price", 350, 150, paint);
                canvas.drawText("Total", 450, 150, paint);
                paint.setFakeBoldText(false);
                
                // Items
                int y = 180;
                if (bill.getItems() != null) {
                    for (Map<String, Object> item : bill.getItems()) {
                        String name = (String) item.get("name");
                        int qty = getIntValue(item.get("quantity"));
                        double price = getDoubleValue(item.get("price"));
                        double total = price * qty;
                        
                        // Safe handling of potentially null item name
                        String itemText = (name != null) ? name : "Unknown Item";
                        if (itemText.length() > 25) {
                            itemText = itemText.substring(0, 25) + "...";
                        }
                        
                        canvas.drawText(itemText, 40, y, paint);
                        canvas.drawText(String.valueOf(qty), 300, y, paint);
                        canvas.drawText(String.format("%.2f", price), 350, y, paint);
                        canvas.drawText(String.format("%.2f", total), 450, y, paint);
                        
                        y += 25;
                    }
                }
                
                // Draw line
                canvas.drawLine(40, y, 550, y, paint);
                y += 30;
                
                // Totals
                paint.setTextSize(16);
                canvas.drawText("Subtotal:", 300, y, paint);
                canvas.drawText(String.format("%.2f", bill.getSubtotal()), 450, y, paint);
                y += 25;
                
                canvas.drawText("Discount:", 300, y, paint);
                canvas.drawText(String.format("%.2f (%.1f%%)", bill.getDiscountAmount(), bill.getDiscountPercentage()), 450, y, paint);
                y += 25;
                
                canvas.drawText("Tax:", 300, y, paint);
                canvas.drawText(String.format("%.2f", bill.getTaxAmount()), 450, y, paint);
                y += 25;
                
                // Total
                paint.setFakeBoldText(true);
                canvas.drawText("TOTAL:", 300, y, paint);
                canvas.drawText(String.format("%.2f", bill.getTotalAmount()), 450, y, paint);
                y += 40;
                
                // Payment info
                paint.setFakeBoldText(false);
                paint.setTextSize(14);
                canvas.drawText("Payment Method: " + bill.getPaymentMethod(), 40, y, paint);
                y += 25;
                canvas.drawText("Status: " + bill.getPaymentStatus(), 40, y, paint);
                y += 40;
                
                // Footer
                paint.setTextSize(12);
                paint.setColor(Color.GRAY);
                canvas.drawText("Thank you for your business!", 40, y, paint);
                
                // Finish the document
                document.finishPage(page);
                
                // Write to file
                outputStream = new FileOutputStream(pdfFile);
                document.writeTo(outputStream);
                outputStream.flush();
                outputStream.close();
                document.close();
                
                Log.d(TAG, "PDF created: " + pdfFile.exists() + ", size: " + pdfFile.length());
                
                // Verify file exists
                if (!pdfFile.exists() || pdfFile.length() == 0) {
                    throw new IOException("PDF file was not created properly");
                }
                
                // Get URI
                final Uri pdfUri = FileProvider.getUriForFile(
                        context,
                        context.getPackageName() + ".provider",
                        pdfFile
                );
                
                Log.d(TAG, "PDF URI: " + pdfUri.toString());
                
                // Return result
                android.os.Handler mainHandler = new android.os.Handler(context.getMainLooper());
                mainHandler.post(() -> {
                    if (listener != null) {
                        listener.onPdfGenerated(pdfUri, pdfFile);
                    }
                });
                
            } catch (Exception e) {
                Log.e(TAG, "Error generating simple PDF: " + e.getMessage(), e);
                
                try {
                    if (outputStream != null) {
                        outputStream.close();
                    }
                } catch (Exception closeEx) {
                    Log.e(TAG, "Error closing resources", closeEx);
                }
                
                // Return error
                android.os.Handler mainHandler = new android.os.Handler(context.getMainLooper());
                mainHandler.post(() -> {
                    if (listener != null) {
                        listener.onError(e);
                    }
                });
            }
        }).start();
    }
} 