package com.example.hotelmanagement.activities;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.bumptech.glide.Glide;
import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.FoodItemsAdapter;
import com.example.hotelmanagement.database.FoodSQLiteHelper;
import com.example.hotelmanagement.database.ImageDBHelper;
import com.example.hotelmanagement.models.FoodItem;
import com.example.hotelmanagement.utils.IndianFoodMenuGenerator;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import android.util.Log;
import java.util.concurrent.atomic.AtomicInteger;
import java.io.File;
import android.os.Environment;
import java.util.Map;
import java.util.HashMap;

public class DashboardMenuActivity extends BaseActivity implements FoodItemsAdapter.OnItemClickListener, FoodItemsAdapter.OnDeleteClickListener {

    private static final String TAG = "DashboardMenuActivity";
    private RecyclerView recyclerView;
    private FoodItemsAdapter adapter;
    private List<FoodItem> foodItems;
    private FoodSQLiteHelper sqliteHelper;
    private CircularProgressIndicator progressIndicator;
    private SwipeRefreshLayout swipeRefreshLayout;
    private FloatingActionButton fabAddItem;
    private Uri selectedImageUri = null;
    private ActivityResultLauncher<Intent> imagePickerLauncher;
    private View emptyView;
    private ImageDBHelper imageDBHelper;

    // Keep track of active dialog
    private AlertDialog currentDialog;

