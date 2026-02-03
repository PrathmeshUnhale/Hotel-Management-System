package com.example.hotelmanagement.utils;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Environment;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import android.util.Log;
import android.widget.Toast;
import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.BillModel;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import com.example.hotelmanagement.HotelApplication;
import com.example.hotelmanagement.activities.PrintJobActivity;
import com.example.hotelmanagement.utils.CurrencyUtils;

public class PDFInvoiceGenerator {
    private static final String TAG = "PDFInvoiceGenerator";
    private final Context context;
    private final Paint titlePaint;
    private final Paint contentPaint;
    private final Paint boldPaint;
    private final Paint tablePaint;

    public PDFInvoiceGenerator(Context context) {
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
            // Use the context that's already available as a class member
            // instead of trying to get it from HotelApplication.getInstance()
            
            // Get FileProvider URI for the PDF file
            Uri pdfUri = FileProvider.getUriForFile(
                context,
                context.getPackageName() + ".provider",
                pdfFile
            );
            
            // Create intent for PrintJobActivity
            Intent intent = new Intent(context, PrintJobActivity.class);
            intent.setData(pdfUri);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            
            // Start PrintJobActivity
            context.startActivity(intent);
        } catch (Exception e) {
            Log.e(TAG, "Error starting print activity: " + e.getMessage(), e);
            // Fall back to sharing if printing fails
            sharePdf(pdfFile);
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
            
            // Create chooser with NEW_TASK flag instead of adding it to the original intent
            Intent chooserIntent = Intent.createChooser(shareIntent, "Share Invoice");
            chooserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            
            context.startActivity(chooserIntent);
        } catch (Exception e) {
            Log.e(TAG, "Error sharing PDF: " + e.getMessage(), e);
            Toast.makeText(context, "Error sharing: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    public File generateInvoice(BillModel bill) throws IOException {
        // Verify bill has valid data before generating PDF
        verifyBillData(bill);
        
        PdfDocument document = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create(); // A4 size
        PdfDocument.Page page = document.startPage(pageInfo);
        Canvas canvas = page.getCanvas();

        int y = 50; // Starting Y position
        int leftMargin = 40;
        int rightMargin = 555;

        // Draw header
        canvas.drawText("TAX INVOICE", (rightMargin - leftMargin) / 2 + leftMargin, y, titlePaint);
        y += 40;

        // Business details
        canvas.drawText(bill.getBusinessName() != null ? bill.getBusinessName() : "HOTEL MANAGEMENT", leftMargin, y, boldPaint);
        y += 20;
        canvas.drawText(bill.getBusinessAddress() != null ? bill.getBusinessAddress() : "123 Main Street, City, India", leftMargin, y, contentPaint);
        y += 20;
        canvas.drawText("Phone: " + (bill.getBusinessPhone() != null ? bill.getBusinessPhone() : "+91-234-567-8901"), leftMargin, y, contentPaint);
        y += 20;
        
        // Use either gstNumber or businessGSTIN, with a fallback
        String gstDisplay = "GSTIN: ";
        if (bill.getGstNumber() != null && !bill.getGstNumber().isEmpty()) {
            gstDisplay += bill.getGstNumber();
        } else if (bill.getBusinessGSTIN() != null && !bill.getBusinessGSTIN().isEmpty()) {
            gstDisplay += bill.getBusinessGSTIN();
        } else {
            gstDisplay += "22AAAAA0000A1Z5"; // Default value
        }
        canvas.drawText(gstDisplay, leftMargin, y, contentPaint);
        y += 40;

        // Invoice details
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
        String date = sdf.format(new Date(bill.getTimestamp()));
        
        canvas.drawText("Invoice No: " + bill.getBillId(), leftMargin, y, contentPaint);
        canvas.drawText("Date: " + date, rightMargin - 200, y, contentPaint);
        y += 40;

        // Table header
        drawTableRow(canvas, leftMargin, y, "Item", "Qty", "Rate", "Amount", boldPaint);
        y += 20;

        // Items
        for (Map<String, Object> item : bill.getItems()) {
            try {
                String name = (String) item.get("name");
                // Safely convert quantity to double regardless of original type
                Number quantityNum = (Number) item.get("quantity");
                double quantity = quantityNum.doubleValue();
                
                // Safely convert price to double
                double price = ((Number) item.get("price")).doubleValue();
                double amount = quantity * price;
    
                drawTableRow(canvas, leftMargin, y, 
                    name,
                    String.format(Locale.getDefault(), "%.0f", quantity), // Format as whole number
                    CurrencyUtils.formatToRupees(price),
                    CurrencyUtils.formatToRupees(amount),
                    contentPaint);
                y += 20;
            } catch (Exception e) {
                Log.e(TAG, "Error processing item: " + e.getMessage(), e);
                // Continue with next item
            }
        }

        y += 20;
        
        // Order matters: Subtotal, then discount, then taxes, then total
        // First: Subtotal
        canvas.drawText("Subtotal:", rightMargin - 200, y, boldPaint);
        canvas.drawText(CurrencyUtils.formatToRupees(bill.getSubtotal()), rightMargin - 80, y, contentPaint);
        y += 20;
        
        // Second: Discount (if applicable)
        if (bill.getDiscountAmount() > 0) {
            canvas.drawText(String.format(Locale.getDefault(), "Discount (%.1f%%):", bill.getDiscountPercentage()), rightMargin - 200, y, boldPaint);
            canvas.drawText("-" + CurrencyUtils.formatToRupees(bill.getDiscountAmount()), rightMargin - 80, y, contentPaint);
            y += 20;
        }
        
        // Calculate amount after discount for display purposes
        double amountAfterDiscount = bill.getSubtotal() - bill.getDiscountAmount();
        canvas.drawText("Amount After Discount:", rightMargin - 200, y, boldPaint);
        canvas.drawText(CurrencyUtils.formatToRupees(amountAfterDiscount), rightMargin - 80, y, contentPaint);
        y += 20;

        // Third: Taxes - CGST and SGST
        canvas.drawText(String.format(Locale.getDefault(), "CGST (%.1f%%):", bill.getCgstRate()), rightMargin - 200, y, boldPaint);
        canvas.drawText(CurrencyUtils.formatToRupees(bill.getCgstAmount()), rightMargin - 80, y, contentPaint);
        y += 20;

        canvas.drawText(String.format(Locale.getDefault(), "SGST (%.1f%%):", bill.getSgstRate()), rightMargin - 200, y, boldPaint);
        canvas.drawText(CurrencyUtils.formatToRupees(bill.getSgstAmount()), rightMargin - 80, y, contentPaint);
        y += 20;
        
        // Total tax amount
        canvas.drawText("Total Tax:", rightMargin - 200, y, boldPaint);
        canvas.drawText(CurrencyUtils.formatToRupees(bill.getTaxAmount()), rightMargin - 80, y, contentPaint);
        y += 20;

        // Finally: Total Amount
        canvas.drawText("Total Amount:", rightMargin - 200, y, boldPaint);
        canvas.drawText(CurrencyUtils.formatToRupees(bill.getTotalAmount()), rightMargin - 80, y, contentPaint);
        y += 40;

        // Footer
        canvas.drawText("Thank you for your business!", leftMargin, y, contentPaint);
        y += 20;
        canvas.drawText("This is a computer-generated invoice", leftMargin, y, contentPaint);

        document.finishPage(page);

        // Save the document
        File pdfFile = new File(context.getExternalFilesDir(null), 
            "Invoice_" + bill.getOrderId() + ".pdf");
        document.writeTo(new FileOutputStream(pdfFile));
        document.close();

        return pdfFile;
    }

    private void drawTableRow(Canvas canvas, int x, int y, String col1, String col2, 
                            String col3, String col4, Paint paint) {
        canvas.drawText(col1, x, y, paint);
        canvas.drawText(col2, x + 250, y, paint);
        canvas.drawText(col3, x + 350, y, paint);
        canvas.drawText(col4, x + 450, y, paint);
    }

    /**
     * Method to verify and fix bill data if needed before generating PDF
     * @param bill The bill to verify
     */
    private void verifyBillData(BillModel bill) {
        // Check for null fields that might cause NullPointerException
        if (bill.getGstNumber() == null) {
            bill.setGstNumber(bill.getBusinessGSTIN() != null ? bill.getBusinessGSTIN() : "22AAAAA0000A1Z5");
            Log.d(TAG, "PDFInvoiceGenerator: Fixed null GST number");
        }
        
        if (bill.getBusinessName() == null) {
            bill.setBusinessName("HOTEL MANAGEMENT");
            Log.d(TAG, "PDFInvoiceGenerator: Fixed null business name");
        }
        
        if (bill.getBusinessAddress() == null) {
            bill.setBusinessAddress("123 Main Street, City, India");
            Log.d(TAG, "PDFInvoiceGenerator: Fixed null business address");
        }
        
        if (bill.getBusinessPhone() == null) {
            bill.setBusinessPhone("+91-234-567-8901");
            Log.d(TAG, "PDFInvoiceGenerator: Fixed null business phone");
        }
        
        // Check for valid subtotal
        if (bill.getSubtotal() <= 0 && bill.getItems() != null && !bill.getItems().isEmpty()) {
            // Recalculate subtotal from items
            double subtotal = 0.0;
            for (Map<String, Object> item : bill.getItems()) {
                try {
                    Number quantityNum = (Number) item.get("quantity");
                    Number priceNum = (Number) item.get("price");
                    
                    if (quantityNum != null && priceNum != null) {
                        // Safely convert to double regardless of the original Number type
                        double quantity = quantityNum.doubleValue();
                        double price = priceNum.doubleValue();
                        double itemTotal = quantity * price;
                        subtotal += itemTotal;
                        Log.d(TAG, "Item: " + item.get("name") + ", Qty: " + quantity + 
                              ", Price: " + price + ", Total: " + itemTotal);
                    } else {
                        Log.e(TAG, "Null quantity or price for item: " + item.get("name"));
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error calculating item total: " + e.getMessage(), e);
                }
            }
            bill.setSubtotal(subtotal);
            Log.d(TAG, "PDFInvoiceGenerator: Fixed subtotal, recalculated to: " + subtotal);
        }
        
        // Ensure discount is properly applied
        double discountAmount = bill.getSubtotal() * (bill.getDiscountPercentage() / 100.0);
        if (Math.abs(bill.getDiscountAmount() - discountAmount) > 0.01) {
            bill.setDiscountAmount(discountAmount);
            Log.d(TAG, "PDFInvoiceGenerator: Fixed discount amount: " + discountAmount);
        }
        
        // Verify tax calculation
        double amountAfterDiscount = bill.getSubtotal() - bill.getDiscountAmount();
        
        // Ensure CGST rate is set to 9%
        if (Math.abs(bill.getCgstRate() - 9.0) > 0.01) {
            bill.setCgstRate(9.0);
            Log.d(TAG, "PDFInvoiceGenerator: Fixed CGST rate to 9%");
        }
        
        // Ensure SGST rate is set to 9%
        if (Math.abs(bill.getSgstRate() - 9.0) > 0.01) {
            bill.setSgstRate(9.0);
            Log.d(TAG, "PDFInvoiceGenerator: Fixed SGST rate to 9%");
        }
        
        double cgstAmount = amountAfterDiscount * (bill.getCgstRate() / 100.0);
        double sgstAmount = amountAfterDiscount * (bill.getSgstRate() / 100.0);
        
        // Update CGST amount if incorrect
        if (Math.abs(bill.getCgstAmount() - cgstAmount) > 0.01) {
            bill.setCgstAmount(cgstAmount);
            Log.d(TAG, "PDFInvoiceGenerator: Fixed CGST amount: " + cgstAmount);
        }
        
        // Update SGST amount if incorrect
        if (Math.abs(bill.getSgstAmount() - sgstAmount) > 0.01) {
            bill.setSgstAmount(sgstAmount);
            Log.d(TAG, "PDFInvoiceGenerator: Fixed SGST amount: " + sgstAmount);
        }
        
        // Verify total tax amount
        double totalTax = cgstAmount + sgstAmount;
        if (Math.abs(bill.getTaxAmount() - totalTax) > 0.01) {
            bill.setTaxAmount(totalTax);
            Log.d(TAG, "PDFInvoiceGenerator: Fixed total tax amount: " + totalTax);
        }
        
        // Verify total amount
        double totalAmount = amountAfterDiscount + totalTax;
        if (Math.abs(bill.getTotalAmount() - totalAmount) > 0.01) {
            bill.setTotalAmount(totalAmount);
            Log.d(TAG, "PDFInvoiceGenerator: Fixed total amount: " + totalAmount);
        }
    }
} 