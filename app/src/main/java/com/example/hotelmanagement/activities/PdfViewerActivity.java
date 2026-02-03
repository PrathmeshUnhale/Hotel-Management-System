package com.example.hotelmanagement.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.hotelmanagement.R;

/**
 * Simple activity for PDF viewing that redirects to the system PDF viewer
 */
public class PdfViewerActivity extends AppCompatActivity {
    private static final String TAG = "PdfViewerActivity";
    public static final String EXTRA_PDF_URI = "pdf_uri";
    public static final String EXTRA_PDF_TITLE = "pdf_title";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pdf_viewer);
        
        try {
            // Get PDF URI from intent
            Uri pdfUri = getIntent().getParcelableExtra(EXTRA_PDF_URI);
            
            if (pdfUri == null) {
                showError("No PDF URI provided");
                return;
            }
            
            // Open with system PDF viewer
            Intent viewIntent = new Intent(Intent.ACTION_VIEW);
            viewIntent.setDataAndType(pdfUri, "application/pdf");
            viewIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            
            startActivity(viewIntent);
            
            // Close this activity - we're just a redirector
            finish();
            
        } catch (Exception e) {
            Log.e(TAG, "Error opening PDF: " + e.getMessage(), e);
            showError("Error opening PDF. No PDF viewer app found: " + e.getMessage());
        }
    }
    
    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        finish();
    }
} 