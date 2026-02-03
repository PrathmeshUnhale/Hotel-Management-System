package com.example.hotelmanagement;

import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.hotelmanagement.adapters.FoodItemAdapter;
import com.example.hotelmanagement.adapters.FoodOrderAdapter;
import com.example.hotelmanagement.adapters.SelectedFoodItemAdapter;
import com.example.hotelmanagement.dialogs.ModifyOrderDialog;
import com.example.hotelmanagement.firebase.FoodFirebaseHelper;
import com.example.hotelmanagement.firebase.FoodOrderFirebaseHelper;
import com.example.hotelmanagement.firebase.RoomsFirebaseHelper;
import com.example.hotelmanagement.firebase.TablesFirebaseHelper;
import com.example.hotelmanagement.firebase.UserFirebaseHelper;
import com.example.hotelmanagement.managers.TableRoomManager;
import com.example.hotelmanagement.models.FoodItemModel;
import com.example.hotelmanagement.models.FoodOrderModel;
import com.example.hotelmanagement.models.UserModel;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class FoodOrdersFragment extends Fragment {
    private static final String TAG = "FoodOrdersFragment";
    
    // UI Components
    private TabLayout tabLayout;
    private GridLayout gridTables;
    private GridLayout gridRooms;
    private RecyclerView recyclerViewOrders;
    private SwipeRefreshLayout swipeRefreshLayout;
    private FloatingActionButton fabAddOrder;
    private TextView tvNoOrders;
    
    // Firebase helpers
    private FoodOrderFirebaseHelper orderFirebaseHelper;
    private FoodFirebaseHelper foodFirebaseHelper;
    private TablesFirebaseHelper tablesFirebaseHelper;
    private RoomsFirebaseHelper roomsFirebaseHelper;
    private UserFirebaseHelper userFirebaseHelper;
    
    // Adapters and data
    private FoodOrderAdapter orderAdapter;
    private List<FoodOrderModel> ordersList;
    private List<FoodItemModel> foodItemsList;
    private List<String> tablesList;
    private List<String> roomsList;
    private Map<String, String> roomStatusMap;
    private Map<String, String> tableStatusMap;
    
    // Selected items for new/edit order
    private List<Map<String, Object>> selectedItems;
    private SelectedFoodItemAdapter selectedItemAdapter;
    private double totalOrderAmount = 0.0;
    
    // Background task executor
    private final Executor backgroundExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    
    // Maintain weak reference to AlertDialogs to prevent memory leaks
    private WeakReference<AlertDialog> activeDialog = new WeakReference<>(null);

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_food_orders, container, false);
        
        // Initialize UI components
        tabLayout = view.findViewById(R.id.tabLayout);
        gridTables = view.findViewById(R.id.gridTables);
        gridRooms = view.findViewById(R.id.gridRooms);
        recyclerViewOrders = view.findViewById(R.id.recyclerViewOrders);
        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayout);
        fabAddOrder = view.findViewById(R.id.fabAddOrder);
        tvNoOrders = view.findViewById(R.id.tvNoOrders);
        
        // Setup TabLayout
        setupTabLayout();
        
        // Setup RecyclerView
        setupRecyclerView();
        
        // Set up swipe refresh layout
        swipeRefreshLayout.setOnRefreshListener(this::loadOrders);
        
        // Show the appropriate tab content
        int selectedTabPosition = tabLayout.getSelectedTabPosition();
        showTabContent(selectedTabPosition);
        
        // Set up FAB
        fabAddOrder.setOnClickListener(v -> showCreateOrderDialog(null, null));
        
        // Load data
        loadOrders();
        
        // Load tables and rooms in background
        backgroundExecutor.execute(() -> {
        loadTables();
        loadRooms();
        loadFoodItems();
        });
        
        return view;
    }
    
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Initialize Firebase helpers
        orderFirebaseHelper = new FoodOrderFirebaseHelper(requireContext());
        foodFirebaseHelper = new FoodFirebaseHelper();
        tablesFirebaseHelper = new TablesFirebaseHelper(requireContext());
        roomsFirebaseHelper = new RoomsFirebaseHelper(requireContext());
        userFirebaseHelper = new UserFirebaseHelper();
        
        // Initialize lists
        ordersList = new ArrayList<>();
        foodItemsList = new ArrayList<>();
        tablesList = new ArrayList<>();
        roomsList = new ArrayList<>();
        roomStatusMap = new HashMap<>();
        tableStatusMap = new HashMap<>();
        
        // Initialize selected items
        selectedItems = new ArrayList<>();
        
        // Initialize Firebase tables and rooms
        initializeFirebaseTablesAndRooms();
    }
    
    /**
     * Ensures tables and rooms exist in Firebase collections with proper initial status
     */
    private void initializeFirebaseTablesAndRooms() {
        TableRoomManager tableRoomManager = TableRoomManager.getInstance(requireContext());
        tableRoomManager.initializeFirebaseTablesAndRooms();
    }
    
    private void setupTabLayout() {
        tabLayout.addTab(tabLayout.newTab().setText("Tables"));
        tabLayout.addTab(tabLayout.newTab().setText("Rooms"));
        
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                showTabContent(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }
    
    private void setupRecyclerView() {
        orderAdapter = new FoodOrderAdapter(requireContext(), ordersList);
        recyclerViewOrders.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerViewOrders.setAdapter(orderAdapter);
        
        // Set up click listener for order items
        orderAdapter.setOnOrderClickListener(order -> {
                showModifyOrderDialog(order);
        });
    }
    
    private void loadOrders() {
        if (swipeRefreshLayout != null) {
        swipeRefreshLayout.setRefreshing(true);
        }
        
        orderFirebaseHelper.getAllOrders(new FoodOrderFirebaseHelper.OnOrdersLoadedListener() {
            @Override
            public void onOrdersLoaded(List<FoodOrderModel> orders) {
                if (isAdded()) {
                    mainHandler.post(() -> {
                ordersList.clear();
                        if (orders != null) {
                ordersList.addAll(orders);
                        }
                
                        if (orderAdapter != null) {
                orderAdapter.notifyDataSetChanged();
                        }
                        
                        if (swipeRefreshLayout != null) {
                swipeRefreshLayout.setRefreshing(false);
                        }
                        
                        // Show/hide the no orders text
                        if (tvNoOrders != null) {
                            tvNoOrders.setVisibility(ordersList.isEmpty() ? View.VISIBLE : View.GONE);
                        }
                    });
                }
            }
            
            @Override
            public void onError(Exception e) {
                if (isAdded()) {
                    mainHandler.post(() -> {
                        if (swipeRefreshLayout != null) {
                swipeRefreshLayout.setRefreshing(false);
                        }
                        
                        Snackbar.make(requireView(), "Error loading orders: " + e.getMessage(), Snackbar.LENGTH_SHORT).show();
                        Log.e(TAG, "Error loading orders", e);
                    });
                }
            }
        });
    }
    
    private void loadTables() {
        tablesFirebaseHelper.getAllTables(new TablesFirebaseHelper.TablesCallback<Map<String, Boolean>>() {
            @Override
            public void onSuccess(Map<String, Boolean> tables) {
                if (isAdded()) {
                    mainHandler.post(() -> {
                tablesList.clear();
                tableStatusMap.clear();
                
                for (Map.Entry<String, Boolean> entry : tables.entrySet()) {
                            String tableNumber = entry.getKey();
                            boolean isAvailable = entry.getValue();
                            
                            tablesList.add(tableNumber);
                            tableStatusMap.put(tableNumber, isAvailable ? "AVAILABLE" : "OCCUPIED");
                }
                
                createTableButtons();
                    });
                }
            }

            @Override
            public void onError(Exception e) {
                if (isAdded()) {
                    mainHandler.post(() -> {
                        Snackbar.make(requireView(), "Error loading tables: " + e.getMessage(), Snackbar.LENGTH_SHORT).show();
                Log.e(TAG, "Error loading tables", e);
                    });
                }
            }
        });
    }
    
    private void loadRooms() {
        roomsFirebaseHelper.getAllRooms(new RoomsFirebaseHelper.RoomsCallback<Map<String, Boolean>>() {
            @Override
            public void onSuccess(Map<String, Boolean> rooms) {
                if (isAdded()) {
                    mainHandler.post(() -> {
                roomsList.clear();
                roomStatusMap.clear();
                
                for (Map.Entry<String, Boolean> entry : rooms.entrySet()) {
                            String roomNumber = entry.getKey();
                            boolean isAvailable = entry.getValue();
                            
                            roomsList.add(roomNumber);
                            roomStatusMap.put(roomNumber, isAvailable ? "AVAILABLE" : "OCCUPIED");
                }
                
                createRoomButtons();
                    });
                }
            }

            @Override
            public void onError(Exception e) {
                if (isAdded()) {
                    mainHandler.post(() -> {
                        Snackbar.make(requireView(), "Error loading rooms: " + e.getMessage(), Snackbar.LENGTH_SHORT).show();
                Log.e(TAG, "Error loading rooms", e);
                    });
                }
            }
        });
    }
    
    private void loadFoodItems() {
        foodFirebaseHelper.getAllFoodItems(new FoodFirebaseHelper.FoodItemsCallback() {
            @Override
            public void onSuccess(List<com.example.hotelmanagement.models.FoodItem> items) {
                if (isAdded()) {
                    mainHandler.post(() -> {
                        foodItemsList.clear();
                        
                        for (com.example.hotelmanagement.models.FoodItem item : items) {
                            FoodItemModel model = new FoodItemModel(
                                    item.getName(),
                                    item.getPrice(),
                                    item.getDescription(),
                                    item.getCategory(),
                                    item.getImageUrl()
                            );
                            model.setItemId(item.getId());
                            foodItemsList.add(model);
                        }
                    });
                }
            }

            @Override
            public void onError(Exception e) {
                if (isAdded()) {
                    mainHandler.post(() -> {
                        Snackbar.make(requireView(), "Error loading food items: " + e.getMessage(), Snackbar.LENGTH_SHORT).show();
                        Log.e(TAG, "Error loading food items", e);
                    });
                }
            }
        });
    }

    // Display appropriate tab content
    private void showTabContent(int position) {
        if (position == 0) {
            gridTables.setVisibility(View.VISIBLE);
            gridRooms.setVisibility(View.GONE);
        } else {
            gridTables.setVisibility(View.GONE);
            gridRooms.setVisibility(View.VISIBLE);
        }
    }
    
                @Override
    public void onDestroyView() {
        // Dismiss any active dialogs to prevent window leaks
        if (activeDialog.get() != null) {
            AlertDialog dialog = activeDialog.get();
            if (dialog.isShowing()) {
                dialog.dismiss();
            }
            activeDialog = new WeakReference<>(null);
        }
        
        // Remove references to views
        tabLayout = null;
        gridTables = null;
        gridRooms = null;
        recyclerViewOrders = null;
        swipeRefreshLayout = null;
        fabAddOrder = null;
        tvNoOrders = null;
        
        super.onDestroyView();
    }
    
    // Helper method to safely show a dialog and track it
    private void showDialogSafely(AlertDialog dialog) {
        // Dismiss any existing dialog first
        if (activeDialog.get() != null) {
            AlertDialog oldDialog = activeDialog.get();
            if (oldDialog.isShowing()) {
                oldDialog.dismiss();
            }
        }
        
        // Store and show the new dialog
        activeDialog = new WeakReference<>(dialog);
        dialog.show();
    }
    
    /**
     * Shows dialog to create a new food order
     * 
     * @param tableNumber Table number or null if not applicable
     * @param roomNumber Room number or null if not applicable
     */
    private void showCreateOrderDialog(String tableNumber, String roomNumber) {
        try {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_create_food_order, null);
        
        RadioGroup radioGroupLocationType = dialogView.findViewById(R.id.radioGroupLocationType);
        RadioButton radioButtonTable = dialogView.findViewById(R.id.radioButtonTable);
        RadioButton radioButtonRoom = dialogView.findViewById(R.id.radioButtonRoom);
        TextInputLayout tilLocationNumber = dialogView.findViewById(R.id.tilLocationNumber);
        EditText etLocationNumber = dialogView.findViewById(R.id.etLocationNumber);
        Button btnSelectFoodItems = dialogView.findViewById(R.id.btnSelectFoodItems);
        RecyclerView rvSelectedItems = dialogView.findViewById(R.id.rvSelectedItems);
        TextView tvTotalAmount = dialogView.findViewById(R.id.tvTotalAmount);
        EditText etNotes = dialogView.findViewById(R.id.etNotes);
            Button btnCancel = dialogView.findViewById(R.id.btnCancel);
            Button btnCreateOrder = dialogView.findViewById(R.id.btnCreateOrder);
            
            // Setup RecyclerView
            rvSelectedItems.setLayoutManager(new LinearLayoutManager(requireContext()));
            SelectedFoodItemAdapter selectedItemsAdapter = new SelectedFoodItemAdapter(requireContext(), new ArrayList<>());
            rvSelectedItems.setAdapter(selectedItemsAdapter);
            
            // Set initial values if provided
            if (tableNumber != null && roomNumber != null) {
                if (tableNumber.isEmpty()) {
            radioButtonTable.setChecked(true);
            tilLocationNumber.setHint("Table Number");
                } else {
                    radioButtonTable.setChecked(true);
                    tilLocationNumber.setHint("Table Number");
                    etLocationNumber.setText(tableNumber);
                }
        } else if (roomNumber != null) {
            radioButtonRoom.setChecked(true);
            tilLocationNumber.setHint("Room Number");
                etLocationNumber.setText(roomNumber);
        }
        
            // Setup radio buttons to update hint
        radioGroupLocationType.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.radioButtonTable) {
                tilLocationNumber.setHint("Table Number");
            } else {
                tilLocationNumber.setHint("Room Number");
            }
        });
        
            // Setup Select Food Items button
            btnSelectFoodItems.setOnClickListener(v -> {
                showFoodItemSelectionDialog((selectedItems, quantities) -> {
                    // Update selected items with new selections
                    selectedItemsAdapter.updateItems(selectedItems, quantities);
                    
                    // Update total amount
                    double totalAmount = calculateTotal(selectedItems, quantities);
                    tvTotalAmount.setText(String.format("Total: $%.2f", totalAmount));
                });
            });
            
            // Setup Create Order button
            btnCreateOrder.setOnClickListener(v -> {
            String locationNumber = etLocationNumber.getText().toString().trim();
                if (locationNumber.isEmpty()) {
                Toast.makeText(requireContext(), "Please enter a location number", Toast.LENGTH_SHORT).show();
                return;
            }
            
                List<FoodItemModel> selectedItems = selectedItemsAdapter.getSelectedItems();
                if (selectedItems == null || selectedItems.isEmpty()) {
                Toast.makeText(requireContext(), "Please select at least one food item", Toast.LENGTH_SHORT).show();
                return;
            }
            
            boolean isTable = radioButtonTable.isChecked();
                String notes = etNotes.getText().toString().trim();
                
                // Create the order
                FoodOrderModel order = new FoodOrderModel();
                order.setOrderId(UUID.randomUUID().toString());
                order.setTableNumber(isTable ? locationNumber : null);
                order.setRoomNumber(isTable ? null : locationNumber);
                order.setOrderTime(new com.google.firebase.Timestamp(new Date()));
                order.setStatus("Pending");
                order.setNotes(notes);
                
                // Convert FoodItemModel list to List<Map<String, Object>>
                List<Map<String, Object>> orderItemMaps = new ArrayList<>();
                Map<FoodItemModel, Integer> quantities = selectedItemsAdapter.getItemQuantities();
                double totalAmount = 0.0;
                
                for (FoodItemModel item : selectedItems) {
                    Map<String, Object> itemMap = new HashMap<>();
                    int quantity = quantities.getOrDefault(item, 1);
                    
                    itemMap.put("id", item.getItemId());
                    itemMap.put("name", item.getName());
                    itemMap.put("price", item.getPrice());
                    itemMap.put("description", item.getDescription());
                    itemMap.put("category", item.getCategory());
                    itemMap.put("imageUrl", item.getImageUrl());
                    itemMap.put("quantity", quantity);
                    
                    orderItemMaps.add(itemMap);
                    
                    // Calculate total amount
                    totalAmount += item.getPrice() * quantity;
                }
                
                order.setItems(orderItemMaps);
                order.setTotalAmount(totalAmount);
                
                // Save to Firebase
                FirebaseFirestore db = FirebaseFirestore.getInstance();
                db.collection("foodOrders").document(order.getOrderId())
                    .set(order)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(requireContext(), "Order created successfully", Toast.LENGTH_SHORT).show();
                        loadOrders(); // Refresh the list
                        showDialogSafely(null); // Close the dialog
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(requireContext(), "Error creating order: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
            });
            
            // Setup Cancel button
            btnCancel.setOnClickListener(v -> showDialogSafely(null));
            
            // Show the dialog
            AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .setCancelable(true)
                .create();
            
            showDialogSafely(dialog);
        } catch (Exception e) {
            Log.e(TAG, "Error showing create order dialog: " + e.getMessage(), e);
            Toast.makeText(requireContext(), "Error showing dialog", Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * Shows dialog to modify an existing food order
     * 
     * @param order The order to modify
     */
    private void showModifyOrderDialog(FoodOrderModel order) {
        try {
            View dialogView = getLayoutInflater().inflate(R.layout.dialog_modify_food_order, null);
            
            TextView tvOrderId = dialogView.findViewById(R.id.tvOrderId);
            TextView tvLocation = dialogView.findViewById(R.id.tvLocation);
            Button btnModifyFoodItems = dialogView.findViewById(R.id.btnModifyFoodItems);
            RecyclerView rvSelectedItems = dialogView.findViewById(R.id.rvSelectedItems);
            TextView tvTotalAmount = dialogView.findViewById(R.id.tvTotalAmount);
            EditText etNotes = dialogView.findViewById(R.id.etNotes);
            TextView tvOrderStatus = dialogView.findViewById(R.id.tvOrderStatus);
            Button btnCancel = dialogView.findViewById(R.id.btnCancel);
            Button btnUpdateOrder = dialogView.findViewById(R.id.btnUpdateOrder);
            
            // Setup RecyclerView
            rvSelectedItems.setLayoutManager(new LinearLayoutManager(requireContext()));
            SelectedFoodItemAdapter selectedItemsAdapter = new SelectedFoodItemAdapter(requireContext(), new ArrayList<>());
            rvSelectedItems.setAdapter(selectedItemsAdapter);
            
            // Set order details
            tvOrderId.setText("Order ID: #" + order.getOrderId().substring(0, 5));
            String location = order.getTableNumber() != null 
                ? "Table " + order.getTableNumber() 
                : "Room " + order.getRoomNumber();
            tvLocation.setText(location);
            etNotes.setText(order.getNotes());
            tvOrderStatus.setText("Status: " + order.getStatus());
            
            // Convert OrderItems to FoodItems for adapter
            List<FoodItemModel> foodItems = new ArrayList<>();
            Map<FoodItemModel, Integer> quantities = new HashMap<>();
            
            // Get items from order and convert each map to a FoodItemModel
            List<Map<String, Object>> orderItems = order.getItems();
            if (orderItems != null) {
                for (Map<String, Object> itemMap : orderItems) {
                    // Extract item data from map
                    String id = (String) itemMap.get("id");
                    String name = (String) itemMap.get("name");
                    String description = (String) itemMap.get("description");
                    String category = (String) itemMap.get("category");
                    String imageUrl = (String) itemMap.get("imageUrl");
                    
                    // Handle price with type checking
                    double price = 0.0;
                    Object priceObj = itemMap.get("price");
                    if (priceObj instanceof Double) {
                        price = (Double) priceObj;
                    } else if (priceObj instanceof Long) {
                        price = ((Long) priceObj).doubleValue();
                    } else if (priceObj instanceof Integer) {
                        price = ((Integer) priceObj).doubleValue();
                    } else if (priceObj instanceof String) {
                        try {
                            price = Double.parseDouble((String) priceObj);
                        } catch (NumberFormatException e) {
                            Log.e(TAG, "Error parsing price: " + e.getMessage());
                        }
                    }
                    
                    // Create FoodItemModel from map data
                    FoodItemModel foodItem = new FoodItemModel(
                            name,
                            price,
                            description,
                            category,
                            imageUrl
                    );
                    foodItem.setItemId(id);
                    
                    // Handle quantity with type checking
                    int quantity = 1; // Default value
                    Object quantityObj = itemMap.get("quantity");
                    if (quantityObj instanceof Integer) {
                        quantity = (Integer) quantityObj;
                    } else if (quantityObj instanceof Long) {
                        quantity = ((Long) quantityObj).intValue();
                    } else if (quantityObj instanceof Double) {
                        quantity = ((Double) quantityObj).intValue();
                    } else if (quantityObj instanceof String) {
                        try {
                            quantity = Integer.parseInt((String) quantityObj);
                        } catch (NumberFormatException e) {
                            Log.e(TAG, "Error parsing quantity: " + e.getMessage());
                        }
                    }
                    
                    foodItem.setQuantity(quantity);
                    foodItems.add(foodItem);
                    quantities.put(foodItem, quantity);
                }
            }
            
            // Update adapter
            selectedItemsAdapter.updateItems(foodItems, quantities);
            
            // Update total
            double totalAmount = calculateTotal(foodItems, quantities);
            tvTotalAmount.setText(String.format("Total: $%.2f", totalAmount));
            
            // Setup Modify Food Items button
            btnModifyFoodItems.setOnClickListener(v -> {
                showFoodItemSelectionDialog((selectedItems, newQuantities) -> {
                    // Update selected items with new selections
                    selectedItemsAdapter.updateItems(selectedItems, newQuantities);
                    
                    // Update total amount
                    double newTotalAmount = calculateTotal(selectedItems, newQuantities);
                    tvTotalAmount.setText(String.format("Total: $%.2f", newTotalAmount));
                });
            });
            
            // Setup Update Order button
            btnUpdateOrder.setOnClickListener(v -> {
                List<FoodItemModel> selectedItems = selectedItemsAdapter.getSelectedItems();
                if (selectedItems == null || selectedItems.isEmpty()) {
                    Toast.makeText(requireContext(), "Please select at least one food item", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    
                String notes = etNotes.getText().toString().trim();
                    
                // Update the order
                order.setNotes(notes);
                
                // Convert FoodItemModel list to List<Map<String, Object>>
                List<Map<String, Object>> orderItemMaps = new ArrayList<>();
                Map<FoodItemModel, Integer> newQuantities = selectedItemsAdapter.getItemQuantities();
                double updatedTotalAmount = 0.0;
                
                for (FoodItemModel item : selectedItems) {
                    Map<String, Object> itemMap = new HashMap<>();
                    int quantity = newQuantities.getOrDefault(item, 1);
                    
                    itemMap.put("id", item.getItemId());
                    itemMap.put("name", item.getName());
                    itemMap.put("price", item.getPrice());
                    itemMap.put("description", item.getDescription());
                    itemMap.put("category", item.getCategory());
                    itemMap.put("imageUrl", item.getImageUrl());
                    itemMap.put("quantity", quantity);
                    
                    orderItemMaps.add(itemMap);
                    
                    // Calculate total amount
                    updatedTotalAmount += item.getPrice() * quantity;
                }
                
                order.setItems(orderItemMaps);
                order.setTotalAmount(updatedTotalAmount);
                
                // Save to Firebase
                FirebaseFirestore db = FirebaseFirestore.getInstance();
                db.collection("foodOrders").document(order.getOrderId())
                    .set(order)
                        .addOnSuccessListener(aVoid -> {
                        Toast.makeText(requireContext(), "Order updated successfully", Toast.LENGTH_SHORT).show();
                        loadOrders(); // Refresh the list
                        showDialogSafely(null); // Close the dialog
                        })
                        .addOnFailureListener(e -> {
                        Toast.makeText(requireContext(), "Error updating order: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
            });
            
            // Setup Cancel button
            btnCancel.setOnClickListener(v -> showDialogSafely(null));
            
            // Show the dialog
            AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .setCancelable(true)
                .create();
            
            showDialogSafely(dialog);
        } catch (Exception e) {
            Log.e(TAG, "Error showing modify order dialog: " + e.getMessage(), e);
            Toast.makeText(requireContext(), "Error showing dialog", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void showFoodItemSelectionDialog(FoodItemsSelectedListener listener) {
        try {
            if (listener == null) {
                Log.e(TAG, "FoodItemsSelectedListener is null");
                return;
            }
            
            // Get menu items from Firebase
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            db.collection("foodItems")
                .whereEqualTo("available", true)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    try {
                        if (!isAdded()) return;
                        
                        List<FoodItemModel> items = new ArrayList<>();
                        for (DocumentSnapshot document : queryDocumentSnapshots.getDocuments()) {
                            FoodItemModel item = document.toObject(FoodItemModel.class);
                            if (item != null) {
                                item.setItemId(document.getId());
                                items.add(item);
                            }
                        }
                        
                        if (items.isEmpty()) {
                            Toast.makeText(requireContext(), "No food items available", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        
                        // Sort items by category
                        try {
                            items.sort((a, b) -> {
                                if (a.getCategory() == null || b.getCategory() == null) return 0;
                                return a.getCategory().compareTo(b.getCategory());
                            });
                        } catch (Exception e) {
                            Log.e(TAG, "Error sorting items: " + e.getMessage());
                            // Continue without sorting if there's an error
                        }
                        
                        // Create dialog
                        View dialogView = getLayoutInflater().inflate(R.layout.dialog_select_food_items, null);
                        if (dialogView == null) {
                            Log.e(TAG, "Error inflating dialog_select_food_items layout");
                            return;
                        }
                        
                        // Get dialog views
                        RecyclerView rvItems = dialogView.findViewById(R.id.rvFoodItems);
                        TextView tvTotalAmount = dialogView.findViewById(R.id.tvTotalAmount);
                        EditText etSearchFood = dialogView.findViewById(R.id.etSearchFood);
                        
                        // Setup RecyclerView
                        rvItems.setLayoutManager(new LinearLayoutManager(requireContext()));
                        
                        // Create adapter with selection capability
                        final List<FoodItemModel> filteredItems = new ArrayList<>(items);
                        
                        SelectedFoodItemAdapter adapter = new SelectedFoodItemAdapter(
                                requireContext(), 
                                convertFoodItemsToMaps(filteredItems)
                        );
                        rvItems.setAdapter(adapter);
                        
                        // Set up search functionality
                        etSearchFood.addTextChangedListener(new TextWatcher() {
    @Override
                            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                            
            @Override
                            public void onTextChanged(CharSequence s, int start, int before, int count) {}
    
    @Override
                            public void afterTextChanged(Editable s) {
                                try {
                                    String query = s.toString().toLowerCase().trim();
                                    filteredItems.clear();
                                    
                                    if (query.isEmpty()) {
                                        filteredItems.addAll(items);
                                    } else {
                                        for (FoodItemModel item : items) {
                                            if (item.getName().toLowerCase().contains(query) ||
                                                (item.getCategory() != null && item.getCategory().toLowerCase().contains(query)) ||
                                                (item.getDescription() != null && item.getDescription().toLowerCase().contains(query))) {
                                                filteredItems.add(item);
                                            }
                                        }
                                    }
                                    
                                    adapter.notifyDataSetChanged();
                                } catch (Exception e) {
                                    Log.e(TAG, "Error filtering items: " + e.getMessage());
                                }
                            }
                        });
                        
                        // Create the dialog builder
                        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext())
                                .setTitle("Select Menu Items")
                                .setView(dialogView)
                                .setPositiveButton("Add Selected Items", (dialog, which) -> {
                                    try {
                                        // Get selected items and quantities
                                        List<FoodItemModel> selectedItems = extractFoodItemsFromMaps(adapter.getItems());
                                        Map<FoodItemModel, Integer> quantities = mapQuantitiesToFoodItems(adapter.getItems(), selectedItems);
                                        
                                        if (selectedItems == null || selectedItems.isEmpty()) {
                                            Toast.makeText(requireContext(), "No items selected", Toast.LENGTH_SHORT).show();
                                            return;
                                        }
                                        
                                        // Call the listener with selected items and quantities
                                        listener.onFoodItemsSelected(selectedItems, quantities);
                                    } catch (Exception e) {
                                        Log.e(TAG, "Error handling selected items: " + e.getMessage());
                                        Toast.makeText(requireContext(), "Error selecting items", Toast.LENGTH_SHORT).show();
                                    }
                                })
                                .setNegativeButton("Cancel", null);
                        
                        // Create and show the dialog
                        AlertDialog dialog = builder.create();
                        dialog.show();
                        
                        // Check if there's a Done button in the layout and set its listener
                        Button btnDone = dialogView.findViewById(R.id.btnDone);
                        if (btnDone != null) {
                            btnDone.setOnClickListener(v -> {
                                try {
                                    // Get selected items and quantities
                                    List<FoodItemModel> selectedItems = extractFoodItemsFromMaps(adapter.getItems());
                                    Map<FoodItemModel, Integer> quantities = mapQuantitiesToFoodItems(adapter.getItems(), selectedItems);
                                    
                                    if (selectedItems == null || selectedItems.isEmpty()) {
                                        Toast.makeText(requireContext(), "No items selected", Toast.LENGTH_SHORT).show();
                                        return;
                                    }
                                    
                                    // Call the listener with selected items and quantities
                                    listener.onFoodItemsSelected(selectedItems, quantities);
                                    dialog.dismiss();
                                } catch (Exception e) {
                                    Log.e(TAG, "Error handling selected items from Done button: " + e.getMessage());
                                    Toast.makeText(requireContext(), "Error selecting items", Toast.LENGTH_SHORT).show();
                                }
                            });
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error in food items loaded callback: " + e.getMessage());
                        if (isAdded()) {
                            Toast.makeText(requireContext(), "Error setting up food selection dialog", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) {
                        Log.e(TAG, "Error loading food items: " + e.getMessage());
                        Toast.makeText(requireContext(), 
                                "Error loading menu items: " + e.getMessage(), 
                                Toast.LENGTH_SHORT).show();
                    }
                });
        } catch (Exception e) {
            Log.e(TAG, "Error showing food selection dialog: " + e.getMessage());
            if (isAdded()) {
                Toast.makeText(requireContext(), "Error showing food selection dialog: " + e.getMessage(), 
                        Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    // Interface for food item selection callback
    public interface FoodItemsSelectedListener {
        void onFoodItemsSelected(List<FoodItemModel> selectedItems, Map<FoodItemModel, Integer> quantities);
    }
    
    private double calculateTotal(List<FoodItemModel> items, Map<FoodItemModel, Integer> quantities) {
        double total = 0.0;
        for (FoodItemModel item : items) {
            total += item.getPrice() * quantities.getOrDefault(item, 1);
        }
        return total;
    }
    
    /**
     * Helper method to convert a list of FoodItemModel objects to a list of maps
     * for use with the SelectedFoodItemAdapter
     */
    private List<Map<String, Object>> convertFoodItemsToMaps(List<FoodItemModel> items) {
        List<Map<String, Object>> maps = new ArrayList<>();
        
        for (FoodItemModel item : items) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", item.getItemId());
            map.put("name", item.getName());
            map.put("price", item.getPrice());
            map.put("description", item.getDescription());
            map.put("category", item.getCategory());
            map.put("imageUrl", item.getImageUrl());
            map.put("quantity", 1); // Default quantity
            
            maps.add(map);
        }
        
        return maps;
    }
    
    /**
     * Helper method to extract FoodItemModel objects from a list of maps
     */
    private List<FoodItemModel> extractFoodItemsFromMaps(List<Map<String, Object>> maps) {
        List<FoodItemModel> items = new ArrayList<>();
        
        for (Map<String, Object> map : maps) {
            String id = (String) map.get("id");
            String name = (String) map.get("name");
            String description = (String) map.get("description");
            String category = (String) map.get("category");
            String imageUrl = (String) map.get("imageUrl");
            
            // Handle price with type checking
            double price = 0.0;
            Object priceObj = map.get("price");
            if (priceObj instanceof Double) {
                price = (Double) priceObj;
            } else if (priceObj instanceof Long) {
                price = ((Long) priceObj).doubleValue();
            } else if (priceObj instanceof Integer) {
                price = ((Integer) priceObj).doubleValue();
            } else if (priceObj instanceof String) {
                try {
                    price = Double.parseDouble((String) priceObj);
                } catch (NumberFormatException e) {
                    Log.e(TAG, "Error parsing price: " + e.getMessage());
                }
            }
            
            FoodItemModel item = new FoodItemModel(
                    name,
                    price,
                    description,
                    category,
                    imageUrl
            );
            item.setItemId(id);
            
            // Set quantity if available
            Object quantityObj = map.get("quantity");
            if (quantityObj != null) {
                int quantity = 1;
                if (quantityObj instanceof Integer) {
                    quantity = (Integer) quantityObj;
                } else if (quantityObj instanceof Long) {
                    quantity = ((Long) quantityObj).intValue();
                } else if (quantityObj instanceof Double) {
                    quantity = ((Double) quantityObj).intValue();
                } else if (quantityObj instanceof String) {
                    try {
                        quantity = Integer.parseInt((String) quantityObj);
                    } catch (NumberFormatException e) {
                        Log.e(TAG, "Error parsing quantity: " + e.getMessage());
                    }
                }
                item.setQuantity(quantity);
            }
            
            items.add(item);
        }
        
        return items;
    }
    
    /**
     * Helper method to map quantities to FoodItemModel objects
     */
    private Map<FoodItemModel, Integer> mapQuantitiesToFoodItems(List<Map<String, Object>> maps, List<FoodItemModel> items) {
        Map<FoodItemModel, Integer> quantities = new HashMap<>();
        Map<String, FoodItemModel> itemsById = new HashMap<>();
        
        // Create a map of items by ID for easy lookup
        for (FoodItemModel item : items) {
            itemsById.put(item.getItemId(), item);
        }
        
        // Map quantities to items
        for (Map<String, Object> map : maps) {
            String id = (String) map.get("id");
            FoodItemModel item = itemsById.get(id);
            
            if (item != null) {
                Object quantityObj = map.get("quantity");
                int quantity = 1;
                
                if (quantityObj != null) {
                    if (quantityObj instanceof Integer) {
                        quantity = (Integer) quantityObj;
                    } else if (quantityObj instanceof Long) {
                        quantity = ((Long) quantityObj).intValue();
                    } else if (quantityObj instanceof Double) {
                        quantity = ((Double) quantityObj).intValue();
                    } else if (quantityObj instanceof String) {
                        try {
                            quantity = Integer.parseInt((String) quantityObj);
                        } catch (NumberFormatException e) {
                            Log.e(TAG, "Error parsing quantity: " + e.getMessage());
                        }
                    }
                }
                
                quantities.put(item, quantity);
            }
        }
        
        return quantities;
    }
    
    /**
     * Creates table buttons for display in the tables tab
     */
    private void createTableButtons() {
        if (gridTables == null || !isAdded()) {
            return;
        }
        
        gridTables.removeAllViews();
        
        int columnCount = 4; // Number of columns in the grid
        gridTables.setColumnCount(columnCount);
        
        // Calculate rows needed
        int rowCount = (tablesList.size() + columnCount - 1) / columnCount;
        gridTables.setRowCount(rowCount);
        
        // Create buttons for each table
        for (String tableNumber : tablesList) {
            Button tableButton = new Button(requireContext());
            tableButton.setText(tableNumber);
            
            // Set the button appearance based on availability
            boolean isAvailable = "AVAILABLE".equals(tableStatusMap.get(tableNumber));
            int backgroundColor = isAvailable ? 
                    ContextCompat.getColor(requireContext(), R.color.colorAvailable) : 
                    ContextCompat.getColor(requireContext(), R.color.colorOccupied);
            
            tableButton.setBackgroundColor(backgroundColor);
            
            // Set layout parameters
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = GridLayout.LayoutParams.WRAP_CONTENT;
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            params.setMargins(8, 8, 8, 8);
            tableButton.setLayoutParams(params);
            
            // Set click listener
            tableButton.setOnClickListener(v -> showCreateOrderDialog(tableNumber, null));
            
            // Add to grid
            gridTables.addView(tableButton);
        }
    }
    
    /**
     * Creates room buttons for display in the rooms tab
     */
    private void createRoomButtons() {
        if (gridRooms == null || !isAdded()) {
            return;
        }
        
        gridRooms.removeAllViews();
        
        int columnCount = 4; // Number of columns in the grid
        gridRooms.setColumnCount(columnCount);
        
        // Calculate rows needed
        int rowCount = (roomsList.size() + columnCount - 1) / columnCount;
        gridRooms.setRowCount(rowCount);
        
        // Create buttons for each room
        for (String roomNumber : roomsList) {
            Button roomButton = new Button(requireContext());
            roomButton.setText(roomNumber);
            
            // Set the button appearance based on availability
            boolean isAvailable = "AVAILABLE".equals(roomStatusMap.get(roomNumber));
            int backgroundColor = isAvailable ? 
                    ContextCompat.getColor(requireContext(), R.color.colorAvailable) : 
                    ContextCompat.getColor(requireContext(), R.color.colorOccupied);
            
            roomButton.setBackgroundColor(backgroundColor);
            
            // Set layout parameters
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = GridLayout.LayoutParams.WRAP_CONTENT;
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            params.setMargins(8, 8, 8, 8);
            roomButton.setLayoutParams(params);
            
            // Set click listener
            roomButton.setOnClickListener(v -> showCreateOrderDialog(null, roomNumber));
            
            // Add to grid
            gridRooms.addView(roomButton);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        
        // Reload data when fragment is resumed
        backgroundExecutor.execute(() -> {
                            loadOrders();
                        loadTables();
                        loadRooms();
            });
    }
} 