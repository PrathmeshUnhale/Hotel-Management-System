package com.example.hotelmanagement.firebase;

import android.content.Context;
import android.net.Uri;
import android.util.Log;
import androidx.annotation.NonNull;

import com.example.hotelmanagement.models.FoodItem;
import com.example.hotelmanagement.models.FoodOrderModel;
import com.example.hotelmanagement.models.LocalizedMenuItem;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.StorageMetadata;
import com.google.firebase.storage.UploadTask;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.Map;
import java.util.HashMap;

public class FoodFirebaseHelper {

    private static final String TAG = "FoodFirebaseHelper";
    private final FirebaseDatabase database;
    private static final String FOOD_ITEMS_PATH = "food_items";
    private FirebaseStorage firebaseStorage;
    private Context context; // Added Context field
    
    // Map to store category listeners for cleanup
    private final Map<String, ValueEventListener> categoryListeners = new HashMap<>();

    // Default constructor - kept for backward compatibility
    public FoodFirebaseHelper() {
        this.database = FirebaseDatabase.getInstance();
        this.firebaseStorage = FirebaseStorage.getInstance();
        
        // Ensure storage is initialized with proper settings
        initializeFirebaseStorage();
    }
    
    // Constructor with Context parameter
    public FoodFirebaseHelper(Context context) {
        this.context = context;
        this.database = FirebaseDatabase.getInstance();
        this.firebaseStorage = FirebaseStorage.getInstance();
        
        // Ensure storage is initialized with proper settings
        initializeFirebaseStorage();
    }

    /**
     * Initialize Firebase Storage with proper settings
     * This helps ensure storage references are valid
     */
    private void initializeFirebaseStorage() {
        try {
            // Ensure the storage exists and is accessible
            StorageReference rootRef = firebaseStorage.getReference();
            
            // Create required directories if they don't exist
            StorageReference foodImagesRef = rootRef.child("food_images");
            StorageReference imagesRef = rootRef.child("images");
            
            // Log initialization
            Log.d(TAG, "Firebase Storage initialized successfully");
            Log.d(TAG, "Food images path: " + foodImagesRef.getPath());
            Log.d(TAG, "General images path: " + imagesRef.getPath());
        } catch (Exception e) {
            Log.e(TAG, "Error initializing Firebase Storage: " + e.getMessage(), e);
        }
    }

