package com.example.hotelmanagement.utils;

import android.content.Context;
import android.os.Environment;
import android.util.Log;

import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.property.TextAlignment;
import com.example.hotelmanagement.models.BillModel;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

public class InvoicePDFGenerator {
    private static final String TAG = "InvoicePDFGenerator";

    public static File generateInvoice(Context context, BillModel bill) throws Exception {
        // Create PDF file
        String fileName = "Invoice_" + bill.getOrderId() + ".pdf";
        File pdfFile = new File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), fileName);

        // Initialize PDF writer
        PdfWriter writer = new PdfWriter(pdfFile);
        PdfDocument pdfDocument = new PdfDocument(writer);
        Document document = new Document(pdfDocument);

        try {
            // Add Header
            Paragraph header = new Paragraph("TAX INVOICE")
                    .setBold()
                    .setFontSize(20)
                    .setTextAlignment(TextAlignment.CENTER);
            document.add(header);
            document.add(new Paragraph("\n"));

            // Add Business Details
            document.add(new Paragraph(bill.getBusinessName()).setBold());
            document.add(new Paragraph(bill.getBusinessAddress()));
            document.add(new Paragraph("Phone: " + bill.getBusinessPhone()));
            document.add(new Paragraph("GSTIN: " + bill.getGstNumber()));
            document.add(new Paragraph("\n"));

            // Add Invoice Details
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
            String date = sdf.format(new Date(bill.getTimestamp()));
            
            Table infoTable = new Table(new float[]{1, 1});
            infoTable.addCell(new Cell().add(new Paragraph("Invoice No: " + bill.getBillId())));
            infoTable.addCell(new Cell().add(new Paragraph("Date: " + date)));
            document.add(infoTable);
            document.add(new Paragraph("\n"));

            // Add Items Table
            float[] columnWidths = {200, 100, 100, 100};
            Table table = new Table(columnWidths);
            
            // Add table headers
            table.addCell(new Cell().add(new Paragraph("Item Description").setBold()));
            table.addCell(new Cell().add(new Paragraph("Quantity").setBold()));
            table.addCell(new Cell().add(new Paragraph("Rate").setBold()));
            table.addCell(new Cell().add(new Paragraph("Amount").setBold()));

            // Add items
            for (Map<String, Object> item : bill.getItems()) {
                String name = (String) item.get("name");
                long quantity = (long) item.get("quantity");
                double price = ((Number) item.get("price")).doubleValue();
                double amount = quantity * price;

                table.addCell(new Cell().add(new Paragraph(name)));
                table.addCell(new Cell().add(new Paragraph(String.valueOf(quantity))));
                table.addCell(new Cell().add(new Paragraph(String.format("₹%.2f", price))));
                table.addCell(new Cell().add(new Paragraph(String.format("₹%.2f", amount))));
            }
            document.add(table);
            document.add(new Paragraph("\n"));

            // Add Totals
            Table totalsTable = new Table(new float[]{2, 1});
            
            totalsTable.addCell(new Cell().add(new Paragraph("Subtotal:").setBold()));
            totalsTable.addCell(new Cell().add(new Paragraph(String.format("₹%.2f", bill.getSubtotal()))));
            
            totalsTable.addCell(new Cell().add(new Paragraph(String.format("CGST (%.1f%%):", bill.getCgstRate())).setBold()));
            totalsTable.addCell(new Cell().add(new Paragraph(String.format("₹%.2f", bill.getCgstAmount()))));
            
            totalsTable.addCell(new Cell().add(new Paragraph(String.format("SGST (%.1f%%):", bill.getSgstRate())).setBold()));
            totalsTable.addCell(new Cell().add(new Paragraph(String.format("₹%.2f", bill.getSgstAmount()))));
            
            if (bill.getDiscountAmount() > 0) {
                totalsTable.addCell(new Cell().add(new Paragraph("Discount:").setBold()));
                totalsTable.addCell(new Cell().add(new Paragraph(String.format("₹%.2f", bill.getDiscountAmount()))));
            }
            
            totalsTable.addCell(new Cell().add(new Paragraph("Total Amount:").setBold()));
            totalsTable.addCell(new Cell().add(new Paragraph(String.format("₹%.2f", bill.getTotalAmount()))));
            
            document.add(totalsTable);
            document.add(new Paragraph("\n"));

            // Add Footer
            document.add(new Paragraph("Thank you for your business!"));
            document.add(new Paragraph("This is a computer-generated invoice"));

            return pdfFile;

        } finally {
            document.close();
        }
    }
} 