package com.example.hotelmanagement.dialogs;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.OrderItemAdapter;
import com.example.hotelmanagement.firebase.FoodOrderFirebaseHelper;
import com.example.hotelmanagement.firebase.TablesFirebaseHelper;
import com.example.hotelmanagement.firebase.RoomsFirebaseHelper;
import com.example.hotelmanagement.models.FoodOrderModel;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ModifyOrderDialog extends AlertDialog {
    
    private final FoodOrderModel order;
    private final FoodOrderFirebaseHelper orderFirebaseHelper;
    private TablesFirebaseHelper tablesFirebaseHelper;
    private RoomsFirebaseHelper roomsFirebaseHelper;
    private OnOrderUpdatedListener listener;
    
    // Interface for callback when order is updated
    public interface OnOrderUpdatedListener {
        void onOrderUpdated();
    }
    
    public ModifyOrderDialog(@NonNull Context context, FoodOrderModel order) {
        super(context);
        this.order = order;
        this.orderFirebaseHelper = new FoodOrderFirebaseHelper(context);
        this.tablesFirebaseHelper = new TablesFirebaseHelper(context);
        this.roomsFirebaseHelper = new RoomsFirebaseHelper(context);
    }
    
    public void setOnOrderUpdatedListener(OnOrderUpdatedListener listener) {
        this.listener = listener;
    }
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Inflate the dialog layout
        LayoutInflater inflater = LayoutInflater.from(getContext());
        View dialogView = inflater.inflate(R.layout.dialog_edit_food_order, null);
        setView(dialogView);
        
        // Get references to views
        RadioGroup radioGroupLocationType = dialogView.findViewById(R.id.radioGroupLocationType);
        RadioButton radioButtonTable = dialogView.findViewById(R.id.radioButtonTable);
        RadioButton radioButtonRoom = dialogView.findViewById(R.id.radioButtonRoom);
        TextInputLayout tilLocationNumber = dialogView.findViewById(R.id.tilLocationNumber);
        EditText etLocationNumber = dialogView.findViewById(R.id.etLocationNumber);
            @SuppressLint({"MissingInflatedId", "LocalSuppress"}) RecyclerView rvOrderItems = dialogView.findViewById(R.id.rvOrderItems);
        TextView tvTotal = dialogView.findViewById(R.id.tvTotal);
        EditText etNotes = dialogView.findViewById(R.id.etNotes);
        Button btnCancel = dialogView.findViewById(R.id.btnCancel);
        Button btnUpdateOrder = dialogView.findViewById(R.id.btnUpdateOrder);
        
        // Set the current table or room
        if (order.getTableNumber() != null && !order.getTableNumber().isEmpty()) {
            radioButtonTable.setChecked(true);
            radioButtonRoom.setChecked(false);
            etLocationNumber.setText(order.getTableNumber());
            tilLocationNumber.setHint("Table Number");
        } else if (order.getRoomNumber() != null && !order.getRoomNumber().isEmpty()) {
            radioButtonTable.setChecked(false);
            radioButtonRoom.setChecked(true);
            etLocationNumber.setText(order.getRoomNumber());
            tilLocationNumber.setHint("Room Number");
        }
        
        // Setup radio button listeners
        radioGroupLocationType.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.radioButtonTable) {
                tilLocationNumber.setHint("Table Number");
            } else {
                tilLocationNumber.setHint("Room Number");
            }
        });
        
        // Setup order items RecyclerView
        List<Map<String, Object>> orderItems = order.getItems() != null 
                ? new ArrayList<>(order.getItems()) : new ArrayList<>();
        
        OrderItemAdapter adapter = new OrderItemAdapter(getContext(), orderItems);
        rvOrderItems.setLayoutManager(new LinearLayoutManager(getContext()));
        rvOrderItems.setAdapter(adapter);
        
        // Set current notes
        if (order.getNotes() != null) {
            etNotes.setText(order.getNotes());
        }
        
        // Calculate total - make it final to ensure it remains unchanged
        final double total;
        {
            double tempTotal = 0.0;
            for (Map<String, Object> item : orderItems) {
                if (item.containsKey("subtotal")) {
                    try {
                        tempTotal += Double.parseDouble(item.get("subtotal").toString());
                            } catch (NumberFormatException e) {
                        // Handle parsing exception
                    }
                } else if (item.containsKey("price") && item.containsKey("quantity")) {
                    try {
                        double price = Double.parseDouble(item.get("price").toString());
                        int quantity = Integer.parseInt(item.get("quantity").toString());
                        tempTotal += price * quantity;
                            } catch (NumberFormatException e) {
                        // Handle parsing exception
                    }
                }
            }
            total = tempTotal; // Assign to final variable
        }
        
        tvTotal.setText(String.format("Total: $%.2f", total));
        
        // Setup cancel button
        btnCancel.setOnClickListener(v -> dismiss());
        
        // Setup update button
        btnUpdateOrder.setOnClickListener(v -> {
            // Validate location number
            String locationNumber = etLocationNumber.getText().toString().trim();
            if (locationNumber.isEmpty()) {
                Toast.makeText(getContext(), "Please enter a location number", Toast.LENGTH_SHORT).show();
                return;
            }
            
            boolean isTable = radioButtonTable.isChecked();
            
            // Check if we're changing the location and if the new location is available
            if (isTable) {
                if (!locationNumber.equals(order.getTableNumber())) {
                    // Check if the new table is available
                    tablesFirebaseHelper.checkTableAvailability(locationNumber, new TablesFirebaseHelper.TablesCallback<Boolean>() {
                        @Override
                        public void onSuccess(Boolean isAvailable) {
                            if (!isAvailable) {
                                Toast.makeText(getContext(), 
                                    "Table " + locationNumber + " is currently occupied. Please choose a different table.", 
                                    Toast.LENGTH_SHORT).show();
                            } else {
                                // Table is available, proceed with update
                                updateOrderWithNewLocation(locationNumber, null, orderItems, etNotes.getText().toString().trim(), total);
                            }
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            Toast.makeText(getContext(), "Error checking table availability: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                    return; // Wait for callback
                }
            } else {
                if (!locationNumber.equals(order.getRoomNumber())) {
                    // Check if the new room is available
                    roomsFirebaseHelper.checkRoomAvailability(locationNumber, new RoomsFirebaseHelper.RoomsCallback<Boolean>() {
                        @Override
                        public void onSuccess(Boolean isAvailable) {
                            if (!isAvailable) {
                                Toast.makeText(getContext(), 
                                    "Room " + locationNumber + " is currently occupied. Please choose a different room.", 
                                    Toast.LENGTH_SHORT).show();
                            } else {
                                // Room is available, proceed with update
                                updateOrderWithNewLocation(null, locationNumber, orderItems, etNotes.getText().toString().trim(), total);
                            }
                        }

                        @Override
                        public void onError(Exception e) {
                            Toast.makeText(getContext(), "Error checking room availability: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                    return; // Wait for callback
                }
            }
            
            // If we're here, we're not changing the location or we're setting it to the same value
            String tableNumber = isTable ? locationNumber : null;
            String roomNumber = isTable ? null : locationNumber;
            updateOrderWithNewLocation(tableNumber, roomNumber, orderItems, etNotes.getText().toString().trim(), total);
        });
    }
    
    // Helper method to update the order with new location once availability is checked
    private void updateOrderWithNewLocation(String tableNumber, String roomNumber, 
                                         List<Map<String, Object>> orderItems, 
                                         String notes, double total) {
        // Update order details
        order.setTableNumber(tableNumber);
        order.setRoomNumber(roomNumber);
        order.setItems(orderItems);
        order.setNotes(notes);
        order.setTotalAmount(total);
        
        // Save the updated order
            orderFirebaseHelper.updateOrder(order, new FoodOrderFirebaseHelper.FirebaseCallback<String>() {
                @Override
                public void onSuccess(String result) {
                Toast.makeText(getContext(), "Order updated successfully", Toast.LENGTH_SHORT).show();
                
                // Notify listener
                if (listener != null) {
                    listener.onOrderUpdated();
                }
                
                // Dismiss the dialog
                dismiss();
                }

                @Override
            public void onError(Exception exception) {
                Toast.makeText(getContext(), 
                    "Error updating order: " + exception.getMessage(), 
                    Toast.LENGTH_SHORT).show();
            }
        });
    }
} 