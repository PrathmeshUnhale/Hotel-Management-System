package com.example.hotelmanagement.utils;

import com.example.hotelmanagement.database.FoodSQLiteHelper;
import com.example.hotelmanagement.models.FoodItem;
import com.example.hotelmanagement.models.LocalizedMenuItem;
import com.example.hotelmanagement.utils.IndianFoodMenuGenerator;
import android.content.Context;

import java.util.UUID;

/**
 * Utility class to generate predefined food items for the menu
 */
public class FoodMenuGenerator {

    /**
     * Ensures basic menu items exist - checks if any items exist, and if not, adds the predefined ones
     * This should be called when the app starts to ensure menu has items
     */
    public static void ensurePredefinedFoodItemsExist() {
        Context appContext = com.example.hotelmanagement.HotelApplication.getAppContext();
        if (appContext == null) {
            System.out.println("Error: Application context is null");
            return;
        }
        
        FoodSQLiteHelper sqliteHelper = new FoodSQLiteHelper(appContext);
        
        // Check if any food items exist
        sqliteHelper.getAllFoodItems(new FoodSQLiteHelper.OnFoodItemsLoadedListener() {
            @Override
            public void onFoodItemsLoaded(java.util.List<FoodItem> items) {
                if (items == null || items.isEmpty()) {
                    // No items exist, add Indian food items
                    IndianFoodMenuGenerator.generateIndianFoodItems(new FoodSQLiteHelper.FirebaseCallback<String>() {
                        @Override
                        public void onSuccess(String result) {
                            System.out.println("Successfully added Indian food items: " + result);
                        }
                        
                        @Override
                        public void onError(Exception exception) {
                            System.out.println("Error adding Indian food items: " + exception.getMessage());
                        }
                    });
                }
            }
            
            @Override
            public void onError(Exception e) {
                System.out.println("Error checking for existing food items: " + e.getMessage());
            }
        });
    }

    /**
     * Adds 20 predefined food items to the database
     * @param callback Callback to handle result
     */
    public static void generatePredefinedFoodItems(FoodSQLiteHelper.FirebaseCallback<String> callback) {
        // Get application context
        Context appContext = com.example.hotelmanagement.HotelApplication.getAppContext();
        if (appContext == null) {
            callback.onError(new Exception("Application context is null"));
            return;
        }
        
        // Create SQLite helper
        FoodSQLiteHelper sqliteHelper = new FoodSQLiteHelper(appContext);
        
        // Array of 20 food items with different categories
        FoodItem[] foodItems = {
            // Breakfast Items
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "American Breakfast",
                12.99,
                "Breakfast",
                "https://images.unsplash.com/photo-1533920379810-6bedac9e6602?ixlib=rb-4.0.3&ixid=MnwxMjA3fDB8MHxzZWFyY2h8Mnx8YnJlYWtmYXN0fGVufDB8fDB8fA%3D%3D&auto=format&fit=crop&w=500&q=60",
                true,
                "Eggs, bacon, toast, and hash browns served with coffee or juice"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Belgian Waffles",
                9.99,
                "Breakfast",
                "https://images.unsplash.com/photo-1562376552-0d160a2f35b6?ixlib=rb-4.0.3&ixid=MnwxMjA3fDB8MHxzZWFyY2h8M3x8d2FmZmxlc3xlbnwwfHwwfHw%3D&auto=format&fit=crop&w=500&q=60",
                true,
                "Fluffy waffles served with maple syrup, whipped cream and fresh berries"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Avocado Toast",
                8.99,
                "Breakfast",
                "https://images.unsplash.com/photo-1603046891744-76e6300f268a?ixlib=rb-4.0.3&ixid=MnwxMjA3fDB8MHxzZWFyY2h8Mnx8YXZvY2FkbyUyMHRvYXN0fGVufDB8fDB8fA%3D%3D&auto=format&fit=crop&w=500&q=60",
                true,
                "Multigrain toast with smashed avocado, cherry tomatoes, and feta cheese"
            ),
            
            // Starter Items
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Buffalo Wings",
                10.99,
                "Starter",
                "https://images.unsplash.com/photo-1608039755401-742074f0548d?ixlib=rb-4.0.3&ixid=MnwxMjA3fDB8MHxzZWFyY2h8Mnx8Y2hpY2tlbiUyMHdpbmdzfGVufDB8fDB8fA%3D%3D&auto=format&fit=crop&w=500&q=60",
                true,
                "Spicy chicken wings served with blue cheese dressing and celery sticks"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Bruschetta",
                7.99,
                "Starter",
                "https://images.unsplash.com/photo-1506280754576-f6fa8a873550?ixlib=rb-4.0.3&ixid=MnwxMjA3fDB8MHxzZWFyY2h8Mnx8YnJ1c2NoZXR0YXxlbnwwfHwwfHw%3D&auto=format&fit=crop&w=500&q=60",
                true,
                "Toasted bread topped with diced tomatoes, fresh basil, garlic, and olive oil"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Cheese Platter",
                14.99,
                "Starter",
                "https://images.unsplash.com/photo-1536411396596-afed9fa3c1b2?ixlib=rb-4.0.3&ixid=MnwxMjA3fDB8MHxzZWFyY2h8Mnx8Y2hlZXNlJTIwcGxhdHRlcnxlbnwwfHwwfHw%3D&auto=format&fit=crop&w=500&q=60",
                true,
                "Assortment of artisanal cheeses with crackers, nuts, and honey"
            ),
            
