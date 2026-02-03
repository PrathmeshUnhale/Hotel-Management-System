package com.example.hotelmanagement.activities;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.LinearLayout;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;

import com.example.hotelmanagement.DynamicTableDatabase;
import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.FoodOrderModel;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;
import com.example.hotelmanagement.firebase.FoodOrderFirebaseHelper;
import com.google.firebase.Timestamp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class DynamicTable extends AppCompatActivity {
    private AutoCompleteTextView itemNameAutoComplete;
    private AutoCompleteTextView rateAutoComplete;
    private Spinner quantitySpinner;
    private Button addButton;
    private Button checkoutButton;
    private TextView totalTextView;
    private TableLayout tableLayout;
    private LinearLayout inputSection;
    private LinearLayout checkoutSection;
    private FloatingActionButton fabAddItem;
    
    private ArrayAdapter<String> itemNameAdapter;
    private ArrayAdapter<String> rateAdapter;
    private ArrayAdapter<String> quantityAdapter;
    private HashMap<String, Double> itemRates = new HashMap<>();
    private DynamicTableDatabase db;
    private int tableNumber;
    private String roomNumber;
    private String orderSource;
    private TabLayout tabLayout;
    private boolean showFinancial;
    private int currentTab = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_dynamic_table);

        // Get intent data
        showFinancial = getIntent().getBooleanExtra("SHOW_FINANCIAL", false);
        
        // Handle different order sources
        orderSource = getIntent().getStringExtra("orderSource");
        
        if (orderSource != null && orderSource.equals("room")) {
            // Room service order
            roomNumber = getIntent().getStringExtra("roomNumber");
            tableNumber = 0; // No table for room service
        } else {
            // Table order (default)
            tableNumber = getIntent().getIntExtra("TABLE_NUMBER", 0);
            if (tableNumber == 0) {
                // Try the new parameter name
                tableNumber = getIntent().getIntExtra("tableNumber", 0);
            }
            roomNumber = ""; // No room for table order
        }
        
        // Set appropriate title based on order source
        String titlePrefix = (orderSource != null && orderSource.equals("room")) 
            ? "Room #" + roomNumber
            : "Table #" + tableNumber;

        initializeViews();
        setupToolbar(titlePrefix);
        setupTabs();
        setupDatabase();
        setupAutoComplete();
        setupQuantitySpinner();
        setupListeners();
        
        // Load initial data
        loadInventoryData();
        
        // Set Food Items tab active by default for new orders
        if (orderSource != null) {
            tabLayout.getTabAt(1).select();
        }
    }

    private void setupToolbar(String titlePrefix) {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setTitle(titlePrefix + " - Order Management");
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
    }

    private void initializeViews() {
        tabLayout = findViewById(R.id.tabLayout);
        tableLayout = findViewById(R.id.tableLayout);
        inputSection = findViewById(R.id.inputSection);
        checkoutSection = findViewById(R.id.checkoutSection);
        fabAddItem = findViewById(R.id.fab_add_item);
        
        itemNameAutoComplete = findViewById(R.id.item_name);
        rateAutoComplete = findViewById(R.id.rate);
        quantitySpinner = findViewById(R.id.quantity);
        addButton = findViewById(R.id.add);
        checkoutButton = findViewById(R.id.check_out);
        totalTextView = findViewById(R.id.total);
    }

    private void setupListeners() {
        fabAddItem.setOnClickListener(v -> {
            if (inputSection.getVisibility() == View.VISIBLE) {
                inputSection.setVisibility(View.GONE);
            } else {
                inputSection.setVisibility(View.VISIBLE);
            }
        });

        addButton.setOnClickListener(v -> {
            if (!validate()) {
                return;
            }
            addItem();
        });

        checkoutButton.setOnClickListener(v -> {
            String data = db.getData();
            if (data == null || data.trim().isEmpty()) {
                Toast.makeText(this, "Please add at least one item before checkout", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Handle checkout directly instead of launching DynamicCheck
            handleCheckout();
        });
    }

    private void setupTabs() {
        tabLayout.addTab(tabLayout.newTab().setText("Inventory"));
        tabLayout.addTab(tabLayout.newTab().setText("Food Items"));
        if (showFinancial) {
            tabLayout.addTab(tabLayout.newTab().setText("Financial Overview"));
        }

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentTab = tab.getPosition();
                tableLayout.removeAllViews();
                updateUIForTab(currentTab);
                
                switch (currentTab) {
                    case 0:
                        loadInventoryData();
                        break;
                    case 1:
                        loadFoodData();
                        showOrders();
                        break;
                    case 2:
                        if (showFinancial) {
                            loadFinancialData();
                        }
                        break;
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void updateUIForTab(int tabPosition) {
        inputSection.setVisibility(View.GONE);
        checkoutSection.setVisibility(View.GONE);
        fabAddItem.setVisibility(View.GONE);

        if (tabPosition == 1) { // Food Items tab
            checkoutSection.setVisibility(View.VISIBLE);
            fabAddItem.setVisibility(View.VISIBLE);
        }
    }

    private void setupDatabase() {
        db = new DynamicTableDatabase(this, tableNumber);
    }

    private void setupAutoComplete() {
        String[][] menuItems = {
                {"Chicken Biryani", "250"},
                {"Paneer Butter Masala", "180"},
                {"Masala Dosa", "120"},
                {"Veg Pulao", "150"},
                {"Butter Naan", "40"},
                {"Tandoori Roti", "25"},
                {"Plain Rice", "80"},
                {"Gulab Jamun", "60"},
                {"Masala Chai", "30"},
                {"Fresh Lime Soda", "50"}
        };

        ArrayList<String> items = new ArrayList<>();
        for (String[] menuItem : menuItems) {
            items.add(menuItem[0]);
            itemRates.put(menuItem[0], Double.parseDouble(menuItem[1]));
        }

        itemNameAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                items
        );
        itemNameAutoComplete.setAdapter(itemNameAdapter);
        itemNameAutoComplete.setThreshold(1);

        Set<String> uniqueRates = new HashSet<>();
        for (String[] menuItem : menuItems) {
            uniqueRates.add(menuItem[1]);
        }
        rateAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                uniqueRates.toArray(new String[0])
        );
        rateAutoComplete.setAdapter(rateAdapter);
        rateAutoComplete.setThreshold(1);
        
        // Set item name change listener
        itemNameAutoComplete.setOnItemClickListener((parent, view, position, id) -> {
            String selectedItem = (String) parent.getItemAtPosition(position);
            if (itemRates.containsKey(selectedItem)) {
                rateAutoComplete.setText(String.valueOf(itemRates.get(selectedItem)));
            }
        });
    }

    private void setupQuantitySpinner() {
        String[] quantities = new String[10];
        for (int i = 0; i < 10; i++) {
            quantities[i] = String.valueOf(i + 1);
        }

        quantityAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                quantities
        );
        quantityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        quantitySpinner.setAdapter(quantityAdapter);
    }

    private void showOrders() {
        if (currentTab != 1) return; // Only show orders in Food Items tab
        
        String data = db.getData();
        if (data == null || data.isEmpty()) return;

        String[] rows = data.split("\n");
        
        // Clear existing data rows but keep headers
        int rowCount = tableLayout.getChildCount();
        for (int i = rowCount - 1; i > 0; i--) {
            tableLayout.removeViewAt(i);
        }

        // Add header if not present
        if (tableLayout.getChildCount() == 0) {
            addHeaderRow("Item", "Rate", "Quantity", "Amount");
        }

        // Add data rows
        for (String row : rows) {
            if (!row.isEmpty()) {
                String[] columnsData = row.split(", ");
                ArrayList<String> rowData = new ArrayList<>();
                
                for (String column : columnsData) {
                    String[] keyValue = column.split(": ");
                    if (keyValue.length == 2) {
                        rowData.add(keyValue[1]);
                    }
                }
                
                if (!rowData.isEmpty()) {
                    addDataRow(rowData.toArray(new String[0]));
                }
            }
        }

        // Update total
        String total = db.sumAmount();
        totalTextView.setText(total.isEmpty() ? "Total: $0.00" : total);
    }

    private void loadInventoryData() {
        // Add header row
        addHeaderRow("Item", "Quantity", "Status", "Action");
        
        // Add sample inventory data
        addDataRow("Beds", "50", "Good");
        addDataRow("Tables", "30", "Need Repair");
        addDataRow("Chairs", "100", "Good");
    }

    private void loadFoodData() {
        // Add header row
        addHeaderRow("Item", "Stock", "Price", "Action");
        
        // Add sample food data
        addDataRow("Rice", "100kg", "$200");
        addDataRow("Vegetables", "50kg", "$150");
        addDataRow("Meat", "30kg", "$300");
    }

    private void loadFinancialData() {
        // Clear existing views
        tableLayout.removeAllViews();

        // Add financial overview cards
        addFinancialCard("Total Revenue", "$50,000", R.color.colorPrimary);
        addFinancialCard("Total Expenses", "$30,000", R.color.colorAccent);
        addFinancialCard("Net Profit", "$20,000", R.color.colorPrimaryDark);
        
        // Add recent transactions
        addHeaderRow("Date", "Description", "Amount", "Type");
        addDataRow("2024-03-01", "Room Booking", "$500", "Income");
        addDataRow("2024-03-01", "Inventory Purchase", "$300", "Expense");
        addDataRow("2024-02-29", "Food Supply", "$400", "Expense");
    }

    private void addFinancialCard(String title, String amount, int colorResId) {
        CardView cardView = new CardView(this);
        cardView.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        cardView.setCardElevation(8);
        cardView.setRadius(16);
        cardView.setUseCompatPadding(true);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(32, 32, 32, 32);

        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextSize(18);

        TextView amountView = new TextView(this);
        amountView.setText(amount);
        amountView.setTextSize(24);
        amountView.setTextColor(getResources().getColor(colorResId));

        layout.addView(titleView);
        layout.addView(amountView);
        cardView.addView(layout);
        
        // Add card to table layout
        TableRow row = new TableRow(this);
        row.addView(cardView);
        tableLayout.addView(row);
    }

    private void addHeaderRow(String... headers) {
        TableRow headerRow = new TableRow(this);
        headerRow.setBackgroundColor(getResources().getColor(R.color.colorPrimary));
        
        for (String header : headers) {
            TextView textView = new TextView(this);
            textView.setText(header);
            textView.setPadding(16, 16, 16, 16);
            textView.setTextColor(Color.WHITE);
            headerRow.addView(textView);
        }
        
        tableLayout.addView(headerRow);
    }

    private void addDataRow(String... data) {
        TableRow dataRow = new TableRow(this);
        dataRow.setBackgroundColor(Color.WHITE);
        
        for (String text : data) {
            TextView textView = new TextView(this);
            textView.setText(text);
            textView.setPadding(16, 16, 16, 16);
            dataRow.addView(textView);
        }
        
        if (data.length < 4) {
            Button actionButton = new Button(this);
            actionButton.setText("Edit");
            actionButton.setOnClickListener(v -> {
                // Handle edit action with simple toast message instead of launching DynamicCheck
                Toast.makeText(this, "Editing " + data[0], Toast.LENGTH_SHORT).show();
            });
            dataRow.addView(actionButton);
        }
        
        tableLayout.addView(dataRow);
    }

    private void addItem() {
        String itemName = itemNameAutoComplete.getText().toString();
        String itemRate = rateAutoComplete.getText().toString();
        String itemQuantity = quantitySpinner.getSelectedItem().toString();

        try {
            double rate = Double.parseDouble(itemRate);
            int quantity = Integer.parseInt(itemQuantity);
            double totalAmount = rate * quantity;
            String amount = String.format("%.2f", totalAmount);

            db.addItem(itemName, itemRate, itemQuantity, amount);
            showOrders();

            // Clear inputs
            itemNameAutoComplete.setText("");
            rateAutoComplete.setText("");
            quantitySpinner.setSelection(0);
            itemNameAutoComplete.requestFocus();

            // Set result to refresh main activity
            setResult(RESULT_OK);

        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid number format", Toast.LENGTH_SHORT).show();
        }
    }

    public boolean validate() {
        String itemName = itemNameAutoComplete.getText().toString();
        String itemRate = rateAutoComplete.getText().toString();

        if (itemName.isEmpty()) {
            itemNameAutoComplete.setError("Please enter item name");
            itemNameAutoComplete.requestFocus();
            return false;
        }
        if (itemRate.isEmpty()) {
            rateAutoComplete.setError("Please enter item rate");
            rateAutoComplete.requestFocus();
            return false;
        }

        try {
            double rate = Double.parseDouble(itemRate);
            if (rate <= 0) {
                rateAutoComplete.setError("Rate must be greater than 0");
                rateAutoComplete.requestFocus();
                return false;
            }
        } catch (NumberFormatException e) {
            rateAutoComplete.setError("Please enter a valid number");
            rateAutoComplete.requestFocus();
            return false;
        }

        return true;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 1 && resultCode == RESULT_OK) {
            setResult(RESULT_OK);
            finish();
        }
        if (currentTab == 1) {
            showOrders();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (currentTab == 1) {
            showOrders();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }

    // New method to handle checkout directly
    private void handleCheckout() {
        // Show confirmation dialog
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle("Confirm Checkout");
        
        String totalAmount = db.sumAmount();
        String totalDisplay = totalAmount.isEmpty() ? "₹0.00" : totalAmount;
        builder.setMessage("Total Amount: " + totalDisplay + "\nProceed with payment?");
        
        builder.setPositiveButton("Confirm Payment", (dialog, which) -> {
            try {
                // Create a food order for Firebase
                createFoodOrder(totalAmount);
                
                // Complete the payment process
                db.truncateTable(); // Clear the table data and mark as unoccupied
                Toast.makeText(this, "Order placed successfully!", Toast.LENGTH_SHORT).show();
                showOrders(); // Refresh the display
                updateTotal(); // Update the total amount
            } catch (Exception e) {
                Toast.makeText(this, "Error creating order: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
        
        builder.setNegativeButton("Cancel", (dialog, which) -> {
            dialog.dismiss();
        });
        
        builder.show();
    }
    
    // Add a new method to create the food order in Firebase
    private void createFoodOrder(String totalAmountStr) {
        try {
            // Get order items from database
            String data = db.getData();
            if (data == null || data.isEmpty()) {
                Toast.makeText(this, "No items to checkout", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Parse the total amount
            double totalAmount = 0.0;
            if (totalAmountStr != null && !totalAmountStr.isEmpty()) {
                // Remove currency symbol and parse as double
                String amountStr = totalAmountStr.replaceAll("[^\\d.]", "");
                totalAmount = Double.parseDouble(amountStr);
            }
            
            // Create a list of order items
            List<Map<String, Object>> orderItems = new ArrayList<>();
            String[] rows = data.split("\n");
            for (String row : rows) {
                if (!row.isEmpty()) {
                    String[] columnsData = row.split(", ");
                    Map<String, Object> item = new HashMap<>();
                    
                    for (String column : columnsData) {
                        String[] keyValue = column.split(": ");
                        if (keyValue.length == 2) {
                            String key = keyValue[0].trim().toLowerCase();
                            String value = keyValue[1].trim();
                            
                            if (key.equals("item")) {
                                item.put("name", value);
                            } else if (key.equals("rate")) {
                                item.put("price", Double.parseDouble(value));
                            } else if (key.equals("quantity")) {
                                item.put("quantity", Integer.parseInt(value));
                            } else if (key.equals("amount")) {
                                item.put("subtotal", Double.parseDouble(value));
                            }
                        }
                    }
                    
                    if (!item.isEmpty() && item.containsKey("name") && item.containsKey("quantity")) {
                        orderItems.add(item);
                    }
                }
            }
            
            // Create the food order
            if (!orderItems.isEmpty()) {
                // Get reference to FoodOrderFirebaseHelper
                FoodOrderFirebaseHelper firebaseHelper = new FoodOrderFirebaseHelper(this);
                
                // Determine order source information
                String orderNote;
                String tableOrRoomNumber;
                
                if (orderSource != null && orderSource.equals("room")) {
                    // Room service order
                    orderNote = "Room service order for Room #" + roomNumber;
                    tableOrRoomNumber = roomNumber;
                    Log.d("DynamicTable", "Creating room order for Room #" + roomNumber);
                } else {
                    // Table order
                    orderNote = "Order from Table #" + tableNumber;
                    tableOrRoomNumber = String.valueOf(tableNumber);
                    Log.d("DynamicTable", "Creating table order for Table #" + tableNumber);
                }
                
                // Create a new order
                FoodOrderModel order = new FoodOrderModel();
                order.setOrderId(UUID.randomUUID().toString());
                
                // Set table or room number - make sure only one is set
                if (orderSource != null && orderSource.equals("room")) {
                    // Room service order
                    order.setRoomNumber(roomNumber);
                    order.setTableNumber(""); // Explicitly clear table number
                } else {
                    // Table order
                    order.setTableNumber(String.valueOf(tableNumber));
                    order.setRoomNumber(""); // Explicitly clear room number
                }
                
                // Set other order properties
                order.setItems(orderItems);
                order.setNotes(orderNote);
                order.setWaiterId("staff_123");
                order.setWaiterName("Kitchen Staff");
                order.setTotalAmount(totalAmount);
                order.setStatus("PENDING");
                order.setOrderTime(Timestamp.now());
                
                // Save the order to Firebase
                firebaseHelper.createOrder(order, new FoodOrderFirebaseHelper.FirebaseCallback<String>() {
                    @Override
                    public void onSuccess(String result) {
                        Toast.makeText(DynamicTable.this, "Order created successfully", Toast.LENGTH_SHORT).show();
                        
                        // Clear the order after successful creation
                        db.clearAll();
                        showOrders();
                        updateTotal();
                    }
                    
                    @Override
                    public void onError(Exception exception) {
                        Toast.makeText(DynamicTable.this, "Error creating order: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
            }
        } catch (Exception e) {
            Toast.makeText(this, "Error processing order: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    // Update the updateTotal method to display in rupees
    private void updateTotal() {
        String total = db.sumAmount();
        if (total.isEmpty()) {
            totalTextView.setText("Total: ₹0.00");
        } else {
            // Make sure the total shows the ₹ symbol
            if (!total.contains("₹")) {
                total = "₹" + total;
            }
            totalTextView.setText(total);
        }
    }
}