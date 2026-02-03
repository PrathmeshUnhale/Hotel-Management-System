package com.example.hotelmanagement.utils;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.pdf.PdfDocument;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.print.PageRange;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;
import android.print.pdf.PrintedPdfDocument;
import android.view.View;

/**
 * An adapter that converts a View to a printable document
 */
public class ViewPrintAdapter extends PrintDocumentAdapter {
    private static final String TAG = "ViewPrintAdapter";
    
    private final View view;
    private final String documentName;
    private PrintedPdfDocument pdfDocument;
    
    public ViewPrintAdapter(View view, String documentName) {
        this.view = view;
        this.documentName = documentName;
    }
    
    @Override
    public void onLayout(PrintAttributes oldAttributes, PrintAttributes newAttributes, 
                         CancellationSignal cancellationSignal, PrintDocumentAdapter.LayoutResultCallback callback, Bundle extras) {
        // If cancellation was requested, we don't need to proceed
        if (cancellationSignal.isCanceled()) {
            callback.onLayoutCancelled();
            return;
        }
        
        // Create a new PdfDocument with the requested page attributes
        pdfDocument = new PrintedPdfDocument(view.getContext(), newAttributes);
        
        // Create document info
        PrintDocumentInfo.Builder builder = new PrintDocumentInfo
                .Builder(documentName)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(1);
                
        PrintDocumentInfo info = builder.build();
        callback.onLayoutFinished(info, true);
    }
    
    @Override
    public void onWrite(final PageRange[] pageRanges,
                       final ParcelFileDescriptor destination,
                       final CancellationSignal cancellationSignal,
                       final PrintDocumentAdapter.WriteResultCallback callback) {
        // If cancellation was requested, we don't need to proceed
        if (cancellationSignal.isCanceled()) {
            callback.onWriteCancelled();
            return;
        }
        
        try {
            // Start page
            PdfDocument.Page page = pdfDocument.startPage(0);
            Canvas canvas = page.getCanvas();
            
            // Get the dimensions of the view
            int viewWidth = view.getWidth();
            int viewHeight = view.getHeight();
            
            // Scale factors to fit the view to the page
            float pageWidth = canvas.getWidth();
            float pageHeight = canvas.getHeight();
            float scale = Math.min(pageWidth / viewWidth, pageHeight / viewHeight);
            
            // Draw the scaled view
            canvas.save();
            canvas.scale(scale, scale);
            view.draw(canvas);
            canvas.restore();
            
            // Finish the page
            pdfDocument.finishPage(page);
            
            // Write the document
            pdfDocument.writeTo(new ParcelFileDescriptor.AutoCloseOutputStream(destination));
            callback.onWriteFinished(new PageRange[]{PageRange.ALL_PAGES});
            
        } catch (Exception e) {
            callback.onWriteFailed(e.getMessage());
        } finally {
            if (pdfDocument != null) {
                pdfDocument.close();
            }
        }
    }
} 