            // Main Course Items
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Grilled Salmon",
                22.99,
                "Main Course",
                "https://images.unsplash.com/photo-1519708227418-c8fd9a32b7a2?ixlib=rb-4.0.3&ixid=MnwxMjA3fDB8MHxzZWFyY2h8Mnx8c2FsbW9ufGVufDB8fDB8fA%3D%3D&auto=format&fit=crop&w=500&q=60",
                true,
                "Fresh salmon fillet grilled with herbs, served with asparagus and lemon butter sauce"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Beef Wellington",
                29.99,
                "Main Course",
                "https://plus.unsplash.com/premium_photo-1661759523015-b91437088849?ixlib=rb-4.0.3&ixid=MnwxMjA3fDB8MHxzZWFyY2h8MXx8YmVlZiUyMHdlbGxpbmd0b258ZW58MHx8MHx8&auto=format&fit=crop&w=500&q=60",
                true,
                "Tender beef fillet wrapped in puff pastry with mushroom duxelles and prosciutto"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Vegetable Risotto",
                16.99,
                "Main Course",
                "https://images.unsplash.com/photo-1476124369491-e7addf5db371?ixlib=rb-4.0.3&ixid=MnwxMjA3fDB8MHxzZWFyY2h8Mnx8cmlzb3R0b3xlbnwwfHwwfHw%3D&auto=format&fit=crop&w=500&q=60",
                true,
                "Creamy Arborio rice with seasonal vegetables, white wine, and Parmesan cheese"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Chicken Alfredo",
                18.99,
                "Main Course",
                "https://plus.unsplash.com/premium_photo-1661333777461-d4a054ce24ed?ixlib=rb-4.0.3&ixid=MnwxMjA3fDB8MHxzZWFyY2h8MXx8cGFzdGElMjBhbGZyZWRvfGVufDB8fDB8fA%3D%3D&auto=format&fit=crop&w=500&q=60",
                true,
                "Fettuccine pasta with grilled chicken in a rich, creamy Alfredo sauce"
            ),
            
            // Dessert Items
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Tiramisu",
                8.99,
                "Dessert",
                "https://images.unsplash.com/photo-1571877227200-a0d98ea607e9?ixlib=rb-4.0.3&ixid=MnwxMjA3fDB8MHxzZWFyY2h8Mnx8dGlyYW1pc3V8ZW58MHx8MHx8&auto=format&fit=crop&w=500&q=60",
                true,
                "Classic Italian dessert with layers of coffee-soaked ladyfingers and mascarpone cream"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Chocolate Lava Cake",
                9.99,
                "Dessert",
                "https://images.unsplash.com/photo-1606313564200-e75d5e30476c?ixlib=rb-4.0.3&ixid=MnwxMjA3fDB8MHxzZWFyY2h8MXx8Y2hvY29sYXRlJTIwbGF2YSUyMGNha2V8ZW58MHx8MHx8&auto=format&fit=crop&w=500&q=60",
                true,
                "Warm chocolate cake with a molten center, served with vanilla ice cream"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "New York Cheesecake",
                7.99,
                "Dessert",
                "https://images.unsplash.com/photo-1533134242443-d4fd215305ad?ixlib=rb-4.0.3&ixid=MnwxMjA3fDB8MHxzZWFyY2h8Mnx8Y2hlZXNlY2FrZXxlbnwwfHwwfHw%3D&auto=format&fit=crop&w=500&q=60",
                true,
                "Rich and creamy cheesecake with a graham cracker crust and berry compote"
            ),
            
            // Drinks Items
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Mojito",
                9.99,
                "Drinks",
                "https://images.unsplash.com/photo-1551024709-8f23befc6f87?ixlib=rb-4.0.3&ixid=MnwxMjA3fDB8MHxzZWFyY2h8Mnx8bW9qaXRvfGVufDB8fDB8fA%3D%3D&auto=format&fit=crop&w=500&q=60",
                true,
                "Refreshing cocktail with white rum, mint leaves, lime, sugar, and soda water"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Fresh Berry Smoothie",
                6.99,
                "Drinks",
                "https://images.unsplash.com/photo-1505252585461-04db1eb84625?ixlib=rb-4.0.3&ixid=MnwxMjA3fDB8MHxzZWFyY2h8Mnx8c21vb3RoaWV8ZW58MHx8MHx8&auto=format&fit=crop&w=500&q=60",
                true,
                "Blend of mixed berries, yogurt, and honey"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Espresso Martini",
                11.99,
                "Drinks",
                "https://images.unsplash.com/photo-1621428061070-c48876189ecf?ixlib=rb-4.0.3&ixid=MnwxMjA3fDB8MHxzZWFyY2h8MXx8ZXNwcmVzc28lMjBtYXJ0aW5pfGVufDB8fDB8fA%3D%3D&auto=format&fit=crop&w=500&q=60",
                true,
                "Cocktail with vodka, coffee liqueur, and freshly brewed espresso"
            ),
            
            // Snacks Items
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Loaded Nachos",
                13.99,
                "Snacks",
                "https://images.unsplash.com/photo-1582169296194-e4d644c48063?ixlib=rb-4.0.3&ixid=MnwxMjA3fDB8MHxzZWFyY2h8MXx8bmFjaG9zfGVufDB8fDB8fA%3D%3D&auto=format&fit=crop&w=500&q=60",
                true,
                "Tortilla chips topped with melted cheese, jalapeños, guacamole, and sour cream"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Truffle Fries",
                8.99,
                "Snacks",
                "https://images.unsplash.com/photo-1600565193348-f74bd3c7ccdf?ixlib=rb-4.0.3&ixid=MnwxMjA3fDB8MHxzZWFyY2h8MXx8ZnJpZXN8ZW58MHx8MHx8&auto=format&fit=crop&w=500&q=60",
                true,
                "Crispy french fries tossed with truffle oil, Parmesan cheese, and parsley"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Soft Pretzel",
                5.99,
                "Snacks",
                "https://images.unsplash.com/photo-1566478989037-eec170784d0b?ixlib=rb-4.0.3&ixid=MnwxMjA3fDB8MHxzZWFyY2h8Mnx8cHJldHplbHxlbnwwfHwwfHw%3D&auto=format&fit=crop&w=500&q=60",
                true,
                "Warm, soft pretzel served with mustard and cheese dip"
            ),
            createLocalizedMenuItem(
                UUID.randomUUID().toString(),
                "Popcorn Chicken",
                7.99,
                "Snacks",
                "https://images.unsplash.com/photo-1562967915-92ae0c400282?ixlib=rb-4.0.3&ixid=MnwxMjA3fDB8MHxzZWFyY2h8Mnx8ZnJpZWQlMjBjaGlja2VufGVufDB8fDB8fA%3D%3D&auto=format&fit=crop&w=500&q=60",
                true,
                "Bite-sized pieces of crispy fried chicken served with dipping sauce"
            )
        };

        // Keep track of how many items have been saved
        final int[] savedCount = {0};
        final int totalItems = foodItems.length;
        final int[] hasError = {0};

        // Save each food item to SQLite
        for (FoodItem item : foodItems) {
            sqliteHelper.saveFoodItem(item, new FoodSQLiteHelper.FirebaseCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    savedCount[0]++;
                    if (savedCount[0] + hasError[0] == totalItems) {
                        // Check if we had any errors
                        if (hasError[0] == 0) {
                            callback.onSuccess("Successfully created " + savedCount[0] + " predefined food items");
                        } else {
                            callback.onSuccess("Created " + savedCount[0] + " items with " + hasError[0] + " errors");
                        }
                    }
                }

                @Override
                public void onError(Exception exception) {
                    hasError[0]++;
                    if (savedCount[0] + hasError[0] == totalItems) {
                        if (savedCount[0] > 0) {
                            callback.onSuccess("Created " + savedCount[0] + " items with " + hasError[0] + " errors");
                        } else {
                            callback.onError(exception);
                        }
                    }
                }
            });
        }
    }

    /**
     * Creates a LocalizedMenuItem instead of a regular FoodItem for better language support
     */
    private static FoodItem createLocalizedMenuItem(String id, String name, double price, 
                                                   String category, String imageUrl, 
                                                   boolean available, String description) {
        return new LocalizedMenuItem(
            id, name, price, category, imageUrl, available, description
        );
    }
} 