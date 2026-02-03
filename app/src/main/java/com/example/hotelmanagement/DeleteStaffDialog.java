package com.example.hotelmanagement;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.Window;
import android.widget.Button;
import android.widget.TextView;

import com.example.hotelmanagement.models.StaffModel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class DeleteStaffDialog {
    private final Context context;
    private final StaffModel staff;
    private final OnDeleteConfirmedListener listener;

    public interface OnDeleteConfirmedListener {
        void onDeleteConfirmed(StaffModel staff);
    }

    public DeleteStaffDialog(Context context, StaffModel staff, OnDeleteConfirmedListener listener) {
        this.context = context;
        this.staff = staff;
        this.listener = listener;
    }

    public void show() {
        new MaterialAlertDialogBuilder(context)
            .setTitle("Delete Staff")
            .setMessage("Are you sure you want to delete " + staff.getName() + " (ID: " + staff.getId() + ")? This action cannot be undone.")
            .setPositiveButton("Delete", (dialog, which) -> {
                if (listener != null) {
                    listener.onDeleteConfirmed(staff);
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
} 