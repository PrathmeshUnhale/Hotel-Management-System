package com.example.hotelmanagement.fragments;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.appcompat.app.AlertDialog;
import android.text.Editable;
import android.text.TextWatcher;
import com.example.hotelmanagement.adapters.ImprovedMenuItemAdapter;
import com.example.hotelmanagement.adapters.SelectedFoodItemsAdapter;
import com.example.hotelmanagement.managers.TableRoomManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import java.text.NumberFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.activities.DynamicTable;
import com.example.hotelmanagement.activities.KitchenActivity;
import com.example.hotelmanagement.adapters.MenuItemSelectionAdapter;
import com.example.hotelmanagement.firebase.FoodFirebaseHelper;
import com.example.hotelmanagement.firebase.FoodOrderFirebaseHelper;
import com.example.hotelmanagement.firebase.RoomsFirebaseHelper;
import com.example.hotelmanagement.firebase.TablesFirebaseHelper;
import com.example.hotelmanagement.models.FoodItem;
import com.example.hotelmanagement.models.FoodOrderModel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import android.graphics.Rect;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

public class KitchenFragment extends Fragment {

    private TablesFirebaseHelper tablesFirebaseHelper;
    private RoomsFirebaseHelper roomsFirebaseHelper;
    private FoodFirebaseHelper foodFirebaseHelper;
    private FoodOrderFirebaseHelper foodOrderFirebaseHelper;
    
    // Table and room data
    private Map<String, Boolean> availableTables = new HashMap<>();
    private Map<String, Boolean> availableRooms = new HashMap<>();
    
    // Button for showing table and room counts
    private View btnShowTablesRooms;

    // Add this field to track the current dialog
    private AlertDialog currentDialog;

