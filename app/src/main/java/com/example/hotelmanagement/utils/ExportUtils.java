package com.example.hotelmanagement.utils;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Environment;
import android.util.Log;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.example.hotelmanagement.models.BillModel;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.property.TextAlignment;
import com.itextpdf.layout.property.UnitValue;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Utility class to handle exporting financial data to various formats
 */
public class ExportUtils {
    private static final String TAG = "ExportUtils";

    /**
     * Export financial data to PDF
     * @param context Application context
     * @param bills List of bills to export
     * @param startDate Start date of the period
     * @param endDate End date of the period
     * @param paymentSummary Summary of revenue by payment method
     * @return True if export was successful, false otherwise
     */
    public static boolean exportToPDF(Context context, List<BillModel> bills, 
                                     Date startDate, Date endDate,
                                     Map<String, Double> paymentSummary) {
        try {
            // Create directory if it doesn't exist
            File pdfDir = new File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "Finance");
            if (!pdfDir.exists()) {
                pdfDir.mkdirs();
            }

            // Create file with timestamp to avoid overwriting
            SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
            String timestamp = sdf.format(new Date());
            String fileName = "FinancialReport_" + timestamp + ".pdf";
            File pdfFile = new File(pdfDir, fileName);

            // Create PDF writer and document
            PdfWriter writer = new PdfWriter(pdfFile);
            PdfDocument pdf = new PdfDocument(writer);
            Document document = new Document(pdf);

            // Add title
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
            String title = "Financial Report: " + dateFormat.format(startDate) + " to " + dateFormat.format(endDate);
            
            Paragraph titleParagraph = new Paragraph(title)
                    .setBold()
                    .setFontSize(16)
                    .setTextAlignment(TextAlignment.CENTER);
            document.add(titleParagraph);

            // Add date and time of generation
            Paragraph generatedDate = new Paragraph("Generated on: " + dateFormat.format(new Date()) + 
                                                   " at " + new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date()))
                    .setFontSize(10)
                    .setTextAlignment(TextAlignment.RIGHT);
            document.add(generatedDate);
            
            document.add(new Paragraph("\n"));

            // Add summary section
            document.add(new Paragraph("Summary").setBold().setFontSize(14));
            
            // Total revenue
            double totalRevenue = 0;
            for (BillModel bill : bills) {
                totalRevenue += bill.getTotalAmount();
            }
            
            // Create summary table
            Table summaryTable = new Table(UnitValue.createPercentArray(new float[]{50, 50}));
            summaryTable.setWidth(UnitValue.createPercentValue(100));
            
            // Add total bills
            summaryTable.addCell(new Cell().add(new Paragraph("Total Bills:").setBold()));
            summaryTable.addCell(new Cell().add(new Paragraph(String.valueOf(bills.size()))));
            
            // Add total revenue
            summaryTable.addCell(new Cell().add(new Paragraph("Total Revenue:").setBold()));
            summaryTable.addCell(new Cell().add(new Paragraph(CurrencyUtils.formatToRupees(totalRevenue))));
            
            // Add average bill value
            double avgBillValue = bills.isEmpty() ? 0 : totalRevenue / bills.size();
            summaryTable.addCell(new Cell().add(new Paragraph("Average Bill Value:").setBold()));
            summaryTable.addCell(new Cell().add(new Paragraph(CurrencyUtils.formatToRupees(avgBillValue))));
            
            document.add(summaryTable);
            document.add(new Paragraph("\n"));
            
            // Add payment method breakdown
            document.add(new Paragraph("Payment Method Breakdown").setBold().setFontSize(14));
            Table paymentTable = new Table(UnitValue.createPercentArray(new float[]{60, 40}));
            paymentTable.setWidth(UnitValue.createPercentValue(100));
            
            // Add headers
            paymentTable.addHeaderCell(new Cell().add(new Paragraph("Payment Method").setBold()));
            paymentTable.addHeaderCell(new Cell().add(new Paragraph("Amount").setBold()));
            
            // Add payment methods
            for (Map.Entry<String, Double> entry : paymentSummary.entrySet()) {
                paymentTable.addCell(new Cell().add(new Paragraph(entry.getKey())));
                paymentTable.addCell(new Cell().add(new Paragraph(CurrencyUtils.formatToRupees(entry.getValue()))));
            }
            
            document.add(paymentTable);
            document.add(new Paragraph("\n"));
            
            // Add transaction details
            document.add(new Paragraph("Transaction Details").setBold().setFontSize(14));
            Table transactionTable = new Table(UnitValue.createPercentArray(new float[]{15, 40, 15, 15, 15}));
            transactionTable.setWidth(UnitValue.createPercentValue(100));
            
            // Add headers
            transactionTable.addHeaderCell(new Cell().add(new Paragraph("Bill ID").setBold()));
            transactionTable.addHeaderCell(new Cell().add(new Paragraph("Date & Time").setBold()));
            transactionTable.addHeaderCell(new Cell().add(new Paragraph("Payment").setBold()));
            transactionTable.addHeaderCell(new Cell().add(new Paragraph("Items").setBold()));
            transactionTable.addHeaderCell(new Cell().add(new Paragraph("Amount").setBold()));
            
