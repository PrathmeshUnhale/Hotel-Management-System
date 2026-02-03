package com.example.hotelmanagement.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.utils.PdfDocumentAdapter;

import java.io.File;

public class PrintJobActivity extends AppCompatActivity {

    private static final String TAG = "PrintJobActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_print_job);
        
        // Get the PDF file URI from the intent
        Intent intent = getIntent();
        if (intent != null && intent.getData() != null) {
            Uri fileUri = intent.getData();
            printPdf(fileUri);
        } else {
            Toast.makeText(this, "No file to print", Toast.LENGTH_SHORT).show();
            finish();
        }
    }
    
    private void printPdf(Uri fileUri) {
        try {
            String jobName = "Invoice_" + System.currentTimeMillis();
            
            // Get print manager
            PrintManager printManager = (PrintManager) getSystemService(PRINT_SERVICE);
            if (printManager == null) {
                Toast.makeText(this, "Print service not available", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            
            // Create print adapter for PDF document
            PrintDocumentAdapter printAdapter = new PdfDocumentAdapter(this, fileUri);
            
            // Create print job
            printManager.print(jobName, printAdapter, new PrintAttributes.Builder().build());
            
            // Show message
            Toast.makeText(this, "Print job sent to printer", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e(TAG, "Error printing document: " + e.getMessage(), e);
            Toast.makeText(this, "Error printing: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        } finally {
            // Finish activity after a short delay to allow Toast to display
            getWindow().getDecorView().postDelayed(this::finish, 1000);
        }
    }
} 