    public KitchenFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                           Bundle savedInstanceState) {
        View view = null;
        try {
            view = inflater.inflate(R.layout.fragment_kitchen, container, false);
            
            // Initialize Firebase helpers with null checks
            try {
                initializeFirebaseHelpers();
                
                // Load table and room data
                loadTableAndRoomData();
            } catch (Exception e) {
                Log.e("KitchenFragment", "Error initializing Firebase helpers: " + e.getMessage());
                if (isAdded()) {
                    Toast.makeText(requireContext(), "Error initializing data services", Toast.LENGTH_SHORT).show();
                }
            }
            
            // Initialize views with null check
            if (view != null) {
                initializeViews(view);
            }
        } catch (Exception e) {
            Log.e("KitchenFragment", "Error inflating fragment: " + e.getMessage());
            // Fallback to an empty view if inflation fails
            if (view == null && inflater != null && container != null) {
                view = new View(inflater.getContext());
            }
        }
        return view != null ? view : new View(inflater.getContext());
    }

    private void initializeFirebaseHelpers() {
        if (foodFirebaseHelper == null) {
            foodFirebaseHelper = new FoodFirebaseHelper(requireContext());
        }
        
        if (foodOrderFirebaseHelper == null) {
            foodOrderFirebaseHelper = new FoodOrderFirebaseHelper(requireContext());
        }
        
        if (tablesFirebaseHelper == null) {
            tablesFirebaseHelper = new TablesFirebaseHelper(requireContext());
        }
        
        if (roomsFirebaseHelper == null) {
            roomsFirebaseHelper = new RoomsFirebaseHelper(requireContext());
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        
        Log.d("KitchenFragment", "KitchenFragment resumed");
        
        // Refresh data when returning to the fragment
        try {
            if (isAdded()) {
                // First initialize Firebase helpers
                initializeFirebaseHelpers();
                
                // Show a quick refresh indicator
                if (getView() != null) {
                    Toast.makeText(requireContext(), "Refreshing data...", Toast.LENGTH_SHORT).show();
                }
                
                // Get reference to TableRoomManager
                if (getContext() != null) {
                    TableRoomManager tableRoomManager = TableRoomManager.getInstance(getContext());
                    
                    // First sync the TableRoomManager with Firestore
                    tableRoomManager.syncWithFirestore(new TableRoomManager.OnSyncCompleteListener() {
                        @Override
                        public void onSyncComplete() {
                            Log.d("KitchenFragment", "TableRoomManager sync complete in onResume");
                            
                            // Now load fresh table and room data
                            loadTableAndRoomData();
                        }
                    });
                } else {
                    // Fallback if context is not available
                    loadTableAndRoomData();
                }
            }
        } catch (Exception e) {
            Log.e("KitchenFragment", "Error in onResume: " + e.getMessage());
            // Still try to load data even if there was an error
            loadTableAndRoomData();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        try {
            // Clean up Firebase helpers
            // Only call cleanup on helpers that definitely have the method
            if (foodFirebaseHelper != null) {
                foodFirebaseHelper.cleanup();
            }
            if (foodOrderFirebaseHelper != null) {
                foodOrderFirebaseHelper.cleanup();
            }
            
            // Clear data structures
            if (availableTables != null) {
                availableTables.clear();
            }
            if (availableRooms != null) {
                availableRooms.clear();
            }
            
            Log.d("KitchenFragment", "Resources cleaned up in onDestroyView");
        } catch (Exception e) {
            Log.e("KitchenFragment", "Error cleaning up resources: " + e.getMessage());
        }
    }

    private void loadTableAndRoomData() {
        try {
            // Get reference to TableRoomManager
            if (getContext() != null) {
                TableRoomManager tableRoomManager = TableRoomManager.getInstance(getContext());
                
                // Initialize tables and rooms if needed
                tableRoomManager.initializeFirebaseTablesAndRooms();
                
                // Get data from TableRoomManager
                availableTables = tableRoomManager.getAllocatedTables();
                availableRooms = tableRoomManager.getAllocatedRooms();
                
                // Only update UI if the dialog is already showing
                if (isAdded() && getView() != null) {
                    requireActivity().runOnUiThread(() -> {
                        if (btnShowTablesRooms != null && btnShowTablesRooms.getVisibility() == View.VISIBLE) {
                            // Only refresh the dialog if it's already showing
                            if (currentDialog != null && currentDialog.isShowing()) {
                                currentDialog.dismiss();
                                createTablesAndRoomsDialog();
                            }
                        }
                    });
                }
            }
        } catch (Exception e) {
            Log.e("KitchenFragment", "Exception in loadTableAndRoomData: " + e.getMessage());
            availableTables = new HashMap<>();
            availableRooms = new HashMap<>();
        }
    }

    private void initializeViews(View view) {
        // Kitchen Staff Button - Navigate to KitchenStaffFragment instead of KitchenActivity
        View kitchenStaffButton = view.findViewById(R.id.kitchenStaffButton);
        kitchenStaffButton.setOnClickListener(v -> {
            try {
                // Navigate to Kitchen Staff Orders Fragment
                NavController navController = Navigation.findNavController(v);
                navController.navigate(R.id.action_nav_kitchen_to_kitchenStaffFragment);
            } catch (Exception e) {
                Toast.makeText(requireContext(), "Navigation error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                Log.e("KitchenFragment", "Error navigating to KitchenStaffFragment: " + e.getMessage(), e);
            }
        });

        // Hospitality Staff Button
        View hospitalityStaffButton = view.findViewById(R.id.hospitalityStaffButton);
        hospitalityStaffButton.setOnClickListener(v -> {
            try {
                // Navigate to Hospitality Staff Fragment
                NavController navController = Navigation.findNavController(v);
                navController.navigate(R.id.action_nav_kitchen_to_hospitalityStaffFragment);
            } catch (Exception e) {
                Toast.makeText(requireContext(), "Navigation error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                Log.e("KitchenFragment", "Error navigating: " + e.getMessage(), e);
            }
        });
        
        // Tables and Rooms Button
        btnShowTablesRooms = view.findViewById(R.id.btnShowTablesRooms);
        if (btnShowTablesRooms != null) {
            btnShowTablesRooms.setOnClickListener(v -> {
                showTablesAndRoomsInfo();
            });
        } else {
            Log.e("KitchenFragment", "Tables and Rooms button not found");
        }
    }
    
    private void setupLocationDropdown(EditText editText, boolean isTable) {
        // We no longer need to set up dropdown adapters as we're now using a simple EditText
        // Instead, we'll just provide a hint to guide the user
        if (isTable) {
            editText.setHint("Enter table number (e.g., 1, 2, 3)");
        } else {
            editText.setHint("Enter room number (e.g., 101, 102)");
        }
    }
    
    private void showFoodItemSelectionDialog(FoodItemsSelectedListener listener) {
        try {
            if (foodFirebaseHelper == null) {
                Log.e("KitchenFragment", "FoodFirebaseHelper is null");
                if (isAdded()) {
                    Toast.makeText(requireContext(), "Error: Database helper not initialized", Toast.LENGTH_SHORT).show();
                }
                return;
            }
            
            if (listener == null) {
                Log.e("KitchenFragment", "FoodItemsSelectedListener is null");
                return;
            }
            
            // Get menu items from Firebase
            foodFirebaseHelper.getAllFoodItemsWithImages(new FoodFirebaseHelper.OnFoodItemsLoadedListener() {
                @Override
                public void onFoodItemsLoaded(List<FoodItem> items) {
                    try {
                        if (!isAdded()) return;
                        
                        if (items == null || items.isEmpty()) {
                            Toast.makeText(requireContext(), "No food items available", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        
                        // Sort items by category
                        try {
                            Collections.sort(items, (a, b) -> {
                                if (a == null || a.getCategory() == null) return -1;
                                if (b == null || b.getCategory() == null) return 1;
                                return a.getCategory().compareTo(b.getCategory());
                            });
                        } catch (Exception e) {
                            Log.e("KitchenFragment", "Error sorting items: " + e.getMessage());
                            // Continue without sorting if there's an error
                        }
                        
                        // Create dialog
                        View dialogView = getLayoutInflater().inflate(R.layout.dialog_select_food_items, null);
                        if (dialogView == null) {
                            Log.e("KitchenFragment", "Error inflating dialog_select_food_items layout");
                            return;
                        }
                        
                        // Get dialog views
                        RecyclerView rvItems = dialogView.findViewById(R.id.rvFoodItems);
                        TextView tvTotalAmount = dialogView.findViewById(R.id.tvTotalAmount);
                        EditText etSearchFood = dialogView.findViewById(R.id.etSearchFood);
                        
                        if (rvItems == null) {
                            Log.e("KitchenFragment", "RecyclerView with ID rvFoodItems not found in layout");
                            return;
                        }
                        
                        // Setup RecyclerView
                        rvItems.setLayoutManager(new LinearLayoutManager(requireContext()));
                        
                        // Create adapter with selection capability - Create defensive copy of items
                        List<FoodItem> allItems = new ArrayList<>();
                        for (FoodItem item : items) {
                            if (item != null) {
                                allItems.add(item);
                            }
                        }
                        
                        // Create a copy to use for filtering
                        final List<FoodItem> filteredItems = new ArrayList<>(allItems);
                        
                        MenuItemSelectionAdapter adapter = new MenuItemSelectionAdapter(
                                requireContext(), 
                                filteredItems,
                                tvTotalAmount,
                                true    // isSelectionMode parameter
                        );
                        rvItems.setAdapter(adapter);
                        
                        // Set up search functionality
                        if (etSearchFood != null) {
                            etSearchFood.addTextChangedListener(new android.text.TextWatcher() {
                                @Override
                                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                                    // Not needed
                                }

                                @Override
                                public void onTextChanged(CharSequence s, int start, int before, int count) {
                                    // Not needed
                                }

                                @Override
                                public void afterTextChanged(android.text.Editable s) {
                                    try {
                                        String searchText = s.toString().toLowerCase().trim();
                                        filteredItems.clear();
                                        
                                        if (searchText.isEmpty()) {
                                            // If search is empty, show all items
                                            filteredItems.addAll(allItems);
                                        } else {
                                            // Filter items based on search text
                                            for (FoodItem item : allItems) {
                                                if (item != null && item.getName() != null && 
                                                    item.getName().toLowerCase().contains(searchText)) {
                                                    filteredItems.add(item);
                                                }
                                            }
                                        }
                                        adapter.notifyDataSetChanged();
                                    } catch (Exception e) {
                                        Log.e("KitchenFragment", "Error filtering items: " + e.getMessage());
                                    }
                                }
                            });
                        }
                        
                        // Create the dialog builder
                        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                                .setTitle("Select Menu Items")
                                .setView(dialogView)
                                .setPositiveButton("Add Selected Items", (dialog, which) -> {
                                    try {
                                        // Get selected items and quantities
                                        List<FoodItem> selectedItems = adapter.getSelectedItems();
                                        Map<FoodItem, Integer> quantities = adapter.getItemQuantities();
                                        
                                        if (selectedItems == null || selectedItems.isEmpty()) {
                                            Toast.makeText(requireContext(), "No items selected", Toast.LENGTH_SHORT).show();
                                            return;
                                        }
                                        
                                        // Call the listener with selected items and quantities
                                        listener.onFoodItemsSelected(selectedItems, quantities);
                                    } catch (Exception e) {
                                        Log.e("KitchenFragment", "Error handling selected items: " + e.getMessage());
                                        Toast.makeText(requireContext(), "Error selecting items", Toast.LENGTH_SHORT).show();
                                    }
                                })
                                .setNegativeButton("Cancel", null);
                        
                        // Create and show the dialog
                        androidx.appcompat.app.AlertDialog dialog = builder.create();
                        dialog.show();
                        
                        // Check if there's a Done button in the layout and set its listener
                        View btnDone = dialogView.findViewById(R.id.btnDone);
                        if (btnDone != null) {
                            btnDone.setOnClickListener(v -> {
                                try {
                                    // Get selected items and quantities
                                    List<FoodItem> selectedItems = adapter.getSelectedItems();
                                    Map<FoodItem, Integer> quantities = adapter.getItemQuantities();
                                    
                                    if (selectedItems == null || selectedItems.isEmpty()) {
                                        Toast.makeText(requireContext(), "No items selected", Toast.LENGTH_SHORT).show();
                                        return;
                                    }
                                    
                                    // Call the listener with selected items and quantities
                                    listener.onFoodItemsSelected(selectedItems, quantities);
                                    dialog.dismiss();
                                } catch (Exception e) {
                                    Log.e("KitchenFragment", "Error handling selected items from Done button: " + e.getMessage());
                                    Toast.makeText(requireContext(), "Error selecting items", Toast.LENGTH_SHORT).show();
                                }
                            });
                        }
                    } catch (Exception e) {
                        Log.e("KitchenFragment", "Error in food items loaded callback: " + e.getMessage());
                        if (isAdded()) {
                            Toast.makeText(requireContext(), "Error setting up food selection dialog", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    if (isAdded()) {
                        Log.e("KitchenFragment", "Error loading food items: " + e.getMessage());
                        Toast.makeText(requireContext(), 
                                "Error loading menu items: " + e.getMessage(), 
                                Toast.LENGTH_SHORT).show();
                    }
                }
            });
        } catch (Exception e) {
            Log.e("KitchenFragment", "Error showing food selection dialog: " + e.getMessage());
            if (isAdded()) {
                Toast.makeText(requireContext(), "Error showing food selection dialog: " + e.getMessage(), 
                        Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    private void createFoodOrder(String tableNumber, String roomNumber, List<FoodItem> selectedItems, 
                               Map<FoodItem, Integer> itemQuantities, String notes, androidx.appcompat.app.AlertDialog dialog) {
        try {
            Log.d("KitchenFragment", "Creating food order with " + selectedItems.size() + " items");
            
            // Create a new order
            FoodOrderModel order = new FoodOrderModel();
            order.setOrderId(UUID.randomUUID().toString());
            order.setStatus("PENDING");
            order.setOrderTime(new Timestamp(new Date()));
            
            // Set table or room number
            if (tableNumber != null && !tableNumber.isEmpty()) {
                order.setTableNumber(tableNumber);
            } else if (roomNumber != null && !roomNumber.isEmpty()) {
                order.setRoomNumber(roomNumber);
            }
            
            // Set waiter/staff information
            FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
            if (currentUser != null) {
                order.setWaiterId(currentUser.getUid());
                order.setWaiterName(currentUser.getDisplayName());
            }
            
            // Set notes
            order.setNotes(notes);
            
            // Add items to order
            List<Map<String, Object>> orderItems = new ArrayList<>();
            double totalAmount = 0.0;
            
            for (FoodItem item : selectedItems) {
                int quantity = itemQuantities.getOrDefault(item, 1);
                if (quantity <= 0) continue;  // Skip items with zero quantity
                
                double price = item.getPrice();
                double subtotal = price * quantity;
                totalAmount += subtotal;
                
                Map<String, Object> orderItem = new HashMap<>();
                orderItem.put("itemId", item.getId());
                orderItem.put("name", item.getName());
                orderItem.put("price", price);
                orderItem.put("quantity", quantity);
                orderItem.put("subtotal", subtotal);
                
                orderItems.add(orderItem);
            }
            
            order.setItems(orderItems);
            order.setTotalAmount(totalAmount);
            
            // Create the order in Firebase
            foodOrderFirebaseHelper.createOrder(order, new FoodOrderFirebaseHelper.FirebaseCallback<String>() {
                @Override
                public void onSuccess(String result) {
                    if (isAdded()) {
                        Toast.makeText(requireContext(), "Order created successfully", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                        
                        // If it's a table order, mark the table as occupied
                        if (tableNumber != null && !tableNumber.isEmpty()) {
                            // Update Firebase table status
                            tablesFirebaseHelper.updateTableStatus(tableNumber, true, new TablesFirebaseHelper.TablesCallback<Void>() {
                                @Override
                                public void onSuccess(Void result) {
                                    Log.d("KitchenFragment", "Table " + tableNumber + " status updated to occupied");
                                    
                                    // Update local table status map immediately
                                    if (availableTables != null) {
                                        availableTables.put(tableNumber, true); // true means occupied
                                    }
                                    
                                    // Also update TableRoomManager
                                    if (isAdded() && getContext() != null) {
                                        TableRoomManager tableRoomManager = TableRoomManager.getInstance(getContext());
                                        tableRoomManager.allocateTableOrRoom(tableNumber, true);
                                    }
                                }
                                
                                @Override
                                public void onError(Exception e) {
                                    if (isAdded()) {
                                        Toast.makeText(requireContext(), 
                                                "Table status update failed: " + e.getMessage(), 
                                                Toast.LENGTH_SHORT).show();
                                        Log.e("KitchenFragment", "Error updating table status", e);
                                    }
                                }
                            });
                        }
                        
                        // If it's a room order, mark the room as occupied
                        if (roomNumber != null && !roomNumber.isEmpty()) {
                            // Update Firebase room status
                            roomsFirebaseHelper.updateRoomStatus(roomNumber, true, new RoomsFirebaseHelper.RoomsCallback<Void>() {
                                @Override
                                public void onSuccess(Void result) {
                                    Log.d("KitchenFragment", "Room " + roomNumber + " status updated to occupied");
                                    
                                    // Update local room status map immediately
                                    if (availableRooms != null) {
                                        availableRooms.put(roomNumber, true); // true means occupied
                                    }
                                    
                                    // Also update TableRoomManager
                                    if (isAdded() && getContext() != null) {
                                        TableRoomManager tableRoomManager = TableRoomManager.getInstance(getContext());
                                        tableRoomManager.allocateTableOrRoom(roomNumber, false);
                                    }
                                }
                                
                                @Override
                                public void onError(Exception e) {
                                    if (isAdded()) {
                                        Toast.makeText(requireContext(), 
                                                "Room status update failed: " + e.getMessage(), 
                                                Toast.LENGTH_SHORT).show();
                                        Log.e("KitchenFragment", "Error updating room status", e);
                                    }
                                }
                            });
                        }
                        
                        // Refresh table and room data to update UI
                        loadTableAndRoomData();
                        
                        // If we have a tables/rooms dialog open, refresh it
                        if (isAdded()) {
                            // Force refresh UI for the dialog
                            requireActivity().runOnUiThread(() -> {
                                if (btnShowTablesRooms != null) {
                                    // If the dialog is currently showing, close and reopen it to refresh
                                    btnShowTablesRooms.performClick();
                                }
                            });
                        }
                    }
                }
                
                @Override
                public void onError(Exception exception) {
                    if (isAdded()) {
                        Toast.makeText(requireContext(), 
                                "Failed to create order: " + exception.getMessage(), 
                                Toast.LENGTH_SHORT).show();
                    }
                }
            });
        } catch (Exception e) {
            Log.e("KitchenFragment", "Error creating food order: " + e.getMessage(), e);
            if (isAdded()) {
                Toast.makeText(requireContext(), "Error creating order: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    private void updateTotalAmount(List<FoodItem> items, Map<FoodItem, Integer> quantities, TextView totalView) {
        if (totalView == null) return;
        
        try {
            double total = 0.0;
            if (items != null) {
                for (FoodItem item : items) {
                    if (item != null) {
                        int quantity = quantities != null ? quantities.getOrDefault(item, 1) : 1;
                        total += item.getPrice() * quantity;
                    }
                }
            }
            totalView.setText(String.format("Total: $%.2f", total));
        } catch (Exception e) {
            // Fallback in case of error
            totalView.setText("Total: $0.00");
            if (isAdded()) {
                Log.e("KitchenFragment", "Error calculating total amount: " + e.getMessage());
            }
        }
    }
    
    private interface FoodItemsSelectedListener {
        void onFoodItemsSelected(List<FoodItem> selectedItems, Map<FoodItem, Integer> quantities);
    }

    /**
     * Shows the number of available and occupied tables and rooms in a dialog
     * with interactive buttons representing each table and room
     */
    private void showTablesAndRoomsInfo() {
        try {
            // Show a short loading message
            if (isAdded()) {
                Toast.makeText(requireContext(), "Loading latest status...", Toast.LENGTH_SHORT).show();
            }

            // Get reference to TableRoomManager
            if (getContext() != null) {
                TableRoomManager tableRoomManager = TableRoomManager.getInstance(getContext());
                
                // Get data from TableRoomManager
                availableTables = tableRoomManager.getAllocatedTables();
                availableRooms = tableRoomManager.getAllocatedRooms();
                
                // Create and show the dialog with the most up-to-date data
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        // Dismiss any existing dialog before showing a new one
                        if (currentDialog != null && currentDialog.isShowing()) {
                            currentDialog.dismiss();
                        }
                        createTablesAndRoomsDialog();
                    });
                }
            }
        } catch (Exception e) {
            Log.e("KitchenFragment", "Exception in showTablesAndRoomsInfo: " + e.getMessage());
            // Fallback to direct dialog creation
            if (isAdded()) {
                createTablesAndRoomsDialog();
            }
        }
    }

    // Helper method to create and show the tables and rooms dialog
    private void createTablesAndRoomsDialog() {
        try {
            // Ensure we have non-null maps to work with
            if (availableTables == null) {
                availableTables = new HashMap<>();
            }
            if (availableRooms == null) {
                availableRooms = new HashMap<>();
            }
            
            // Create a custom view for the dialog
            View dialogView = getLayoutInflater().inflate(R.layout.dialog_tables_rooms_status, null);
            if (dialogView == null) {
                Log.e("KitchenFragment", "Failed to inflate dialog_tables_rooms_status");
                return;
            }
            
            // Get views from the layout with null checks
            TextView tvTablesTitle = dialogView.findViewById(R.id.tvTablesTitle);
            TextView tvRoomsTitle = dialogView.findViewById(R.id.tvRoomsTitle);
            GridLayout tablesContainer = dialogView.findViewById(R.id.tablesContainer);
            GridLayout roomsContainer = dialogView.findViewById(R.id.roomsContainer);
            
            if (tvTablesTitle == null || tvRoomsTitle == null || 
                tablesContainer == null || roomsContainer == null) {
                Log.e("KitchenFragment", "One or more required views not found in dialog layout");
                return;
            }
            
            // Define the number of tables and rooms
            final int NUM_TABLES = 20;
            final int NUM_ROOMS = 20;
            final int ROOM_START_NUMBER = 101; // Starting room number (101, 102, etc.)
            
            // Set up grid properties - 4 columns
            final int GRID_COLUMNS = 4;
            tablesContainer.setColumnCount(GRID_COLUMNS);
            roomsContainer.setColumnCount(GRID_COLUMNS);
            
            // Statistics counters
            int occupiedTables = 0;
            int occupiedRooms = 0;
            
            // Generate fixed table buttons (Table No. 1, Table No. 2, etc.)
            for (int i = 1; i <= NUM_TABLES; i++) {
                try {
                    String tableNumber = String.valueOf(i);
                    
                    // Check if this table is in our map and if it's occupied
                    boolean isAvailable = true; // Default to available
                    if (availableTables.containsKey(tableNumber)) {
                        Boolean isOccupied = availableTables.get(tableNumber);
                        isAvailable = !(isOccupied != null && isOccupied);
                    }
                    
                    // Update counter
                    if (!isAvailable) {
                        occupiedTables++;
                    }
                    
                    // Create a button for this table
                    MaterialButton tableButton = new MaterialButton(requireContext());
                    tableButton.setText(tableNumber);
                    
                    // Set button appearance based on availability
                    if (isAvailable) {
                        tableButton.setBackgroundTintList(ColorStateList.valueOf(
                                ContextCompat.getColor(requireContext(), R.color.colorAvailable)));
                        tableButton.setTextColor(Color.BLACK);
                    } else {
                        tableButton.setBackgroundTintList(ColorStateList.valueOf(
                                ContextCompat.getColor(requireContext(), R.color.colorOccupied)));
                        tableButton.setTextColor(Color.WHITE);
                    }
                    
                    // Set button layout parameters
                    GridLayout.LayoutParams params = new GridLayout.LayoutParams();
                    params.width = 0;  // This will be calculated based on weight
                    params.height = GridLayout.LayoutParams.WRAP_CONTENT;
                    params.setMargins(8, 8, 8, 8);
                    params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1, 1f);
                    params.rowSpec = GridLayout.spec(GridLayout.UNDEFINED, 1, 1f);
                    
                    tableButton.setLayoutParams(params);
                    
                    // Add click listener to show table details
                    final boolean finalIsAvailable = isAvailable;
                    final String finalTableNumber = tableNumber;
                    tableButton.setOnClickListener(v -> {
                        try {
                            if (finalIsAvailable) {
                                // If table is available, open food order dialog for this table
                                showFoodOrderDialogForTable(finalTableNumber);
                            } else {
                                // If table is occupied, just show status
                                if (isAdded()) {
                                    Toast.makeText(requireContext(), "Table No. " + finalTableNumber + ": Occupied", Toast.LENGTH_SHORT).show();
                                }
                            }
                        } catch (Exception e) {
                            Log.e("KitchenFragment", "Error handling table button click: " + e.getMessage());
                        }
                    });
                    
                    // Add to container
                    tablesContainer.addView(tableButton);
                } catch (Exception e) {
                    Log.e("KitchenFragment", "Error creating table button: " + e.getMessage());
                    // Continue with the next button even if one fails
                }
            }
            
            // Generate fixed room buttons (Room No. 101, Room No. 102, etc.)
            for (int i = 0; i < NUM_ROOMS; i++) {
                try {
                    int roomNumber = ROOM_START_NUMBER + i;
                    String roomNumberStr = String.valueOf(roomNumber);
                    
                    // Check if this room is in our map and if it's occupied
                    boolean isAvailable = true; // Default to available
                    if (availableRooms.containsKey(roomNumberStr)) {
                        Boolean isOccupied = availableRooms.get(roomNumberStr);
                        isAvailable = !(isOccupied != null && isOccupied);
                    }
                    
                    // Update counter
                    if (!isAvailable) {
                        occupiedRooms++;
                    }
                    
                    // Create a button for this room
                    MaterialButton roomButton = new MaterialButton(requireContext());
                    roomButton.setText(roomNumberStr);
                    
                    // Set button appearance based on availability
                    if (isAvailable) {
                        roomButton.setBackgroundTintList(ColorStateList.valueOf(
                                ContextCompat.getColor(requireContext(), R.color.colorAvailable)));
                        roomButton.setTextColor(Color.BLACK);
                    } else {
                        roomButton.setBackgroundTintList(ColorStateList.valueOf(
                                ContextCompat.getColor(requireContext(), R.color.colorOccupied)));
                        roomButton.setTextColor(Color.WHITE);
                    }
                    
                    // Set button layout parameters
                    GridLayout.LayoutParams params = new GridLayout.LayoutParams();
                    params.width = 0;  // This will be calculated based on weight
                    params.height = GridLayout.LayoutParams.WRAP_CONTENT;
                    params.setMargins(8, 8, 8, 8);
                    params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1, 1f);
                    params.rowSpec = GridLayout.spec(GridLayout.UNDEFINED, 1, 1f);
                    
                    roomButton.setLayoutParams(params);
                    
                    // Add click listener to show room details
                    final boolean finalIsAvailable = isAvailable;
                    final String finalRoomNumber = roomNumberStr;
                    roomButton.setOnClickListener(v -> {
                        try {
                            if (finalIsAvailable) {
                                // If room is available, open food order dialog for this room
                                showFoodOrderDialogForRoom(finalRoomNumber);
                            } else {
                                // If room is occupied, just show status
                                if (isAdded()) {
                                    Toast.makeText(requireContext(), "Room No. " + finalRoomNumber + ": Occupied", Toast.LENGTH_SHORT).show();
                                }
                            }
                        } catch (Exception e) {
                            Log.e("KitchenFragment", "Error handling room button click: " + e.getMessage());
                        }
                    });
                    
                    // Add to container
                    roomsContainer.addView(roomButton);
                } catch (Exception e) {
                    Log.e("KitchenFragment", "Error creating room button: " + e.getMessage());
                    // Continue with the next button even if one fails
                }
            }
            
            // Update titles with statistics
            if (tvTablesTitle != null) {
                tvTablesTitle.setText(String.format("Tables: %d Total, %d Occupied, %d Available", 
                        NUM_TABLES, occupiedTables, (NUM_TABLES - occupiedTables)));
            }
            
            if (tvRoomsTitle != null) {
                tvRoomsTitle.setText(String.format("Rooms: %d Total, %d Occupied, %d Available", 
                        NUM_ROOMS, occupiedRooms, (NUM_ROOMS - occupiedRooms)));
            }
            
            // Create and show the dialog
            MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext());
            builder.setTitle("Tables and Rooms Status");
            builder.setView(dialogView);
            builder.setPositiveButton("Close", (dialog, which) -> dialog.dismiss());
            
            // Store the dialog reference
            currentDialog = builder.create();
            currentDialog.show();
        } catch (Exception e) {
            Log.e("KitchenFragment", "Error creating tables and rooms dialog: " + e.getMessage(), e);
            if (isAdded()) {
                Toast.makeText(requireContext(), "Error displaying tables and rooms status", Toast.LENGTH_SHORT).show();
            }
        }
    }

    /**
     * Shows the food order dialog for a specific table number with improved UI
     * @param tableNumber The table number to create an order for
     */
    private void showFoodOrderDialogForTable(String tableNumber) {
        try {
            // Inflate the improved dialog layout
            View dialogView = getLayoutInflater().inflate(R.layout.dialog_improved_food_order, null);

            // Find views in the dialog
            TextView tvOrderTitle = dialogView.findViewById(R.id.tvOrderTitle);
            TextView tvLocationInfo = dialogView.findViewById(R.id.tvLocationInfo);
            RecyclerView rvSelectedFoodItems = dialogView.findViewById(R.id.rvSelectedFoodItems);
            TextView tvNoItemsSelected = dialogView.findViewById(R.id.tvNoItemsSelected);
            TextView tvTotalAmount = dialogView.findViewById(R.id.tvTotalAmount);
            MaterialButton btnSelectMenuItems = dialogView.findViewById(R.id.btnSelectMenuItems);
            MaterialButton btnSubmitOrder = dialogView.findViewById(R.id.btnSubmitOrder);
            MaterialButton btnCancelOrder = dialogView.findViewById(R.id.btnCancelOrder);
            TextInputEditText etOrderNotes = dialogView.findViewById(R.id.etOrderNotes);

            // Set dialog title and location info
            tvOrderTitle.setText("New Order for Table");
            tvLocationInfo.setText("Table No. " + tableNumber);

            // Setup RecyclerView for selected items
            rvSelectedFoodItems.setLayoutManager(new LinearLayoutManager(requireContext()));
            SelectedFoodItemsAdapter selectedItemsAdapter = new SelectedFoodItemsAdapter(requireContext());
            rvSelectedFoodItems.setAdapter(selectedItemsAdapter);

            // Update total and UI when selection changes
            selectedItemsAdapter.setOnSelectionUpdateListener(new SelectedFoodItemsAdapter.OnSelectionUpdateListener() {
                @Override
                public void onQuantityChanged(double newTotalAmount) {
                    updateSelectedItemsUI(tvTotalAmount, tvNoItemsSelected, rvSelectedFoodItems, newTotalAmount, selectedItemsAdapter);
                }

                @Override
                public void onItemRemoved(double newTotalAmount) {
                    updateSelectedItemsUI(tvTotalAmount, tvNoItemsSelected, rvSelectedFoodItems, newTotalAmount, selectedItemsAdapter);
                }
            });

            // Setup select menu items button
            btnSelectMenuItems.setOnClickListener(v -> {
                showFoodItemSelectionDialog(
                    (selectedItems, quantities) -> {
                        // Update selected items with new selections
                        selectedItemsAdapter.updateItems(selectedItems, quantities);
                        
                        // Update UI visibility based on selection
                        double totalAmount = calculateTotalFromItemsAndQuantities(selectedItems, quantities);
                        updateSelectedItemsUI(tvTotalAmount, tvNoItemsSelected, rvSelectedFoodItems, totalAmount, selectedItemsAdapter);
                    }
                );
            });

            // Create dialog
            MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                    .setView(dialogView)
                    .setCancelable(true);

            androidx.appcompat.app.AlertDialog dialog = builder.create();
            dialog.show();

            // Set submit button click listener
            btnSubmitOrder.setOnClickListener(v -> {
                List<FoodItem> selectedItems = selectedItemsAdapter.getSelectedItems();
                if (selectedItems == null || selectedItems.isEmpty()) {
                    Toast.makeText(requireContext(), "Please select at least one food item", Toast.LENGTH_SHORT).show();
                    return;
                }

                String notes = etOrderNotes.getText() != null ? etOrderNotes.getText().toString().trim() : "";
                
                // Create and submit the order
                createFoodOrder(
                    tableNumber,  // tableNumber
                    null,         // roomNumber (null for table orders)
                    selectedItems,
                    selectedItemsAdapter.getItemQuantities(),
                    notes,
                    dialog
                );
            });

            // Set cancel button click listener
            btnCancelOrder.setOnClickListener(v -> dialog.dismiss());

        } catch (Exception e) {
            Log.e("KitchenFragment", "Error showing improved food order dialog: " + e.getMessage(), e);
            if (isAdded()) {
                Toast.makeText(requireContext(), "Error showing order dialog", Toast.LENGTH_SHORT).show();
            }
        }
    }

    /**
     * Shows the food order dialog for a specific room number with improved UI
     * @param roomNumber The room number to create an order for
     */
    private void showFoodOrderDialogForRoom(String roomNumber) {
        try {
            // Inflate the improved dialog layout
            View dialogView = getLayoutInflater().inflate(R.layout.dialog_improved_food_order, null);

            // Find views in the dialog
            TextView tvOrderTitle = dialogView.findViewById(R.id.tvOrderTitle);
            TextView tvLocationInfo = dialogView.findViewById(R.id.tvLocationInfo);
            RecyclerView rvSelectedFoodItems = dialogView.findViewById(R.id.rvSelectedFoodItems);
            TextView tvNoItemsSelected = dialogView.findViewById(R.id.tvNoItemsSelected);
            TextView tvTotalAmount = dialogView.findViewById(R.id.tvTotalAmount);
            MaterialButton btnSelectMenuItems = dialogView.findViewById(R.id.btnSelectMenuItems);
            MaterialButton btnSubmitOrder = dialogView.findViewById(R.id.btnSubmitOrder);
            MaterialButton btnCancelOrder = dialogView.findViewById(R.id.btnCancelOrder);
            TextInputEditText etOrderNotes = dialogView.findViewById(R.id.etOrderNotes);

            // Set dialog title and location info
            tvOrderTitle.setText("New Order for Room");
            tvLocationInfo.setText("Room No. " + roomNumber);

            // Setup RecyclerView for selected items
            rvSelectedFoodItems.setLayoutManager(new LinearLayoutManager(requireContext()));
            SelectedFoodItemsAdapter selectedItemsAdapter = new SelectedFoodItemsAdapter(requireContext());
            rvSelectedFoodItems.setAdapter(selectedItemsAdapter);

            // Update total and UI when selection changes
            selectedItemsAdapter.setOnSelectionUpdateListener(new SelectedFoodItemsAdapter.OnSelectionUpdateListener() {
                @Override
                public void onQuantityChanged(double newTotalAmount) {
                    updateSelectedItemsUI(tvTotalAmount, tvNoItemsSelected, rvSelectedFoodItems, newTotalAmount, selectedItemsAdapter);
                }

                @Override
                public void onItemRemoved(double newTotalAmount) {
                    updateSelectedItemsUI(tvTotalAmount, tvNoItemsSelected, rvSelectedFoodItems, newTotalAmount, selectedItemsAdapter);
                }
            });

            // Setup select menu items button
            btnSelectMenuItems.setOnClickListener(v -> {
                showFoodItemSelectionDialog(
                    (selectedItems, quantities) -> {
                        // Update selected items with new selections
                        selectedItemsAdapter.updateItems(selectedItems, quantities);
                        
                        // Update UI visibility based on selection
                        double totalAmount = calculateTotalFromItemsAndQuantities(selectedItems, quantities);
                        updateSelectedItemsUI(tvTotalAmount, tvNoItemsSelected, rvSelectedFoodItems, totalAmount, selectedItemsAdapter);
                    }
                );
            });

            // Create dialog
            MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                    .setView(dialogView)
                    .setCancelable(true);

            androidx.appcompat.app.AlertDialog dialog = builder.create();
            dialog.show();

            // Set submit button click listener
            btnSubmitOrder.setOnClickListener(v -> {
                List<FoodItem> selectedItems = selectedItemsAdapter.getSelectedItems();
                if (selectedItems == null || selectedItems.isEmpty()) {
                    Toast.makeText(requireContext(), "Please select at least one food item", Toast.LENGTH_SHORT).show();
                    return;
                }

                String notes = etOrderNotes.getText() != null ? etOrderNotes.getText().toString().trim() : "";
                
                // Create and submit the order
                createFoodOrder(
                    null,         // tableNumber (null for room orders)
                    roomNumber,   // roomNumber
                    selectedItems,
                    selectedItemsAdapter.getItemQuantities(),
                    notes,
                    dialog
                );
            });

            // Set cancel button click listener
            btnCancelOrder.setOnClickListener(v -> dialog.dismiss());

        } catch (Exception e) {
            Log.e("KitchenFragment", "Error showing improved food order dialog: " + e.getMessage(), e);
            if (isAdded()) {
                Toast.makeText(requireContext(), "Error showing order dialog", Toast.LENGTH_SHORT).show();
            }
        }
    }

    /**
     * Update the UI elements for selected items
     */
    private void updateSelectedItemsUI(TextView tvTotalAmount, TextView tvNoItemsSelected, 
                                    RecyclerView rvSelectedItems, double totalAmount, 
                                    SelectedFoodItemsAdapter adapter) {
        // Update total amount
        tvTotalAmount.setText("Total: " + NumberFormat.getCurrencyInstance().format(totalAmount));
        
        // Show/hide 'no items' message
        if (adapter.getItemCount() == 0) {
            tvNoItemsSelected.setVisibility(View.VISIBLE);
            rvSelectedItems.setVisibility(View.GONE);
        } else {
            tvNoItemsSelected.setVisibility(View.GONE);
            rvSelectedItems.setVisibility(View.VISIBLE);
        }
    }

    /**
     * Calculate total amount from items and quantities
     */
    private double calculateTotalFromItemsAndQuantities(List<FoodItem> items, Map<FoodItem, Integer> quantities) {
        double total = 0.0;
        
        if (items != null) {
            for (FoodItem item : items) {
                int quantity = quantities != null ? quantities.getOrDefault(item, 1) : 1;
                total += item.getPrice() * quantity;
            }
        }
        
        return total;
    }

    private void updateOrderStatus(FoodOrderModel order, String newStatus) {
        // Check if kitchen staff can handle this status
        if (!order.canKitchenHandleStatus(newStatus)) {
            Toast.makeText(requireContext(), "Kitchen staff can only handle orders up to READY status", Toast.LENGTH_SHORT).show();
            return;
        }

        // Check if the status transition is valid
        if (!order.isValidStatusTransition(newStatus)) {
            Toast.makeText(requireContext(), "Invalid status transition", Toast.LENGTH_SHORT).show();
            return;
        }

        // Additional check to prevent changing status after READY
        if ("READY".equals(order.getStatus())) {
            Toast.makeText(requireContext(), "Cannot change status after READY", Toast.LENGTH_SHORT).show();
            return;
        }

        // Update the status
        order.setStatus(newStatus);
        foodOrderFirebaseHelper.updateOrder(order, new FoodOrderFirebaseHelper.FirebaseCallback<String>() {
            @Override
            public void onSuccess(String result) {
                Toast.makeText(requireContext(), "Order status updated to " + newStatus, Toast.LENGTH_SHORT).show();
                loadTableAndRoomData(); // Refresh the list
            }

            @Override
            public void onError(Exception exception) {
                Toast.makeText(requireContext(), "Error updating order status: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showStatusDialog(FoodOrderModel order) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Update Order Status");

        // Only show statuses that kitchen staff can handle
        String[] statuses;
        if ("READY".equals(order.getStatus())) {
            // If order is already READY, don't show any status options
            Toast.makeText(requireContext(), "Order is already ready for delivery", Toast.LENGTH_SHORT).show();
            return;
        } else if ("PREPARING".equals(order.getStatus())) {
            statuses = new String[]{"READY"};
        } else if ("PENDING".equals(order.getStatus())) {
            statuses = new String[]{"PREPARING"};
        } else {
            // For any other status, don't show options
            Toast.makeText(requireContext(), "Cannot change status of this order", Toast.LENGTH_SHORT).show();
            return;
        }

        builder.setItems(statuses, (dialog, which) -> {
            String newStatus = statuses[which];
            updateOrderStatus(order, newStatus);
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }
}