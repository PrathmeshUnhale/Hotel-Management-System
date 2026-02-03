package com.example.hotelmanagement.utils;

import android.content.Context;
import android.util.Log;

import com.example.hotelmanagement.database.FoodSQLiteHelper;
import com.example.hotelmanagement.models.FoodItem;
import com.example.hotelmanagement.models.LocalizedMenuItem;

import java.util.UUID;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.Map;

/**
 * Utility class to generate predefined Indian food items for the menu
 */
public class IndianFoodMenuGenerator {

    /**
     * Adds 30 predefined Indian food items to the database
     * @param callback Callback to handle result
     */
    public static void generateIndianFoodItems(FoodSQLiteHelper.FirebaseCallback<String> callback) {
        // Get application context
        Context appContext = com.example.hotelmanagement.HotelApplication.getAppContext();
        if (appContext == null) {
            callback.onError(new Exception("Application context is null"));
            return;
        }
        
        // Create SQLite helper
        FoodSQLiteHelper sqliteHelper = new FoodSQLiteHelper(appContext);
        
        // Array of 30 Indian food items with different categories
        FoodItem[] foodItems = {
            // Breakfast Items
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Masala Dosa",
                120.00,
                "Breakfast",
                "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fmasala_dosa.jpg?alt=media",
                true,
                "Crispy rice and lentil crepe filled with spiced potato masala, served with coconut chutney and sambar"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Idli Sambar",
                80.00,
                "Breakfast",
                "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fidli_sambar.jpg?alt=media",
                true,
                "Soft steamed rice cakes served with lentil soup and coconut chutney"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Aloo Paratha",
                90.00,
                "Breakfast",
                "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Faloo_paratha.jpg?alt=media",
                true,
                "Whole wheat flatbread stuffed with spiced potato filling, served with yogurt and pickle"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Poha",
                70.00,
                "Breakfast",
                "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fpoha.jpg?alt=media",
                true,
                "Flattened rice cooked with onions, peas, and spices, garnished with fresh coriander and lemon"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Chole Bhature",
                150.00,
                "Breakfast",
                "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fchole_bhature.jpg?alt=media",
                true,
                "Deep-fried bread served with spicy chickpea curry, pickled onions, and yogurt"
            ),
            
            // Starter Items
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Paneer Tikka",
                220.00,
                "Starter",
                "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fpaneer_tikka.jpg?alt=media",
                true,
                "Cubes of cottage cheese marinated in yogurt and spices, grilled in tandoor"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Samosa",
                50.00,
                "Starter",
                "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fsamosa.jpg?alt=media",
                true,
                "Triangular pastry filled with spiced potatoes and peas, served with mint and tamarind chutney"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Onion Bhaji",
                100.00,
                "Starter",
                "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fonion_bhaji.jpg?alt=media",
                true,
                "Crispy onion fritters made with gram flour and spices"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Paani Puri",
                80.00,
                "Starter",
                "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fpaani_puri.jpg?alt=media",
                true,
                "Hollow crispy puri filled with spiced water, tamarind chutney, and potato"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Dahi Puri",
                90.00,
                "Starter",
                "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fdahi_puri.jpg?alt=media",
                true,
                "Crispy puris topped with potatoes, yogurt, tamarind chutney, and sev"
            ),
            
