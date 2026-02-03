package com.example.hotelmanagement.activities;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.example.hotelmanagement.FoodInventoryFragment;
import com.example.hotelmanagement.FoodOrdersFragment;
import com.example.hotelmanagement.R;
import com.example.hotelmanagement.firebase.FoodOrderFirebaseHelper;
import com.example.hotelmanagement.fragments.FoodItemsFragment;
import com.example.hotelmanagement.managers.TableRoomManager;
import com.example.hotelmanagement.models.FoodOrderModel;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.firebase.Timestamp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class FoodManagementActivity extends AppCompatActivity {
    private TabLayout tabLayout;
    private ViewPager2 viewPager;
    private FloatingActionButton fabProcessPayment;
    private String[] tabTitles = {"Inventory", "Food Items", "Orders"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_food_management);

        // Set title
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Food Management");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // Initialize views
        tabLayout = findViewById(R.id.tabLayout);
        viewPager = findViewById(R.id.viewPager);
        fabProcessPayment = findViewById(R.id.fabProcessPayment);

        // Setup ViewPager
        setupViewPager();

        // Connect TabLayout with ViewPager
        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            tab.setText(tabTitles[position]);
        }).attach();
        
        // Set up process payment FAB
        if (fabProcessPayment != null) {
            fabProcessPayment.setOnClickListener(v -> {
                Intent intent = new Intent(FoodManagementActivity.this, ProcessFoodPaymentActivity.class);
                startActivity(intent);
            });
        }

        // Force initialize Firebase and perform a full sync
        initializeFirebase();
    }

    private void setupViewPager() {
        FoodPagerAdapter adapter = new FoodPagerAdapter(this);
        viewPager.setAdapter(adapter);
    }

    private class FoodPagerAdapter extends FragmentStateAdapter {
        public FoodPagerAdapter(FragmentActivity fragmentActivity) {
            super(fragmentActivity);
        }

        @Override
        public int getItemCount() {
            return tabTitles.length;
        }

        @Override
        public Fragment createFragment(int position) {
            switch (position) {
                case 0:
                    return new FoodInventoryFragment();
                case 1:
                    return new FoodItemsFragment();
                case 2:
                    return new FoodOrdersFragment();
                default:
                    return new FoodInventoryFragment();
            }
        }
    }

    /**
     * Initialize Firebase tables and rooms and ensure data consistency
     */
    private void initializeFirebase() {
        Log.d("FoodManagementActivity", "Initializing Firebase data");
        
        // Get the application context
        Context context = getApplicationContext();
        
        // Initialize TableRoomManager
        TableRoomManager tableRoomManager = TableRoomManager.getInstance(context);
        
        // First, initialize Firebase tables and rooms
        tableRoomManager.initializeFirebaseTablesAndRooms();

        // Then perform a full sync with a callback
        tableRoomManager.syncWithFirestore(new TableRoomManager.OnSyncCompleteListener() {
            @Override
            public void onSyncComplete() {
                Log.d("FoodManagementActivity", "Firebase initialization and sync complete");
                
                // After sync, create test orders if needed
                checkAndCreateTestOrders();
                
                // Select the Orders tab if it's not already selected
                if (viewPager != null && viewPager.getCurrentItem() != 2) {
                    viewPager.postDelayed(() -> viewPager.setCurrentItem(2), 500);
                }
            }
        });
    }

    /**
     * Check if there are any orders, and if not, create test orders
     */
    private void checkAndCreateTestOrders() {
        FoodOrderFirebaseHelper firebaseHelper = new FoodOrderFirebaseHelper(this);
        
        firebaseHelper.getAllOrders(new FoodOrderFirebaseHelper.OnOrdersLoadedListener() {
            @Override
            public void onOrdersLoaded(List<FoodOrderModel> orders) {
                if (orders == null || orders.isEmpty()) {
                    Log.d("FoodManagementActivity", "No orders found. Creating test orders.");
                    createTestOrders();
                } else {
                    Log.d("FoodManagementActivity", "Found " + orders.size() + " existing orders.");
                }
            }
            
            @Override
            public void onError(Exception e) {
                Log.e("FoodManagementActivity", "Error checking for orders: " + e.getMessage());
                createTestOrders();
            }
        });
    }
    
    /**
     * Create test orders for demonstration purposes
     */
    private void createTestOrders() {
        Log.d("FoodManagementActivity", "Creating test orders for demo");
        FoodOrderFirebaseHelper firebaseHelper = new FoodOrderFirebaseHelper(this);
        
        // Create a pending order for kitchen staff
        FoodOrderModel pendingOrder = new FoodOrderModel();
        pendingOrder.setOrderId(UUID.randomUUID().toString());
        pendingOrder.setTableNumber("T1");
        pendingOrder.setStatus("PENDING");
        pendingOrder.setOrderTime(Timestamp.now());
        pendingOrder.setWaiterName("Test Waiter");
        pendingOrder.setWaiterId("testwaiter123");
        pendingOrder.setTotalAmount(25.99);
        
        // Create test items
        List<Map<String, Object>> pendingItems = new ArrayList<>();
        
        Map<String, Object> item1 = new HashMap<>();
        item1.put("name", "Test Pizza");
        item1.put("price", 15.99);
        item1.put("quantity", 1);
        pendingItems.add(item1);
        
        Map<String, Object> item2 = new HashMap<>();
        item2.put("name", "Test Soda");
        item2.put("price", 5.0);
        item2.put("quantity", 2);
        pendingItems.add(item2);
        
        pendingOrder.setItems(pendingItems);
        
        // Create a ready order for hospitality staff
        FoodOrderModel readyOrder = new FoodOrderModel();
        readyOrder.setOrderId(UUID.randomUUID().toString());
        readyOrder.setTableNumber("T2");
        readyOrder.setStatus("READY");
        readyOrder.setOrderTime(Timestamp.now());
        readyOrder.setWaiterName("Test Waiter");
        readyOrder.setWaiterId("testwaiter123");
        readyOrder.setTotalAmount(34.99);
        
        // Create test items for the ready order
        List<Map<String, Object>> readyItems = new ArrayList<>();
        
        Map<String, Object> readyItem1 = new HashMap<>();
        readyItem1.put("name", "Test Burger");
        readyItem1.put("price", 20.99);
        readyItem1.put("quantity", 1);
        readyItems.add(readyItem1);
        
        Map<String, Object> readyItem2 = new HashMap<>();
        readyItem2.put("name", "Test Ice Cream");
        readyItem2.put("price", 7.0);
        readyItem2.put("quantity", 2);
        readyItems.add(readyItem2);
        
        readyOrder.setItems(readyItems);
        
        // Create orders in Firebase
        firebaseHelper.createOrder(pendingOrder, new FoodOrderFirebaseHelper.FirebaseCallback<String>() {
            @Override
            public void onSuccess(String result) {
                Log.d("FoodManagementActivity", "Created test PENDING order: " + result);
                
                // Create the READY order after the first one is created
                firebaseHelper.createOrder(readyOrder, new FoodOrderFirebaseHelper.FirebaseCallback<String>() {
                    @Override
                    public void onSuccess(String result) {
                        Log.d("FoodManagementActivity", "Created test READY order: " + result);
                    }
                    
                    @Override
                    public void onError(Exception exception) {
                        Log.e("FoodManagementActivity", "Error creating READY order: " + exception.getMessage());
                    }
                });
            }
            
            @Override
            public void onError(Exception exception) {
                Log.e("FoodManagementActivity", "Error creating PENDING order: " + exception.getMessage());
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
} 