    // Request code for storage permission
    private static final int STORAGE_PERMISSION_CODE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard_menu);
        
        Log.d(TAG, "onCreate called");

        // Set up toolbar with back button
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setTitle(R.string.menu_management);
            actionBar.setDisplayHomeAsUpEnabled(true);
        }

        // Initialize SQLite helper instead of Firebase
        sqliteHelper = new FoodSQLiteHelper(this);
        imageDBHelper = ImageDBHelper.getInstance(this);

        // Initialize views
        recyclerView = findViewById(R.id.recyclerViewFoodItems);
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout);
        fabAddItem = findViewById(R.id.fabAddItem);
        progressIndicator = findViewById(R.id.progressIndicator);
        emptyView = findViewById(R.id.emptyView);

        // Set up recycler view
        recyclerView.setLayoutManager(new GridLayoutManager(this, 2));
        foodItems = new ArrayList<>();
        adapter = new FoodItemsAdapter(this, foodItems);
        
        // Explicitly set the listeners
        adapter.setOnItemClickListener(this);
        adapter.setOnDeleteClickListener(this);
        
        recyclerView.setAdapter(adapter);
        
        Log.d(TAG, "RecyclerView setup complete");

        // Set up swipe refresh layout
        swipeRefreshLayout.setOnRefreshListener(this::loadFoodItems);
        swipeRefreshLayout.setColorSchemeResources(
                R.color.colorPrimary,
                R.color.colorAccent,
                R.color.colorPrimaryDark
        );

        // Set up image picker
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        selectedImageUri = result.getData().getData();
                        if (selectedImageUri != null) {
                            // Update the image preview in dialog
                            AlertDialog dialog = getActiveDialog();
                            if (dialog != null) {
                                ImageView imagePreview = dialog.findViewById(R.id.imageFoodPreview);
                                if (imagePreview != null) {
                                    imagePreview.setImageURI(selectedImageUri);
                                    Button selectImageButton = dialog.findViewById(R.id.buttonSelectImage);
                                    if (selectImageButton != null) {
                                        selectImageButton.setText(R.string.change_image);
                                    }
                                }
                            }
                        }
                    }
                });

        // Request permissions
        requestStoragePermission();
        
        // Set up FAB
        fabAddItem.setOnClickListener(v -> {
            Log.d(TAG, "FAB clicked, showing add dialog");
            showAddEditFoodDialog(null);
        });

        // Set up add Indian food button
        findViewById(R.id.btnAddIndianFood).setOnClickListener(v -> {
            addIndianFoodItems();
        });

        // Add a button to update all food images with unique images
        FloatingActionButton fabUpdateImages = findViewById(R.id.fabUpdateImages);
        if (fabUpdateImages != null) {
            fabUpdateImages.setOnClickListener(v -> updateAllFoodItemsWithUniqueImages());
        } else {
            Log.w(TAG, "fabUpdateImages not found in layout");
        }

        // Load initial data
        loadFoodItems();
    }

    /**
     * Request storage permissions from the user
     */
    private void requestStoragePermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE},
                    STORAGE_PERMISSION_CODE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        
        if (requestCode == STORAGE_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Log.d(TAG, "Storage permission granted");
                // Permission granted, can load food items with local images
                loadFoodItems();
            } else {
                Log.w(TAG, "Storage permission denied");
                Snackbar.make(findViewById(android.R.id.content), 
                        "Storage permission is needed to load local images.", 
                        Snackbar.LENGTH_LONG).show();
            }
        }
    }

    private void loadFoodItems() {
        Log.d(TAG, "loadFoodItems called");
        swipeRefreshLayout.setRefreshing(true);
        progressIndicator.setVisibility(View.VISIBLE);

        sqliteHelper.getAllFoodItems(new FoodSQLiteHelper.OnFoodItemsLoadedListener() {
            @Override
            public void onFoodItemsLoaded(List<FoodItem> items) {
                Log.d(TAG, "Food items loaded successfully: " + items.size() + " items");
                
                // If no items exist, populate with sample food items
                if (items == null || items.isEmpty()) {
                    addPredefinedFoodItems();
                    return;
                }
                
                // Use the adapter's updateData method
                adapter.updateData(items);
                swipeRefreshLayout.setRefreshing(false);
                progressIndicator.setVisibility(View.GONE);
                updateEmptyViewVisibility();
                
                // Log success
                if (items.isEmpty()) {
                    Toast.makeText(DashboardMenuActivity.this, "No food items found", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(DashboardMenuActivity.this, items.size() + " food items loaded", Toast.LENGTH_SHORT).show();
                }
            }
            
            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error loading food items: " + e.getMessage(), e);
                Toast.makeText(DashboardMenuActivity.this, 
                        "Error loading food items: " + e.getMessage(), 
                        Toast.LENGTH_SHORT).show();
                swipeRefreshLayout.setRefreshing(false);
                progressIndicator.setVisibility(View.GONE);
                updateEmptyViewVisibility();
            }
        });
    }

    private void updateEmptyViewVisibility() {
        if (foodItems.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            emptyView.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            emptyView.setVisibility(View.GONE);
        }
    }

    private AlertDialog getActiveDialog() {
        return currentDialog;
    }

    private void showAddEditFoodDialog(FoodItem foodItem) {
        // Reset the selected image
        selectedImageUri = null;
        
        boolean isEditMode = foodItem != null;
        String title = isEditMode ? getString(R.string.edit_food_item) : getString(R.string.add_food_item);
        
        Log.d(TAG, "showAddEditFoodDialog: " + (isEditMode ? "Edit mode" : "Add mode"));
        
        // Inflate the dialog layout
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_edit_food, null);
        
        // Get dialog views
        ImageView imagePreview = dialogView.findViewById(R.id.imageFoodPreview);
        Button selectImageButton = dialogView.findViewById(R.id.buttonSelectImage);
        TextInputEditText editName = dialogView.findViewById(R.id.editFoodName);
        TextInputEditText editPrice = dialogView.findViewById(R.id.editFoodPrice);
        TextInputEditText editDescription = dialogView.findViewById(R.id.editFoodDescription);
        AutoCompleteTextView dropdownCategory = dialogView.findViewById(R.id.dropdownCategory);
        SwitchMaterial switchAvailable = dialogView.findViewById(R.id.switchAvailable);
        
        // Setup category dropdown
        String[] categories = getResources().getStringArray(R.array.food_categories);
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this, 
                android.R.layout.simple_dropdown_item_1line, categories);
        dropdownCategory.setAdapter(categoryAdapter);
        
        // If in edit mode, populate fields with existing data
        if (isEditMode) {
            Log.d(TAG, "Populating edit dialog for: " + foodItem.getName());
            editName.setText(foodItem.getName());
            editPrice.setText(String.valueOf(foodItem.getPrice()));
            editDescription.setText(foodItem.getDescription());
            dropdownCategory.setText(foodItem.getCategory(), false);
            switchAvailable.setChecked(foodItem.isAvailable());
            
            // Load existing image
            if (foodItem.getImageUrl() != null && !foodItem.getImageUrl().isEmpty()) {
                Glide.with(this)
                        .load(foodItem.getImageUrl())
                        .placeholder(R.drawable.ic_food)
                        .error(R.drawable.ic_food)
                        .centerCrop()
                        .into(imagePreview);
                selectImageButton.setText(R.string.change_image);
            }
        } else {
            // Set default category
            dropdownCategory.setText(categories[0], false);
        }
        
        // Setup image selection
        selectImageButton.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            imagePickerLauncher.launch(intent);
        });
        
        // Build the dialog
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setView(dialogView)
                .setPositiveButton(R.string.save, null) // Set null here, we'll set it later
                .setNegativeButton(R.string.cancel, (dialogInterface, i) -> {
                    dialogInterface.dismiss();
                    currentDialog = null;
                })
                .create();
        
        // Set as current dialog
        currentDialog = dialog;
        
        // Show the dialog
        dialog.show();
        
        // Set positive button action this way to prevent auto-dismiss on error
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            // Get values from dialog
            String name = editName.getText() != null ? editName.getText().toString().trim() : "";
            String priceStr = editPrice.getText() != null ? editPrice.getText().toString().trim() : "";
            String description = editDescription.getText() != null ? editDescription.getText().toString().trim() : "";
            String category = dropdownCategory.getText() != null ? dropdownCategory.getText().toString() : categories[0];
            boolean available = switchAvailable.isChecked();
            
            // Validate inputs
            if (name.isEmpty() || priceStr.isEmpty() || category.isEmpty()) {
                Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show();
                return;
            }
            
            double price;
            try {
                price = Double.parseDouble(priceStr);
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Invalid price format", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Show progress indicator
            progressIndicator.setVisibility(View.VISIBLE);
            
            // First check if a food item with the same name already exists
            if (isEditMode) {
                // If the name hasn't changed, continue with image upload/update
                if (name.equals(foodItem.getName())) {
                    handleImageUploadAndUpdate(selectedImageUri, isEditMode, foodItem, name, price, category, description, available, dialog);
                } else {
                    // Check if another food item has the same name
                    sqliteHelper.checkFoodItemNameExistsExcludingCurrent(name, foodItem.getId(), new FoodSQLiteHelper.FoodNameExistsCallback() {
                        @Override
                        public void onResult(boolean exists) {
                            if (exists) {
                                progressIndicator.setVisibility(View.GONE);
                                Toast.makeText(DashboardMenuActivity.this, "Another food item with this name already exists", Toast.LENGTH_LONG).show();
                            } else {
                                handleImageUploadAndUpdate(selectedImageUri, isEditMode, foodItem, name, price, category, description, available, dialog);
                            }
                        }

                        @Override
                        public void onError(Exception e) {
                            progressIndicator.setVisibility(View.GONE);
                            Toast.makeText(DashboardMenuActivity.this, "Error checking for duplicate names: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            } else {
                // For new items, check if the name already exists
                sqliteHelper.checkFoodItemNameExists(name, new FoodSQLiteHelper.FoodNameExistsCallback() {
                    @Override
                    public void onResult(boolean exists) {
                        if (exists) {
                            progressIndicator.setVisibility(View.GONE);
                            Toast.makeText(DashboardMenuActivity.this, "A food item with this name already exists", Toast.LENGTH_LONG).show();
                        } else {
                            handleImageUploadAndUpdate(selectedImageUri, isEditMode, foodItem, name, price, category, description, available, dialog);
                        }
                    }

                    @Override
                    public void onError(Exception e) {
                        progressIndicator.setVisibility(View.GONE);
                        Toast.makeText(DashboardMenuActivity.this, "Error checking for duplicate names: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }
    
    private void handleImageUploadAndUpdate(Uri selectedImageUri, boolean isEditMode, FoodItem foodItem, 
                                          String name, double price, String category, String description, 
                                          boolean available, AlertDialog dialog) {
        // Handle image upload if needed
        if (selectedImageUri != null) {
            // Use the food item ID for image naming if in edit mode, otherwise pass null
            String foodItemId = isEditMode ? foodItem.getId() : null;
            
            sqliteHelper.uploadFoodImage(selectedImageUri, foodItemId, new FoodSQLiteHelper.StringCallback() {
                @Override
                public void onSuccess(String imageUrl) {
                    if (isEditMode) {
                        updateFoodItem(foodItem, name, price, category, description, imageUrl, available, dialog);
                    } else {
                        createFoodItem(name, price, category, description, imageUrl, available, dialog);
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    progressIndicator.setVisibility(View.GONE);
                    currentDialog = null;
                    Toast.makeText(DashboardMenuActivity.this, "Failed to upload image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            // Use existing image URL if in edit mode
            String imageUrl = isEditMode ? foodItem.getImageUrl() : "";
            if (isEditMode) {
                updateFoodItem(foodItem, name, price, category, description, imageUrl, available, dialog);
            } else {
                createFoodItem(name, price, category, description, imageUrl, available, dialog);
            }
        }
    }
    
    private void createFoodItem(String name, double price, String category, String description, 
                               String imageUrl, boolean available, AlertDialog dialog) {
        Log.d(TAG, "Creating food item: " + name);
        // Create new FoodItem object with generated ID
        String id = UUID.randomUUID().toString();
        FoodItem newItem = new FoodItem(id, name, price, category, imageUrl, available, description);
        
        // First ensure the food item has a proper image
        if (imageUrl == null || imageUrl.isEmpty()) {
            progressIndicator.setVisibility(View.VISIBLE);
            sqliteHelper.ensureFoodItemHasImage(newItem, new FoodSQLiteHelper.StringCallback() {
                @Override
                public void onSuccess(String newImageUrl) {
                    // Update the food item with the found image
                    newItem.setImageUrl(newImageUrl);
                    
                    // Now save to SQLite
                    saveFoodItemToSQLite(newItem, dialog);
                }
                
                @Override
                public void onError(Exception e) {
                    // Just continue with the original image URL
                    saveFoodItemToSQLite(newItem, dialog);
                }
            });
        } else {
            // Already has an image URL, just save it
            saveFoodItemToSQLite(newItem, dialog);
        }
    }
    
    // Helper method to save food item to SQLite
    private void saveFoodItemToSQLite(FoodItem newItem, AlertDialog dialog) {
        // Save to SQLite
        progressIndicator.setVisibility(View.GONE);
        Toast.makeText(DashboardMenuActivity.this, "Food item added successfully", Toast.LENGTH_SHORT).show();
        dialog.dismiss();
        currentDialog = null;
        loadFoodItems(); // Refresh the list
    }
    
    private void updateFoodItem(FoodItem foodItem, String name, double price, String category, 
                               String description, String imageUrl, boolean available, AlertDialog dialog) {
        Log.d(TAG, "Updating food item: " + foodItem.getName() + " to " + name);
        // Update existing FoodItem object
        foodItem.setName(name);
        foodItem.setPrice(price);
        foodItem.setCategory(category);
        foodItem.setDescription(description);
        foodItem.setImageUrl(imageUrl);
        foodItem.setAvailable(available);
        
        // Save to SQLite
        sqliteHelper.saveFoodItem(foodItem, new FoodSQLiteHelper.FirebaseCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                progressIndicator.setVisibility(View.GONE);
                Toast.makeText(DashboardMenuActivity.this, "Food item updated successfully", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
                currentDialog = null;
                loadFoodItems(); // Refresh the list
            }
            
            @Override
            public void onError(Exception e) {
                progressIndicator.setVisibility(View.GONE);
                Toast.makeText(DashboardMenuActivity.this, "Error updating food item: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    @Override
    public void onItemClick(FoodItem item) {
        Log.d(TAG, "onItemClick called for: " + item.getName() + " (ID: " + item.getId() + ")");
        Toast.makeText(this, "Editing " + item.getName(), Toast.LENGTH_SHORT).show();
        showAddEditFoodDialog(item);
    }
    
    @Override
    public void onDeleteClick(FoodItem item) {
        Log.d(TAG, "onDeleteClick called for: " + item.getName() + " (ID: " + item.getId() + ")");
        Toast.makeText(this, "Deleting " + item.getName(), Toast.LENGTH_SHORT).show();
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete Food Item")
                .setMessage("Are you sure you want to delete " + item.getName() + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    Log.d(TAG, "Delete confirmed for: " + item.getName());
                    progressIndicator.setVisibility(View.VISIBLE);
                    sqliteHelper.deleteFoodItem(item.getId(), new FoodSQLiteHelper.FirebaseCallback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            Log.d(TAG, "Delete successful for: " + item.getName());
                            progressIndicator.setVisibility(View.GONE);
                            Toast.makeText(DashboardMenuActivity.this, "Food item deleted successfully", Toast.LENGTH_SHORT).show();
                            loadFoodItems(); // Refresh the list
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            Log.e(TAG, "Delete failed for: " + item.getName() + " - " + e.getMessage(), e);
                            progressIndicator.setVisibility(View.GONE);
                            Toast.makeText(DashboardMenuActivity.this, "Failed to delete food item: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Cancel", (dialog, which) -> {
                    Log.d(TAG, "Delete cancelled for: " + item.getName());
                })
                .show();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /**
     * Adds 20 predefined food items with images from local storage
     */
    private void addPredefinedFoodItems() {
        Log.d(TAG, "Adding predefined food items");
        Toast.makeText(this, "Adding sample food items...", Toast.LENGTH_SHORT).show();
        
        // Get the category strings from resources to ensure consistency
        String[] categories = getResources().getStringArray(R.array.food_categories);
        String breakfast = categories[0]; // Breakfast
        String starter = categories[1];   // Starter
        String mainCourse = categories[2]; // Main Course
        String dessert = categories[3];    // Dessert
        String drinks = categories[4];     // Drinks
        String snacks = categories[5];     // Snacks
        
        // Define the local image paths
        String baseLocalPath = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).getPath() + "/food/";
        Map<String, String> imageItems = new HashMap<>();
        
        // Main Courses
        imageItems.put("Margherita Pizza", baseLocalPath + "pizza.jpg");
        imageItems.put("Cheeseburger", baseLocalPath + "burger.jpg");
        imageItems.put("Spaghetti Carbonara", baseLocalPath + "pasta.jpg");
        imageItems.put("Ribeye Steak", baseLocalPath + "steak.jpg");
        imageItems.put("Salmon Sushi Roll", baseLocalPath + "sushi.jpg");
        imageItems.put("Chicken Biryani", baseLocalPath + "biryani.jpg");
        imageItems.put("Vegetable Curry", baseLocalPath + "curry.jpg");
        imageItems.put("Grilled Chicken", baseLocalPath + "grilled_chicken.jpg");
        
        // Appetizers
        imageItems.put("Caesar Salad", baseLocalPath + "salad.jpg");
        imageItems.put("Tomato Soup", baseLocalPath + "soup.jpg");
        imageItems.put("Buffalo Wings", baseLocalPath + "wings.jpg");
        imageItems.put("Garlic Bread", baseLocalPath + "garlic_bread.jpg");
        
        // Desserts
        imageItems.put("Vanilla Ice Cream", baseLocalPath + "icecream.jpg");
        imageItems.put("Chocolate Cake", baseLocalPath + "cake.jpg");
        imageItems.put("Tiramisu", baseLocalPath + "tiramisu.jpg");
        imageItems.put("Apple Pie", baseLocalPath + "apple_pie.jpg");
        
        // Beverages
        imageItems.put("Cappuccino", baseLocalPath + "coffee.jpg");
        imageItems.put("Fresh Orange Juice", baseLocalPath + "orange_juice.jpg");
        imageItems.put("Mango Smoothie", baseLocalPath + "mango_smoothie.jpg");
        imageItems.put("Bottled Water", baseLocalPath + "water.jpg");
        
        // Breakfast
        imageItems.put("Pancakes", baseLocalPath + "pancakes.jpg");
        imageItems.put("Eggs Benedict", baseLocalPath + "eggs_benedict.jpg");
        imageItems.put("Avocado Toast", baseLocalPath + "avocado_toast.jpg");
        imageItems.put("Continental Breakfast", baseLocalPath + "continental_breakfast.jpg");
        
        // Snacks
        imageItems.put("French Fries", baseLocalPath + "french_fries.jpg");
        imageItems.put("Chicken Nuggets", baseLocalPath + "chicken_nuggets.jpg");
        imageItems.put("Mozzarella Sticks", baseLocalPath + "mozzarella_sticks.jpg");
        imageItems.put("Potato Chips", baseLocalPath + "potato_chips.jpg");
        
        // Prepare food items without images first
        List<FoodItem> predefinedItems = new ArrayList<>();
        
        // MAIN COURSES
        // 1. Pizza
        FoodItem pizza = new FoodItem(
                UUID.randomUUID().toString(),
                "Margherita Pizza",
                12.99,
                mainCourse,
                "", // Will update with image URL later
                true,
                "Classic pizza with tomato sauce, mozzarella, and fresh basil"
        );
        predefinedItems.add(pizza);
        
        // 2. Burger
        FoodItem burger = new FoodItem(
                UUID.randomUUID().toString(),
                "Cheeseburger",
                9.99,
                mainCourse,
                "", // Will update with image URL later
                true,
                "Juicy beef patty with cheese, lettuce, tomato, and special sauce"
        );
        predefinedItems.add(burger);
        
        // 3. Pasta
        FoodItem pasta = new FoodItem(
                UUID.randomUUID().toString(),
                "Spaghetti Carbonara",
                14.50,
                mainCourse,
                "", // Will update with image URL later
                true,
                "Spaghetti with creamy sauce, pancetta, egg, and parmesan cheese"
        );
        predefinedItems.add(pasta);
        
        // 4. Steak
        FoodItem steak = new FoodItem(
                UUID.randomUUID().toString(),
                "Ribeye Steak",
                24.99,
                mainCourse,
                "", // Will update with image URL later
                true,
                "Premium ribeye steak grilled to perfection with herb butter"
        );
        predefinedItems.add(steak);
        
        // 5. Sushi
        FoodItem sushi = new FoodItem(
                UUID.randomUUID().toString(),
                "Salmon Sushi Roll",
                16.99,
                mainCourse,
                "", // Will update with image URL later
                true,
                "Fresh salmon sushi roll with avocado and cucumber"
        );
        predefinedItems.add(sushi);
        
        // 6. Biryani
        FoodItem biryani = new FoodItem(
                UUID.randomUUID().toString(),
                "Chicken Biryani",
                15.99,
                mainCourse,
                "", // Will update with image URL later
                true,
                "Fragrant basmati rice cooked with spiced chicken, herbs and caramelized onions"
        );
        predefinedItems.add(biryani);
        
        // 7. Curry
        FoodItem curry = new FoodItem(
                UUID.randomUUID().toString(),
                "Vegetable Curry",
                13.99,
                mainCourse,
                "", // Will update with image URL later
                true,
                "Mixed vegetables in a rich, aromatic curry sauce with steamed rice"
        );
        predefinedItems.add(curry);
        
        // 8. Grilled Chicken
        FoodItem grilledChicken = new FoodItem(
                UUID.randomUUID().toString(),
                "Grilled Chicken",
                16.50,
                mainCourse,
                "", // Will update with image URL later
                true,
                "Marinated grilled chicken breast with roasted vegetables and herb sauce"
        );
        predefinedItems.add(grilledChicken);
        
        // APPETIZERS
        // 9. Salad
        FoodItem salad = new FoodItem(
                UUID.randomUUID().toString(),
                "Caesar Salad",
                8.99,
                starter,
                "", // Will update with image URL later
                true,
                "Fresh romaine lettuce with Caesar dressing, croutons, and parmesan"
        );
        predefinedItems.add(salad);
        
        // 10. Soup
        FoodItem soup = new FoodItem(
                UUID.randomUUID().toString(),
                "Tomato Soup",
                6.99,
                starter,
                "", // Will update with image URL later
                true,
                "Creamy tomato soup with basil and croutons"
        );
        predefinedItems.add(soup);
        
        // 11. Wings
        FoodItem wings = new FoodItem(
                UUID.randomUUID().toString(),
                "Buffalo Wings",
                10.99,
                starter,
                "", // Will update with image URL later
                true,
                "Spicy buffalo wings served with blue cheese dip and celery sticks"
        );
        predefinedItems.add(wings);
        
        // 12. Garlic Bread
        FoodItem garlicBread = new FoodItem(
                UUID.randomUUID().toString(),
                "Garlic Bread",
                5.99,
                starter,
                "", // Will update with image URL later
                true,
                "Crispy garlic bread with melted mozzarella cheese"
        );
        predefinedItems.add(garlicBread);
        
        // DESSERTS
        // 13. Ice Cream
        FoodItem iceCream = new FoodItem(
                UUID.randomUUID().toString(),
                "Vanilla Ice Cream",
                5.50,
                dessert,
                "", // Will update with image URL later
                true,
                "Creamy vanilla ice cream with chocolate sauce"
        );
        predefinedItems.add(iceCream);
        
        // 14. Cake
        FoodItem cake = new FoodItem(
                UUID.randomUUID().toString(),
                "Chocolate Cake",
                7.99,
                dessert,
                "", // Will update with image URL later
                true,
                "Rich chocolate cake with ganache frosting"
        );
        predefinedItems.add(cake);
        
        // 15. Tiramisu
        FoodItem tiramisu = new FoodItem(
                UUID.randomUUID().toString(),
                "Tiramisu",
                8.50,
                dessert,
                "", // Will update with image URL later
                true,
                "Classic Italian dessert with layers of coffee-soaked ladyfingers and mascarpone cream"
        );
        predefinedItems.add(tiramisu);
        
        // 16. Apple Pie
        FoodItem applePie = new FoodItem(
                UUID.randomUUID().toString(),
                "Apple Pie",
                6.99,
                dessert,
                "", // Will update with image URL later
                true,
                "Warm apple pie with cinnamon, served with vanilla ice cream"
        );
        predefinedItems.add(applePie);
        
        // BEVERAGES
        // 17. Coffee
        FoodItem coffee = new FoodItem(
                UUID.randomUUID().toString(),
                "Cappuccino",
                4.50,
                drinks,
                "", // Will update with image URL later
                true,
                "Espresso with steamed milk and foam"
        );
        predefinedItems.add(coffee);
        
        // 18. Orange Juice
        FoodItem orangeJuice = new FoodItem(
                UUID.randomUUID().toString(),
                "Fresh Orange Juice",
                3.99,
                drinks,
                "", // Will update with image URL later
                true,
                "Freshly squeezed orange juice"
        );
        predefinedItems.add(orangeJuice);
        
        // 19. Mango Smoothie
        FoodItem mangoSmoothie = new FoodItem(
                UUID.randomUUID().toString(),
                "Mango Smoothie",
                5.50,
                drinks,
                "", // Will update with image URL later
                true,
                "Refreshing mango smoothie with yogurt and honey"
        );
        predefinedItems.add(mangoSmoothie);
        
        // 20. Water
        FoodItem water = new FoodItem(
                UUID.randomUUID().toString(),
                "Bottled Water",
                1.99,
                drinks,
                "", // Will update with image URL later
                true,
                "Chilled mineral water"
        );
        predefinedItems.add(water);
        
        // Also add some Breakfast items
        // 21. Pancakes
        FoodItem pancakes = new FoodItem(
                UUID.randomUUID().toString(),
                "Pancakes",
                7.99,
                breakfast,
                "", // Will update with image URL later
                true,
                "Fluffy pancakes with maple syrup and fresh berries"
        );
        predefinedItems.add(pancakes);
        
        // 22. Eggs Benedict
        FoodItem eggsBenedict = new FoodItem(
                UUID.randomUUID().toString(),
                "Eggs Benedict",
                9.99,
                breakfast,
                "", // Will update with image URL later
                true,
                "English muffin topped with poached eggs, ham, and hollandaise sauce"
        );
        predefinedItems.add(eggsBenedict);
        
        // 23. Avocado Toast
        FoodItem avocadoToast = new FoodItem(
                UUID.randomUUID().toString(),
                "Avocado Toast",
                8.50,
                breakfast,
                "", // Will update with image URL later
                true,
                "Toasted sourdough bread topped with mashed avocado, poached egg, and chili flakes"
        );
        predefinedItems.add(avocadoToast);
        
        // 24. Continental Breakfast
        FoodItem continentalBreakfast = new FoodItem(
                UUID.randomUUID().toString(),
                "Continental Breakfast",
                12.99,
                breakfast,
                "", // Will update with image URL later
                true,
                "Assortment of pastries, fresh fruit, yogurt, and coffee"
        );
        predefinedItems.add(continentalBreakfast);
        
        // Add Snacks items
        // 25. French Fries
        FoodItem frenchFries = new FoodItem(
                UUID.randomUUID().toString(),
                "French Fries",
                3.99,
                snacks,
                "", // Will update with image URL later
                true,
                "Crispy golden fries served with ketchup"
        );
        predefinedItems.add(frenchFries);
        
        // 26. Chicken Nuggets
        FoodItem chickenNuggets = new FoodItem(
                UUID.randomUUID().toString(),
                "Chicken Nuggets",
                6.99,
                snacks,
                "", // Will update with image URL later
                true,
                "Crispy chicken nuggets served with dipping sauce"
        );
        predefinedItems.add(chickenNuggets);
        
        // 27. Mozzarella Sticks
        FoodItem mozzarellaSticks = new FoodItem(
                UUID.randomUUID().toString(),
                "Mozzarella Sticks",
                5.99,
                snacks,
                "", // Will update with image URL later
                true,
                "Breaded and fried mozzarella sticks served with marinara sauce"
        );
        predefinedItems.add(mozzarellaSticks);
        
        // 28. Potato Chips
        FoodItem potatoChips = new FoodItem(
                UUID.randomUUID().toString(),
                "Potato Chips",
                2.99,
                snacks,
                "", // Will update with image URL later
                true,
                "Crispy potato chips with choice of seasoning"
        );
        predefinedItems.add(potatoChips);
        
        // First check if we have storage permission
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED) {
            uploadImagesAndSaveFoodItems(predefinedItems, imageItems);
        } else {
            // Use default URLs instead
            Log.w(TAG, "Storage permission not granted, using default image URLs");
            
            // Map of default image URLs to use when local files aren't accessible
            Map<String, String> defaultImageUrls = getDefaultImageUrls();
            
            // Update each food item with its default image URL and save
            for (FoodItem item : predefinedItems) {
                item.setImageUrl(defaultImageUrls.get(item.getName()));
            }
            
            // Save all items with default images
            saveAllFoodItems(predefinedItems);
        }
    }
    
    /**
     * Returns a map of default image URLs for food items
     */
    private Map<String, String> getDefaultImageUrls() {
        Map<String, String> defaultImageUrls = new HashMap<>();
        
        // Main Courses
        defaultImageUrls.put("Margherita Pizza", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Fpizza.jpg?alt=media");
        defaultImageUrls.put("Cheeseburger", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Fburger.jpg?alt=media");
        defaultImageUrls.put("Spaghetti Carbonara", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Fpasta.jpg?alt=media");
        defaultImageUrls.put("Ribeye Steak", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Fsteak.jpg?alt=media");
        defaultImageUrls.put("Salmon Sushi Roll", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Fsushi.jpg?alt=media");
        defaultImageUrls.put("Chicken Biryani", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Fbiryani.jpg?alt=media");
        defaultImageUrls.put("Vegetable Curry", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Fcurry.jpg?alt=media");
        defaultImageUrls.put("Grilled Chicken", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Fgrilled_chicken.jpg?alt=media");
        
        // Appetizers
        defaultImageUrls.put("Caesar Salad", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Fsalad.jpg?alt=media");
        defaultImageUrls.put("Tomato Soup", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Fsoup.jpg?alt=media");
        defaultImageUrls.put("Buffalo Wings", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Fwings.jpg?alt=media");
        defaultImageUrls.put("Garlic Bread", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Fgarlic_bread.jpg?alt=media");
        
        // Desserts
        defaultImageUrls.put("Vanilla Ice Cream", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Ficecream.jpg?alt=media");
        defaultImageUrls.put("Chocolate Cake", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Fcake.jpg?alt=media");
        defaultImageUrls.put("Tiramisu", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Ftiramisu.jpg?alt=media");
        defaultImageUrls.put("Apple Pie", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Fapple_pie.jpg?alt=media");
        
        // Beverages
        defaultImageUrls.put("Cappuccino", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Fcoffee.jpg?alt=media");
        defaultImageUrls.put("Fresh Orange Juice", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Forange_juice.jpg?alt=media");
        defaultImageUrls.put("Mango Smoothie", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Fmango_smoothie.jpg?alt=media");
        defaultImageUrls.put("Bottled Water", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Fwater.jpg?alt=media");
        
        // Breakfast items
        defaultImageUrls.put("Pancakes", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Fpancakes.jpg?alt=media");
        defaultImageUrls.put("Eggs Benedict", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Feggs_benedict.jpg?alt=media");
        defaultImageUrls.put("Avocado Toast", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Favocado_toast.jpg?alt=media");
        defaultImageUrls.put("Continental Breakfast", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Fcontinental_breakfast.jpg?alt=media");
        
        // Snacks
        defaultImageUrls.put("French Fries", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Ffrench_fries.jpg?alt=media");
        defaultImageUrls.put("Chicken Nuggets", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Fchicken_nuggets.jpg?alt=media");
        defaultImageUrls.put("Mozzarella Sticks", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Fmozzarella_sticks.jpg?alt=media");
        defaultImageUrls.put("Potato Chips", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-f0d9b.appspot.com/o/food_images%2Fpotato_chips.jpg?alt=media");
        
        return defaultImageUrls;
    }

    /**
     * Save all food items to SQLite
     */
    private void saveAllFoodItems(List<FoodItem> items) {
        final AtomicInteger itemsProcessed = new AtomicInteger(0);
        
        for (FoodItem item : items) {
            sqliteHelper.saveFoodItem(item, new FoodSQLiteHelper.FirebaseCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    int count = itemsProcessed.incrementAndGet();
                    Log.d(TAG, "Added predefined item: " + item.getName() + " (" + count + "/" + items.size() + ")");
                    
                    if (count == items.size()) {
                        Log.d(TAG, "All predefined items added successfully");
                        Toast.makeText(DashboardMenuActivity.this, 
                                "Added " + items.size() + " sample food items", 
                                Toast.LENGTH_SHORT).show();
                        loadFoodItems();
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    Log.e(TAG, "Error adding predefined item: " + item.getName(), e);
                    int count = itemsProcessed.incrementAndGet();
                    if (count == items.size()) {
                        loadFoodItems();
                    }
                }
            });
        }
    }

    /**
     * Uploads images to Firebase Storage and then saves food items with the image URLs
     */
    private void uploadImagesAndSaveFoodItems(List<FoodItem> items, Map<String, String> imageItems) {
        Log.d(TAG, "Starting image upload process");
        
        // Get default URLs as fallback
        Map<String, String> defaultImageUrls = getDefaultImageUrls();
        
        // Process each food item and try to upload its image
        final AtomicInteger itemsProcessed = new AtomicInteger(0);
        
        for (FoodItem item : items) {
            String localImagePath = imageItems.get(item.getName());
            
            if (localImagePath != null) {
                try {
                    // Try to load the local image
                    File imageFile = new File(localImagePath);
                    
                    if (imageFile.exists()) {
                        Log.d(TAG, "Found local image for " + item.getName() + ": " + localImagePath);
                        
                        // Upload the image to Firebase Storage using the food item's ID
                        Uri imageUri = Uri.fromFile(imageFile);
                        sqliteHelper.uploadFoodImage(imageUri, item.getId(), new FoodSQLiteHelper.StringCallback() {
                            @Override
                            public void onSuccess(String imageUrl) {
                                Log.d(TAG, "Image uploaded successfully for " + item.getName() + ": " + imageUrl);
                                
                                // Update the food item with the uploaded image URL
                                item.setImageUrl(imageUrl);
                                saveFoodItem(item, items, itemsProcessed);
                            }
                            
                            @Override
                            public void onError(Exception e) {
                                Log.e(TAG, "Error uploading image for " + item.getName() + ": " + e.getMessage());
                                
                                // Use default URL instead
                                item.setImageUrl(defaultImageUrls.get(item.getName()));
                                saveFoodItem(item, items, itemsProcessed);
                            }
                        });
                    } else {
                        // Local file doesn't exist, use default URL
                        Log.w(TAG, "Local image file not found for " + item.getName() + ": " + localImagePath);
                        item.setImageUrl(defaultImageUrls.get(item.getName()));
                        saveFoodItem(item, items, itemsProcessed);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error processing image for " + item.getName() + ": " + e.getMessage(), e);
                    item.setImageUrl(defaultImageUrls.get(item.getName()));
                    saveFoodItem(item, items, itemsProcessed);
                }
            } else {
                // No image path specified
                Log.w(TAG, "No image path for " + item.getName());
                item.setImageUrl(defaultImageUrls.get(item.getName()));
                saveFoodItem(item, items, itemsProcessed);
            }
        }
    }
    
    /**
     * Saves a food item to SQLite and tracks progress
     */
    private void saveFoodItem(FoodItem item, List<FoodItem> allItems, AtomicInteger counter) {
        sqliteHelper.saveFoodItem(item, new FoodSQLiteHelper.FirebaseCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                counter.incrementAndGet();
                if (counter.get() >= allItems.size()) {
                    progressIndicator.setVisibility(View.GONE);
                    Toast.makeText(DashboardMenuActivity.this, "All food items saved successfully", Toast.LENGTH_SHORT).show();
                    loadFoodItems(); // Refresh the list
                }
            }
            
            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error saving food item: " + e.getMessage(), e);
                counter.incrementAndGet();
                if (counter.get() >= allItems.size()) {
                    progressIndicator.setVisibility(View.GONE);
                    Toast.makeText(DashboardMenuActivity.this, "Some food items could not be saved", Toast.LENGTH_SHORT).show();
                    loadFoodItems(); // Refresh the list anyway
                }
            }
        });
    }

    /**
     * Updates all food items with unique images by using the IndianFoodMenuGenerator
     */
    private void updateAllFoodItemsWithUniqueImages() {
        Log.d(TAG, "Updating all food items with unique images");
        progressIndicator.setVisibility(View.VISIBLE);
        
        // Show toast to inform user
        Toast.makeText(this, "Updating food images. This may take a moment...", Toast.LENGTH_SHORT).show();
        
        // Use our generator to update all food items with unique images
        IndianFoodMenuGenerator.updateFoodItemImages(new FoodSQLiteHelper.FirebaseCallback<String>() {
            @Override
            public void onSuccess(String result) {
                runOnUiThread(() -> {
                    progressIndicator.setVisibility(View.GONE);
                    Toast.makeText(DashboardMenuActivity.this, result, Toast.LENGTH_SHORT).show();
                    
                    // Reload the food items to show the updated images
                    loadFoodItems();
                });
            }
            
            @Override
            public void onError(Exception e) {
                runOnUiThread(() -> {
                    progressIndicator.setVisibility(View.GONE);
                    Toast.makeText(DashboardMenuActivity.this, 
                        "Error updating food images: " + e.getMessage(), 
                        Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    /**
     * Adds Indian food items to the database
     */
    private void addIndianFoodItems() {
        Log.d(TAG, "Adding Indian food items");
        progressIndicator.setVisibility(View.VISIBLE);
        
        // Call the method to add 50 Indian food items
        IndianFoodMenuGenerator.generateIndianFoodItems(new FoodSQLiteHelper.FirebaseCallback<String>() {
            @Override
            public void onSuccess(String result) {
                progressIndicator.setVisibility(View.GONE);
                Toast.makeText(DashboardMenuActivity.this, result, Toast.LENGTH_SHORT).show();
                
                // Reload the food items
                loadFoodItems();
            }
            
            @Override
            public void onError(Exception e) {
                progressIndicator.setVisibility(View.GONE);
                Toast.makeText(DashboardMenuActivity.this, 
                    "Error adding Indian food items: " + e.getMessage(), 
                    Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        
        // Load food items when activity resumes
        loadFoodItems();
        
        // Update all food images to ensure they have proper URLs
        // Use the new method for unique images 
        // updateAllFoodImages(); // Old method - removed
    }
} 