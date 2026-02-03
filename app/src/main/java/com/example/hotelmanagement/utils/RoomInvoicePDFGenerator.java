package com.example.hotelmanagement.utils;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Environment;
import androidx.core.content.FileProvider;
import android.util.Log;
import android.widget.Toast;

import com.example.hotelmanagement.activities.PrintJobActivity;
import com.example.hotelmanagement.models.BillModel;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

/**
 * PDF Generator specifically for room invoices
 */
public class RoomInvoicePDFGenerator {
    private static final String TAG = "RoomInvoicePDFGenerator";
    private final Context context;
    private final Paint titlePaint;
    private final Paint contentPaint;
    private final Paint boldPaint;
    private final Paint tablePaint;

    public RoomInvoicePDFGenerator(Context context) {
        this.context = context;

        titlePaint = new Paint();
        titlePaint.setTextSize(18f);
        titlePaint.setFakeBoldText(true);

        contentPaint = new Paint();
        contentPaint.setTextSize(12f);

        boldPaint = new Paint();
        boldPaint.setTextSize(12f);
        boldPaint.setFakeBoldText(true);

        tablePaint = new Paint();
        tablePaint.setTextSize(12f);
    }

    /**
     * Generate PDF invoice and either print it or share it
     * @param bill The bill model to generate invoice for
     * @param isPrint Whether to print (true) or share (false)
     * @throws IOException If there's an error generating the PDF
     */
    public void generatePdfInvoice(BillModel bill, boolean isPrint) throws IOException {
        File pdfFile = generateInvoice(bill);
        if (pdfFile != null) {
            if (isPrint) {
                printPdf(pdfFile);
            } else {
                sharePdf(pdfFile);
            }
        } else {
            Toast.makeText(context, "Error generating invoice", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Print the PDF file
     * @param pdfFile The PDF file to print
     */
    private void printPdf(File pdfFile) {
        try {
            Uri fileUri = FileProvider.getUriForFile(
                    context,
                    context.getApplicationContext().getPackageName() + ".provider",
                    pdfFile);

            Intent intent = new Intent(context, PrintJobActivity.class);
            intent.putExtra("pdf_uri", fileUri.toString());
            intent.putExtra("document_name", "Room_Invoice_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date()));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception e) {
            Log.e(TAG, "Error printing PDF: " + e.getMessage(), e);
            Toast.makeText(context, "Error printing: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Share the PDF file
     * @param pdfFile The PDF file to share
     */
    private void sharePdf(File pdfFile) {
        try {
            // Get URI for the file using FileProvider
            Uri fileUri = FileProvider.getUriForFile(
                    context,
                    context.getApplicationContext().getPackageName() + ".provider",
                    pdfFile);

            // Create share intent
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("application/pdf");
            shareIntent.putExtra(Intent.EXTRA_STREAM, fileUri);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(Intent.createChooser(shareIntent, "Share Room Invoice"));
        } catch (Exception e) {
            Log.e(TAG, "Error sharing PDF: " + e.getMessage(), e);
            Toast.makeText(context, "Error sharing: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Generate a PDF invoice for room booking
     * @param bill The bill to generate invoice for
     * @return The generated PDF file
     * @throws IOException If there's an error generating the PDF
     */
    public File generateInvoice(BillModel bill) throws IOException {
        // Create PDF document
        PdfDocument document = new PdfDocument();
        
        // Configuration for A4 page
        int pageWidth = 595; // A4 width in points
        int pageHeight = 842; // A4 height in points
        int margin = 50; // Margins
        
        // Create a page
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create();
        PdfDocument.Page page = document.startPage(pageInfo);
        Canvas canvas = page.getCanvas();
        
        int xPos = margin;
        int yPos = margin;
        int lineHeight = 15;
        
        // Generate invoice content
        yPos = generateRoomInvoice(canvas, bill, xPos, yPos, lineHeight, pageWidth - (2 * margin));
        
        // Finalize the page
        document.finishPage(page);
        
        // Generate file name with unique ID
        String filePrefix = "Room_Invoice_";
        String fileName = filePrefix + bill.getBillId().substring(0, Math.min(8, bill.getBillId().length())) + ".pdf";
        
        // Create file in external storage
        File pdfFile = new File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), fileName);
        
        // Write PDF content to file
        FileOutputStream fos = new FileOutputStream(pdfFile);
        document.writeTo(fos);
        document.close();
        fos.close();
        
        Log.d(TAG, "Room PDF invoice generated at: " + pdfFile.getAbsolutePath());
        return pdfFile;
    }
    
    /**
     * Generate a room invoice on the PDF canvas
     */
    private int generateRoomInvoice(Canvas canvas, BillModel bill, int xPos, int yPos, int lineHeight, int maxWidth) {
        // Draw hotel name as title
        canvas.drawText(bill.getBusinessName(), xPos, yPos, titlePaint);
        yPos += lineHeight * 2;
        
        // Draw business details
        canvas.drawText(bill.getBusinessAddress(), xPos, yPos, contentPaint);
        yPos += lineHeight;
        
        if (bill.getBusinessGSTIN() != null) {
            canvas.drawText("GSTIN: " + bill.getBusinessGSTIN(), xPos, yPos, contentPaint);
            yPos += lineHeight;
        }
        
        canvas.drawText("Phone: " + bill.getBusinessPhone(), xPos, yPos, contentPaint);
        yPos += lineHeight * 2;
        
        // Draw invoice header
        String invoiceTitle = "ROOM INVOICE";
        float titleWidth = titlePaint.measureText(invoiceTitle);
        canvas.drawText(invoiceTitle, xPos + (maxWidth - titleWidth) / 2, yPos, titlePaint);
        yPos += lineHeight * 2;
        
        // Draw invoice details
        String billId = bill.getBillId();
        if (billId != null && billId.length() > 8) {
            billId = billId.substring(0, 8);
        }
        
        canvas.drawText("Invoice #: " + billId, xPos, yPos, boldPaint);
        
        // Format date on the right side
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
        String dateText = "Date: " + dateFormat.format(new Date(bill.getTimestamp()));
        float dateWidth = contentPaint.measureText(dateText);
        canvas.drawText(dateText, xPos + maxWidth - dateWidth, yPos, contentPaint);
        yPos += lineHeight * 2;
        
        // Guest details
        canvas.drawText("Guest: " + bill.getGuestName(), xPos, yPos, contentPaint);
        yPos += lineHeight;
        
        // Room details
        canvas.drawText("Room: " + bill.getRoomNumber() + " (" + bill.getRoomType() + ")", xPos, yPos, contentPaint);
        yPos += lineHeight;
        
        // Stay duration and dates
        if (bill.getCheckInDate() != null) {
            canvas.drawText("Check-in Date: " + formatTimestamp(bill.getCheckInDate()), xPos, yPos, contentPaint);
            yPos += lineHeight;
        }
        
        if (bill.getCheckOutDate() != null) {
            canvas.drawText("Check-out Date: " + formatTimestamp(bill.getCheckOutDate()), xPos, yPos, contentPaint);
            yPos += lineHeight;
        }
        
        String nightsText = "Number of Nights: " + bill.getDaysStayed();
        canvas.drawText(nightsText, xPos, yPos, contentPaint);
        yPos += lineHeight * 2;
        
        // Draw line separator
        canvas.drawLine(xPos, yPos, xPos + maxWidth, yPos, contentPaint);
        yPos += lineHeight;
        
        // Draw table headers
        String headerText = "ITEM                       QTY   PRICE     TOTAL";
        canvas.drawText(headerText, xPos, yPos, boldPaint);
        yPos += lineHeight;
        
        // Draw line separator
        canvas.drawLine(xPos, yPos, xPos + maxWidth, yPos, contentPaint);
        yPos += lineHeight;
        
        // Draw items
        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        
        if (bill.getItems() != null) {
            for (Map<String, Object> item : bill.getItems()) {
                String name = (String) item.get("name");
                Double quantity = ((Number) item.get("quantity")).doubleValue();
                Double price = ((Number) item.get("price")).doubleValue();
                Double total = price * quantity;
                
                String formattedLine = String.format("%-25s %3.0f   %-8s %s",
                        truncateString(name, 25),
                        quantity,
                        currencyFormat.format(price),
                        currencyFormat.format(total));
                
                canvas.drawText(formattedLine, xPos, yPos, contentPaint);
                yPos += lineHeight;
            }
        }
        
        // Draw line separator
        yPos += lineHeight / 2;
        canvas.drawLine(xPos, yPos, xPos + maxWidth, yPos, contentPaint);
        yPos += lineHeight;
        
        // Draw totals
        int totalXPos = xPos + 300; // Position for amount values
        
        // Subtotal
        canvas.drawText("Subtotal:", totalXPos - 80, yPos, contentPaint);
        String subtotalText = currencyFormat.format(bill.getSubtotal());
        canvas.drawText(subtotalText, totalXPos, yPos, contentPaint);
        yPos += lineHeight;
        
        // Discount if applicable
        if (bill.getDiscountAmount() > 0) {
            canvas.drawText("Discount (" + String.format("%.1f", bill.getDiscountPercentage()) + "%):", 
                    totalXPos - 80, yPos, contentPaint);
            String discountText = currencyFormat.format(bill.getDiscountAmount());
            canvas.drawText(discountText, totalXPos, yPos, contentPaint);
            yPos += lineHeight;
        }
        
        // Calculate amount after discount for display purposes
        double amountAfterDiscount = bill.getSubtotal() - bill.getDiscountAmount();
        canvas.drawText("Amount After Discount:", totalXPos - 80, yPos, contentPaint);
        canvas.drawText(currencyFormat.format(amountAfterDiscount), totalXPos, yPos, contentPaint);
        yPos += lineHeight;
        
        // GST details
        canvas.drawText("CGST (" + bill.getCgstRate() + "%):", totalXPos - 80, yPos, contentPaint);
        String cgstText = currencyFormat.format(bill.getCgstAmount());
        canvas.drawText(cgstText, totalXPos, yPos, contentPaint);
        yPos += lineHeight;
        
        canvas.drawText("SGST (" + bill.getSgstRate() + "%):", totalXPos - 80, yPos, contentPaint);
        String sgstText = currencyFormat.format(bill.getSgstAmount());
        canvas.drawText(sgstText, totalXPos, yPos, contentPaint);
        yPos += lineHeight;
        
        // Total tax amount
        canvas.drawText("Total Tax:", totalXPos - 80, yPos, contentPaint);
        canvas.drawText(currencyFormat.format(bill.getTaxAmount()), totalXPos, yPos, contentPaint);
        yPos += lineHeight;
        
        // Draw line separator
        canvas.drawLine(totalXPos - 100, yPos, xPos + maxWidth, yPos, contentPaint);
        yPos += lineHeight;
        
        // Total amount
        canvas.drawText("TOTAL:", totalXPos - 80, yPos, boldPaint);
        String totalText = currencyFormat.format(bill.getTotalAmount());
        canvas.drawText(totalText, totalXPos, yPos, boldPaint);
        yPos += lineHeight * 2;
        
        // Payment info
        canvas.drawText("Payment Method: " + bill.getPaymentMethod(), xPos, yPos, contentPaint);
        yPos += lineHeight;
        canvas.drawText("Payment Status: " + bill.getPaymentStatus(), xPos, yPos, contentPaint);
        yPos += lineHeight * 2;
        
        // Footer
        String footerText = "Thank you for staying with us!";
        float footerWidth = contentPaint.measureText(footerText);
        canvas.drawText(footerText, xPos + (maxWidth - footerWidth) / 2, yPos, contentPaint);
        yPos += lineHeight;
        
        // Add computer-generated notice
        String generatedText = "This is a computer-generated invoice";
        float generatedWidth = contentPaint.measureText(generatedText);
        canvas.drawText(generatedText, xPos + (maxWidth - generatedWidth) / 2, yPos, contentPaint);
        
        return yPos;
    }
    
    /**
     * Helper method to truncate strings with ellipsis
     */
    private String truncateString(String str, int maxLength) {
        if (str == null) return "";
        if (str.length() <= maxLength) {
            return str;
        }
        return str.substring(0, maxLength - 3) + "...";
    }
    
    /**
     * Format timestamp to a readable date string
     */
    private String formatTimestamp(com.google.firebase.Timestamp timestamp) {
        if (timestamp == null) return "N/A";
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
        return sdf.format(timestamp.toDate());
    }
} 