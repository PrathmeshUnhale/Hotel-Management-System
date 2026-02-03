package com.example.hotelmanagement;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.example.hotelmanagement.firebase.StaffFirebaseHelper;

import java.util.HashMap;

public class WorkStatusDialog extends Dialog {
    private static final String TAG = "WorkStatusDialog";
    private Context context;
    private StaffFirebaseHelper firebaseHelper;
    private HashMap<String, String> work;
    private TextView textTask;
    private TextView textStaffName;
    private TextView textDueDate;
    private Spinner spinnerStatus;
    private EditText editCompletionNotes;
    private ProgressBar progressBar;

    public WorkStatusDialog(Context context, HashMap<String, String> work) {
        super(context);
        this.context = context;
        this.work = work;
        this.firebaseHelper = new StaffFirebaseHelper(context);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_work_status);

        // Initialize views
        textTask = findViewById(R.id.textTask);
        textStaffName = findViewById(R.id.textStaffName);
        textDueDate = findViewById(R.id.textDueDate);
        spinnerStatus = findViewById(R.id.spinnerStatus);
        editCompletionNotes = findViewById(R.id.editCompletionNotes);
        progressBar = findViewById(R.id.progressBar);
        Button btnUpdate = findViewById(R.id.btnUpdate);
        Button btnCancel = findViewById(R.id.btnCancel);

        // Set work details
        textTask.setText(work.get("task"));
        textStaffName.setText(work.get("staff_name"));
        textDueDate.setText(work.get("date"));

        // Setup status spinner
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(context,
                R.array.work_status_array, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStatus.setAdapter(adapter);

        // Set current status in spinner
        String currentStatus = work.get("status");
        for (int i = 0; i < adapter.getCount(); i++) {
            if (adapter.getItem(i).toString().equals(currentStatus)) {
                spinnerStatus.setSelection(i);
                break;
            }
        }

        // Set click listeners
        btnUpdate.setOnClickListener(v -> updateWorkStatus());
        btnCancel.setOnClickListener(v -> dismiss());
    }

    private void updateWorkStatus() {
        String newStatus = spinnerStatus.getSelectedItem().toString();
        String workId = work.get("id");
        String completionNotes = editCompletionNotes != null ? editCompletionNotes.getText().toString().trim() : "";
        
        // Log the values for debugging
        Log.d(TAG, "Updating work status - ID: " + workId + ", New Status: " + newStatus);
        
        if (workId == null || workId.isEmpty()) {
            Toast.makeText(context, "Error: Work ID is missing", Toast.LENGTH_SHORT).show();
            return;
        }
        
        showLoading(true);
        
        firebaseHelper.updateWorkAllocationStatus(workId, newStatus, new StaffFirebaseHelper.FirebaseCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean result) {
                showLoading(false);
                Toast.makeText(context, "Work status updated successfully", Toast.LENGTH_SHORT).show();
                dismiss();
            }

            @Override
            public void onError(Exception e) {
                showLoading(false);
                Log.e(TAG, "Error updating work status", e);
                Toast.makeText(context, "Failed to update work status: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void showLoading(boolean show) {
        if (progressBar != null) {
            progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        }
    }
} 