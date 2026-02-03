package com.example.hotelmanagement;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.SimpleAdapter;
import android.widget.Toast;

import com.example.hotelmanagement.firebase.StaffFirebaseHelper;
import com.example.hotelmanagement.models.WorkAllocationModel;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class WorkAllocationDialog extends Dialog {
    private static final String TAG = "WorkAllocationDialog";
    private Context context;
    private ListView listView;
    private ProgressBar progressBar;
    private StaffFirebaseHelper firebaseHelper;
    private List<WorkAllocationModel> workAllocationList;

    public WorkAllocationDialog(Context context) {
        super(context);
        this.context = context;
        this.firebaseHelper = new StaffFirebaseHelper(context);
        this.workAllocationList = new ArrayList<>();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_work_allocation);

        listView = findViewById(R.id.listViewWork);
        FloatingActionButton fabAddWork = findViewById(R.id.fabAddWork);
        Button btnClose = findViewById(R.id.btnClose);
        progressBar = findViewById(R.id.progressBar);

        loadWorkAllocations();

        fabAddWork.setOnClickListener(v -> showAddWorkDialog());
        btnClose.setOnClickListener(v -> dismiss());
    }

    private void loadWorkAllocations() {
        showLoading(true);
        
        firebaseHelper.getAllWorkAllocations(new StaffFirebaseHelper.FirebaseCallback<List<WorkAllocationModel>>() {
            @Override
            public void onSuccess(List<WorkAllocationModel> result) {
                workAllocationList = result;
                List<HashMap<String, String>> displayList = new ArrayList<>();
                
                for (WorkAllocationModel work : workAllocationList) {
                    HashMap<String, String> item = new HashMap<>();
                    item.put("id", work.getId());
                    item.put("staff_name", work.getStaffName());
                    item.put("task", work.getTask());
                    item.put("date", work.getDueDate());
                    item.put("status", work.getStatus());
                    displayList.add(item);
                }

                SimpleAdapter adapter = new SimpleAdapter(
                    context,
                    displayList,
                    R.layout.item_work,
                    new String[]{"staff_name", "task", "date", "status"},
                    new int[]{R.id.textStaffName, R.id.textTask, R.id.textDate, R.id.textStatus}
                );
                listView.setAdapter(adapter);

                // Handle work status update
                listView.setOnItemClickListener((parent, view, position, id) -> {
                    WorkAllocationModel selectedWork = workAllocationList.get(position);
                    HashMap<String, String> work = new HashMap<>();
                    work.put("id", selectedWork.getId());
                    work.put("staff_name", selectedWork.getStaffName());
                    work.put("task", selectedWork.getTask());
                    work.put("date", selectedWork.getDueDate());
                    work.put("status", selectedWork.getStatus());
                    showWorkStatusDialog(work);
                });
                showLoading(false);
            }

            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error loading work allocations", e);
                Toast.makeText(context, "Failed to load work allocations: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                showLoading(false);
            }
        });
    }

    private void showAddWorkDialog() {
        AddWorkDialog dialog = new AddWorkDialog(context);
        dialog.setOnDismissListener(dialogInterface -> loadWorkAllocations());
        dialog.show();
    }

    private void showWorkStatusDialog(HashMap<String, String> work) {
        WorkStatusDialog dialog = new WorkStatusDialog(context, work);
        dialog.setOnDismissListener(dialogInterface -> loadWorkAllocations());
        dialog.show();
    }
    
    private void showLoading(boolean show) {
        if (progressBar != null) {
            progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        }
    }
} 