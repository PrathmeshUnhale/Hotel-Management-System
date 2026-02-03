package com.example.hotelmanagement;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.Window;
import android.widget.Button;

public class DeleteConfirmationDialog extends Dialog {
    private Context context;
    private OnDeleteConfirmedListener listener;

    public interface OnDeleteConfirmedListener {
        void onDeleteConfirmed();
    }

    public DeleteConfirmationDialog(Context context, OnDeleteConfirmedListener listener) {
        super(context);
        this.context = context;
        this.listener = listener;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_delete_confirmation);

        Button btnConfirm = findViewById(R.id.btnConfirmDelete);
        Button btnCancel = findViewById(R.id.btnCancelDelete);

        btnConfirm.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDeleteConfirmed();
            }
            dismiss();
        });

        btnCancel.setOnClickListener(v -> dismiss());
    }
} 