    /**
     * Get all food items from Firebase Realtime Database
     * @param callback Callback to handle the result
     */
    public void getAllFoodItems(FoodItemsCallback callback) {
        Log.d(TAG, "Getting all food items from Firebase Realtime Database");
        DatabaseReference foodItemsRef = database.getReference(FOOD_ITEMS_PATH);
        
        foodItemsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<FoodItem> foodItems = new ArrayList<>();
                
                // If the collection is empty, add sample data
                if (!snapshot.exists() || !snapshot.hasChildren()) {
                    Log.d(TAG, "Food items collection is empty. Adding sample data...");
                    addSampleFoodItems(callback);
                    return;
                }
                
                // Parse snapshots to FoodItem objects
                for (DataSnapshot childSnapshot : snapshot.getChildren()) {
                    try {
                        FoodItem foodItem = childSnapshot.getValue(FoodItem.class);
                        if (foodItem != null) {
                            // Ensure ID is set
                            if (foodItem.getId() == null || foodItem.getId().isEmpty()) {
                                foodItem.setId(childSnapshot.getKey());
                            }
                            foodItems.add(foodItem);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing food item: " + e.getMessage(), e);
                    }
                }
                
                callback.onSuccess(foodItems);
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error getting all food items: " + error.getMessage(), error.toException());
                callback.onError(error.toException());
            }
        });
    }

    /**
     * Get food items by category
     * @param category Category to filter by
     * @param callback Callback to handle the result
     */
    public void getFoodItemsByCategory(String category, FoodItemsCallback callback) {
        Log.d(TAG, "Querying Firebase Realtime Database for food items with category: " + category);
        
        DatabaseReference foodItemsRef = database.getReference(FOOD_ITEMS_PATH);
        
        foodItemsRef.orderByChild("category").equalTo(category).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<FoodItem> foodItems = new ArrayList<>();
                
                for (DataSnapshot childSnapshot : snapshot.getChildren()) {
                    try {
                        FoodItem foodItem = childSnapshot.getValue(FoodItem.class);
                        if (foodItem != null) {
                            // Ensure ID is set
                            if (foodItem.getId() == null || foodItem.getId().isEmpty()) {
                                foodItem.setId(childSnapshot.getKey());
                            }
                            Log.d(TAG, "Found item: " + foodItem.getName() + " with category: " + foodItem.getCategory());
                            foodItems.add(foodItem);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing food item: " + e.getMessage(), e);
                    }
                }
                
                callback.onSuccess(foodItems);
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error querying for category " + category + ": " + error.getMessage(), error.toException());
                callback.onError(error.toException());
            }
        });
    }

    /**
     * Get a single food item by id
     * @param id Food item id
     * @param callback Callback to handle the result
     */
    public void getFoodItem(String id, FoodItemCallback callback) {
        DatabaseReference foodItemRef = database.getReference(FOOD_ITEMS_PATH).child(id);
        
        foodItemRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    try {
                        FoodItem foodItem = snapshot.getValue(FoodItem.class);
                        if (foodItem != null) {
                            // Ensure ID is set
                            if (foodItem.getId() == null || foodItem.getId().isEmpty()) {
                                foodItem.setId(snapshot.getKey());
                            }
                            callback.onSuccess(foodItem);
                        } else {
                            callback.onError(new Exception("Food item could not be converted"));
                        }
                    } catch (Exception e) {
                        callback.onError(e);
                    }
                } else {
                    callback.onError(new Exception("Food item not found"));
                }
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.toException());
            }
        });
    }

    /**
     * Check if a food item with the given name exists
     * @param name Food item name to check
     * @param callback Callback to handle the result
     */
    public void checkFoodItemNameExists(String name, FoodNameExistsCallback callback) {
        DatabaseReference foodItemsRef = database.getReference(FOOD_ITEMS_PATH);
        
        foodItemsRef.orderByChild("name").equalTo(name).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                boolean exists = snapshot.exists() && snapshot.getChildrenCount() > 0;
                callback.onResult(exists);
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.toException());
            }
        });
    }

    /**
     * Save a food item to Firebase Realtime Database
     * @param foodItem The food item to save
     * @param callback Callback to handle the result
     */
    public void saveFoodItem(FoodItem foodItem, FirebaseCallback<Void> callback) {
        try {
            String documentId = foodItem.getId();
            if (documentId == null || documentId.isEmpty()) {
                documentId = UUID.randomUUID().toString();
                foodItem.setId(documentId);
            }
            
            // First check if item already exists to avoid duplicates
            final String finalDocumentId = documentId;
            
            checkFoodItemNameExists(foodItem.getName(), new FoodNameExistsCallback() {
                @Override
                public void onResult(boolean exists) {
                    if (exists) {
                        // If item with same name exists, check if we're updating or it's a duplicate
                        DatabaseReference foodItemsRef = database.getReference(FOOD_ITEMS_PATH);
                        
                        foodItemsRef.orderByChild("name").equalTo(foodItem.getName())
                            .addListenerForSingleValueEvent(new ValueEventListener() {
                                @Override
                                public void onDataChange(@NonNull DataSnapshot snapshot) {
                                    if (snapshot.exists()) {
                                        for (DataSnapshot childSnapshot : snapshot.getChildren()) {
                                            FoodItem existingItem = childSnapshot.getValue(FoodItem.class);
                                            
                                            // If we're updating the same item, proceed
                                            if (existingItem != null && existingItem.getId().equals(finalDocumentId)) {
                                                DatabaseReference itemRef = database.getReference(FOOD_ITEMS_PATH).child(finalDocumentId);
                                                itemRef.setValue(foodItem)
                                                    .addOnSuccessListener(aVoid -> callback.onSuccess(null))
                                                    .addOnFailureListener(callback::onError);
                                                return;
                                            }
                                        }
                                        
                                        // If we get here, it's a duplicate name
                                        callback.onError(new Exception("A food item with the name '" + foodItem.getName() + "' already exists"));
                                    } else {
                                        // No items with the same name, save it
                                        DatabaseReference itemRef = database.getReference(FOOD_ITEMS_PATH).child(finalDocumentId);
                                        itemRef.setValue(foodItem)
                                            .addOnSuccessListener(aVoid -> callback.onSuccess(null))
                                            .addOnFailureListener(callback::onError);
                                    }
                                }
                                
                                @Override
                                public void onCancelled(@NonNull DatabaseError error) {
                                    callback.onError(error.toException());
                                }
                            });
                    } else {
                        // No item with same name, save it
                        DatabaseReference itemRef = database.getReference(FOOD_ITEMS_PATH).child(finalDocumentId);
                        itemRef.setValue(foodItem)
                            .addOnSuccessListener(aVoid -> callback.onSuccess(null))
                            .addOnFailureListener(callback::onError);
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    // Error checking if food item exists, proceed with saving anyway
                    Log.w(TAG, "Error checking for duplicate food item: " + e.getMessage());
                    DatabaseReference itemRef = database.getReference(FOOD_ITEMS_PATH).child(finalDocumentId);
                    itemRef.setValue(foodItem)
                        .addOnSuccessListener(aVoid -> callback.onSuccess(null))
                        .addOnFailureListener(callback::onError);
                }
            });
        } catch (Exception e) {
            callback.onError(e);
        }
    }

    /**
     * Update an existing food item
     * @param foodItem The food item to update
     * @param listener Listener to handle the result
     */
    public void updateFoodItem(FoodItem foodItem, OnFoodItemUpdatedListener listener) {
        saveFoodItem(foodItem, new FirebaseCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                listener.onFoodItemUpdated(foodItem);
            }

            @Override
            public void onError(Exception e) {
                listener.onError(e);
            }
        });
    }

    /**
     * Delete a food item from Firebase
     * @param id Food item id to delete
     * @param callback Callback to handle the result
     */
    public void deleteFoodItem(String id, FirebaseCallback<Void> callback) {
        DatabaseReference itemRef = database.getReference(FOOD_ITEMS_PATH).child(id);
        
        itemRef.removeValue()
            .addOnSuccessListener(aVoid -> callback.onSuccess(null))
            .addOnFailureListener(callback::onError);
    }

    /**
     * Add a listener for food items in a specific category
     * @param category Category to listen for
     * @param listener Listener to handle updates
     */
    public void addCategoryItemsListener(String category, OnFoodItemsLoadedListener listener) {
        // Remove any existing listener for this category
        removeCategoryItemsListener(category);
        
        DatabaseReference foodItemsRef = database.getReference(FOOD_ITEMS_PATH);
        
        // Create and store a new listener
        ValueEventListener valueListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<FoodItem> foodItems = new ArrayList<>();
                
                for (DataSnapshot childSnapshot : snapshot.getChildren()) {
                    try {
                        FoodItem foodItem = childSnapshot.getValue(FoodItem.class);
                        
                        if (foodItem != null && foodItem.getCategory() != null && 
                            foodItem.getCategory().equalsIgnoreCase(category)) {
                            // Ensure ID is set
                            if (foodItem.getId() == null || foodItem.getId().isEmpty()) {
                                foodItem.setId(childSnapshot.getKey());
                            }
                            foodItems.add(foodItem);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing food item: " + e.getMessage(), e);
                    }
                }
                
                listener.onFoodItemsLoaded(foodItems);
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                listener.onError(error.toException());
            }
        };
        
        // Add the listener to the database reference
        foodItemsRef.addValueEventListener(valueListener);
        
        // Store the listener for later cleanup
        categoryListeners.put(category, valueListener);
    }
    
    /**
     * Remove a category listener when no longer needed
     * @param category Category to stop listening for
     */
    public void removeCategoryItemsListener(String category) {
        ValueEventListener listener = categoryListeners.get(category);
        if (listener != null) {
            database.getReference(FOOD_ITEMS_PATH).removeEventListener(listener);
            categoryListeners.remove(category);
            Log.d(TAG, "Removed listener for category: " + category);
        }
    }

    /**
     * Upload an image to Firebase Storage
     * @param uri Image Uri
     * @param itemId Food item id to associate the image with
     * @param callback Callback to handle the result
     */
    public void uploadFoodImage(Uri uri, String itemId, StringCallback callback) {
        if (uri == null) {
            callback.onError(new IllegalArgumentException("Image URI cannot be null"));
            return;
        }
        
        try {
            StorageReference storageRef = firebaseStorage.getReference();
            StorageReference imagesRef = storageRef.child("food_images");
            StorageReference fileRef = imagesRef.child(itemId + ".jpg");
            
            // Set metadata for the image
            StorageMetadata metadata = new StorageMetadata.Builder()
                    .setContentType("image/jpeg")
                    .build();
            
            // Upload the file
            UploadTask uploadTask = fileRef.putFile(uri, metadata);
            
            // Register observers to listen for when the upload is done or if it fails
            uploadTask.addOnFailureListener(exception -> {
                Log.e(TAG, "Error uploading food image: " + exception.getMessage());
                callback.onError(exception);
            }).addOnSuccessListener(taskSnapshot -> {
                // Get the download URL
                fileRef.getDownloadUrl().addOnSuccessListener(downloadUri -> {
                    Log.d(TAG, "Food image uploaded. Download URL: " + downloadUri.toString());
                    callback.onSuccess(downloadUri.toString());
                }).addOnFailureListener(exception -> {
                    Log.e(TAG, "Error getting download URL: " + exception.getMessage());
                    callback.onError(exception);
                });
            });
        } catch (Exception e) {
            Log.e(TAG, "Error in uploadFoodImage: " + e.getMessage());
            callback.onError(e);
        }
    }

    /**
     * Add sample food items if the database is empty
     */
    private void addSampleFoodItems(FoodItemsCallback callback) {
        try {
            List<FoodItem> sampleItems = getSampleFoodItems();
            
            // Keep track of how many items we have added
            final int[] itemsAdded = {0};
            final int totalItems = sampleItems.size();
            
            for (FoodItem item : sampleItems) {
                saveFoodItem(item, new FirebaseCallback<Void>() {
                    @Override
                    public void onSuccess(Void result) {
                        itemsAdded[0]++;
                        
                        // When all items are added, fetch all items and return
                        if (itemsAdded[0] >= totalItems) {
                            getAllFoodItems(callback);
                        }
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        Log.e(TAG, "Error adding sample food item: " + e.getMessage(), e);
                        itemsAdded[0]++;
                        
                        // Even if there's an error, continue to add other items
                        if (itemsAdded[0] >= totalItems) {
                            getAllFoodItems(callback);
                        }
                    }
                });
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in addSampleFoodItems: " + e.getMessage(), e);
            callback.onError(e);
        }
    }
    
    /**
     * Get a list of sample food items
     */
    private List<FoodItem> getSampleFoodItems() {
        List<FoodItem> items = new ArrayList<>();
        
        items.add(new LocalizedMenuItem("b1", "Continental Breakfast", 12.99, "Breakfast", "", true, "A hearty start to your day with eggs, toast, bacon, and fresh fruit."));
        items.add(new LocalizedMenuItem("b2", "Pancake Stack", 8.99, "Breakfast", "", true, "Fluffy pancakes served with maple syrup and butter."));
        items.add(new LocalizedMenuItem("b3", "Avocado Toast", 10.99, "Breakfast", "", true, "Toasted artisan bread topped with avocado, poached eggs, and microgreens."));
        
        items.add(new LocalizedMenuItem("s1", "Caesar Salad", 9.99, "Starter", "", true, "Crisp romaine lettuce, croutons, parmesan cheese with Caesar dressing."));
        items.add(new LocalizedMenuItem("s2", "Garlic Bread", 5.99, "Starter", "", true, "Toasted bread with garlic butter and herbs."));
        items.add(new LocalizedMenuItem("s3", "Bruschetta", 7.99, "Starter", "", true, "Toasted bread topped with tomatoes, garlic, and fresh basil."));
        
        items.add(new LocalizedMenuItem("m1", "Grilled Salmon", 24.99, "Main Course", "", true, "Fresh salmon fillet grilled to perfection, served with seasonal vegetables."));
        items.add(new LocalizedMenuItem("m2", "Chicken Alfredo Pasta", 18.99, "Main Course", "", true, "Creamy Alfredo sauce with grilled chicken over fettuccine pasta."));
        items.add(new LocalizedMenuItem("m3", "Vegetable Stir Fry", 15.99, "Main Course", "", true, "Assorted fresh vegetables stir-fried in a savory sauce, served with rice."));
        
        items.add(new LocalizedMenuItem("d1", "Chocolate Cake", 7.99, "Dessert", "", true, "Rich chocolate cake with a molten center, served with vanilla ice cream."));
        items.add(new LocalizedMenuItem("d2", "Cheesecake", 8.99, "Dessert", "", true, "Creamy cheesecake with a graham cracker crust, topped with berry compote."));
        items.add(new LocalizedMenuItem("d3", "Fruit Parfait", 6.99, "Dessert", "", true, "Layers of yogurt, granola, and fresh seasonal fruits."));
        
        return items;
    }

    /**
     * Clean up all resources and remove all listeners
     * Call this method when the helper is no longer needed to prevent memory leaks
     */
    public void cleanup() {
        // Remove all category listeners
        for (Map.Entry<String, ValueEventListener> entry : new HashMap<>(categoryListeners).entrySet()) {
            String category = entry.getKey();
            ValueEventListener listener = entry.getValue();
            
            if (listener != null) {
                database.getReference(FOOD_ITEMS_PATH).removeEventListener(listener);
                Log.d(TAG, "Cleaned up listener for category: " + category);
            }
        }
        
        // Clear the map
        categoryListeners.clear();
        
        Log.d(TAG, "All FoodFirebaseHelper resources cleaned up");
    }

    // Interfaces for callbacks remain the same

    // Callback interfaces
    public interface FirebaseCallback<T> {
        void onSuccess(T result);
        void onError(Exception e);
    }
    
    public interface FoodItemsCallback {
        void onSuccess(List<FoodItem> foodItems);
        void onError(Exception e);
    }
    
    public interface FoodItemCallback {
        void onSuccess(FoodItem foodItem);
        void onError(Exception e);
    }
    
    public interface StringCallback {
        void onSuccess(String result);
        void onError(Exception e);
    }
    
    public interface OnFoodItemsLoadedListener {
        void onFoodItemsLoaded(List<FoodItem> foodItems);
        void onError(Exception e);
    }
    
    public interface OnFoodItemUpdatedListener {
        void onFoodItemUpdated(FoodItem foodItem);
        void onError(Exception e);
    }
    
    public interface FoodNameExistsCallback {
        void onResult(boolean exists);
        void onError(Exception e);
    }

    /**
     * Get all food items with their associated images
     * @param listener Listener to handle the result
     */
    public void getAllFoodItemsWithImages(OnFoodItemsLoadedListener listener) {
        Log.d(TAG, "Getting all food items with images from Firebase");
        
        // First get all food items
        getAllFoodItems(new FoodItemsCallback() {
            @Override
            public void onSuccess(List<FoodItem> foodItems) {
                if (foodItems == null || foodItems.isEmpty()) {
                    listener.onFoodItemsLoaded(new ArrayList<>());
                    return;
                }
                
                // Now we have all food items, but some might not have image URLs
                // We'll process them to ensure they all have proper image URLs
                final int[] processedCount = {0};
                final int totalItems = foodItems.size();
                final List<FoodItem> processedItems = new ArrayList<>(foodItems);
                
                // If there are no items, just return
                if (totalItems == 0) {
                    listener.onFoodItemsLoaded(processedItems);
                    return;
                }
                
                // For each food item, ensure it has an image URL
                for (int i = 0; i < totalItems; i++) {
                    final int index = i;
                    FoodItem item = foodItems.get(i);
                    
                    // If the item already has an image URL, just increment the counter
                    if (item.getImageUrl() != null && !item.getImageUrl().isEmpty()) {
                        processedCount[0]++;
                        
                        // If all items are processed, return the result
                        if (processedCount[0] >= totalItems) {
                            listener.onFoodItemsLoaded(processedItems);
                        }
                        continue;
                    }
                    
                    // If the item doesn't have an image URL, try to get a default one based on category
                    String defaultImageUrl = getDefaultImageUrlForCategory(item.getCategory());
                    item.setImageUrl(defaultImageUrl);
                    processedItems.set(index, item);
                    
                    processedCount[0]++;
                    
                    // If all items are processed, return the result
                    if (processedCount[0] >= totalItems) {
                        listener.onFoodItemsLoaded(processedItems);
                    }
                }
            }
            
            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error getting food items with images: " + e.getMessage(), e);
                listener.onError(e);
            }
        });
    }
    
    /**
     * Get a default image URL for a specific category
     */
    private String getDefaultImageUrlForCategory(String category) {
        if (category == null) {
            return "https://via.placeholder.com/150?text=Food+Item";
        }
        
        String lowerCategory = category.toLowerCase();
        
        if (lowerCategory.contains("breakfast")) {
            return "https://via.placeholder.com/150?text=Breakfast";
        } else if (lowerCategory.contains("starter") || lowerCategory.contains("appetizer")) {
            return "https://via.placeholder.com/150?text=Starter";
        } else if (lowerCategory.contains("main") || lowerCategory.contains("course")) {
            return "https://via.placeholder.com/150?text=Main+Course";
        } else if (lowerCategory.contains("bread")) {
            return "https://via.placeholder.com/150?text=Bread";
        } else if (lowerCategory.contains("dessert") || lowerCategory.contains("sweet")) {
            return "https://via.placeholder.com/150?text=Dessert";
        } else if (lowerCategory.contains("drink") || lowerCategory.contains("beverage")) {
            return "https://via.placeholder.com/150?text=Drink";
        } else if (lowerCategory.contains("snack") || lowerCategory.contains("side")) {
            return "https://via.placeholder.com/150?text=Snack";
        } else {
            return "https://via.placeholder.com/150?text=" + category.replace(" ", "+");
        }
    }

    /**
     * Ensures that default food items exist in the database.
     * If no food items are found, sample items will be added.
     */
    public void ensureDefaultFoodItemsExist() {
        Log.d(TAG, "Ensuring default food items exist in database");
        
        DatabaseReference foodItemsRef = database.getReference(FOOD_ITEMS_PATH);
        
        foodItemsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                // If the collection is empty, add sample data
                if (!snapshot.exists() || !snapshot.hasChildren()) {
                    Log.d(TAG, "Food items collection is empty. Adding sample data...");
                    
                    // Add sample food items
                    List<FoodItem> sampleItems = getSampleFoodItems();
                    
                    // Keep track of how many items we have added
                    final int[] itemsAdded = {0};
                    final int totalItems = sampleItems.size();
                    
                    for (FoodItem item : sampleItems) {
                        saveFoodItem(item, new FirebaseCallback<Void>() {
                            @Override
                            public void onSuccess(Void result) {
                                itemsAdded[0]++;
                                
                                if (itemsAdded[0] == totalItems) {
                                    Log.d(TAG, "Successfully added " + totalItems + " default food items");
                                }
                            }
                            
                            @Override
                            public void onError(Exception e) {
                                Log.e(TAG, "Error adding sample food item: " + e.getMessage(), e);
                                itemsAdded[0]++;
                                
                                if (itemsAdded[0] == totalItems) {
                                    Log.d(TAG, "Finished adding default food items with some errors");
                                }
                            }
                        });
                    }
                } else {
                    Log.d(TAG, "Food items already exist in database, no need to add defaults");
                }
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error checking for food items: " + error.getMessage(), error.toException());
            }
        });
    }

    /**
     * Add 50 Indian food items to the database
     */
    public void add50IndianFoodItems(FirebaseCallback<String> callback) {
        Log.d(TAG, "Adding 50 Indian food items to Firebase");
        
        // First check if there are already Indian food items in the database
        DatabaseReference foodItemsRef = database.getReference(FOOD_ITEMS_PATH);
        
        foodItemsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                // Check for existing Indian food items to avoid duplicates
                Set<String> existingFoodNames = new HashSet<>();
                if (snapshot.exists()) {
                    for (DataSnapshot childSnapshot : snapshot.getChildren()) {
                        try {
                            FoodItem foodItem = childSnapshot.getValue(FoodItem.class);
                            if (foodItem != null && foodItem.getName() != null) {
                                existingFoodNames.add(foodItem.getName().toLowerCase());
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error reading existing food item: " + e.getMessage(), e);
                        }
                    }
                }
                
                // Get the Indian food items from a utility class
                List<FoodItem> indianFoodItems = getIndianFoodItems();
                
                // Keep track of how many items we have added
                final int[] itemsAdded = {0};
                final int totalItems = indianFoodItems.size();
                
                // Add each food item if it doesn't already exist
                for (FoodItem item : indianFoodItems) {
                    // Skip adding if an item with the same name already exists
                    if (item.getName() != null && existingFoodNames.contains(item.getName().toLowerCase())) {
                        itemsAdded[0]++;
                        
                        // When all items are processed, call the success callback
                        if (itemsAdded[0] >= totalItems) {
                            callback.onSuccess("Successfully added Indian food items (skipped duplicates)");
                        }
                        continue;
                    }
                    
                    saveFoodItem(item, new FirebaseCallback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            itemsAdded[0]++;
                            
                            // When all items are added, call the success callback
                            if (itemsAdded[0] >= totalItems) {
                                callback.onSuccess("Successfully added " + totalItems + " Indian food items");
                            }
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            // Continue trying to add other items even if one fails
                            itemsAdded[0]++;
                            
                            // Still call success when all items have been processed
                            if (itemsAdded[0] >= totalItems) {
                                callback.onSuccess("Added some Indian food items (with some errors)");
                            }
                        }
                    });
                }
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // If we can't check existing items, proceed with caution
                Log.e(TAG, "Error checking existing items: " + error.getMessage(), error.toException());
                callback.onError(error.toException());
            }
        });
    }
    
    /**
     * Get a list of Indian food items
     */
    private List<FoodItem> getIndianFoodItems() {
        List<FoodItem> items = new ArrayList<>();
        
        // Add Indian breakfast items
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Masala Dosa", 120.00, "Breakfast", "", true, 
            "Crispy rice and lentil crepe filled with spiced potato masala, served with coconut chutney and sambar"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Idli Sambar", 80.00, "Breakfast", "", true, 
            "Soft steamed rice cakes served with lentil soup and coconut chutney"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Aloo Paratha", 90.00, "Breakfast", "", true, 
            "Whole wheat flatbread stuffed with spiced potato filling, served with yogurt and pickle"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Poha", 70.00, "Breakfast", "", true, 
            "Flattened rice cooked with onions, peas, and spices, garnished with fresh coriander and lemon"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Chole Bhature", 150.00, "Breakfast", "", true, 
            "Deep-fried bread served with spicy chickpea curry, pickled onions, and yogurt"));
            
        // Add Indian starter items    
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Paneer Tikka", 220.00, "Starter", "", true, 
            "Cubes of cottage cheese marinated in yogurt and spices, grilled in tandoor"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Samosa", 50.00, "Starter", "", true, 
            "Triangular pastry filled with spiced potatoes and peas, served with mint and tamarind chutney"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Onion Bhaji", 100.00, "Starter", "", true, 
            "Crispy onion fritters made with gram flour and spices"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Paani Puri", 80.00, "Starter", "", true, 
            "Hollow crispy puri filled with spiced water, tamarind chutney, and potato"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Dahi Puri", 90.00, "Starter", "", true, 
            "Crispy puris topped with potatoes, yogurt, tamarind chutney, and sev"));
            
        // Add Indian main course items
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Butter Chicken", 280.00, "Main Course", "", true, 
            "Tandoori chicken cooked in rich tomato, butter, and cream sauce"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Palak Paneer", 240.00, "Main Course", "", true, 
            "Cottage cheese cubes in a creamy spinach gravy"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Chicken Biryani", 260.00, "Main Course", "", true, 
            "Fragrant rice layered with spiced chicken and cooked on dum, served with raita"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Dal Makhani", 200.00, "Main Course", "", true, 
            "Black lentils and kidney beans slow-cooked with butter and cream"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Chana Masala", 180.00, "Main Course", "", true, 
            "Chickpeas cooked in a spicy tomato-based gravy"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Malai Kofta", 250.00, "Main Course", "", true, 
            "Deep-fried paneer balls in a rich and creamy tomato gravy"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Rogan Josh", 290.00, "Main Course", "", true, 
            "Aromatic Kashmiri lamb curry cooked with a blend of spices"));
            
        // Add Indian bread items
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Butter Naan", 40.00, "Breads", "", true, 
            "Soft leavened flatbread brushed with butter"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Garlic Naan", 50.00, "Breads", "", true, 
            "Soft flatbread topped with garlic and butter"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Tandoori Roti", 25.00, "Breads", "", true, 
            "Whole wheat flatbread baked in tandoor"));
            
        // Add Indian dessert items
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Gulab Jamun", 120.00, "Dessert", "", true, 
            "Deep-fried milk solids soaked in sugar syrup, flavored with cardamom and rose water"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Rasmalai", 140.00, "Dessert", "", true, 
            "Soft cottage cheese dumplings soaked in sweetened, thickened milk"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Kulfi", 90.00, "Dessert", "", true, 
            "Traditional Indian ice cream flavored with cardamom, saffron, and pistachios"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Jalebi", 100.00, "Dessert", "", true, 
            "Deep-fried batter soaked in sugar syrup, served hot"));
            
        // Add a few Indian drinks
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Masala Chai", 30.00, "Drinks", "", true, 
            "Spiced tea made with milk, cardamom, cinnamon, and other spices"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Lassi", 60.00, "Drinks", "", true, 
            "Yogurt-based drink that can be sweet or savory, flavored with fruits or spices"));
        items.add(new LocalizedMenuItem(UUID.randomUUID().toString(), "Mango Shake", 70.00, "Drinks", "", true, 
            "Fresh mango blended with milk and sugar"));
            
        return items;
    }

    /**
     * Add food items for categories that don't have any items yet
     * @param existingCategories Set of categories that already have items
     */
    public void addMissingCategoryItems(Set<String> existingCategories) {
        Log.d(TAG, "Adding items for missing categories. Existing categories: " + existingCategories);
        
        // Define the standard categories
        Set<String> standardCategories = new HashSet<>();
        standardCategories.add("Breakfast");
        standardCategories.add("Starter");
        standardCategories.add("Main Course");
        standardCategories.add("Dessert");
        standardCategories.add("Drinks");
        standardCategories.add("Breads");
        
        // Find missing categories
        Set<String> missingCategories = new HashSet<>(standardCategories);
        missingCategories.removeAll(existingCategories);
        
        if (missingCategories.isEmpty()) {
            Log.d(TAG, "No missing categories found");
            return;
        }
        
        Log.d(TAG, "Found missing categories: " + missingCategories);
        
        // Get the sample food items
        List<FoodItem> sampleItems = getSampleFoodItems();
        
        // For each missing category, add some items
        for (String category : missingCategories) {
            // Filter sample items by category
            List<FoodItem> categoryItems = new ArrayList<>();
            for (FoodItem item : sampleItems) {
                if (item.getCategory() != null && item.getCategory().equalsIgnoreCase(category)) {
                    categoryItems.add(item);
                }
            }
            
            // If we found items for this category, add them
            if (!categoryItems.isEmpty()) {
                Log.d(TAG, "Adding " + categoryItems.size() + " items for category: " + category);
                
                // Add each item to Firebase
                for (FoodItem item : categoryItems) {
                    saveFoodItem(item, new FirebaseCallback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            Log.d(TAG, "Successfully added item: " + item.getName() + " to category: " + category);
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            Log.e(TAG, "Error adding item: " + item.getName() + " to category: " + category + ": " + e.getMessage(), e);
                        }
                    });
                }
            } else {
                Log.d(TAG, "No sample items found for category: " + category);
            }
        }
    }

    /**
     * Update the image URL for a food item
     * @param itemId The ID of the food item to update
     * @param imageUrl The new image URL to set
     * @param callback Callback to handle the result
     */
    public void updateFoodItemImage(String itemId, String imageUrl, FirebaseCallback<Void> callback) {
        Log.d(TAG, "Updating image URL for food item: " + itemId);
        
        if (itemId == null || itemId.isEmpty()) {
            callback.onError(new IllegalArgumentException("Food item ID cannot be null or empty"));
            return;
        }
        
        // Get a reference to the food item
        DatabaseReference foodItemRef = database.getReference(FOOD_ITEMS_PATH).child(itemId);
        
        // Check if the item exists
        foodItemRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    callback.onError(new Exception("Food item with ID " + itemId + " not found"));
                    return;
                }
                
                try {
                    // Get the current food item
                    FoodItem foodItem = snapshot.getValue(FoodItem.class);
                    if (foodItem == null) {
                        callback.onError(new Exception("Could not parse food item data"));
                        return;
                    }
                    
                    // Update the image URL
                    foodItem.setImageUrl(imageUrl);
                    
                    // Save the updated food item
                    foodItemRef.setValue(foodItem)
                        .addOnSuccessListener(aVoid -> {
                            Log.d(TAG, "Successfully updated image URL for food item: " + itemId);
                            callback.onSuccess(null);
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "Error updating image URL for food item: " + itemId, e);
                            callback.onError(e);
                        });
                } catch (Exception e) {
                    Log.e(TAG, "Error processing food item data", e);
                    callback.onError(e);
                }
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Database error when checking for food item: " + itemId, error.toException());
                callback.onError(error.toException());
            }
        });
    }
} 

