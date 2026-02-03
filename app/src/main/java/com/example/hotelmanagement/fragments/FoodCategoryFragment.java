package com.example.hotelmanagement.fragments;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.ReadOnlyFoodAdapter;
import com.example.hotelmanagement.database.FoodSQLiteHelper;
import com.example.hotelmanagement.models.FoodItem;
import com.example.hotelmanagement.models.LocalizedMenuItem;
import com.example.hotelmanagement.utils.LanguageChangeListener;

import java.util.ArrayList;
import java.util.List;

public class FoodCategoryFragment extends Fragment implements ReadOnlyFoodAdapter.OnFoodItemClickListener, LanguageChangeListener {

    private static final String ARG_CATEGORY = "category";

    private String category;
    private RecyclerView recyclerView;
    private TextView emptyView;
    private ProgressBar loadingProgressBar;
    private ReadOnlyFoodAdapter adapter;
    private FoodSQLiteHelper databaseHelper;
    private List<FoodItem> foodItems;
    private MenuFragmentListener menuListener;

    public interface MenuFragmentListener {
        void onEditFoodItem(FoodItem foodItem);
        void onDeleteFoodItem(FoodItem foodItem);
        void onFoodItemDetails(FoodItem foodItem);
    }

    public FoodCategoryFragment() {
        // Required empty public constructor
    }

    public static FoodCategoryFragment newInstance(String category) {
        FoodCategoryFragment fragment = new FoodCategoryFragment();
        Bundle args = new Bundle();
        args.putString(ARG_CATEGORY, category);
        fragment.setArguments(args);
        return fragment;
    }

    public void setMenuListener(MenuFragmentListener listener) {
        this.menuListener = listener;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            category = getArguments().getString(ARG_CATEGORY);
        }
        databaseHelper = new FoodSQLiteHelper(requireContext());
        foodItems = new ArrayList<>();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_food_category, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        recyclerView = view.findViewById(R.id.recyclerView);
        emptyView = view.findViewById(R.id.emptyView);
        loadingProgressBar = view.findViewById(R.id.loadingProgressBar);
        
        adapter = new ReadOnlyFoodAdapter(requireContext(), foodItems, this);
        recyclerView.setAdapter(adapter);
        
        // Show progress indicator
        showLoading(true);
        
