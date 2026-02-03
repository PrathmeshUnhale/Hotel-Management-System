package com.example.hotelmanagement;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.hotelmanagement.adapters.FoodAdapter;
import com.example.hotelmanagement.database.FoodSQLiteHelper;
import com.example.hotelmanagement.database.ImageDBHelper;
import com.example.hotelmanagement.models.FoodItem;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class FoodItemsFragment extends Fragment implements FoodAdapter.OnFoodItemClickListener {
    private static final int REQUEST_IMAGE_CAPTURE = 1001;
    private static final int REQUEST_IMAGE_PICK = 1002;
    private static final int PERMISSION_REQUEST_CAMERA = 2001;
    private static final int PERMISSION_REQUEST_STORAGE = 2002;
    
    private RecyclerView recyclerViewFoodItems;
    private FloatingActionButton fabAddFood;
    private CircularProgressIndicator progressIndicator;
    private FoodAdapter adapter;
    private FoodSQLiteHelper sqliteHelper;
    private ImageDBHelper imageDBHelper;
    private List<FoodItem> foodItemsList;
    
    // Variables for handling image capture/selection
    private ImageView currentImagePreview;
    private String currentFoodName;
    private Bitmap selectedImageBitmap;
    private String imageUrl = "";
    private int pendingAction = 0; // 1 for camera, 2 for gallery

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
        imageDBHelper = ImageDBHelper.getInstance(requireContext());
        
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
                
                // Log the number of items loaded for debugging
                Log.d("FoodItemsFragment", "Loaded " + items.size() + " food items");
                
                // If we have very few items, there might be an issue with initialization
                if (items.size() < 20) {
                    // Try to add more items
                    addMoreFoodItems();
                }
            }

            @Override
            public void onError(Exception e) {
                progressIndicator.setVisibility(View.GONE);
                Toast.makeText(requireContext(), "Error loading food items: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                Log.e("FoodItemsFragment", "Error loading food items", e);
            }
        });
    }
    
    private void addMoreFoodItems() {
        // Add more Indian food items if the list is too small
        sqliteHelper.add50IndianFoodItems(new FoodSQLiteHelper.FirebaseCallback<String>() {
            @Override
            public void onSuccess(String result) {
                Toast.makeText(requireContext(), "Added more food items to the menu", Toast.LENGTH_SHORT).show();
                loadFoodItems(); // Reload to show the new items
            }

            @Override
            public void onError(Exception e) {
                Toast.makeText(requireContext(), "Error adding more food items: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                Log.e("FoodItemsFragment", "Error adding more food items", e);
            }
        });
    }
    
    private void showAddFoodItemDialog() {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_food_item, null);
        
        TextInputEditText editName = dialogView.findViewById(R.id.editFoodName);
        TextInputEditText editPrice = dialogView.findViewById(R.id.editFoodPrice);
        TextInputEditText editImageUrl = dialogView.findViewById(R.id.editImageUrl);
        TextInputEditText editDescription = dialogView.findViewById(R.id.editDescription);
        Spinner spinnerCategory = dialogView.findViewById(R.id.spinnerCategory);
        Switch switchAvailable = dialogView.findViewById(R.id.switchAvailable);
        
        // Image selection components
        currentImagePreview = dialogView.findViewById(R.id.imagePreview);
        Button btnSelectImage = dialogView.findViewById(R.id.btnSelectImage);
        Button btnTakePhoto = dialogView.findViewById(R.id.btnTakePhoto);
        
        // Setup image selection buttons
        btnSelectImage.setOnClickListener(v -> {
            currentFoodName = editName.getText().toString().trim();
            openImagePicker();
        });
        
        btnTakePhoto.setOnClickListener(v -> {
            currentFoodName = editName.getText().toString().trim();
            openCamera();
        });
        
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
        
        // Reset variables for new dialog
        selectedImageBitmap = null;
        imageUrl = "";
        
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
                        newItem.setId(UUID.randomUUID().toString());
                        newItem.setName(name);
                        newItem.setPrice(price);
                        newItem.setDescription(description);
                        newItem.setCategory(category);
                        newItem.setAvailable(isAvailable);
                        newItem.setTimestamp(System.currentTimeMillis());
                        
                        // Save image if selected
                        if (selectedImageBitmap != null) {
                            // Generate a unique imageUrl to store in the FoodItem
                            imageUrl = "local_image_" + System.currentTimeMillis();
                            newItem.setImageUrl(imageUrl);
                            
                            // Save the image in the ImageDBHelper using the food item's ID
                            imageDBHelper.saveImage(newItem.getId(), name, selectedImageBitmap, imageUrl);
                        } else {
                            // Use the imageUrl if provided
                            newItem.setImageUrl(imageUrl);
                        }
                        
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
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_food_item, null);
        
        TextView dialogTitle = dialogView.findViewById(R.id.dialogTitle);
        TextInputEditText editName = dialogView.findViewById(R.id.editFoodName);
        TextInputEditText editPrice = dialogView.findViewById(R.id.editFoodPrice);
        TextInputEditText editImageUrl = dialogView.findViewById(R.id.editImageUrl);
        TextInputEditText editDescription = dialogView.findViewById(R.id.editDescription);
        Spinner spinnerCategory = dialogView.findViewById(R.id.spinnerCategory);
        Switch switchAvailable = dialogView.findViewById(R.id.switchAvailable);
        
        // Image selection components
        currentImagePreview = dialogView.findViewById(R.id.imagePreview);
        Button btnSelectImage = dialogView.findViewById(R.id.btnSelectImage);
        Button btnTakePhoto = dialogView.findViewById(R.id.btnTakePhoto);
        
        // Set dialog title
        dialogTitle.setText("Edit Food Item");
        
        // Set existing values
        editName.setText(foodItem.getName());
        editPrice.setText(String.valueOf(foodItem.getPrice()));
        editImageUrl.setText(foodItem.getImageUrl());
        editDescription.setText(foodItem.getDescription());
        switchAvailable.setChecked(foodItem.isAvailable());
        
        // Load existing image if available
        if (foodItem.getImageUrl() != null && !foodItem.getImageUrl().isEmpty()) {
            imageUrl = foodItem.getImageUrl();
            Bitmap existingImage = imageDBHelper.getImage(foodItem.getId());
            if (existingImage != null) {
                currentImagePreview.setImageBitmap(existingImage);
                selectedImageBitmap = existingImage;
            }
        }
        
        // Setup image selection buttons
        btnSelectImage.setOnClickListener(v -> {
            currentFoodName = foodItem.getName();
            openImagePicker();
        });
        
        btnTakePhoto.setOnClickListener(v -> {
            currentFoodName = foodItem.getName();
            openCamera();
        });
        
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
            
            // Check if the name has changed, and if so, check for duplicates
            if (!name.equals(foodItem.getName())) {
                progressIndicator.setVisibility(View.VISIBLE);
                
                sqliteHelper.checkFoodItemNameExists(name, new FoodSQLiteHelper.FoodNameExistsCallback() {
                    @Override
                    public void onResult(boolean exists) {
                        if (exists) {
                            progressIndicator.setVisibility(View.GONE);
                            Toast.makeText(requireContext(), "A food item with this name already exists", Toast.LENGTH_LONG).show();
                        } else {
                            updateFoodItem(foodItem, name, price, category, description, imageUrl, isAvailable, dialog);
                        }
                    }

                    @Override
                    public void onError(Exception e) {
                        progressIndicator.setVisibility(View.GONE);
                        Toast.makeText(requireContext(), "Error checking for duplicate names: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
            } else {
                updateFoodItem(foodItem, name, price, category, description, imageUrl, isAvailable, dialog);
            }
        });
    }
    
    private void updateFoodItem(FoodItem foodItem, String name, double price, String category, 
                               String description, String imageUrl, boolean isAvailable, AlertDialog dialog) {
        // Save the updated image if changed
        if (selectedImageBitmap != null) {
            // Generate a unique imageUrl if not already set
            if (imageUrl == null || imageUrl.isEmpty()) {
                imageUrl = "local_image_" + System.currentTimeMillis();
            }
            
            // Always save with the food item's ID to ensure consistency
            imageDBHelper.saveImage(foodItem.getId(), name, selectedImageBitmap, imageUrl);
        }
        
        // Update the food item
        FoodItem updatedItem = new FoodItem(foodItem.getId(), name, price, category, imageUrl, isAvailable, description);
        updatedItem.setTimestamp(System.currentTimeMillis());
        
        progressIndicator.setVisibility(View.VISIBLE);
        
        sqliteHelper.updateFoodItem(updatedItem, new FoodSQLiteHelper.OnFoodItemUpdatedListener() {
            @Override
            public void onFoodItemUpdated(FoodItem foodItem) {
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
    
    // Method to open the device camera after checking for permission
    private void openCamera() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) 
                != PackageManager.PERMISSION_GRANTED) {
            // Permission not granted, request it
            pendingAction = 1; // Set pending action to camera
            requestCameraPermission();
        } else {
            // Permission already granted, proceed with camera
            startCameraIntent();
        }
    }
    
    // Method to open image gallery after checking for permission
    private void openImagePicker() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // For Android 13+, check for READ_MEDIA_IMAGES
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_MEDIA_IMAGES) 
                    != PackageManager.PERMISSION_GRANTED) {
                pendingAction = 2; // Set pending action to gallery
                requestStoragePermission();
            } else {
                // Permission already granted, proceed with gallery
                startGalleryIntent();
            }
        } else {
            // For older Android versions
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_EXTERNAL_STORAGE) 
                    != PackageManager.PERMISSION_GRANTED) {
                pendingAction = 2; // Set pending action to gallery
                requestStoragePermission();
            } else {
                // Permission already granted, proceed with gallery
                startGalleryIntent();
            }
        }
    }
    
    private void requestCameraPermission() {
        ActivityCompat.requestPermissions(requireActivity(), 
                new String[]{Manifest.permission.CAMERA}, 
                PERMISSION_REQUEST_CAMERA);
    }
    
    private void requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(requireActivity(), 
                    new String[]{Manifest.permission.READ_MEDIA_IMAGES}, 
                    PERMISSION_REQUEST_STORAGE);
        } else {
            ActivityCompat.requestPermissions(requireActivity(), 
                    new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, 
                    PERMISSION_REQUEST_STORAGE);
        }
    }
    
    private void startCameraIntent() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(requireActivity().getPackageManager()) != null) {
            startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE);
        } else {
            Toast.makeText(requireContext(), "No camera app available", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void startGalleryIntent() {
        Intent pickPhotoIntent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(pickPhotoIntent, REQUEST_IMAGE_PICK);
    }
    
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        if (requestCode == PERMISSION_REQUEST_CAMERA) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Camera permission granted
                startCameraIntent();
            } else {
                // Camera permission denied
                Toast.makeText(requireContext(), "Camera permission is required to take photos", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == PERMISSION_REQUEST_STORAGE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Storage permission granted
                startGalleryIntent();
            } else {
                // Storage permission denied
                Toast.makeText(requireContext(), "Storage permission is required to select images", Toast.LENGTH_SHORT).show();
            }
        } else {
            super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        }
    }
    
    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (resultCode == requireActivity().RESULT_OK) {
            if (requestCode == REQUEST_IMAGE_CAPTURE && data != null) {
                // Handle camera image
                Bundle extras = data.getExtras();
                if (extras != null) {
                    Bitmap imageBitmap = (Bitmap) extras.get("data");
                    if (imageBitmap != null) {
                        currentImagePreview.setImageBitmap(imageBitmap);
                        selectedImageBitmap = imageBitmap;
                        imageUrl = "camera_" + System.currentTimeMillis();
                    }
                }
            } else if (requestCode == REQUEST_IMAGE_PICK && data != null) {
                // Handle gallery image
                Uri selectedImageUri = data.getData();
                if (selectedImageUri != null) {
                    try {
                        Bitmap bitmap = MediaStore.Images.Media.getBitmap(
                                requireActivity().getContentResolver(), selectedImageUri);
                        currentImagePreview.setImageBitmap(bitmap);
                        selectedImageBitmap = bitmap;
                        imageUrl = "gallery_" + System.currentTimeMillis();
                    } catch (IOException e) {
                        Toast.makeText(requireContext(), "Failed to load image", Toast.LENGTH_SHORT).show();
                    }
                }
            }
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
        // Show food item details
        showFoodItemDetails(foodItem);
    }
    
    private void showFoodItemDetails(FoodItem foodItem) {
        if (foodItem == null) return;
        
        // Create a custom dialog view that includes an image
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_food_item_details, null);
        
        ImageView imageView = dialogView.findViewById(R.id.imageFoodDetail);
        TextView tvName = dialogView.findViewById(R.id.textFoodNameDetail);
        TextView tvPrice = dialogView.findViewById(R.id.textFoodPriceDetail);
        TextView tvCategory = dialogView.findViewById(R.id.textFoodCategoryDetail);
        TextView tvDescription = dialogView.findViewById(R.id.textFoodDescriptionDetail);
        
        // Set data
        tvName.setText(foodItem.getName());
        tvPrice.setText(String.format("$%.2f", foodItem.getPrice()));
        tvCategory.setText(foodItem.getCategory());
        
        if (foodItem.getDescription() != null && !foodItem.getDescription().isEmpty()) {
            tvDescription.setText(foodItem.getDescription());
            tvDescription.setVisibility(View.VISIBLE);
        } else {
            tvDescription.setVisibility(View.GONE);
        }
        
        // Add availability information to description if needed
        String availabilityText = foodItem.isAvailable() ? "Available" : "Not Available";
        tvDescription.append("\n\nStatus: " + availabilityText);
        
        // Load image using food item ID
        Bitmap foodImage = imageDBHelper.getImage(foodItem.getId());
        if (foodImage != null) {
            imageView.setImageBitmap(foodImage);
        } else if (foodItem.getImageUrl() != null && !foodItem.getImageUrl().isEmpty() 
                && (foodItem.getImageUrl().startsWith("http://") || foodItem.getImageUrl().startsWith("https://"))) {
            // Load remote image with Glide
            Glide.with(requireContext())
                    .load(foodItem.getImageUrl())
                    .error(R.drawable.ic_food)
                    .into(imageView);
        } else {
            imageView.setImageResource(R.drawable.ic_food);
        }
        
        // Setup dialog
        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .setPositiveButton("Edit", (d, which) -> showEditFoodItemDialog(foodItem))
                .setNegativeButton("Delete", (d, which) -> showDeleteConfirmationDialog(foodItem))
                .setNeutralButton("Close", null)
                .create();
        
        dialog.show();
    }
} 