            // Main Course Items
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Butter Chicken",
                280.00,
                "Main Course",
                "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fbutter_chicken.jpg?alt=media",
                true,
                "Tandoori chicken cooked in rich tomato, butter, and cream sauce"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Palak Paneer",
                240.00,
                "Main Course",
                "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fpalak_paneer.jpg?alt=media",
                true,
                "Cottage cheese cubes in a creamy spinach gravy"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Chicken Biryani",
                260.00,
                "Main Course",
                "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fchicken_biryani.jpg?alt=media",
                true,
                "Fragrant rice layered with spiced chicken and cooked on dum, served with raita"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Dal Makhani",
                200.00,
                "Main Course",
                "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fdal_makhani.jpg?alt=media",
                true,
                "Black lentils and kidney beans slow-cooked with butter and cream"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Chana Masala",
                180.00,
                "Main Course",
                "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fchana_masala.jpg?alt=media",
                true,
                "Chickpeas cooked in a spicy tomato-based gravy"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Malai Kofta",
                250.00,
                "Main Course",
                "https://upload.wikimedia.org/wikipedia/commons/thumb/5/5f/Malai_Kofta_Curry.jpg/1280px-Malai_Kofta_Curry.jpg",
                true,
                "Deep-fried paneer balls in a rich and creamy tomato gravy"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Rogan Josh",
                290.00,
                "Main Course",
                "https://cdn.pixabay.com/photo/2018/07/25/18/31/rogan-josh-3562038_1280.jpg",
                true,
                "Aromatic Kashmiri lamb curry cooked with a blend of spices"
            ),
            
            // Breads
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Butter Naan",
                40.00,
                "Breads",
                "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fbutter_naan.jpg?alt=media",
                true,
                "Soft leavened flatbread brushed with butter"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Garlic Naan",
                50.00,
                "Breads",
                "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fgarlic_naan.jpg?alt=media",
                true,
                "Soft flatbread topped with garlic and butter"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Tandoori Roti",
                25.00,
                "Breads",
                "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Ftandoori_roti.jpg?alt=media",
                true,
                "Whole wheat flatbread baked in tandoor"
            ),
            
            // Dessert Items
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Gulab Jamun",
                120.00,
                "Dessert",
                "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fgulab_jamun.jpg?alt=media",
                true,
                "Deep-fried milk solids soaked in sugar syrup, flavored with cardamom and rose water"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Rasmalai",
                140.00,
                "Dessert",
                "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Frasmalai.jpg?alt=media",
                true,
                "Soft cottage cheese dumplings soaked in sweetened, thickened milk"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Kulfi",
                90.00,
                "Dessert",
                "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fkulfi.jpg?alt=media",
                true,
                "Traditional Indian ice cream flavored with cardamom, saffron, and pistachios"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Jalebi",
                100.00,
                "Dessert",
                "https://upload.wikimedia.org/wikipedia/commons/thumb/a/a3/Jalebi_sweet.jpg/1280px-Jalebi_sweet.jpg",
                true,
                "Deep-fried batter soaked in sugar syrup, served hot"
            ),
            
            // Drinks Items
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Masala Chai",
                40.00,
                "Drinks",
                "https://upload.wikimedia.org/wikipedia/commons/thumb/a/a9/Masala_Chai_Tea.JPG/1280px-Masala_Chai_Tea.JPG",
                true,
                "Spiced tea with ginger, cardamom, cinnamon, and milk"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Lassi",
                80.00,
                "Drinks",
                "https://upload.wikimedia.org/wikipedia/commons/thumb/5/58/Lassi_at_the_market%2C_Varanasi.jpg/1280px-Lassi_at_the_market%2C_Varanasi.jpg",
                true,
                "Sweet or salty yogurt-based drink, flavored with fruits or spices"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Mango Shake",
                90.00,
                "Drinks",
                "https://upload.wikimedia.org/wikipedia/commons/thumb/1/1a/Mango_Mastani.jpg/1280px-Mango_Mastani.jpg",
                true,
                "Thick mango milkshake topped with ice cream and dry fruits"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Fresh Lime Soda",
                60.00,
                "Drinks",
                "https://upload.wikimedia.org/wikipedia/commons/thumb/c/ce/Lemon_soda.jpg/1280px-Lemon_soda.jpg",
                true,
                "Refreshing drink made with lime, sugar, salt, and soda water"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Badam Milk",
                70.00,
                "Drinks",
                "https://upload.wikimedia.org/wikipedia/commons/thumb/a/ac/Badam_doodh.jpg/1280px-Badam_doodh.jpg",
                true,
                "Milk flavored with almond paste, cardamom, and saffron"
            )
        };

        // Counter for tracking how many items have been processed
        final int[] processedCount = {0};
        final int[] successCount = {0};
        final int totalItems = foodItems.length;
        
        // Add all items
        for (FoodItem item : foodItems) {
            sqliteHelper.saveFoodItem(item, new FoodSQLiteHelper.FirebaseCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    processedCount[0]++;
                    successCount[0]++;
                    
                    if (processedCount[0] >= totalItems) {
                        callback.onSuccess("Successfully added " + successCount[0] + " Indian food items");
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    processedCount[0]++;
                    System.out.println("Error adding food item: " + e.getMessage());
                    
                    if (processedCount[0] >= totalItems) {
                        if (successCount[0] > 0) {
                            callback.onSuccess("Added " + successCount[0] + " out of " + totalItems + " food items");
                        } else {
                            callback.onError(new Exception("Failed to add any food items"));
                        }
                    }
                }
            });
        }
    }
    
    /**
     * Helper method to create a localized menu item with improved image fallback
     */
    private static FoodItem createLocalizedMenuItem(String id, String name, double price, 
                                                   String category, String imageUrl, 
                                                   boolean available, String description) {
        // Get food-specific image from the map if available
        Map<String, String> imageUrlMap = getImageUrlMap();
        
        // First check if we have a specific image for this food item
        if ((imageUrl == null || imageUrl.trim().isEmpty()) && imageUrlMap.containsKey(name)) {
            imageUrl = imageUrlMap.get(name);
            Log.d("IndianFoodMenuGenerator", "Using mapped image for " + name + ": " + imageUrl);
        }
        
        // Default image URL as fallback if the provided URL is invalid or empty
        String defaultImageUrl = "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fdefault_food.jpg?alt=media";
        
        // Only use category-specific default images if no specific image is available
        if (imageUrl == null || imageUrl.trim().isEmpty()) {
            // Based on food category, provide appropriate default image
            switch (category.toLowerCase()) {
                case "breakfast":
                    defaultImageUrl = "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fdefault_breakfast.jpg?alt=media";
                    break;
                case "starter":
                    defaultImageUrl = "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fdefault_starter.jpg?alt=media";
                    break;
                case "main course":
                    defaultImageUrl = "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fdefault_main_course.jpg?alt=media";
                    break;
                case "breads":
                    defaultImageUrl = "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fdefault_bread.jpg?alt=media";
                    break;
                case "dessert":
                    defaultImageUrl = "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fdefault_dessert.jpg?alt=media";
                    break;
                case "drinks":
                    defaultImageUrl = "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fdefault_drink.jpg?alt=media";
                    break;
                case "snacks":
                    defaultImageUrl = "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fdefault_snack.jpg?alt=media";
                    break;
                default:
                    // Use generic food image
                    break;
            }
            
            // If Firebase Storage URL is unavailable, use placeholder service
            if (defaultImageUrl.equals("https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fdefault_food.jpg?alt=media")) {
                // Create colorful placeholder based on category
                String colorCode;
                switch (category.toLowerCase()) {
                    case "breakfast": colorCode = "FFC107"; break; // Amber
                    case "starter": colorCode = "4CAF50"; break; // Green
                    case "main course": colorCode = "F44336"; break; // Red
                    case "breads": colorCode = "FF9800"; break; // Orange
                    case "dessert": colorCode = "E91E63"; break; // Pink
                    case "drinks": colorCode = "2196F3"; break; // Blue
                    case "snacks": colorCode = "9C27B0"; break; // Purple
                    default: colorCode = "607D8B"; break; // Blue Grey
                }
                
                // Create a placeholder URL with food name and category for uniqueness
                defaultImageUrl = "https://via.placeholder.com/300/" + colorCode + "/FFFFFF?text=" + 
                    name.replace(" ", "+") + "+" + category.replace(" ", "+");
            }
            
            // Use the fallback image
            imageUrl = defaultImageUrl;
        }
        
        // Ensure the URL is well-formed
        try {
            new java.net.URL(imageUrl);
        } catch (java.net.MalformedURLException e) {
            System.out.println("Invalid image URL for item " + name + ": " + e.getMessage());
            imageUrl = defaultImageUrl;
        }
        
        LocalizedMenuItem item = new LocalizedMenuItem(
            id, name, price, category, imageUrl, available, description
        );
        
        // Reset the language cache to ensure it will be properly translated
        item.resetLanguageCache();
        
        return item;
    }

    /**
     * Adds Indian food items directly to the database without checking if items already exist
     * This approach ensures items are always added regardless of database state
     * @param callback Callback to handle result
     */
    public static void addIndianFoodItemsDirectly(FoodSQLiteHelper.FirebaseCallback<String> callback) {
        // Get application context
        Context appContext = com.example.hotelmanagement.HotelApplication.getAppContext();
        if (appContext == null) {
            callback.onError(new Exception("Application context is null"));
            return;
        }
        
        // Create SQLite helper
        FoodSQLiteHelper sqliteHelper = new FoodSQLiteHelper(appContext);
        
        // First check for existing items to avoid duplicates
        sqliteHelper.getAllFoodItems(new FoodSQLiteHelper.OnFoodItemsLoadedListener() {
            @Override
            public void onFoodItemsLoaded(List<FoodItem> existingItems) {
                // Create a set of existing item names to check for duplicates
                Set<String> existingNames = new HashSet<>();
                if (existingItems != null) {
                    for (FoodItem item : existingItems) {
                        existingNames.add(item.getName());
                    }
                    
                    System.out.println("Found " + existingNames.size() + " existing food items");
                    
                    // If we already have items, just notify success
                    if (!existingNames.isEmpty()) {
                        callback.onSuccess("Menu items already exist, using existing items");
                        return;
                    }
                }
                
                // Array of Indian food items with different categories
                FoodItem[] foodItems = {
                    // Breakfast Items
                    createLocalizedMenuItem(
                        UUID.randomUUID().toString(),
                        "Masala Dosa",
                        120.00,
                        "Breakfast",
                        "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fmasala_dosa.jpg?alt=media",
                        true,
                        "Crispy rice and lentil crepe filled with spiced potato masala, served with coconut chutney and sambar"
                    ),
                    createLocalizedMenuItem(
                        UUID.randomUUID().toString(),
                        "Idli Sambar",
                        80.00,
                        "Breakfast",
                        "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fidli_sambar.jpg?alt=media",
                        true,
                        "Soft steamed rice cakes served with lentil soup and coconut chutney"
                    ),
                    createLocalizedMenuItem(
                        UUID.randomUUID().toString(),
                        "Aloo Paratha",
                        90.00,
                        "Breakfast",
                        "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Faloo_paratha.jpg?alt=media",
                        true,
                        "Whole wheat flatbread stuffed with spiced potato filling, served with yogurt and pickle"
                    ),
                    createLocalizedMenuItem(
                        UUID.randomUUID().toString(),
                        "Poha",
                        70.00,
                        "Breakfast",
                        "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fpoha.jpg?alt=media",
                        true,
                        "Flattened rice cooked with onions, peas, and spices, garnished with fresh coriander and lemon"
                    ),
                    createLocalizedMenuItem(
                        UUID.randomUUID().toString(),
                        "Chole Bhature",
                        150.00,
                        "Breakfast",
                        "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fchole_bhature.jpg?alt=media",
                        true,
                        "Deep-fried bread served with spicy chickpea curry, pickled onions, and yogurt"
                    ),
                    
                    // Starter Items
                    createLocalizedMenuItem(
                        UUID.randomUUID().toString(),
                        "Paneer Tikka",
                        220.00,
                        "Starter",
                        "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fpaneer_tikka.jpg?alt=media",
                        true,
                        "Cubes of cottage cheese marinated in yogurt and spices, grilled in tandoor"
                    ),
                    createLocalizedMenuItem(
                        UUID.randomUUID().toString(),
                        "Samosa",
                        50.00,
                        "Starter",
                        "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fsamosa.jpg?alt=media",
                        true,
                        "Triangular pastry filled with spiced potatoes and peas, served with mint and tamarind chutney"
                    ),
                    createLocalizedMenuItem(
                        UUID.randomUUID().toString(),
                        "Onion Bhaji",
                        100.00,
                        "Starter",
                        "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fonion_bhaji.jpg?alt=media",
                        true,
                        "Crispy onion fritters made with gram flour and spices"
                    ),
                    createLocalizedMenuItem(
                        UUID.randomUUID().toString(),
                        "Paani Puri",
                        80.00,
                        "Starter",
                        "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fpaani_puri.jpg?alt=media",
                        true,
                        "Hollow crispy puri filled with spiced water, tamarind chutney, and potato"
                    ),
                    createLocalizedMenuItem(
                        UUID.randomUUID().toString(),
                        "Dahi Puri",
                        90.00,
                        "Starter",
                        "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fdahi_puri.jpg?alt=media",
                        true,
                        "Crispy puris topped with potatoes, yogurt, tamarind chutney, and sev"
                    ),
                    
                    // Main Course Items
                    createLocalizedMenuItem(
                        UUID.randomUUID().toString(),
                        "Butter Chicken",
                        280.00,
                        "Main Course",
                        "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fbutter_chicken.jpg?alt=media",
                        true,
                        "Tandoori chicken cooked in rich tomato, butter, and cream sauce"
                    ),
                    createLocalizedMenuItem(
                        UUID.randomUUID().toString(),
                        "Palak Paneer",
                        240.00,
                        "Main Course",
                        "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fpalak_paneer.jpg?alt=media",
                        true,
                        "Cottage cheese cubes in a creamy spinach gravy"
                    ),
                    createLocalizedMenuItem(
                        UUID.randomUUID().toString(),
                        "Chicken Biryani",
                        260.00,
                        "Main Course",
                        "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fchicken_biryani.jpg?alt=media",
                        true,
                        "Fragrant rice layered with spiced chicken and cooked on dum, served with raita"
                    ),
                    createLocalizedMenuItem(
                        UUID.randomUUID().toString(),
                        "Dal Makhani",
                        200.00,
                        "Main Course",
                        "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fdal_makhani.jpg?alt=media",
                        true,
                        "Black lentils and kidney beans slow-cooked with butter and cream"
                    ),
                    createLocalizedMenuItem(
                        UUID.randomUUID().toString(),
                        "Chana Masala",
                        180.00,
                        "Main Course",
                        "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fchana_masala.jpg?alt=media",
                        true,
                        "Chickpeas cooked in a spicy tomato-based gravy"
                    ),
                    
                    // Breads
                    createLocalizedMenuItem(
                        UUID.randomUUID().toString(),
                        "Butter Naan",
                        40.00,
                        "Breads",
                        "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fbutter_naan.jpg?alt=media",
                        true,
                        "Soft leavened flatbread brushed with butter"
                    ),
                    createLocalizedMenuItem(
                        UUID.randomUUID().toString(),
                        "Garlic Naan",
                        50.00,
                        "Breads",
                        "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fgarlic_naan.jpg?alt=media",
                        true,
                        "Soft flatbread topped with garlic and butter"
                    ),
                    createLocalizedMenuItem(
                        UUID.randomUUID().toString(),
                        "Tandoori Roti",
                        25.00,
                        "Breads",
                        "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Ftandoori_roti.jpg?alt=media",
                        true,
                        "Whole wheat flatbread baked in tandoor"
                    ),
                    
                    // Dessert Items
                    createLocalizedMenuItem(
                        UUID.randomUUID().toString(),
                        "Gulab Jamun",
                        120.00,
                        "Dessert",
                        "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fgulab_jamun.jpg?alt=media",
                        true,
                        "Deep-fried milk solids soaked in sugar syrup, flavored with cardamom and rose water"
                    ),
                    createLocalizedMenuItem(
                        UUID.randomUUID().toString(),
                        "Rasmalai",
                        140.00,
                        "Dessert",
                        "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Frasmalai.jpg?alt=media",
                        true,
                        "Soft cottage cheese dumplings soaked in sweetened, thickened milk"
                    ),
                    createLocalizedMenuItem(
                        UUID.randomUUID().toString(),
                        "Kulfi",
                        90.00,
                        "Dessert",
                        "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fkulfi.jpg?alt=media",
                        true,
                        "Traditional Indian ice cream flavored with cardamom, saffron, and pistachios"
                    )
                };
                
                // Instead of batch processing, add each item individually to ensure it's added
                final int[] itemsAdded = {0};
                final int totalItems = foodItems.length;
                
                for (FoodItem item : foodItems) {
                    // Skip if item with this name already exists
                    if (existingNames.contains(item.getName())) {
                        System.out.println("Skipping duplicate item: " + item.getName());
                        itemsAdded[0]++;
                        
                        // When all items are processed, call the success callback
                        if (itemsAdded[0] >= totalItems) {
                            callback.onSuccess("Successfully added Indian food items (skipped duplicates)");
                        }
                        continue;
                    }
                    
                    sqliteHelper.saveFoodItem(item, new FoodSQLiteHelper.FirebaseCallback<Void>() {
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
            public void onError(Exception e) {
                // If we can't check existing items, proceed with caution
                System.out.println("Error checking existing items: " + e.getMessage());
                callback.onError(new Exception("Failed to check existing items: " + e.getMessage()));
            }
        });
    }

    /**
     * Updates all food item images to ensure they use the specific image URL from the map
     */
    public static void updateFoodItemImages(FoodSQLiteHelper.FirebaseCallback<String> callback) {
        // Create a context to use for SQL operations
        Context appContext = com.example.hotelmanagement.HotelApplication.getAppContext();
        if (appContext == null) {
            callback.onError(new Exception("Application context is null"));
            return;
        }
        
        // Create SQLite helper
        FoodSQLiteHelper sqliteHelper = new FoodSQLiteHelper(appContext);
        
        // Get the map of food item names to their canonical image URLs
        Map<String, String> imageUrlMap = getImageUrlMap();
        
        // Get all food items from SQLite database
        sqliteHelper.getAllFoodItems(new FoodSQLiteHelper.OnFoodItemsLoadedListener() {
            @Override
            public void onFoodItemsLoaded(List<FoodItem> items) {
                if (items == null || items.isEmpty()) {
                    callback.onSuccess("No food items to update");
                    return;
                }
                
                // Create counter for tracking progress
                final int[] itemsToUpdate = {0};
                final int[] updatedCount = {0};
                
                // Iterate through all food items
                for (FoodItem item : items) {
                    // Check if this item needs an image update
                    String currentImageUrl = item.getImageUrl();
                    String name = item.getName();
                    
                    // Get the specific image URL for this food item
                    String specificImageUrl = imageUrlMap.get(name);
                    
                    // Update if we have a specific image and current image is missing or different
                    boolean needsUpdate = specificImageUrl != null && 
                                         (currentImageUrl == null || currentImageUrl.isEmpty() || 
                                          !currentImageUrl.equals(specificImageUrl));
                                          
                    // Also update if current URL is a placeholder or category default
                    if (!needsUpdate && currentImageUrl != null) {
                        needsUpdate = currentImageUrl.contains("placeholder.com") || 
                                     currentImageUrl.contains("default_");
                    }
                    
                    if (needsUpdate) {
                        // Increment counter
                        itemsToUpdate[0]++;
                        
                        // Create a copy of the item to update
                        FoodItem updatedItem = new FoodItem(
                            item.getId(),
                            item.getName(),
                            item.getPrice(),
                            item.getCategory(),
                            specificImageUrl, // Use the specific image URL
                            item.isAvailable(),
                            item.getDescription()
                        );
                        
                        // Log what we're doing
                        System.out.println("Updating image for " + name + " from " + 
                                          (currentImageUrl != null ? currentImageUrl : "null") + 
                                          " to " + specificImageUrl);
                        
                        // Update in SQLite
                        sqliteHelper.updateFoodItem(updatedItem, new FoodSQLiteHelper.OnFoodItemUpdatedListener() {
                            @Override
                            public void onFoodItemUpdated(FoodItem foodItem) {
                                updatedCount[0]++;
                                // Check if all items have been processed
                                if (updatedCount[0] >= itemsToUpdate[0]) {
                                    String message = "Updated " + updatedCount[0] + " food item images";
                                    System.out.println(message);
                                    callback.onSuccess(message);
                                }
                            }
                            
                            @Override
                            public void onError(Exception e) {
                                System.out.println("Error updating food item " + name + ": " + e.getMessage());
                                updatedCount[0]++;
                                // Check if all items have been processed
                                if (updatedCount[0] >= itemsToUpdate[0]) {
                                    String message = "Updated " + updatedCount[0] + " food item images";
                                    System.out.println(message);
                                    callback.onSuccess(message);
                                }
                            }
                        });
                    }
                }
                
                // If no items needed updating, call the callback right away
                if (itemsToUpdate[0] == 0) {
                    callback.onSuccess("All food items already have appropriate images");
                }
            }
            
            @Override
            public void onError(Exception e) {
                System.out.println("Error loading food items: " + e.getMessage());
                callback.onError(e);
            }
        });
    }

    /**
     * Returns a map of food item names to their canonical Firebase Storage image URLs
     */
    public static java.util.Map<String, String> getImageUrlMap() {
        java.util.Map<String, String> map = new java.util.HashMap<>();
        
        // Breakfast items
        map.put("Masala Dosa", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fmasala_dosa.jpg?alt=media");
        map.put("Idli Sambar", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fidli_sambar.jpg?alt=media");
        map.put("Aloo Paratha", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Faloo_paratha.jpg?alt=media");
        map.put("Poha", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fpoha.jpg?alt=media");
        map.put("Chole Bhature", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fchole_bhature.jpg?alt=media");
        map.put("Pancakes", "https://cdn.pixabay.com/photo/2018/07/10/21/23/pancake-3529653_1280.jpg");
        map.put("Eggs Benedict", "https://cdn.pixabay.com/photo/2016/05/27/00/28/eggs-benedict-1419449_1280.jpg");
        map.put("Upma", "https://upload.wikimedia.org/wikipedia/commons/thumb/9/96/Upma.JPG/800px-Upma.JPG");
        map.put("Medu Vada", "https://upload.wikimedia.org/wikipedia/commons/thumb/d/d4/Medu_Vada.jpg/800px-Medu_Vada.jpg");
        
        // Starter items
        map.put("Paneer Tikka", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fpaneer_tikka.jpg?alt=media");
        map.put("Samosa", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fsamosa.jpg?alt=media");
        map.put("Onion Bhaji", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fonion_bhaji.jpg?alt=media");
        map.put("Paani Puri", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fpani_puri.jpg?alt=media");
        map.put("Dahi Puri", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fdahi_puri.jpg?alt=media");
        map.put("Caesar Salad", "https://cdn.pixabay.com/photo/2015/05/31/13/59/salad-791891_1280.jpg");
        map.put("Tomato Soup", "https://cdn.pixabay.com/photo/2016/06/01/21/40/soup-1429793_1280.jpg");
        map.put("Buffalo Wings", "https://cdn.pixabay.com/photo/2017/09/03/10/35/chicken-2709068_1280.jpg");
        map.put("Garlic Bread", "https://cdn.pixabay.com/photo/2018/07/14/21/30/club-sandwich-3538455_1280.jpg");
        map.put("Pakora", "https://upload.wikimedia.org/wikipedia/commons/thumb/e/e2/Vegetable_pakora.jpg/800px-Vegetable_pakora.jpg");
        map.put("Veg Spring Rolls", "https://cdn.pixabay.com/photo/2020/05/11/15/06/food-5158702_1280.jpg");
        
        // Main course items
        map.put("Butter Chicken", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fbutter_chicken.jpg?alt=media");
        map.put("Palak Paneer", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fpalak_paneer.jpg?alt=media");
        map.put("Chicken Biryani", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fchicken_biryani.jpg?alt=media");
        map.put("Dal Makhani", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fdal_makhani.jpg?alt=media");
        map.put("Chana Masala", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fchana_masala.jpg?alt=media");
        map.put("Malai Kofta", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fmalai_kofta.jpg?alt=media");
        map.put("Rogan Josh", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Frogan_josh.jpg?alt=media");
        map.put("Margherita Pizza", "https://cdn.pixabay.com/photo/2018/04/07/15/03/pizza-3298685_1280.jpg");
        map.put("Cheeseburger", "https://cdn.pixabay.com/photo/2016/03/05/19/02/hamburger-1238246_1280.jpg");
        map.put("Spaghetti Carbonara", "https://cdn.pixabay.com/photo/2019/08/06/04/41/pasta-4386706_1280.jpg");
        map.put("Ribeye Steak", "https://cdn.pixabay.com/photo/2018/09/14/11/12/food-3676796_1280.jpg");
        map.put("Salmon Sushi Roll", "https://cdn.pixabay.com/photo/2016/03/05/22/23/salmon-1239197_1280.jpg");
        map.put("Chicken Biryani", "https://upload.wikimedia.org/wikipedia/commons/thumb/b/bd/Hyderabadi_Chicken_Biryani.jpg/1280px-Hyderabadi_Chicken_Biryani.jpg");
        map.put("Vegetable Curry", "https://cdn.pixabay.com/photo/2016/03/05/19/24/indian-1238718_1280.jpg");
        map.put("Grilled Chicken", "https://cdn.pixabay.com/photo/2017/07/16/12/07/chicken-2509164_1280.jpg");
        map.put("Paneer Butter Masala", "https://upload.wikimedia.org/wikipedia/commons/thumb/5/5d/Paneer_Butter_Masala.jpg/1280px-Paneer_Butter_Masala.jpg");
        map.put("Fish Curry", "https://upload.wikimedia.org/wikipedia/commons/thumb/9/99/Kerala_Spicy_Fish_Curry.jpg/1280px-Kerala_Spicy_Fish_Curry.jpg");
        map.put("Vegetable Jalfrezi", "https://upload.wikimedia.org/wikipedia/commons/thumb/d/d0/Indian-vegetable-jalfrezi.jpg/1280px-Indian-vegetable-jalfrezi.jpg");
        map.put("Hyderabadi Biryani", "https://upload.wikimedia.org/wikipedia/commons/thumb/6/67/Hyderabadi_Biryani.JPG/1280px-Hyderabadi_Biryani.JPG");
        
        // Breads
        map.put("Butter Naan", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fbutter_naan.jpg?alt=media");
        map.put("Garlic Naan", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fgarlic_naan.jpg?alt=media");
        map.put("Tandoori Roti", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Ftandoori_roti.jpg?alt=media");
        map.put("Kulcha", "https://upload.wikimedia.org/wikipedia/commons/thumb/f/fe/Amritsari_Kulcha.JPG/1280px-Amritsari_Kulcha.JPG");
        
        // Dessert items
        map.put("Gulab Jamun", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fgulab_jamun.jpg?alt=media");
        map.put("Rasmalai", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Frasmalai.jpg?alt=media");
        map.put("Kulfi", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fkulfi.jpg?alt=media");
        map.put("Jalebi", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fjalebi.jpg?alt=media");
        map.put("Vanilla Ice Cream", "https://cdn.pixabay.com/photo/2018/08/16/22/59/ice-cream-3611698_1280.jpg");
        map.put("Chocolate Cake", "https://cdn.pixabay.com/photo/2016/11/22/18/52/cake-1850011_1280.jpg");
        map.put("Tiramisu", "https://cdn.pixabay.com/photo/2017/01/11/11/33/cake-1971552_1280.jpg");
        map.put("Apple Pie", "https://cdn.pixabay.com/photo/2016/04/07/21/39/apple-pie-1314860_1280.jpg");
        map.put("Gajar Ka Halwa", "https://upload.wikimedia.org/wikipedia/commons/thumb/c/c3/Gajar_Ka_Halwa.JPG/1280px-Gajar_Ka_Halwa.JPG");
        map.put("Rasgulla", "https://upload.wikimedia.org/wikipedia/commons/thumb/4/4f/Rasgulla%2C_Bikaner.jpg/1280px-Rasgulla%2C_Bikaner.jpg");
        map.put("Kheer", "https://upload.wikimedia.org/wikipedia/commons/thumb/5/58/Rice_Kheer.jpg/1280px-Rice_Kheer.jpg");
        
        // Drinks
        map.put("Masala Chai", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fmasala_chai.jpg?alt=media");
        map.put("Lassi", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Flassi.jpg?alt=media");
        map.put("Mango Shake", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fmango_shake.jpg?alt=media");
        map.put("Fresh Lime Soda", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Ffresh_lime_soda.jpg?alt=media");
        map.put("Badam Milk", "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fbadam_milk.jpg?alt=media");
        map.put("Cappuccino", "https://cdn.pixabay.com/photo/2018/01/31/09/57/coffee-3120750_1280.jpg");
        map.put("Fresh Orange Juice", "https://cdn.pixabay.com/photo/2017/05/21/16/50/juice-2331722_1280.jpg");
        map.put("Mango Smoothie", "https://cdn.pixabay.com/photo/2018/02/23/16/21/mango-3176405_1280.jpg");
        map.put("Bottled Water", "https://cdn.pixabay.com/photo/2014/12/11/02/56/bottled-water-563267_1280.jpg");
        
        // Snacks
        map.put("French Fries", "https://cdn.pixabay.com/photo/2016/11/20/09/06/bowl-1842294_1280.jpg");
        map.put("Mozzarella Sticks", "https://cdn.pixabay.com/photo/2019/12/10/13/21/appetizer-4686793_1280.jpg");
        map.put("Potato Chips", "https://cdn.pixabay.com/photo/2015/01/16/15/02/eat-601578_1280.jpg");
        map.put("Vada Pav", "https://upload.wikimedia.org/wikipedia/commons/thumb/9/96/Vada_Paav-The_Mumbai_Burger.jpg/1280px-Vada_Paav-The_Mumbai_Burger.jpg");
        
        return map;
    }

    /**
     * Returns a default image URL for the given category
     */
    public static String getDefaultImageForCategory(String category) {
        if (category == null) {
            return "https://firebasestorage.googleapis.com/v0/b/hotelmanagement-b5fe4.appspot.com/o/food_images%2Fdefault_food.jpg?alt=media";
        }
        
        String lowerCategory = category.toLowerCase();
        
        if (lowerCategory.contains("breakfast")) {
            return "https://cdn.pixabay.com/photo/2018/07/10/21/23/pancake-3529653_1280.jpg";
        } else if (lowerCategory.contains("starter") || lowerCategory.contains("appetizer")) {
            return "https://cdn.pixabay.com/photo/2020/05/11/15/06/food-5158702_1280.jpg";
        } else if (lowerCategory.contains("main") || lowerCategory.contains("course")) {
            return "https://cdn.pixabay.com/photo/2018/04/07/15/03/pizza-3298685_1280.jpg";
        } else if (lowerCategory.contains("bread")) {
            return "https://upload.wikimedia.org/wikipedia/commons/thumb/f/fe/Amritsari_Kulcha.JPG/1280px-Amritsari_Kulcha.JPG";
        } else if (lowerCategory.contains("dessert") || lowerCategory.contains("sweet")) {
            return "https://cdn.pixabay.com/photo/2016/11/22/18/52/cake-1850011_1280.jpg";
        } else if (lowerCategory.contains("drink") || lowerCategory.contains("beverage") || lowerCategory.contains("juice")) {
            return "https://cdn.pixabay.com/photo/2017/05/21/16/50/juice-2331722_1280.jpg";
        } else if (lowerCategory.contains("snack") || lowerCategory.contains("side")) {
            return "https://cdn.pixabay.com/photo/2016/11/20/09/06/bowl-1842294_1280.jpg";
        } else {
            return "https://cdn.pixabay.com/photo/2018/04/07/15/03/pizza-3298685_1280.jpg";
        }
    }
} 