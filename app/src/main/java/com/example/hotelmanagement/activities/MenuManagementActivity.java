package com.example.hotelmanagement.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.Toast;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.bumptech.glide.Glide;
import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.FoodItemsAdapter;
import com.example.hotelmanagement.database.FoodSQLiteHelper;
import com.example.hotelmanagement.models.FoodItem;
import com.example.hotelmanagement.models.LocalizedMenuItem;
import com.example.hotelmanagement.utils.IndianFoodMenuGenerator;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class MenuManagementActivity extends BaseActivity {

    private RecyclerView recyclerView;
    private FoodItemsAdapter adapter;
    private List<FoodItem> foodItems;
    private FoodSQLiteHelper databaseHelper;
    private SwipeRefreshLayout swipeRefreshLayout;
    private FloatingActionButton fabAddItem;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu_management);

        // Set up toolbar with back button
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Menu Management");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // Initialize SQLite instead of Firebase
        databaseHelper = new FoodSQLiteHelper(this);

        // Initialize views
        recyclerView = findViewById(R.id.recyclerViewFoodItems);
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout);
        fabAddItem = findViewById(R.id.fabAddItem);

        // Set up recycler view
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        foodItems = new ArrayList<>();
        adapter = new FoodItemsAdapter(this, foodItems);
        recyclerView.setAdapter(adapter);

        // Set up swipe refresh layout
        swipeRefreshLayout.setOnRefreshListener(this::loadFoodItems);
        swipeRefreshLayout.setColorSchemeResources(
                R.color.colorPrimary,
                R.color.colorAccent,
                R.color.colorPrimaryDark
        );

        // Set up adapter click listeners
        adapter.setOnItemClickListener(this::showEditItemDialog);
        adapter.setOnDeleteClickListener(this::showDeleteItemConfirmation);

        // Set up FAB
        fabAddItem.setOnClickListener(v -> showAddItemDialog());
        
        // Add 35 Indian food items
        addIndianFoodItems();

        // Load initial data
        loadFoodItems();
    }

    private void loadFoodItems() {
        swipeRefreshLayout.setRefreshing(true);

        databaseHelper.getAllFoodItems(new FoodSQLiteHelper.OnFoodItemsLoadedListener() {
            @Override
            public void onFoodItemsLoaded(List<FoodItem> items) {
                foodItems.clear();
                foodItems.addAll(items);
                
                adapter.notifyDataSetChanged();
                swipeRefreshLayout.setRefreshing(false);

                // Show empty view if no items
                if (items.isEmpty()) {
                    findViewById(R.id.emptyView).setVisibility(View.VISIBLE);
                } else {
                    findViewById(R.id.emptyView).setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(Exception e) {
                Toast.makeText(MenuManagementActivity.this, 
                        "Error loading food items: " + e.getMessage(), 
                        Toast.LENGTH_SHORT).show();
                swipeRefreshLayout.setRefreshing(false);
                findViewById(R.id.emptyView).setVisibility(View.VISIBLE);
            }
        });
    }

    private void showAddItemDialog() {
        // Create dialog view
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_edit_food_item, null);

        TextInputEditText etName = dialogView.findViewById(R.id.etItemName);
        TextInputEditText etPrice = dialogView.findViewById(R.id.etItemPrice);
        TextInputEditText etDescription = dialogView.findViewById(R.id.etItemDescription);
        AutoCompleteTextView spinnerCategory = dialogView.findViewById(R.id.spinnerCategory);
        SwitchMaterial switchAvailable = dialogView.findViewById(R.id.switchAvailable);
        
        // Hide the image selection button
        MaterialButton btnPickImage = dialogView.findViewById(R.id.btnPickImage);
        if (btnPickImage != null) {
            btnPickImage.setVisibility(View.GONE);
        }

        // Setup category dropdown - updated to match strings.xml food_categories
        String[] categories = {"Breakfast", "Starter", "Main Course", "Breads", "Dessert", "Drinks", "Snacks"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, categories);
        spinnerCategory.setAdapter(adapter);
        spinnerCategory.setText(categories[0], false);

        // Build and show the dialog
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Add New Food Item")
                .setView(dialogView)
                .setPositiveButton("Add", null) // Set to null to handle manually
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(dialogInterface -> {
            // Get the positive button
            MaterialButton positiveButton = (MaterialButton) dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            
            // Set click listener for positive button
            positiveButton.setOnClickListener(v -> {
                // Validate inputs
                String name = etName.getText().toString().trim();
                String priceStr = etPrice.getText().toString().trim();
                String description = etDescription.getText().toString().trim();
                String category = spinnerCategory.getText().toString().trim();
                boolean available = switchAvailable.isChecked();

                if (name.isEmpty() || priceStr.isEmpty() || category.isEmpty()) {
                    Toast.makeText(MenuManagementActivity.this, "Please fill all required fields", Toast.LENGTH_SHORT).show();
                    return;
                }

                double price;
                try {
                    price = Double.parseDouble(priceStr);
                } catch (NumberFormatException e) {
                    Toast.makeText(MenuManagementActivity.this, "Please enter a valid price", Toast.LENGTH_SHORT).show();
                    return;
                }

                // Check if a food item with the same name already exists
                databaseHelper.checkFoodItemNameExists(name, new FoodSQLiteHelper.FoodNameExistsCallback() {
                    @Override
                    public void onResult(boolean exists) {
                        if (exists) {
                            Toast.makeText(MenuManagementActivity.this, 
                                "A food item with this name already exists. Please use a different name.", 
                                Toast.LENGTH_LONG).show();
                            return;
                        }
                        
                        // Show loading
                        swipeRefreshLayout.setRefreshing(true);
                        dialog.dismiss();

                        // Generate a unique ID for the food item
                        String id = UUID.randomUUID().toString();

                        // Save item without image
                        saveFoodItem(id, name, price, category, "", description, available);
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        Toast.makeText(MenuManagementActivity.this, 
                            "Error checking for duplicate food item: " + e.getMessage(), 
                            Toast.LENGTH_SHORT).show();
                    }
                });
            });
        });

        dialog.show();
    }

    private void showEditItemDialog(FoodItem item) {
        // Create dialog view
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_edit_food_item, null);

        TextInputEditText etName = dialogView.findViewById(R.id.etItemName);
        TextInputEditText etPrice = dialogView.findViewById(R.id.etItemPrice);
        TextInputEditText etDescription = dialogView.findViewById(R.id.etItemDescription);
        AutoCompleteTextView spinnerCategory = dialogView.findViewById(R.id.spinnerCategory);
        SwitchMaterial switchAvailable = dialogView.findViewById(R.id.switchAvailable);
        
        // Hide the image selection button
        MaterialButton btnPickImage = dialogView.findViewById(R.id.btnPickImage);
        if (btnPickImage != null) {
            btnPickImage.setVisibility(View.GONE);
        }

        // Setup category dropdown
        String[] categories = {"Breakfast", "Starter", "Main Course", "Breads", "Dessert", "Drinks", "Snacks"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, categories);
        spinnerCategory.setAdapter(adapter);

        // Fill in existing values
        etName.setText(item.getName());
        etPrice.setText(String.valueOf(item.getPrice()));
        etDescription.setText(item.getDescription());
        spinnerCategory.setText(item.getCategory(), false);
        switchAvailable.setChecked(item.isAvailable());

        // Build and show the dialog
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Edit Food Item")
                .setView(dialogView)
                .setPositiveButton("Update", null) // Set to null to handle manually
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(dialogInterface -> {
            // Get the positive button
            MaterialButton positiveButton = (MaterialButton) dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            
            // Set click listener for positive button
            positiveButton.setOnClickListener(v -> {
                // Validate inputs
                String name = etName.getText().toString().trim();
                String priceStr = etPrice.getText().toString().trim();
                String description = etDescription.getText().toString().trim();
                String category = spinnerCategory.getText().toString().trim();
                boolean available = switchAvailable.isChecked();

                if (name.isEmpty() || priceStr.isEmpty() || category.isEmpty()) {
                    Toast.makeText(MenuManagementActivity.this, "Please fill all required fields", Toast.LENGTH_SHORT).show();
                    return;
                }

                double price;
                try {
                    price = Double.parseDouble(priceStr);
                } catch (NumberFormatException e) {
                    Toast.makeText(MenuManagementActivity.this, "Please enter a valid price", Toast.LENGTH_SHORT).show();
                    return;
                }

                // Check if a food item with the same name already exists (excluding current item)
                databaseHelper.checkFoodItemNameExistsExcludingCurrent(name, item.getId(), new FoodSQLiteHelper.FoodNameExistsCallback() {
                    @Override
                    public void onResult(boolean exists) {
                        if (exists) {
                            Toast.makeText(MenuManagementActivity.this, 
                                "A food item with this name already exists. Please use a different name.", 
                                Toast.LENGTH_LONG).show();
                            return;
                        }
                        
                        // Show loading
                        swipeRefreshLayout.setRefreshing(true);
                        dialog.dismiss();

                        // Update item
                        updateFoodItem(item.getId(), name, price, category, item.getImageUrl(), description, available);
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        Toast.makeText(MenuManagementActivity.this, 
                            "Error checking for duplicate food item: " + e.getMessage(), 
                            Toast.LENGTH_SHORT).show();
                    }
                });
            });
        });

        dialog.show();
    }

    private void showDeleteItemConfirmation(FoodItem item) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete Food Item")
                .setMessage("Are you sure you want to delete " + item.getName() + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    // Show loading
                    swipeRefreshLayout.setRefreshing(true);
                    
                    // Delete the item
                    databaseHelper.deleteFoodItem(item.getId(), new FoodSQLiteHelper.FirebaseCallback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            swipeRefreshLayout.setRefreshing(false);
                            loadFoodItems(); // Reload the list
                            Toast.makeText(MenuManagementActivity.this, "Item deleted successfully", Toast.LENGTH_SHORT).show();
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            swipeRefreshLayout.setRefreshing(false);
                            Toast.makeText(MenuManagementActivity.this, "Error deleting item: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // Save a new food item to the database
    private void saveFoodItem(String id, String name, double price, String category, 
                             String imageUrl, String description, boolean available) {
        // Create a new food item
        FoodItem item = new LocalizedMenuItem(
                id, name, price, category, imageUrl, available, description);
        
        // Save to the database
        databaseHelper.saveFoodItem(item, new FoodSQLiteHelper.FirebaseCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                swipeRefreshLayout.setRefreshing(false);
                loadFoodItems(); // Reload the list
                Toast.makeText(MenuManagementActivity.this, "Food item added successfully", Toast.LENGTH_SHORT).show();
            }
            
            @Override
            public void onError(Exception e) {
                swipeRefreshLayout.setRefreshing(false);
                Toast.makeText(MenuManagementActivity.this,
                        "Error adding food item: " + e.getMessage(), 
                        Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    // Update an existing food item
    private void updateFoodItem(String id, String name, double price, String category, 
                               String imageUrl, String description, boolean available) {
        // Create updated food item
        FoodItem item = new LocalizedMenuItem(
                id, name, price, category, imageUrl, available, description);
        
        // Update in the database
        databaseHelper.updateFoodItem(item, new FoodSQLiteHelper.OnFoodItemUpdatedListener() {
            @Override
            public void onFoodItemUpdated(FoodItem foodItem) {
                swipeRefreshLayout.setRefreshing(false);
                loadFoodItems(); // Reload the list
                Toast.makeText(MenuManagementActivity.this, "Food item updated successfully", Toast.LENGTH_SHORT).show();
            }
            
            @Override
            public void onError(Exception e) {
                swipeRefreshLayout.setRefreshing(false);
                Toast.makeText(MenuManagementActivity.this,
                        "Error updating food item: " + e.getMessage(), 
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        } else if (item.getItemId() == R.id.menu_add_sample_data) {
            createSampleFoodItems();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
    
    @Override
    public boolean onCreateOptionsMenu(android.view.Menu menu) {
        getMenuInflater().inflate(R.menu.menu_management_menu, menu);
        return true;
    }
    
    // Create sample food items
    private void createSampleFoodItems() {
        swipeRefreshLayout.setRefreshing(true);
        
        databaseHelper.createSampleFoodItems(new FoodSQLiteHelper.FirebaseCallback<String>() {
            @Override
            public void onSuccess(String result) {
                swipeRefreshLayout.setRefreshing(false);
                loadFoodItems(); // Reload the list
                Toast.makeText(MenuManagementActivity.this, "Successfully added Indian food items", Toast.LENGTH_SHORT).show();
            }
            
            @Override
            public void onError(Exception e) {
                swipeRefreshLayout.setRefreshing(false);
                Toast.makeText(MenuManagementActivity.this,
                        "Error adding sample food items: " + e.getMessage(), 
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Add 35 Indian food items to the database
     */
    private void addIndianFoodItems() {
        // Create 35 Indian food items with different categories
        List<FoodItem> indianFoodItems = new ArrayList<>();
        
        // Breakfast items
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Masala Dosa", 120.00, "Breakfast", "", true, 
            "Crispy rice and lentil crepe filled with spiced potato masala, served with coconut chutney and sambar"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Idli Sambar", 80.00, "Breakfast", "", true, 
            "Soft steamed rice cakes served with lentil soup and coconut chutney"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Aloo Paratha", 90.00, "Breakfast", "", true, 
            "Whole wheat flatbread stuffed with spiced potato filling, served with yogurt and pickle"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Upma", 75.00, "Breakfast", "", true, 
            "Savory semolina porridge with vegetables and spices"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Medu Vada", 85.00, "Breakfast", "", true, 
            "Savory fried lentil doughnuts served with coconut chutney and sambar"));
            
        // Starter items
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Paneer Tikka", 220.00, "Starter", "", true, 
            "Cubes of cottage cheese marinated in yogurt and spices, grilled in tandoor"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Samosa", 50.00, "Starter", "", true, 
            "Triangular pastry filled with spiced potatoes and peas, served with mint and tamarind chutney"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Onion Bhaji", 100.00, "Starter", "", true, 
            "Crispy onion fritters made with gram flour and spices"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Dahi Puri", 90.00, "Starter", "", true, 
            "Crispy puris topped with potatoes, yogurt, tamarind chutney, and sev"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Chicken 65", 240.00, "Starter", "", true, 
            "Spicy, deep-fried chicken dish flavored with red chilies and curry leaves"));
            
        // Main Course items
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Butter Chicken", 280.00, "Main Course", "", true, 
            "Tandoori chicken cooked in rich tomato, butter, and cream sauce"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Palak Paneer", 240.00, "Main Course", "", true, 
            "Cottage cheese cubes in a creamy spinach gravy"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Chicken Biryani", 260.00, "Main Course", "", true, 
            "Fragrant rice layered with spiced chicken and cooked on dum, served with raita"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Dal Makhani", 200.00, "Main Course", "", true, 
            "Black lentils and kidney beans slow-cooked with butter and cream"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Chole Bhature", 150.00, "Main Course", "", true, 
            "Spicy chickpea curry served with deep-fried bread"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Malai Kofta", 250.00, "Main Course", "", true, 
            "Potato and paneer dumplings in a rich, creamy gravy"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Rogan Josh", 320.00, "Main Course", "", true, 
            "Aromatic Kashmiri lamb curry with a blend of spices"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Hyderabadi Vegetable Biryani", 240.00, "Main Course", "", true, 
            "Layered rice dish with mixed vegetables, herbs, and saffron"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Fish Curry", 290.00, "Main Course", "", true, 
            "Fresh fish cooked in tangy coconut and tomato gravy with spices"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Kadai Paneer", 250.00, "Main Course", "", true, 
            "Cottage cheese and bell peppers cooked in a spicy masala"));
            
        // Breads section
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Butter Naan", 60.00, "Breads", "", true, 
            "Soft, leavened flatbread brushed with butter"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Garlic Naan", 70.00, "Breads", "", true, 
            "Soft flatbread topped with garlic and butter"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Tandoori Roti", 40.00, "Breads", "", true, 
            "Whole wheat flatbread baked in a tandoor"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Laccha Paratha", 65.00, "Breads", "", true, 
            "Layered, flaky flatbread with ghee"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Missi Roti", 55.00, "Breads", "", true, 
            "Spiced flatbread made with gram flour and wheat flour"));
            
        // Dessert items
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Gulab Jamun", 90.00, "Dessert", "", true, 
            "Deep-fried milk solids soaked in sugar syrup, served warm"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Rasgulla", 85.00, "Dessert", "", true, 
            "Soft, spongy cheese balls soaked in sugar syrup"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Kheer", 95.00, "Dessert", "", true, 
            "Rice pudding with milk, sugar, cardamom, and nuts"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Kulfi", 100.00, "Dessert", "", true, 
            "Traditional Indian ice cream flavored with pistachios and cardamom"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Jalebi", 70.00, "Dessert", "", true, 
            "Deep-fried pretzel-shaped sweets soaked in sugar syrup"));
        
        // Drinks
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Masala Chai", 50.00, "Drinks", "", true, 
            "Spiced tea with milk, cardamom, cinnamon and ginger"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Mango Lassi", 80.00, "Drinks", "", true, 
            "Yogurt-based mango drink with a touch of cardamom"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Sweet Lassi", 70.00, "Drinks", "", true, 
            "Traditional yogurt-based sweet drink"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Fresh Lime Soda", 60.00, "Drinks", "", true, 
            "Refreshing lime and soda water drink, sweet or salted"));
        indianFoodItems.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Thandai", 90.00, "Drinks", "", true, 
            "Cooling milk drink with nuts, seeds, and spices"));
            
        // Show loading
        swipeRefreshLayout.setRefreshing(true);
        
        // Save each food item to the database
        for (FoodItem item : indianFoodItems) {
            databaseHelper.saveFoodItem(item, new FoodSQLiteHelper.FirebaseCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    // Item added successfully
                    Log.d("MenuManagement", "Successfully added food item: " + item.getName());
                }

                @Override
                public void onError(Exception e) {
                    // Error adding item
                    Log.e("MenuManagement", "Error adding food item: " + e.getMessage());
                }
            });
        }
        
        // After all items are added, reload the list
        new android.os.Handler().postDelayed(() -> {
            loadFoodItems();
        }, 1000); // Wait 1 second to ensure all items are saved
    }
} 