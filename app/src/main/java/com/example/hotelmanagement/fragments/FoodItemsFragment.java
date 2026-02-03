package com.example.hotelmanagement.fragments;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.bumptech.glide.Glide;
import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.FoodAdapter;
import com.example.hotelmanagement.database.FoodSQLiteHelper;
import com.example.hotelmanagement.models.FoodItem;
import com.example.hotelmanagement.models.LocalizedMenuItem;
import com.example.hotelmanagement.utils.LanguageChangeListener;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.Timestamp;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageMetadata;
import com.google.firebase.storage.StorageReference;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class FoodItemsFragment extends Fragment implements FoodAdapter.OnFoodItemClickListener, LanguageChangeListener {
    private RecyclerView recyclerViewFoodItems;
    private FloatingActionButton fabAddFood;
    private CircularProgressIndicator progressIndicator;
    private FoodAdapter adapter;
    private FoodSQLiteHelper sqliteHelper;
    private List<FoodItem> foodItemsList;
    
    // Image handling variables
    private Uri selectedImageUri = null;
    private Uri currentPhotoUri = null;
    private ImageView imagePreview = null;
    private boolean isImageChanged = false;
    
    // Activity Result Launchers for permissions and image selection
    private ActivityResultLauncher<String> requestPermissionLauncher;
    private ActivityResultLauncher<Intent> pickImageLauncher;
    private ActivityResultLauncher<Intent> takePhotoLauncher;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Register permission launcher
        requestPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        // Permission granted, proceed with camera
                        dispatchTakePictureIntent();
                    } else {
                        Toast.makeText(requireContext(), "Camera permission is required to take photos", Toast.LENGTH_SHORT).show();
                    }
                }
        );
        
        // Register image picker launcher
        pickImageLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        Uri imageUri = result.getData().getData();
                        if (imageUri != null) {
                            selectedImageUri = imageUri;
                            isImageChanged = true;
                            
                            // Update preview if available
                            if (imagePreview != null) {
                                Glide.with(requireContext())
                                        .load(selectedImageUri)
                                        .placeholder(R.drawable.ic_food)
                                        .centerCrop()
                                        .into(imagePreview);
                            }
                        }
                    }
                }
        );
        
        // Register photo taker launcher
        takePhotoLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && currentPhotoUri != null) {
                        selectedImageUri = currentPhotoUri;
                        isImageChanged = true;
                        
                        // Update preview if available
                        if (imagePreview != null) {
                            Glide.with(requireContext())
                                    .load(selectedImageUri)
                                    .placeholder(R.drawable.ic_food)
                                    .centerCrop()
                                    .into(imagePreview);
                        }
                    }
                }
        );
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_food_items, container, false);
        
        // Initialize views
        recyclerViewFoodItems = view.findViewById(R.id.recyclerViewFoodItems);
        fabAddFood = view.findViewById(R.id.fabAddFood);
        progressIndicator = view.findViewById(R.id.progressIndicator);
        
        // Initialize SQLite helper
        sqliteHelper = new FoodSQLiteHelper(requireContext());
        
        // Initialize list
        foodItemsList = new ArrayList<>();
        
        // Setup RecyclerView
        recyclerViewFoodItems.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new FoodAdapter(requireContext(), foodItemsList, this);
        recyclerViewFoodItems.setAdapter(adapter);
        
        // Setup FAB click listener
        fabAddFood.setOnClickListener(v -> showAddFoodItemDialog());
        
        // Load food items
        loadFoodItems();
        
        return view;
    }
    
    private void loadFoodItems() {
        progressIndicator.setVisibility(View.VISIBLE);
        
        sqliteHelper.getAllFoodItems(new FoodSQLiteHelper.OnFoodItemsLoadedListener() {
            @Override
            public void onFoodItemsLoaded(List<FoodItem> items) {
                progressIndicator.setVisibility(View.GONE);
                foodItemsList.clear();
                foodItemsList.addAll(items);
                adapter.updateData(foodItemsList);
            }

            @Override
            public void onError(Exception e) {
                progressIndicator.setVisibility(View.GONE);
                Toast.makeText(requireContext(), "Error loading food items: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void showAddFoodItemDialog() {
        // Reset image variables for new dialog
        selectedImageUri = null;
        isImageChanged = false;
        
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_food_item, null);
        
        TextInputEditText editName = dialogView.findViewById(R.id.editFoodName);
        TextInputEditText editPrice = dialogView.findViewById(R.id.editFoodPrice);
        TextInputEditText editImageUrl = dialogView.findViewById(R.id.editImageUrl);
        TextInputEditText editDescription = dialogView.findViewById(R.id.editDescription);
        Spinner spinnerCategory = dialogView.findViewById(R.id.spinnerCategory);
        Switch switchAvailable = dialogView.findViewById(R.id.switchAvailable);
        
        // Image related views
        imagePreview = dialogView.findViewById(R.id.imagePreview);
        Button btnSelectImage = dialogView.findViewById(R.id.btnSelectImage);
        Button btnTakePhoto = dialogView.findViewById(R.id.btnTakePhoto);
        
        // Setup image selection buttons
        btnSelectImage.setOnClickListener(v -> openGallery());
        btnTakePhoto.setOnClickListener(v -> checkCameraPermissionAndOpenCamera());
        
        // Setup category spinner
        ArrayAdapter<CharSequence> spinnerAdapter = ArrayAdapter.createFromResource(
                requireContext(),
                R.array.food_categories,
                android.R.layout.simple_spinner_item
        );
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(spinnerAdapter);
        
        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Add New Food Item")
                .setView(dialogView)
                .setPositiveButton("Add", null) // Set click listener later to prevent auto-dismiss
                .setNegativeButton("Cancel", null)
                .create();
        
        dialog.show();
        
        // Set positive button click listener manually to validate before dismissing
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = editName.getText().toString().trim();
            String priceString = editPrice.getText().toString().trim();
            String description = editDescription.getText().toString().trim();
            String category = spinnerCategory.getSelectedItem().toString();
            boolean isAvailable = switchAvailable.isChecked();
            
            // Validate inputs
            if (name.isEmpty() || priceString.isEmpty()) {
                Toast.makeText(requireContext(), "Name and price are required", Toast.LENGTH_SHORT).show();
                return;
            }
            
            double price;
            try {
                price = Double.parseDouble(priceString);
            } catch (NumberFormatException e) {
                Toast.makeText(requireContext(), "Invalid price format", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Show progress while checking for duplicate names
            progressIndicator.setVisibility(View.VISIBLE);
            
            // Check if food item with the same name already exists
            sqliteHelper.checkFoodItemNameExists(name, new FoodSQLiteHelper.FoodNameExistsCallback() {
                @Override
                public void onResult(boolean exists) {
                    if (exists) {
                        progressIndicator.setVisibility(View.GONE);
                        Toast.makeText(requireContext(), "A food item with this name already exists", Toast.LENGTH_LONG).show();
                    } else {
                        // Create new food item
                        FoodItem newItem = new FoodItem();
                        String newItemId = UUID.randomUUID().toString();
                        newItem.setId(newItemId);
                        newItem.setName(name);
                        newItem.setPrice(price);
                        newItem.setDescription(description);
                        newItem.setCategory(category);
                        newItem.setAvailable(isAvailable);
                        
                        // If image was selected, upload it first
                        if (isImageChanged && selectedImageUri != null) {
                            uploadImageAndSaveItem(selectedImageUri, name, price, category, description, isAvailable, dialog);
                        } else {
                            // Save to SQLite without image
                            sqliteHelper.saveFoodItem(newItem, new FoodSQLiteHelper.FirebaseCallback<Void>() {
                                @Override
                                public void onSuccess(Void result) {
                                    progressIndicator.setVisibility(View.GONE);
                                    Toast.makeText(requireContext(), "Food item added successfully", Toast.LENGTH_SHORT).show();
                                    loadFoodItems(); // Reload the list
                                    dialog.dismiss();
                                }

                                @Override
                                public void onError(Exception e) {
                                    progressIndicator.setVisibility(View.GONE);
                                    Toast.makeText(requireContext(), "Error adding food item: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            });
                        }
                    }
                }

                @Override
                public void onError(Exception e) {
                    progressIndicator.setVisibility(View.GONE);
                    Toast.makeText(requireContext(), "Error checking for duplicate names: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        });
    }
    
    private void showEditFoodItemDialog(FoodItem foodItem) {
        // Reset image variables for editing
        selectedImageUri = null;
        isImageChanged = false;
        
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_food_item, null);
        
        TextView dialogTitle = dialogView.findViewById(R.id.dialogTitle);
        TextInputEditText editName = dialogView.findViewById(R.id.editFoodName);
        TextInputEditText editPrice = dialogView.findViewById(R.id.editFoodPrice);
        TextInputEditText editImageUrl = dialogView.findViewById(R.id.editImageUrl);
        TextInputEditText editDescription = dialogView.findViewById(R.id.editDescription);
        Spinner spinnerCategory = dialogView.findViewById(R.id.spinnerCategory);
        Switch switchAvailable = dialogView.findViewById(R.id.switchAvailable);
        
        // Image related views
        imagePreview = dialogView.findViewById(R.id.imagePreview);
        Button btnSelectImage = dialogView.findViewById(R.id.btnSelectImage);
        Button btnTakePhoto = dialogView.findViewById(R.id.btnTakePhoto);
        
        // Set dialog title
        dialogTitle.setText("Edit Food Item");
        
        // Set existing values
        editName.setText(foodItem.getName());
        editPrice.setText(String.valueOf(foodItem.getPrice()));
        editDescription.setText(foodItem.getDescription());
        switchAvailable.setChecked(foodItem.isAvailable());
        
        // Load existing image into preview if available
        if (!TextUtils.isEmpty(foodItem.getImageUrl())) {
            Glide.with(requireContext())
                    .load(foodItem.getImageUrl())
                    .placeholder(R.drawable.ic_food)
                    .centerCrop()
                    .into(imagePreview);
        }
        
        // Setup image selection buttons
        btnSelectImage.setOnClickListener(v -> openGallery());
        btnTakePhoto.setOnClickListener(v -> checkCameraPermissionAndOpenCamera());
        
        // Setup category spinner
        ArrayAdapter<CharSequence> spinnerAdapter = ArrayAdapter.createFromResource(
                requireContext(),
                R.array.food_categories,
                android.R.layout.simple_spinner_item
        );
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(spinnerAdapter);
        
        // Set selected category
        String[] categories = getResources().getStringArray(R.array.food_categories);
        for (int i = 0; i < categories.length; i++) {
            if (categories[i].equals(foodItem.getCategory())) {
                spinnerCategory.setSelection(i);
                break;
            }
        }
        
        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Edit Food Item")
                .setView(dialogView)
                .setPositiveButton("Update", null) // Set click listener later
                .setNegativeButton("Cancel", null)
                .create();
        
        dialog.show();
        
        // Set positive button click listener manually
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = editName.getText().toString().trim();
            String priceString = editPrice.getText().toString().trim();
            String description = editDescription.getText().toString().trim();
            String category = spinnerCategory.getSelectedItem().toString();
            boolean isAvailable = switchAvailable.isChecked();
            
            // Validate inputs
            if (name.isEmpty() || priceString.isEmpty()) {
                Toast.makeText(requireContext(), "Name and price are required", Toast.LENGTH_SHORT).show();
                return;
            }
            
            double price;
            try {
                price = Double.parseDouble(priceString);
            } catch (NumberFormatException e) {
                Toast.makeText(requireContext(), "Invalid price format", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Show progress while checking for duplicate names
            progressIndicator.setVisibility(View.VISIBLE);
            
            // Check if another food item with the same name already exists
            sqliteHelper.checkFoodItemNameExistsExcludingCurrent(name, foodItem.getId(), new FoodSQLiteHelper.FoodNameExistsCallback() {
                @Override
                public void onResult(boolean exists) {
                    if (exists) {
                        progressIndicator.setVisibility(View.GONE);
                        Toast.makeText(requireContext(), "Another food item with this name already exists", Toast.LENGTH_LONG).show();
                    } else {
                        handleFoodItemUpdate(foodItem, name, price, category, description, isAvailable, dialog);
                    }
                }

                @Override
                public void onError(Exception e) {
                    progressIndicator.setVisibility(View.GONE);
                    Toast.makeText(requireContext(), "Error checking for duplicate names: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        });
    }
    
    /**
     * Handle the food item update process after validation
     */
    private void handleFoodItemUpdate(FoodItem foodItem, String name, double price, String category, 
                                     String description, boolean isAvailable, AlertDialog dialog) {
        try {
            // Update food item basic properties
            foodItem.setName(name);
            foodItem.setPrice(price);
            foodItem.setCategory(category);
            foodItem.setDescription(description);
            foodItem.setAvailable(isAvailable);
            
            // If image was changed, upload the new image
            if (isImageChanged && selectedImageUri != null) {
                // Use the improved uploadFoodImage method with the food item ID
                progressIndicator.setVisibility(View.VISIBLE);
                sqliteHelper.uploadFoodImage(selectedImageUri, foodItem.getId(), new FoodSQLiteHelper.StringCallback() {
                    @Override
                    public void onSuccess(String imageUrl) {
                        // Set the new image URL
                        foodItem.setImageUrl(imageUrl);
                        
                        // Save to SQLite
                        sqliteHelper.updateFoodItem(foodItem, new FoodSQLiteHelper.OnFoodItemUpdatedListener() {
                            @Override
                            public void onFoodItemUpdated(FoodItem updatedItem) {
                                progressIndicator.setVisibility(View.GONE);
                                Toast.makeText(requireContext(), "Food item updated successfully", Toast.LENGTH_SHORT).show();
                                loadFoodItems(); // Reload the list
                                dialog.dismiss();
                            }
                            
                            @Override
                            public void onError(Exception e) {
                                progressIndicator.setVisibility(View.GONE);
                                Toast.makeText(requireContext(), "Error updating food item: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        // Despite the error, try to update without changing the image
                        progressIndicator.setVisibility(View.GONE);
                        Toast.makeText(requireContext(), "Error uploading image: " + e.getMessage() + "\nUpdating item without changing image.", Toast.LENGTH_SHORT).show();
                        
                        // Save to SQLite without changing image
                        sqliteHelper.updateFoodItem(foodItem, new FoodSQLiteHelper.OnFoodItemUpdatedListener() {
                            @Override
                            public void onFoodItemUpdated(FoodItem updatedItem) {
                                progressIndicator.setVisibility(View.GONE);
                                Toast.makeText(requireContext(), "Food item updated (without new image)", Toast.LENGTH_SHORT).show();
                                loadFoodItems(); // Reload the list
                                dialog.dismiss();
                            }
                            
                            @Override
                            public void onError(Exception e) {
                                progressIndicator.setVisibility(View.GONE);
                                Toast.makeText(requireContext(), "Error updating food item: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                });
            } else {
                // No image change, just update the food item
                progressIndicator.setVisibility(View.VISIBLE);
                sqliteHelper.updateFoodItem(foodItem, new FoodSQLiteHelper.OnFoodItemUpdatedListener() {
                    @Override
                    public void onFoodItemUpdated(FoodItem updatedItem) {
                        progressIndicator.setVisibility(View.GONE);
                        Toast.makeText(requireContext(), "Food item updated successfully", Toast.LENGTH_SHORT).show();
                        loadFoodItems(); // Reload the list
                        dialog.dismiss();
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        progressIndicator.setVisibility(View.GONE);
                        Toast.makeText(requireContext(), "Error updating food item: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
            }
        } catch (Exception e) {
            progressIndicator.setVisibility(View.GONE);
            Toast.makeText(requireContext(), "Error handling update: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    // Helper method to upload an image and create a new food item
    private void uploadImageAndSaveItem(Uri imageUri, String name, double price, String category, 
                                      String description, boolean isAvailable, AlertDialog dialog) {
        try {
            progressIndicator.setVisibility(View.VISIBLE);
            
            // Create a new food item
            FoodItem newItem = new FoodItem();
            String newItemId = UUID.randomUUID().toString();
            newItem.setId(newItemId);
            newItem.setName(name);
            newItem.setPrice(price);
            newItem.setDescription(description);
            newItem.setCategory(category);
            newItem.setAvailable(isAvailable);
            
            // Use the improved uploadFoodImage method with the newly generated ID
            sqliteHelper.uploadFoodImage(imageUri, newItemId, new FoodSQLiteHelper.StringCallback() {
                @Override
                public void onSuccess(String imageUrl) {
                    // Set the image URL
                    newItem.setImageUrl(imageUrl);
                    
                    // Save to SQLite
                    sqliteHelper.saveFoodItem(newItem, new FoodSQLiteHelper.FirebaseCallback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            progressIndicator.setVisibility(View.GONE);
                            Toast.makeText(requireContext(), "Food item added successfully", Toast.LENGTH_SHORT).show();
                            loadFoodItems(); // Reload the list
                            dialog.dismiss();
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            progressIndicator.setVisibility(View.GONE);
                            Toast.makeText(requireContext(), "Error adding food item: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                }
                
                @Override
                public void onError(Exception e) {
                    // Despite the error, try to save with a default image
                    Log.e("FoodItemsFragment", "Error uploading image: " + e.getMessage(), e);
                    
                    // Save to SQLite without image
                    sqliteHelper.saveFoodItem(newItem, new FoodSQLiteHelper.FirebaseCallback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            progressIndicator.setVisibility(View.GONE);
                            Toast.makeText(requireContext(), "Food item added (without image) successfully", Toast.LENGTH_SHORT).show();
                            loadFoodItems(); // Reload the list
                            dialog.dismiss();
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            progressIndicator.setVisibility(View.GONE);
                            Toast.makeText(requireContext(), "Error adding food item: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            });
        } catch (Exception e) {
            progressIndicator.setVisibility(View.GONE);
            Toast.makeText(requireContext(), "Error processing image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * Open the gallery to select an image
     */
    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        pickImageLauncher.launch(intent);
    }
    
    /**
     * Check camera permission and open camera if granted
     */
    private void checkCameraPermissionAndOpenCamera() {
        if (ContextCompat.checkSelfPermission(requireContext(), android.Manifest.permission.CAMERA) 
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissionLauncher.launch(android.Manifest.permission.CAMERA);
        } else {
            dispatchTakePictureIntent();
        }
    }
    
    /**
     * Create file for storing camera photo
     */
    private File createImageFile() throws IOException {
        // Create an image file name
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = requireContext().getExternalFilesDir(null);
        return File.createTempFile(
                imageFileName,  /* prefix */
                ".jpg",         /* suffix */
                storageDir      /* directory */
        );
    }
    
    /**
     * Launch camera intent to take photo
     */
    private void dispatchTakePictureIntent() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        // Create the File where the photo should go
        File photoFile = null;
        try {
            photoFile = createImageFile();
        } catch (IOException ex) {
            // Error occurred while creating the File
            Toast.makeText(requireContext(), "Error creating image file", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Continue only if the File was successfully created
        if (photoFile != null) {
            Uri photoURI = FileProvider.getUriForFile(requireContext(),
                    "com.example.hotelmanagement.fileprovider",
                    photoFile);
            currentPhotoUri = photoURI;
            takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI);
            takePhotoLauncher.launch(takePictureIntent);
        }
    }
    
    private void showDeleteConfirmationDialog(FoodItem foodItem) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Food Item")
                .setMessage("Are you sure you want to delete " + foodItem.getName() + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    progressIndicator.setVisibility(View.VISIBLE);
                    sqliteHelper.deleteFoodItem(foodItem.getId(), new FoodSQLiteHelper.OnFoodItemDeletedListener() {
                        @Override
                        public void onFoodItemDeleted() {
                            progressIndicator.setVisibility(View.GONE);
                            Toast.makeText(requireContext(), "Food item deleted successfully", Toast.LENGTH_SHORT).show();
                            loadFoodItems(); // Reload the list
                        }

                        @Override
                        public void onError(Exception e) {
                            progressIndicator.setVisibility(View.GONE);
                            Toast.makeText(requireContext(), "Error deleting food item: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
    
    // FoodAdapter.OnFoodItemClickListener implementation
    @Override
    public void onItemClick(FoodItem foodItem) {
        showFoodItemDetails(foodItem);
    }
    
    private void showFoodItemDetails(FoodItem foodItem) {
        if (foodItem == null) return;
        
        StringBuilder details = new StringBuilder();
        details.append("Price: $").append(foodItem.getPrice()).append("\n\n");
        
        // Use localized category and description if available
        String category, description, title;
        
        if (foodItem instanceof LocalizedMenuItem) {
            LocalizedMenuItem localizedItem = (LocalizedMenuItem) foodItem;
            category = localizedItem.getLocalizedCategory(requireContext());
            description = localizedItem.getLocalizedDescription(requireContext());
            title = localizedItem.getLocalizedName(requireContext());
        } else {
            category = foodItem.getCategory();
            description = foodItem.getDescription();
            title = foodItem.getName();
        }
        
        details.append("Category: ").append(category).append("\n\n");
        details.append("Description: ").append(description).append("\n\n");
        details.append("Available: ").append(foodItem.isAvailable() ? "Yes" : "No");
        
        // Create a custom dialog with image
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_food_details, null);
        TextView tvTitle = dialogView.findViewById(R.id.tvTitle);
        TextView tvDetails = dialogView.findViewById(R.id.tvDetails);
        ImageView imgFood = dialogView.findViewById(R.id.imgFood);
        
        tvTitle.setText(title);
        tvDetails.setText(details);
        
        // Load image if available
        if (!TextUtils.isEmpty(foodItem.getImageUrl())) {
            Glide.with(requireContext())
                    .load(foodItem.getImageUrl())
                    .placeholder(R.drawable.ic_food)
                    .into(imgFood);
        } else {
            imgFood.setImageResource(R.drawable.ic_food);
        }
        
        // Show the dialog
        new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .setPositiveButton("Close", null)
                .show();
    }

    /**
     * Refresh the food items when language changes
     */
    @Override
    public void onLanguageChanged() {
        // Reload food items to update translations
        loadFoodItems();
        
        // Update any UI elements that need localization
        if (fabAddFood != null) {
            fabAddFood.setContentDescription(getString(R.string.add_food_item));
        }
    }
} 