        // Load data
        loadFoodItems();
    }

    /**
     * Refresh the food items when language changes
     */
    @Override
    public void onLanguageChanged() {
        System.out.println("===== FoodCategoryFragment: Language changed =====");
        System.out.println("Current category: " + category);
        System.out.println("Current language: " + java.util.Locale.getDefault().getLanguage());
        
        // Update empty view text
        if (emptyView != null) {
            emptyView.setText(R.string.no_items_in_category);
        }
        
        // Clear adapter first to avoid showing items in previous language
        if (adapter != null) {
            adapter.updateData(new ArrayList<>());
        }
        
        // Show loading indicator
        showLoading(true);
        
        // Clean up existing data and listeners
        clearData();
        
        // Wait a bit before reloading to ensure language change is applied
        new android.os.Handler().postDelayed(() -> {
            if (isAdded()) {
                // Reload data with new language settings
                loadFoodItemsByCategory();
            }
        }, 500);
    }

    /**
     * Load food items for this category directly, preventing duplicates
     */
    private void loadFoodItemsByCategory() {
        try {
            // Show loading state
            showLoading(true);
            
            System.out.println("=====================================================");
            System.out.println("Loading food items for category: '" + category + "'");
            System.out.println("Fragment ID: " + this.hashCode());
            System.out.println("Is fragment added to activity: " + isAdded());
            System.out.println("Current language: " + java.util.Locale.getDefault().getLanguage());
            System.out.println("=====================================================");
            
            // Remove any existing listener first to prevent duplicates
            if (databaseHelper != null) {
                databaseHelper.removeCategoryItemsListener(category);
            }
            
            // Get food items by category directly
            databaseHelper.getFoodItemsByCategory(category, new FoodSQLiteHelper.OnFoodItemsLoadedListener() {
                @Override
                public void onFoodItemsLoaded(List<FoodItem> items) {
                    if (isAdded()) {
                        System.out.println("Received " + (items != null ? items.size() : 0) + " items for category: " + category);
                        foodItems = items != null ? items : new ArrayList<>();
                        updateAdapterSafely(foodItems);
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    System.out.println("Error loading items: " + e.getMessage());
                    if (isAdded()) {
                        updateAdapterSafely(new ArrayList<>());
                    }
                }
            });
        } catch (Exception e) {
            System.out.println("Critical error in loadFoodItemsByCategory for '" + category + "': " + e.getMessage());
            e.printStackTrace();
            if (isAdded()) {
                updateAdapterSafely(new ArrayList<>());
            }
        }
    }

    /**
     * Load food items for this category
     */
    public void loadFoodItems() {
        try {
            // Show loading state
            showLoading(true);
            
            // Better debug logging
            Log.d("FoodCategoryFragment", "=====================================================");
            Log.d("FoodCategoryFragment", "Loading food items for category: '" + category + "'");
            Log.d("FoodCategoryFragment", "Fragment ID: " + this.hashCode());
            Log.d("FoodCategoryFragment", "Is fragment added to activity: " + isAdded());
            Log.d("FoodCategoryFragment", "Current language: " + java.util.Locale.getDefault().getLanguage());
            Log.d("FoodCategoryFragment", "=====================================================");
            
            // For SQLite, we can just load items by category directly
            databaseHelper.getFoodItemsByCategory(category, new FoodSQLiteHelper.OnFoodItemsLoadedListener() {
                @Override
                public void onFoodItemsLoaded(List<FoodItem> items) {
                    if (isAdded()) {
                        Log.d("FoodCategoryFragment", "Loaded " + (items != null ? items.size() : 0) + " items for category: " + category);
                        
                        if (items != null && !items.isEmpty()) {
                            // Items found, update the UI
                            foodItems = items;
                            updateAdapterSafely(foodItems);
                        } else {
                            // If no items found for this category, create sample data
                            Log.d("FoodCategoryFragment", "No items found for category: " + category + ". Ensuring defaults exist...");
                            
                            // Use the database helper to create sample items
                            databaseHelper.createSampleFoodItems(new FoodSQLiteHelper.FirebaseCallback<String>() {
                                @Override
                                public void onSuccess(String result) {
                                    // Retry after sample data is created
                                    if (isAdded()) {
                                        // Reload data after a short delay
                                        new android.os.Handler().postDelayed(() -> {
                                            loadFoodItemsByCategory();
                                        }, 500);
                                    }
                                }
                                
                                @Override
                                public void onError(Exception e) {
                                    Log.e("FoodCategoryFragment", "Error creating sample items", e);
                                    updateAdapterSafely(new ArrayList<>());
                                }
                            });
                        }
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    if (isAdded()) {
                        Log.e("FoodCategoryFragment", "Error loading food items", e);
                        updateAdapterSafely(new ArrayList<>());
                    }
                }
            });
        } catch (Exception e) {
            Log.e("FoodCategoryFragment", "Critical error in loadFoodItems", e);
            if (isAdded()) {
                updateAdapterSafely(new ArrayList<>());
            }
        }
    }

    /**
     * Update the adapter safely on the main thread
     */
    private void updateAdapterSafely(List<FoodItem> items) {
        if (isAdded()) {
            // Ensure we're on the main thread
            requireActivity().runOnUiThread(() -> {
                // Hide loading indicator
                showLoading(false);
                
                // Apply new data to adapter
                if (adapter != null) {
                    adapter.updateData(items);
                }
                
                // Update empty view visibility
                updateEmptyViewVisibility();
            });
        }
    }

    /**
     * Show or hide the loading indicator
     */
    private void showLoading(boolean isLoading) {
        if (loadingProgressBar != null) {
            loadingProgressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        }
    }

    /**
     * Update the empty view visibility based on item count
     */
    private void updateEmptyViewVisibility() {
        if (emptyView != null && adapter != null) {
            emptyView.setVisibility(adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
        }
    }

    @Override
    public void onItemClick(FoodItem foodItem) {
        if (menuListener != null) {
            menuListener.onFoodItemDetails(foodItem);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        // Clean up any listeners
        clearData();
    }

    /**
     * Clear all data and listeners
     */
    public void clearData() {
        if (databaseHelper != null) {
            databaseHelper.removeCategoryItemsListener(category);
        }
        if (adapter != null) {
            adapter.updateData(new ArrayList<>());
        }
    }

    /**
     * Check if the fragment has food items loaded
     */
    public boolean hasFoodItems() {
        return adapter != null && adapter.getItemCount() > 0;
    }

    /**
     * Force refresh of food items
     */
    public void forceRefreshFoodItems() {
        if (isAdded()) {
            clearData();
            showLoading(true);
            loadFoodItems();
        }
    }
} 