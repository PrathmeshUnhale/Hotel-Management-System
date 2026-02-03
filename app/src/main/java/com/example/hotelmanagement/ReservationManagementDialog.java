package com.example.hotelmanagement;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.ListView;
import android.widget.SimpleAdapter;
import android.widget.Toast;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import android.database.Cursor;

public class ReservationManagementDialog extends Dialog {
    private Context context;
    private ReservationDBHelper dbHelper;
    private ListView listView;

    public ReservationManagementDialog(Context context) {
        super(context);
        this.context = context;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_reservation_management);

        listView = findViewById(R.id.listViewReservations);
        FloatingActionButton fabAddReservation = findViewById(R.id.fabAddReservation);
        Button btnClose = findViewById(R.id.btnClose);

        loadReservations();

        fabAddReservation.setOnClickListener(v -> showAddReservationDialog());
        btnClose.setOnClickListener(v -> dismiss());
    }

    private void loadReservations() {
        List<HashMap<String, String>> reservationList = new ArrayList<>();
        Cursor cursor = (Cursor) dbHelper.getAllReservations();
        
        if (cursor != null) {
            try {
                while (cursor.moveToNext()) {
                    HashMap<String, String> reservation = new HashMap<>();
                    reservation.put("reservation_id", String.valueOf(cursor.getInt(cursor.getColumnIndex("id"))));
                    reservation.put("guest_name", cursor.getString(cursor.getColumnIndex("guest_name")));
                    reservation.put("room_number", String.valueOf(cursor.getInt(cursor.getColumnIndex("room_number"))));
                    reservation.put("check_in", cursor.getString(cursor.getColumnIndex("check_in_date")));
                    reservation.put("check_out", cursor.getString(cursor.getColumnIndex("check_out_date")));
                    reservation.put("status", cursor.getString(cursor.getColumnIndex("status")));
                    reservationList.add(reservation);
                }
            } finally {
                cursor.close();
            }
        }

        SimpleAdapter adapter = new SimpleAdapter(
            context,
            reservationList,
            R.layout.item_reservation,
            new String[]{"guest_name", "room_number", "check_in", "check_out", "status"},
            new int[]{R.id.textGuestName, R.id.textRoomNumber, R.id.textCheckIn, 
                     R.id.textCheckOut, R.id.textStatus}
        );
        listView.setAdapter(adapter);

        // Handle reservation actions
        listView.setOnItemClickListener((parent, view, position, id) -> {
            HashMap<String, String> reservation = reservationList.get(position);
            showReservationActionsDialog(reservation);
        });
    }

    private void showAddReservationDialog() {
        AddReservationDialog dialog = new AddReservationDialog(context);
        dialog.setOnDismissListener(dialogInterface -> loadReservations());
        dialog.show();
    }

    private void showReservationActionsDialog(HashMap<String, String> reservation) {
        ReservationActionsDialog dialog = new ReservationActionsDialog(context, reservation,
            new ReservationActionsDialog.ReservationActionListener() {
                @Override
                public void onCheckout(String reservationId) {
                    if (dbHelper.updateReservationStatus(Integer.parseInt(reservationId), "Checked Out")) {
                        Toast.makeText(context, "Reservation checked out successfully", Toast.LENGTH_SHORT).show();
                        loadReservations();
                    } else {
                        Toast.makeText(context, "Failed to update reservation status", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onEdit(HashMap<String, String> reservation) {
                    EditReservationDialog editDialog = new EditReservationDialog(context, reservation);
                    editDialog.setOnDismissListener(dialogInterface -> loadReservations());
                    editDialog.show();
                }

                @Override
                public void onDelete(String reservationId) {
                    // Show confirmation dialog before deleting
                    DeleteConfirmationDialog confirmDialog = new DeleteConfirmationDialog(context,
                        () -> {
                            dbHelper.deleteReservation(reservationId);
                            Toast.makeText(context, "Reservation deleted successfully", Toast.LENGTH_SHORT).show();
                            loadReservations();
                        });
                    confirmDialog.show();
                }
            });
        dialog.show();
    }
}