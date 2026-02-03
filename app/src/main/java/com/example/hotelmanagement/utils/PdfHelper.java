package com.example.hotelmanagement.utils;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Environment;
import android.util.Log;
import android.view.View;
import android.widget.ScrollView;
import androidx.core.content.FileProvider;

import com.example.hotelmanagement.models.BillModel;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.text.NumberFormat;
import java.util.Map;

/**
 * A helper class for generating PDF files using a view-based approach
 * This avoids compatibility issues with low-level PDF libraries
 */
public class PdfHelper {
    private static final String TAG = "PdfHelper";
    private static final String PDF_DIRECTORY = "HotelManagementBills";
    
    public interface OnPdfGeneratedListener {
        void onPdfGenerated(Uri pdfUri, File pdfFile);
        void onError(Exception e);
    }
    
    /**
     * Generates a PDF by converting a View to a bitmap and then to a PDF
     * This method is more reliable than direct PDF drawing
     * @param context The context
     * @param view The view to convert to PDF
     * @param fileName The file name for the PDF
     * @param listener Callback for PDF generation result
     */
    public static void generatePdfFromView(Context context, View view, String fileName, OnPdfGeneratedListener listener) {
        // Create final file name that will be used in the lambda
        final String finalFileName;
        if (fileName == null || fileName.isEmpty()) {
            finalFileName = "Bill_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".pdf";
        } else {
            finalFileName = fileName;
        }
        
        new Thread(() -> {
            try {
                // Create directory for PDF files
                File pdfDir = new File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), PDF_DIRECTORY);
                if (!pdfDir.exists()) {
                    boolean created = pdfDir.mkdirs();
                    if (!created) {
                        throw new IOException("Failed to create PDF directory");
                    }
                }
                
                Log.d(TAG, "Generating PDF at directory: " + pdfDir.getAbsolutePath());
                
                File pdfFile = new File(pdfDir, finalFileName);
                
                // Delete existing file if it exists
                if (pdfFile.exists()) {
                    pdfFile.delete();
                }
                
                // Get view dimensions
                int width = view.getMeasuredWidth();
                int height = view.getMeasuredHeight();
                
                // Validate dimensions and set defaults if they're invalid
                if (width <= 0) width = 800;  // Default width if measurement failed
                if (height <= 0) height = 1200; // Default height if measurement failed
                
                Log.d(TAG, "View dimensions for PDF: " + width + "x" + height);
                
                // For ScrollView, get the entire content height
                if (view instanceof ScrollView) {
                    View child = ((ScrollView) view).getChildAt(0);
                    if (child != null) {
                        height = child.getHeight();
                        if (height <= 0) height = child.getMeasuredHeight();
                        Log.d(TAG, "ScrollView content height: " + height);
                    }
                }
                
                // Create bitmap for the view
                Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(bitmap);
                view.draw(canvas);
                
                // Create PDF document
                PdfDocument document = new PdfDocument();
                PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(width, height, 1).create();
                PdfDocument.Page page = document.startPage(pageInfo);
                
                // Draw bitmap to PDF canvas
                page.getCanvas().drawBitmap(bitmap, 0, 0, null);
                
                // Finish page and document
                document.finishPage(page);
                
                // Write PDF to file
                FileOutputStream outputStream = new FileOutputStream(pdfFile);
                document.writeTo(outputStream);
                document.close();
                outputStream.flush();
                outputStream.close();
                
                // Recycle bitmap to free memory
                bitmap.recycle();
                
                // Check if file was created successfully
                if (!pdfFile.exists() || pdfFile.length() == 0) {
                    throw new IOException("PDF file was not created properly");
                }
                
                Log.d(TAG, "PDF created successfully at: " + pdfFile.getAbsolutePath() + ", size: " + pdfFile.length());
                
                // Get URI through FileProvider
                Uri pdfUri = FileProvider.getUriForFile(
                        context,
                        context.getPackageName() + ".provider",
                        pdfFile
                );
                
                Log.d(TAG, "PDF URI created: " + pdfUri);
                
                // Return result on main thread
                android.os.Handler mainHandler = new android.os.Handler(context.getMainLooper());
                mainHandler.post(() -> {
                    if (listener != null) {
                        listener.onPdfGenerated(pdfUri, pdfFile);
                    }
                });
                
            } catch (Exception e) {
                Log.e(TAG, "Error generating PDF from view: " + e.getMessage(), e);
                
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
    
    /**
     * Share a PDF file using Android's share intent
     * @param context The context
     * @param pdfUri The URI of the PDF file
     * @param subject The email subject if shared via email
     * @param text The email body if shared via email
     * @return The created share intent
     */
    public static Intent createShareIntent(Context context, Uri pdfUri, String subject, String text) {
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("application/pdf");
        shareIntent.putExtra(Intent.EXTRA_STREAM, pdfUri);
        
        if (subject != null && !subject.isEmpty()) {
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, subject);
        }
        
        if (text != null && !text.isEmpty()) {
            shareIntent.putExtra(Intent.EXTRA_TEXT, text);
        }
        
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        
        return shareIntent;
    }
    
    /**
     * Open a PDF file directly with a PDF viewer
     * @param context The context
     * @param pdfUri The URI of the PDF file
     * @return The created view intent
     */
    public static Intent createViewIntent(Context context, Uri pdfUri) {
        Intent viewIntent = new Intent(Intent.ACTION_VIEW);
        viewIntent.setDataAndType(pdfUri, "application/pdf");
        viewIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        
        return viewIntent;
    }

    /**
     * Generates a PDF directly from the bill data without relying on view capture
     * This is more reliable than capturing views for PDF generation
     * 
     * @param context The context
     * @param bill The bill model containing the data
     * @param fileName The name for the generated PDF file
     * @param listener Callback to be executed after PDF generation
     */
    public static void generatePdfDirectly(Context context, BillModel bill, String fileName, OnPdfGeneratedListener listener) {
        new Thread(() -> {
            File pdfFile = null;
            Uri pdfUri = null;
            
            try {
                // Create a directory for bills if it doesn't exist
                File directory;
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    directory = new File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "HotelManagementBills");
                } else {
                    directory = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "HotelManagementBills");
                }
                
                if (!directory.exists()) {
                    directory.mkdirs();
                }
                
                // Create a new file for the PDF
                pdfFile = new File(directory, fileName);
                
                // Create a new PDF document
                PdfDocument document = new PdfDocument();
                
                // Create page description
                int pageWidth = 595; // A4 width in points
                int pageHeight = 842; // A4 height in points
                PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create();
                
                // Start a new page
                PdfDocument.Page page = document.startPage(pageInfo);
                android.graphics.Canvas canvas = page.getCanvas();
                
                // Define paints for different text styles
                android.graphics.Paint titlePaint = new android.graphics.Paint();
                titlePaint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                titlePaint.setColor(android.graphics.Color.BLACK);
                titlePaint.setTextSize(16);
                
                android.graphics.Paint normalPaint = new android.graphics.Paint();
                normalPaint.setTypeface(android.graphics.Typeface.DEFAULT);
                normalPaint.setColor(android.graphics.Color.BLACK);
                normalPaint.setTextSize(12);
                
                android.graphics.Paint smallPaint = new android.graphics.Paint();
                smallPaint.setTypeface(android.graphics.Typeface.DEFAULT);
                smallPaint.setColor(android.graphics.Color.DKGRAY);
                smallPaint.setTextSize(10);
                
                android.graphics.Paint highlightPaint = new android.graphics.Paint();
                highlightPaint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                highlightPaint.setColor(android.graphics.Color.rgb(33, 150, 83)); // Green color for completed
                highlightPaint.setTextSize(12);
                
                // Define margin
                int margin = 40;
                int currentY = margin;
                int lineHeight = 20;
                
                // Add business name
                canvas.drawText(bill.getBusinessName(), margin, currentY, titlePaint);
                currentY += lineHeight + 5;
                
                // Add business address
                String[] addressLines = bill.getBusinessAddress().split("\\n");
                for (String line : addressLines) {
                    canvas.drawText(line, margin, currentY, normalPaint);
                    currentY += lineHeight;
                }
                
                // Add business details
                canvas.drawText("GSTIN: " + bill.getBusinessGSTIN(), margin, currentY, normalPaint);
                currentY += lineHeight;
                canvas.drawText("Phone: " + bill.getBusinessPhone(), margin, currentY, normalPaint);
                currentY += lineHeight;
                canvas.drawText("Email: " + bill.getBusinessEmail(), margin, currentY, normalPaint);
                currentY += lineHeight * 2;
                
                // Add divider line
                android.graphics.Paint linePaint = new android.graphics.Paint();
                linePaint.setColor(android.graphics.Color.LTGRAY);
                linePaint.setStrokeWidth(1);
                canvas.drawLine(margin, currentY - lineHeight/2, pageWidth - margin, currentY - lineHeight/2, linePaint);
                
                // Bill number and date row
                canvas.drawText("Bill #" + bill.getBillId().substring(0, Math.min(8, bill.getBillId().length())), 
                        margin, currentY, titlePaint);
                
                // Format date nicely
                String dateText = "N/A";
                if (bill.getBillTime() != null) {
                    SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
                    dateText = dateFormat.format(bill.getBillTime().toDate());
                }
                
                // Draw date on the right side
                float dateWidth = normalPaint.measureText(dateText);
                canvas.drawText(dateText, pageWidth - margin - dateWidth, currentY, normalPaint);
                currentY += lineHeight * 1.5f;
                
                // Table and room info
                canvas.drawText("Table: " + bill.getTableNumber(), margin, currentY, normalPaint);
                
                // Add room info if available
                if (bill.getRoomNumber() != null && !bill.getRoomNumber().isEmpty()) {
                    String roomText = "Room: " + bill.getRoomNumber();
                    float roomWidth = normalPaint.measureText(roomText);
                    canvas.drawText(roomText, pageWidth - margin - roomWidth, currentY, normalPaint);
                }
                currentY += lineHeight;
                
                // Staff name
                String staffText = "Server: " + (bill.getStaffName() != null && !bill.getStaffName().isEmpty() ? 
                        bill.getStaffName() : "Staff");
                canvas.drawText(staffText, margin, currentY, normalPaint);
                currentY += lineHeight * 1.5f;
                
                // Items header - draw a table
                // Column widths
                float col1Width = 40;  // Sr. No
                float col2Width = 220; // Item name
                float col3Width = 60;  // Quantity
                float col4Width = 80;  // Price
                float col5Width = 80;  // Total
                
                // Column starts
                float col1Start = margin;
                float col2Start = col1Start + col1Width + 5;
                float col3Start = col2Start + col2Width + 5;
                float col4Start = col3Start + col3Width + 5;
                float col5Start = col4Start + col4Width + 5;
                
                // Draw table header
                canvas.drawText("Sr", col1Start, currentY, titlePaint);
                canvas.drawText("Item", col2Start, currentY, titlePaint);
                canvas.drawText("Qty", col3Start, currentY, titlePaint);
                canvas.drawText("Price", col4Start, currentY, titlePaint);
                canvas.drawText("Total", col5Start, currentY, titlePaint);
                currentY += lineHeight;
                
                // Draw a line below headers
                canvas.drawLine(margin, currentY - lineHeight/2 + 5, pageWidth - margin, currentY - lineHeight/2 + 5, linePaint);
                
                // Draw items
                if (bill.getItems() != null) {
                    NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(Locale.getDefault());
                    currencyFormat.setMaximumFractionDigits(2);
                    currencyFormat.setMinimumFractionDigits(2);
                    
                    int itemCount = 1;
                    for (Map<String, Object> item : bill.getItems()) {
                        // Check if we need a new page
                        if (currentY > pageHeight - 150) {
                            // Finish current page
                            document.finishPage(page);
                            
                            // Start a new page
                            pageInfo = new PdfDocument.PageInfo.Builder(pageWidth, pageHeight, document.getPages().size() + 1).create();
                            page = document.startPage(pageInfo);
                            canvas = page.getCanvas();
                            currentY = margin;
                            
                            // Add header to new page
                            canvas.drawText("Bill #" + bill.getBillId().substring(0, Math.min(8, bill.getBillId().length())) + 
                                    " (continued)", margin, currentY, titlePaint);
                            currentY += lineHeight * 2;
                            
                            // Redraw table header
                            canvas.drawText("Sr", col1Start, currentY, titlePaint);
                            canvas.drawText("Item", col2Start, currentY, titlePaint);
                            canvas.drawText("Qty", col3Start, currentY, titlePaint);
                            canvas.drawText("Price", col4Start, currentY, titlePaint);
                            canvas.drawText("Total", col5Start, currentY, titlePaint);
                            currentY += lineHeight;
                            
                            // Draw a line below headers
                            canvas.drawLine(margin, currentY - lineHeight/2 + 5, pageWidth - margin, 
                                    currentY - lineHeight/2 + 5, linePaint);
                        }
                        
                        // Draw item row
                        canvas.drawText(String.valueOf(itemCount), col1Start, currentY, normalPaint);
                        
                        // Extract item data using utility method
                        BillItemData itemData = BillItemData.fromMap(item);
                        
                        // Item name might need to be shortened if too long
                        String itemName = itemData.name;
                        if (itemName.length() > 35) {
                            itemName = itemName.substring(0, 32) + "...";
                        }
                        canvas.drawText(itemName, col2Start, currentY, normalPaint);
                        
                        canvas.drawText(String.valueOf(itemData.quantity), col3Start, currentY, normalPaint);
                        canvas.drawText(currencyFormat.format(itemData.unitPrice), col4Start, currentY, normalPaint);
                        canvas.drawText(currencyFormat.format(itemData.totalPrice), col5Start, currentY, normalPaint);
                        
                        currentY += lineHeight;
                        itemCount++;
                    }
                }
                
                // Add a line after items
                canvas.drawLine(margin, currentY, pageWidth - margin, currentY, linePaint);
                currentY += lineHeight * 1.5f;
                
                // Draw financial summary
                // Left-aligned labels and right-aligned values
                String subtotalLabel = "Subtotal:";
                String subtotalValue = NumberFormat.getCurrencyInstance(Locale.getDefault()).format(bill.getSubtotal());
                float valueWidth = normalPaint.measureText(subtotalValue);
                canvas.drawText(subtotalLabel, pageWidth - margin - 150, currentY, normalPaint);
                canvas.drawText(subtotalValue, pageWidth - margin - valueWidth, currentY, normalPaint);
                currentY += lineHeight;
                
                String discountLabel = String.format("Discount (%.1f%%):", bill.getDiscountPercentage());
                String discountValue = "-" + NumberFormat.getCurrencyInstance(Locale.getDefault()).format(bill.getDiscountAmount());
                valueWidth = normalPaint.measureText(discountValue);
                canvas.drawText(discountLabel, pageWidth - margin - 150, currentY, normalPaint);
                canvas.drawText(discountValue, pageWidth - margin - valueWidth, currentY, normalPaint);
                currentY += lineHeight;
                
                String taxLabel = "Tax:";
                String taxValue = NumberFormat.getCurrencyInstance(Locale.getDefault()).format(bill.getTaxAmount());
                valueWidth = normalPaint.measureText(taxValue);
                canvas.drawText(taxLabel, pageWidth - margin - 150, currentY, normalPaint);
                canvas.drawText(taxValue, pageWidth - margin - valueWidth, currentY, normalPaint);
                currentY += lineHeight;
                
                // Draw total
                String totalLabel = "Total:";
                String totalValue = NumberFormat.getCurrencyInstance(Locale.getDefault()).format(bill.getTotalAmount());
                valueWidth = titlePaint.measureText(totalValue);
                canvas.drawText(totalLabel, pageWidth - margin - 150, currentY, titlePaint);
                canvas.drawText(totalValue, pageWidth - margin - valueWidth, currentY, titlePaint);
                currentY += lineHeight * 2;
                
                // Payment info
                // Payment method
                String paymentMethodDisplay;
                switch (bill.getPaymentMethod()) {
                    case "CASH":
                        paymentMethodDisplay = "Cash Payment";
                        break;
                    case "CARD":
                        paymentMethodDisplay = "Credit/Debit Card";
                        break;
                    case "PHONEPAY":
                        paymentMethodDisplay = "PhonePay";
                        break;
                    case "GPAY":
                        paymentMethodDisplay = "Google Pay";
                        break;
                    default:
                        paymentMethodDisplay = bill.getPaymentMethod();
                }
                
                canvas.drawText("Payment Method: " + paymentMethodDisplay, margin, currentY, normalPaint);
                currentY += lineHeight;
                
                // Payment status
                String statusText = "Status: " + bill.getPaymentStatus();
                canvas.drawText(statusText, margin, currentY, 
                        "COMPLETED".equals(bill.getPaymentStatus()) ? highlightPaint : normalPaint);
                currentY += lineHeight * 2;
                
                // Thank you note
                String thankYouText = "Thank you for dining with us!";
                float thankYouWidth = normalPaint.measureText(thankYouText);
                canvas.drawText(thankYouText, (pageWidth - thankYouWidth) / 2, currentY, normalPaint);
                currentY += lineHeight;
                
                String visitAgainText = "Please visit again.";
                float visitAgainWidth = smallPaint.measureText(visitAgainText);
                canvas.drawText(visitAgainText, (pageWidth - visitAgainWidth) / 2, currentY, smallPaint);
                
                // Finish the page
                document.finishPage(page);
                
                // Write the PDF file
                FileOutputStream fos = new FileOutputStream(pdfFile);
                document.writeTo(fos);
                document.close();
                fos.close();
                
                // Create content URI for the file
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                    pdfUri = androidx.core.content.FileProvider.getUriForFile(
                            context,
                            context.getApplicationContext().getPackageName() + ".provider",
                            pdfFile);
                } else {
                    pdfUri = Uri.fromFile(pdfFile);
                }
                
                // Notify success
                final Uri finalPdfUri = pdfUri;
                final File finalPdfFile = pdfFile;
                ((android.app.Activity) context).runOnUiThread(() -> {
                    listener.onPdfGenerated(finalPdfUri, finalPdfFile);
                });
                
            } catch (Exception e) {
                e.printStackTrace();
                Log.e("PdfHelper", "Error generating PDF: " + e.getMessage(), e);
                
                // Notify error
                ((android.app.Activity) context).runOnUiThread(() -> {
                    listener.onError(e);
                });
            }
        }).start();
    }

    /**
     * Generates a robust PDF using direct drawing to PDF canvas rather than bitmap conversion
     * This is a more reliable method for generating PDFs, especially on newer Android versions
     * 
     * @param context The application context
     * @param bill The bill data to include in the PDF
     * @param fileName The filename for the generated PDF
     * @param listener Callback for when the PDF generation completes or fails
     */
    public static void generateRobustPdf(Context context, BillModel bill, String fileName, OnPdfGeneratedListener listener) {
        if (bill == null) {
            if (listener != null) {
                listener.onError(new IllegalArgumentException("Bill data cannot be null"));
            }
            return;
        }
        
        // Verify and fix bill data before generating PDF
        verifyBillData(bill);
        
        // Create a non-ambiguous filename if not provided
        final String finalFileName;
        if (fileName == null || fileName.isEmpty()) {
            finalFileName = "Bill_" + (bill.getBillId() != null ? bill.getBillId() : System.currentTimeMillis()) + ".pdf";
        } else {
            finalFileName = fileName;
        }
        
        // Log the operation
        Log.d(TAG, "Starting robust PDF generation for bill: " + (bill.getBillId() != null ? bill.getBillId() : "unknown"));
        
        // Run on a background thread
        new Thread(() -> {
            File pdfFile = null;
            FileOutputStream outputStream = null;
            
            try {
                // Create PDF storage directory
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
                
                // Check if directory exists now
                if (!pdfDir.exists()) {
                    throw new IOException("Could not create directory for PDF files");
                }
                
                Log.d(TAG, "PDF directory created/confirmed at: " + pdfDir.getAbsolutePath());
                
                // Create the PDF file
                pdfFile = new File(pdfDir, finalFileName);
                
                // Delete if exists
                if (pdfFile.exists()) {
                    pdfFile.delete();
                }
                
                // Create PDF document
                PdfDocument document = new PdfDocument();
                
                // Fixed dimensions for A4 size in portrait
                int pageWidth = 595; // A4 width
                int pageHeight = 842; // A4 height
                
                // Create first page
                PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create();
                PdfDocument.Page page = document.startPage(pageInfo);
                Canvas canvas = page.getCanvas();
                
                // Define paint objects for different text styles
                android.graphics.Paint titlePaint = new android.graphics.Paint();
                titlePaint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                titlePaint.setColor(android.graphics.Color.BLACK);
                titlePaint.setTextSize(18);
                
                android.graphics.Paint headerPaint = new android.graphics.Paint();
                headerPaint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                headerPaint.setColor(android.graphics.Color.BLACK);
                headerPaint.setTextSize(14);
                
                android.graphics.Paint normalPaint = new android.graphics.Paint();
                normalPaint.setTypeface(android.graphics.Typeface.DEFAULT);
                normalPaint.setColor(android.graphics.Color.BLACK);
                normalPaint.setTextSize(12);
                
                android.graphics.Paint smallPaint = new android.graphics.Paint();
                smallPaint.setTypeface(android.graphics.Typeface.DEFAULT);
                smallPaint.setColor(android.graphics.Color.DKGRAY);
                smallPaint.setTextSize(10);
                
                android.graphics.Paint dividerPaint = new android.graphics.Paint();
                dividerPaint.setColor(android.graphics.Color.GRAY);
                dividerPaint.setStrokeWidth(1);
                
                // Start drawing from top margin
                int margin = 40;
                int currentY = margin;
                int lineHeight = 20;
                
                // Business header
                String businessName = bill.getBusinessName();
                if (businessName == null || businessName.isEmpty()) {
                    businessName = "HOTEL MANAGEMENT";
                }
                canvas.drawText(businessName, margin, currentY, titlePaint);
                currentY += lineHeight + 5;
                
                // Business address
                String businessAddress = bill.getBusinessAddress();
                if (businessAddress == null || businessAddress.isEmpty()) {
                    businessAddress = "123 Main Street, City, India";
                }
                String[] addressLines = businessAddress.split("\\n");
                for (String line : addressLines) {
                    canvas.drawText(line, margin, currentY, normalPaint);
                    currentY += lineHeight;
                }
                
                // Business details
                String gstin = bill.getBusinessGSTIN();
                if (gstin == null || gstin.isEmpty()) {
                    gstin = "22AAAAA0000A1Z5";
                }
                canvas.drawText("GSTIN: " + gstin, margin, currentY, normalPaint);
                currentY += lineHeight;
                
                // Top horizontal divider
                currentY += lineHeight/2;
                canvas.drawLine(margin, currentY, pageWidth - margin, currentY, dividerPaint);
                currentY += lineHeight;
                
                // INVOICE title
                String invoiceTitle = "INVOICE";
                float titleWidth = titlePaint.measureText(invoiceTitle);
                canvas.drawText(invoiceTitle, (pageWidth - titleWidth) / 2, currentY, titlePaint);
                currentY += lineHeight * 2;
                
                // Invoice details - left column
                canvas.drawText("Invoice #:", margin, currentY, headerPaint);
                canvas.drawText(bill.getBillId() != null 
                    ? bill.getBillId().substring(0, Math.min(8, bill.getBillId().length())) 
                    : "N/A", margin + 100, currentY, normalPaint);
                
                // Date - right column
                String dateText = "N/A";
                if (bill.getBillTime() != null) {
                    SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
                    dateText = dateFormat.format(bill.getBillTime().toDate());
                }
                
                String dateLabel = "Date:";
                canvas.drawText(dateLabel, pageWidth - margin - 200, currentY, headerPaint);
                canvas.drawText(dateText, pageWidth - margin - 150, currentY, normalPaint);
                currentY += lineHeight;
                
                // Table/room info
                String tableText = bill.getTableNumber() != null && !bill.getTableNumber().isEmpty() 
                    ? "Table: " + bill.getTableNumber() : "Table: N/A";
                canvas.drawText(tableText, margin, currentY, normalPaint);
                
                if (bill.getRoomNumber() != null && !bill.getRoomNumber().isEmpty()) {
                    String roomText = "Room: " + bill.getRoomNumber();
                    float roomWidth = normalPaint.measureText(roomText);
                    canvas.drawText(roomText, pageWidth - margin - roomWidth, currentY, normalPaint);
                }
                currentY += lineHeight;
                
                // Server info
                String staffName = bill.getStaffName() != null && !bill.getStaffName().isEmpty() 
                    ? bill.getStaffName() : "Staff";
                String staffText = "Server: " + staffName;
                canvas.drawText(staffText, margin, currentY, normalPaint);
                
                // Payment method - right aligned
                String paymentMethod = formatPaymentMethod(bill.getPaymentMethod());
                String paymentText = "Payment: " + paymentMethod;
                float paymentWidth = normalPaint.measureText(paymentText);
                canvas.drawText(paymentText, pageWidth - margin - paymentWidth, currentY, normalPaint);
                
                currentY += lineHeight * 2;
                
                // Items table header
                canvas.drawText("ITEMS", margin, currentY, headerPaint);
                currentY += lineHeight;
                
                // Table header divider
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
                
                // Items divider
                canvas.drawLine(margin, currentY, pageWidth - margin, currentY, dividerPaint);
                currentY += lineHeight;
                
                // Format for currency
                NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
                
                // Draw items
                if (bill.getItems() != null && !bill.getItems().isEmpty()) {
                    int itemIndex = 1;
                    
                    for (Map<String, Object> item : bill.getItems()) {
                        // Extract item details safely
                        String itemName = getItemStringValue(item, "name", "Item " + itemIndex);
                        int quantity = getItemIntValue(item, "quantity", 1);
                        double unitPrice = getItemDoubleValue(item, "price", 0.0);
                        double itemTotal = getItemDoubleValue(item, "totalPrice", quantity * unitPrice);
                        
                        // Draw item row
                        canvas.drawText(String.valueOf(itemIndex), col1, currentY, normalPaint);
                        
                        // Handle long item names
                        if (itemName.length() > 30) {
                            canvas.drawText(itemName.substring(0, 27) + "...", col2, currentY, normalPaint);
                        } else {
                            canvas.drawText(itemName, col2, currentY, normalPaint);
                        }
                        
                        canvas.drawText(String.valueOf(quantity), col3, currentY, normalPaint);
                        canvas.drawText(currencyFormat.format(unitPrice), col4, currentY, normalPaint);
                        canvas.drawText(currencyFormat.format(itemTotal), col5, currentY, normalPaint);
                        
                        currentY += lineHeight;
                        itemIndex++;
                        
                        // Check if we need a new page
                        if (currentY > pageHeight - 250) {
                            // Finish current page
                            document.finishPage(page);
                            
                            // Create a new page
                            pageInfo = new PdfDocument.PageInfo.Builder(pageWidth, pageHeight, document.getPages().size() + 1).create();
                            page = document.startPage(pageInfo);
                            canvas = page.getCanvas();
                            
                            // Reset current Y position
                            currentY = margin;
                            
                            // Add continuation header
                            canvas.drawText("Invoice #" + bill.getBillId().substring(0, Math.min(8, bill.getBillId().length())) + 
                                " (continued)", margin, currentY, headerPaint);
                            currentY += lineHeight * 2;
                            
                            // Draw column headers again
                            canvas.drawText("Sr.", col1, currentY, headerPaint);
                            canvas.drawText("Item", col2, currentY, headerPaint);
                            canvas.drawText("Qty", col3, currentY, headerPaint);
                            canvas.drawText("Price", col4, currentY, headerPaint);
                            canvas.drawText("Total", col5, currentY, headerPaint);
                            
                            currentY += lineHeight;
                            
                            // Header divider
                            canvas.drawLine(margin, currentY, pageWidth - margin, currentY, dividerPaint);
                            currentY += lineHeight;
                        }
                    }
                } else {
                    // No items
                    canvas.drawText("No items in this bill", margin, currentY, normalPaint);
                    currentY += lineHeight;
                }
                
                // Bottom items divider
                canvas.drawLine(margin, currentY, pageWidth - margin, currentY, dividerPaint);
                currentY += lineHeight * 2;
                
                // Summary section - right aligned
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
                    
                    // Amount after discount
                    double amountAfterDiscount = bill.getSubtotal() - bill.getDiscountAmount();
                    String afterDiscountLabel = "Amount after discount:";
                    canvas.drawText(afterDiscountLabel, summaryLeftCol, currentY, normalPaint);
                    String afterDiscountText = currencyFormat.format(amountAfterDiscount);
                    textWidth = normalPaint.measureText(afterDiscountText);
                    canvas.drawText(afterDiscountText, summaryRightCol - textWidth, currentY, normalPaint);
                    currentY += lineHeight;
                }
                
                // Taxes - separate CGST and SGST 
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
                
                // Total tax amount
                String taxLabel = "Total Tax:";
                canvas.drawText(taxLabel, summaryLeftCol, currentY, normalPaint);
                String taxText = currencyFormat.format(bill.getTaxAmount());
                textWidth = normalPaint.measureText(taxText);
                canvas.drawText(taxText, summaryRightCol - textWidth, currentY, normalPaint);
                currentY += lineHeight;
                
                // Divider before total
                canvas.drawLine(summaryLeftCol, currentY, summaryRightCol, currentY, dividerPaint);
                currentY += lineHeight;
                
                // Total amount in bold
                canvas.drawText("Total:", summaryLeftCol, currentY, headerPaint);
                String totalText = currencyFormat.format(bill.getTotalAmount());
                textWidth = headerPaint.measureText(totalText);
                canvas.drawText(totalText, summaryRightCol - textWidth, currentY, headerPaint);
                currentY += lineHeight * 2;
                
                // Payment status
                String statusLabel = "Status:";
                canvas.drawText(statusLabel, summaryLeftCol, currentY, headerPaint);
                
                String status = bill.getPaymentStatus();
                if (status == null || status.isEmpty()) {
                    status = "PENDING";
                }
                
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
                canvas.drawText("Thank you for your business!", (pageWidth - normalPaint.measureText("Thank you for your business!")) / 2, 
                        currentY, normalPaint);
                currentY += lineHeight;
                
                String footerText = "This is a computer generated invoice and does not require signature.";
                canvas.drawText(footerText, 
                        (pageWidth - smallPaint.measureText(footerText)) / 2, currentY, smallPaint);
                
                // Finish the page
                document.finishPage(page);
                
                // Write to file
                outputStream = new FileOutputStream(pdfFile);
                document.writeTo(outputStream);
                document.close();
                
                Log.d(TAG, "PDF successfully created at: " + pdfFile.getAbsolutePath());
                
                // Get URI for the file
                Uri pdfUri = FileProvider.getUriForFile(
                        context, 
                        context.getPackageName() + ".provider",
                        pdfFile);
                
                // Return on main thread
                final File finalPdfFile = pdfFile;
                new android.os.Handler(context.getMainLooper()).post(() -> {
                    if (listener != null) {
                        listener.onPdfGenerated(pdfUri, finalPdfFile);
                    }
                });
                
            } catch (Exception e) {
                Log.e(TAG, "Error generating PDF: " + e.getMessage(), e);
                
                // Clean up partial file if created
                try {
                    if (outputStream != null) {
                        outputStream.close();
                    }
                } catch (IOException ioe) {
                    Log.e(TAG, "Error closing output stream", ioe);
                }
                
                if (pdfFile != null && pdfFile.exists()) {
                    pdfFile.delete();
                }
                
                // Return error on main thread
                new android.os.Handler(context.getMainLooper()).post(() -> {
                    if (listener != null) {
                        listener.onError(e);
                    }
                });
            }
        }).start();
    }

    /**
     * Verifies and fixes bill data before PDF generation
     * Ensures subtotal, discount, and tax values are correct
     * @param bill The bill to verify
     */
    private static void verifyBillData(BillModel bill) {
        // Check for valid subtotal
        if (bill.getSubtotal() <= 0 && bill.getItems() != null && !bill.getItems().isEmpty()) {
            // Recalculate subtotal from items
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
            Log.d(TAG, "PdfHelper: Fixed subtotal, recalculated to: " + subtotal);
        }
        
        // Ensure discount is properly applied
        double discountAmount = bill.getSubtotal() * (bill.getDiscountPercentage() / 100.0);
        if (Math.abs(bill.getDiscountAmount() - discountAmount) > 0.01) {
            bill.setDiscountAmount(discountAmount);
            Log.d(TAG, "PdfHelper: Fixed discount amount: " + discountAmount);
        }
        
        // Verify tax calculation
        double amountAfterDiscount = bill.getSubtotal() - bill.getDiscountAmount();
        
        // Ensure CGST rate is set to 9%
        if (Math.abs(bill.getCgstRate() - 9.0) > 0.01) {
            bill.setCgstRate(9.0);
            Log.d(TAG, "PdfHelper: Fixed CGST rate to 9%");
        }
        
        // Ensure SGST rate is set to 9%
        if (Math.abs(bill.getSgstRate() - 9.0) > 0.01) {
            bill.setSgstRate(9.0);
            Log.d(TAG, "PdfHelper: Fixed SGST rate to 9%");
        }
        
        double cgstAmount = amountAfterDiscount * (bill.getCgstRate() / 100.0);
        double sgstAmount = amountAfterDiscount * (bill.getSgstRate() / 100.0);
        
        // Update CGST amount if incorrect
        if (Math.abs(bill.getCgstAmount() - cgstAmount) > 0.01) {
            bill.setCgstAmount(cgstAmount);
            Log.d(TAG, "PdfHelper: Fixed CGST amount: " + cgstAmount);
        }
        
        // Update SGST amount if incorrect
        if (Math.abs(bill.getSgstAmount() - sgstAmount) > 0.01) {
            bill.setSgstAmount(sgstAmount);
            Log.d(TAG, "PdfHelper: Fixed SGST amount: " + sgstAmount);
        }
        
        // Verify total tax amount
        double totalTax = cgstAmount + sgstAmount;
        if (Math.abs(bill.getTaxAmount() - totalTax) > 0.01) {
            bill.setTaxAmount(totalTax);
            Log.d(TAG, "PdfHelper: Fixed total tax amount: " + totalTax);
        }
        
        // Verify total amount
        double totalAmount = amountAfterDiscount + totalTax;
        if (Math.abs(bill.getTotalAmount() - totalAmount) > 0.01) {
            bill.setTotalAmount(totalAmount);
            Log.d(TAG, "PdfHelper: Fixed total amount: " + totalAmount);
        }
    }

    /**
     * Helper method to format payment method display
     */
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

    /**
     * Helper method to safely extract string values from item maps
     */
    private static String getItemStringValue(Map<String, Object> item, String key, String defaultValue) {
        if (item == null || !item.containsKey(key)) {
            return defaultValue;
        }
        
        Object value = item.get(key);
        return value != null ? value.toString() : defaultValue;
    }

    /**
     * Helper method to safely extract integer values from item maps
     */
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

    /**
     * Helper method to safely extract double values from item maps
     */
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

    /**
     * Utility class to handle bill item data extraction
     */
    public static class BillItemData {
        public String name;
        public int quantity;
        public double unitPrice;
        public double totalPrice;
        
        public BillItemData() {
            this.name = "Unknown Item";
            this.quantity = 1;
            this.unitPrice = 0.0;
            this.totalPrice = 0.0;
        }
        
        public static BillItemData fromMap(Map<String, Object> itemMap) {
            BillItemData item = new BillItemData();
            
            if (itemMap == null) {
                return item;
            }
            
            // Extract name
            if (itemMap.containsKey("name")) {
                Object nameObj = itemMap.get("name");
                if (nameObj != null) {
                    item.name = nameObj.toString();
                }
            }
            
            // Extract quantity
            if (itemMap.containsKey("quantity")) {
                Object quantityObj = itemMap.get("quantity");
                if (quantityObj instanceof Number) {
                    item.quantity = ((Number) quantityObj).intValue();
                } else if (quantityObj instanceof String) {
                    try {
                        item.quantity = Integer.parseInt((String) quantityObj);
                    } catch (NumberFormatException e) {
                        // Use default
                    }
                }
            }
            
            // Extract unit price
            if (itemMap.containsKey("price")) {
                Object priceObj = itemMap.get("price");
                if (priceObj instanceof Number) {
                    item.unitPrice = ((Number) priceObj).doubleValue();
                } else if (priceObj instanceof String) {
                    try {
                        item.unitPrice = Double.parseDouble((String) priceObj);
                    } catch (NumberFormatException e) {
                        // Use default
                    }
                }
            }
            
            // Extract total price
            if (itemMap.containsKey("totalPrice")) {
                Object totalObj = itemMap.get("totalPrice");
                if (totalObj instanceof Number) {
                    item.totalPrice = ((Number) totalObj).doubleValue();
                } else if (totalObj instanceof String) {
                    try {
                        item.totalPrice = Double.parseDouble((String) totalObj);
                    } catch (NumberFormatException e) {
                        // Calculate based on quantity and unit price
                        item.totalPrice = item.quantity * item.unitPrice;
                    }
                }
            } else {
                // Calculate if not available
                item.totalPrice = item.quantity * item.unitPrice;
            }
            
            return item;
        }
    }
} 