            // Add transactions
            SimpleDateFormat billDateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
            for (BillModel bill : bills) {
                String billId = bill.getBillId() != null ? bill.getBillId() : "N/A";
                String billDate = bill.getBillTime() != null ? billDateFormat.format(bill.getBillTime()) : "N/A";
                String paymentMethod = bill.getPaymentMethod() != null ? bill.getPaymentMethod() : "N/A";
                int itemCount = bill.getItems() != null ? bill.getItems().size() : 0;
                double amount = bill.getTotalAmount();
                
                transactionTable.addCell(new Cell().add(new Paragraph(billId)));
                transactionTable.addCell(new Cell().add(new Paragraph(billDate)));
                transactionTable.addCell(new Cell().add(new Paragraph(paymentMethod)));
                transactionTable.addCell(new Cell().add(new Paragraph(String.valueOf(itemCount))));
                transactionTable.addCell(new Cell().add(new Paragraph(CurrencyUtils.formatToRupees(amount))));
            }
            
            document.add(transactionTable);
            
            // Close document
            document.close();
            
            // Share the PDF
            sharePDF(context, pdfFile);
            
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Error exporting to PDF: " + e.getMessage(), e);
            Toast.makeText(context, "Error exporting to PDF: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            return false;
        }
    }
    
    /**
     * Export financial data to CSV
     * @param context Application context
     * @param bills List of bills to export
     * @param startDate Start date of the period
     * @param endDate End date of the period
     * @return True if export was successful, false otherwise
     */
    public static boolean exportToCSV(Context context, List<BillModel> bills, Date startDate, Date endDate) {
        try {
            // Create directory if it doesn't exist
            File csvDir = new File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "Finance");
            if (!csvDir.exists()) {
                csvDir.mkdirs();
            }

            // Create file with timestamp to avoid overwriting
            SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
            String timestamp = sdf.format(new Date());
            String fileName = "FinancialReport_" + timestamp + ".csv";
            File csvFile = new File(csvDir, fileName);

            // Create CSV Printer
            CSVPrinter printer = new CSVPrinter(new FileWriter(csvFile), CSVFormat.DEFAULT);
            
            // Add header
            String[] header = {"Bill ID", "Date", "Time", "Customer Name", "Table/Room", "Payment Method", "Items", "Total Amount"};
            printer.printRecord(header);
            
            // Add transactions
            SimpleDateFormat dateFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
            
            for (BillModel bill : bills) {
                String billId = bill.getBillId() != null ? bill.getBillId() : "";
                String date = bill.getBillTime() != null ? dateFmt.format(bill.getBillTime()) : "";
                String time = bill.getBillTime() != null ? timeFmt.format(bill.getBillTime()) : "";
                String customerName = "Guest";
                String tableRoom = bill.getTableNumber() != null ? bill.getTableNumber() : "";
                String paymentMethod = bill.getPaymentMethod() != null ? bill.getPaymentMethod() : "";
                String itemCount = bill.getItems() != null ? String.valueOf(bill.getItems().size()) : "0";
                String amount = CurrencyUtils.formatToRupees(bill.getTotalAmount()).replace("₹", "");
                
                String[] row = {billId, date, time, customerName, tableRoom, paymentMethod, itemCount, amount};
                printer.printRecord(row);
            }
            
            // Close printer
            printer.close();
            
            // Share the CSV
            shareCSV(context, csvFile);
            
            return true;
        } catch (IOException e) {
            Log.e(TAG, "Error exporting to CSV: " + e.getMessage(), e);
            Toast.makeText(context, "Error exporting to CSV: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            return false;
        }
    }
    
    /**
     * Share a PDF file with other apps
     * @param context Application context
     * @param file The PDF file to share
     */
    private static void sharePDF(Context context, File file) {
        try {
            if (file.exists()) {
                Uri fileUri = FileProvider.getUriForFile(
                        context,
                        context.getPackageName() + ".provider",
                        file);

                Intent intent = new Intent(Intent.ACTION_SEND);
                intent.setType("application/pdf");
                intent.putExtra(Intent.EXTRA_STREAM, fileUri);
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                
                Intent chooser = Intent.createChooser(intent, "Share Financial Report");
                
                // Check if this is an activity context
                if (context instanceof android.app.Activity) {
                    context.startActivity(chooser);
                } else {
                    // If not an activity context, add the NEW_TASK flag
                    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(chooser);
                }
                
                Log.d("ExportUtils", "PDF shared successfully");
            } else {
                Log.e("ExportUtils", "PDF file does not exist");
            }
        } catch (Exception e) {
            Log.e("ExportUtils", "Error sharing PDF: " + e.getMessage(), e);
        }
    }
    
    /**
     * Share a CSV file with other apps
     * @param context Application context
     * @param file The CSV file to share
     */
    private static void shareCSV(Context context, File file) {
        try {
            if (file.exists()) {
                Uri fileUri = FileProvider.getUriForFile(
                        context,
                        context.getPackageName() + ".provider",
                        file);

                Intent intent = new Intent(Intent.ACTION_SEND);
                intent.setType("text/csv");
                intent.putExtra(Intent.EXTRA_STREAM, fileUri);
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                
                Intent chooser = Intent.createChooser(intent, "Share Financial Report");
                
                // Check if this is an activity context
                if (context instanceof android.app.Activity) {
                    context.startActivity(chooser);
                } else {
                    // If not an activity context, add the NEW_TASK flag
                    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(chooser);
                }
                
                Log.d("ExportUtils", "CSV shared successfully");
            } else {
                Log.e("ExportUtils", "CSV file does not exist");
            }
        } catch (Exception e) {
            Log.e("ExportUtils", "Error sharing CSV: " + e.getMessage(), e);
        }
    }
} 