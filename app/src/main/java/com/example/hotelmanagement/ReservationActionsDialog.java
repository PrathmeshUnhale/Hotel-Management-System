package com.example.hotelmanagement;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.TextView;
import java.util.HashMap;

public class ReservationActionsDialog extends Dialog {
    private Context context;
    private HashMap<String, String> reservation;
    private ReservationActionListener listener;

    public interface ReservationActionListener {
        void onCheckout(String reservationId);
        void onEdit(HashMap<String, String> reservation);
        void onDelete(String reservationId);
    }

    public ReservationActionsDialog(Context context, HashMap<String, String> reservation, 
                                  ReservationActionListener listener) {
        super(context);
        this.context = context;
        this.reservation = reservation;
        this.listener = listener;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_reservation_actions);

        // Initialize text fields
        TextView textGuestName = findViewById(R.id.textGuestName);
        TextView textRoomNumber = findViewById(R.id.textRoomNumber);
        TextView textDates = findViewById(R.id.textDates);
        TextView textStatus = findViewById(R.id.textStatus);

        // Set reservation details
        textGuestName.setText(reservation.get("guest_name"));
        textRoomNumber.setText("Room: " + reservation.get("room_number"));
        textDates.setText("Check-In: " + reservation.get("check_in") + 
                         "\nCheck-Out: " + reservation.get("check_out"));
        textStatus.setText("Status: " + reservation.get("status"));

        // Initialize action buttons
        Button btnCheckout = findViewById(R.id.btnCheckout);
        Button btnEdit = findViewById(R.id.btnEdit);
        Button btnDelete = findViewById(R.id.btnDelete);
        Button btnClose = findViewById(R.id.btnClose);

        // Only enable checkout button if status is "Confirmed" or "Checked In"
        String status = reservation.get("status");
        if ("Confirmed".equals(status) || "Checked In".equals(status)) {
            btnCheckout.setEnabled(true);
            btnCheckout.setAlpha(1.0f);
        } else {
            btnCheckout.setEnabled(false);
            btnCheckout.setAlpha(0.5f);
        }

        // Set button click listeners
        btnCheckout.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCheckout(reservation.get("reservation_id"));
            }
            dismiss();
        });

        btnEdit.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEdit(reservation);
            }
            dismiss();
        });

        btnDelete.setOnClickListener(v -> {
            if (listener != null) {
                // Show confirmation dialog before deleting
                DeleteConfirmationDialog confirmDialog = new DeleteConfirmationDialog(context,
                    () -> {
                        listener.onDelete(reservation.get("reservation_id"));
                        dismiss();
                    });
                confirmDialog.show();
            }
        });

        btnClose.setOnClickListener(v -> dismiss());
    }
} 