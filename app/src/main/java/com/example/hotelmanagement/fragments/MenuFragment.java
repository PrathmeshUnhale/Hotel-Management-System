package com.example.hotelmanagement.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.MenuPagerAdapter;
import com.example.hotelmanagement.database.FoodSQLiteHelper;
import com.example.hotelmanagement.models.FoodItem;
import com.example.hotelmanagement.models.LocalizedMenuItem;
import com.example.hotelmanagement.utils.LanguageChangeListener;
import com.example.hotelmanagement.utils.LanguageHelper;
import com.example.hotelmanagement.utils.ThemeHelper;
import com.example.hotelmanagement.utils.IndianFoodMenuGenerator;
import com.example.hotelmanagement.utils.FoodImageHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.example.hotelmanagement.utils.FoodMenuGenerator;
import com.example.hotelmanagement.utils.FoodImageDownloader;

/**
 * Fragment for displaying menu categories and items to customers.
 * This is READ-ONLY - customers cannot modify the menu.
 */
public class MenuFragment extends Fragment implements FoodCategoryFragment.MenuFragmentListener, LanguageChangeListener {

    private ViewPager2 viewPager;
    private TabLayout tabLayout;
    private MenuPagerAdapter pagerAdapter;
    private FoodSQLiteHelper databaseHelper;
    private String[] categories;
    private FloatingActionButton fabSettings;
    private static final String TAG = "MenuFragment";

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Initialize SQLite instead of Firebase
        databaseHelper = new FoodSQLiteHelper(requireContext());
        categories = getResources().getStringArray(R.array.food_categories);
        setHasOptionsMenu(true); // Enable options menu for this fragment
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (databaseHelper != null) {
            // Clean up all database listeners
            databaseHelper.removeAllListeners();
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_menu, container, false);
        
        // Initialize views
        initializeViews(view);
        
        // Force check for food items and ensure they exist
        forceLoadFoodItems();
        
        return view;
    }

    private void initializeViews(View view) {
        Toolbar toolbar = view.findViewById(R.id.toolbar);
        viewPager = view.findViewById(R.id.viewPager);
        tabLayout = view.findViewById(R.id.tabLayout);
        fabSettings = view.findViewById(R.id.fabSettings);
        
        setupViewPager();
        
        // Set up FAB click listener
        fabSettings.setOnClickListener(v -> showSettingsMenu());
    }

    private void setupViewPager() {
        try {
            // Create adapter with error handling
            pagerAdapter = new MenuPagerAdapter(requireActivity(), categories);
            
            // Set the MenuFragmentListener for each fragment
            for (int i = 0; i < pagerAdapter.getItemCount(); i++) {
                try {
                    FoodCategoryFragment fragment = (FoodCategoryFragment) pagerAdapter.createFragment(i);
                    fragment.setMenuListener(this);
                } catch (Exception e) {
                    System.out.println("Error setting listener for fragment at position " + i + ": " + e.getMessage());
                }
            }
            
            // Apply adapter to ViewPager2
            if (viewPager != null) {
                // Keep 2 pages in memory on each side for smooth scrolling
                viewPager.setOffscreenPageLimit(2);
                
                // Add custom page flip animation
                viewPager.setPageTransformer(new BookPageFlipTransformer());
                
                // Apply adapter to ViewPager
                viewPager.setAdapter(pagerAdapter);
                
                // Connect TabLayout with ViewPager2
                if (tabLayout != null) {
                    try {
                        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
                            if (position >= 0 && position < categories.length) {
                                tab.setText(categories[position]);
                            }
                        }).attach();
                    } catch (Exception e) {
                        System.out.println("Error setting up TabLayoutMediator: " + e.getMessage());
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("Critical error in setupViewPager: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Custom page transformer for book page flip animation effect
     */
    private static class BookPageFlipTransformer implements ViewPager2.PageTransformer {
        private static final float MIN_SCALE = 0.8f;
        private static final float MIN_ALPHA = 0.5f;
        
        @Override
        public void transformPage(@NonNull View page, float position) {
            int pageWidth = page.getWidth();
            
            // Set a large camera distance to make the 3D effect more subtle
            page.setCameraDistance(20000);
            
            if (position < -1) { // [-Infinity,-1)
                // This page is way off-screen to the left.
                page.setAlpha(0f);
                page.setRotationY(0f);
            } else if (position <= 0) { // [-1,0]
                // This page is moving/transitioning off-screen to the left.
                page.setAlpha(1.0f + position * 0.3f); // Fade out slightly
                
                // Set the origin of rotation to the right edge
                page.setPivotX(pageWidth);
                page.setPivotY(page.getHeight() / 2f);
                
                // Rotate the page
                page.setRotationY(90f * position);
                
                // Add a shadow effect as the page rotates
                page.setTranslationX(position * -30); // Slide slightly as it rotates
                
                // Counteract the default slide transition
                float scaleFactor = Math.max(MIN_SCALE, 1 - Math.abs(position) * 0.15f);
                page.setScaleX(scaleFactor);
                page.setScaleY(scaleFactor);
                
                // Add elevation for shadow effect
                page.setElevation(1f - position * 0.5f);
                
            } else if (position <= 1) { // (0,1]
                // This page is moving/transitioning in from the right.
                page.setAlpha(1.0f - position * 0.3f); // Fade in 
                
                // Set the origin of rotation to the left edge
                page.setPivotX(0);
                page.setPivotY(page.getHeight() / 2f);
                
                // Rotate the page
                page.setRotationY(-90f * position);
                
                // Add a shadow effect as the page rotates
                page.setTranslationX(position * 30); // Slide slightly as it rotates
                
                // Counteract the default slide transition
                float scaleFactor = Math.max(MIN_SCALE, 1 - Math.abs(position) * 0.15f);
                page.setScaleX(scaleFactor);
                page.setScaleY(scaleFactor);
                
                // Add elevation for shadow effect
                page.setElevation(position * 0.5f);
                
            } else { // (1,+Infinity]
                // This page is way off-screen to the right.
                page.setAlpha(0f);
                page.setRotationY(0f);
            }
        }
    }
    
    /**
     * Shows the settings menu
     */
    private void showSettingsMenu() {
        String[] options = new String[] {
                getString(R.string.theme_settings),
                getString(R.string.language_settings)
                // Removed "Add Predefined Food Items" option
        };
        
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        showThemeSettingsDialog();
                    } else if (which == 1) {
                        showLanguageSettingsDialog();
                    }
                })
                .show();
    }
    
    /**
     * Shows the theme settings dialog
     */
    private void showThemeSettingsDialog() {
        // Inflate the dialog layout
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_theme_settings, null);
        
        // Get the radio group
        RadioGroup radioGroupTheme = dialogView.findViewById(R.id.radioGroupTheme);
        RadioButton radioSystemDefault = dialogView.findViewById(R.id.radioSystemDefault);
        RadioButton radioLightTheme = dialogView.findViewById(R.id.radioLightTheme);
        RadioButton radioDarkTheme = dialogView.findViewById(R.id.radioDarkTheme);
        RadioButton radioAutoTime = dialogView.findViewById(R.id.radioAutoTime);
        
        // Set the current selection
        int currentThemeMode = ThemeHelper.getThemeMode(requireContext());
        switch (currentThemeMode) {
            case ThemeHelper.MODE_SYSTEM:
                radioSystemDefault.setChecked(true);
                break;
            case ThemeHelper.MODE_LIGHT:
                radioLightTheme.setChecked(true);
                break;
            case ThemeHelper.MODE_DARK:
                radioDarkTheme.setChecked(true);
                break;
            case ThemeHelper.MODE_AUTO_TIME:
                radioAutoTime.setChecked(true);
                break;
        }
        
        // Create and show the dialog
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.theme_settings)
                .setView(dialogView)
                .setPositiveButton(R.string.apply, (dialogInterface, i) -> {
                    // Get the selected theme mode
                    int selectedThemeMode;
                    int checkedRadioButtonId = radioGroupTheme.getCheckedRadioButtonId();
                    
                    if (checkedRadioButtonId == R.id.radioSystemDefault) {
                        selectedThemeMode = ThemeHelper.MODE_SYSTEM;
                    } else if (checkedRadioButtonId == R.id.radioLightTheme) {
                        selectedThemeMode = ThemeHelper.MODE_LIGHT;
                    } else if (checkedRadioButtonId == R.id.radioDarkTheme) {
                        selectedThemeMode = ThemeHelper.MODE_DARK;
                    } else if (checkedRadioButtonId == R.id.radioAutoTime) {
                        selectedThemeMode = ThemeHelper.MODE_AUTO_TIME;
                    } else {
                        // Default to system mode
                        selectedThemeMode = ThemeHelper.MODE_SYSTEM;
                    }
                    
                    // Apply the theme
                    ThemeHelper.setThemeMode(requireContext(), selectedThemeMode);
                })
                .setNegativeButton(R.string.cancel, null)
                .create();
                
        dialog.show();
    }
    
    /**
     * Shows the language settings dialog
     */
    private void showLanguageSettingsDialog() {
        // Inflate the dialog layout
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_language_settings, null);
        
        // Get the radio group
        RadioGroup radioGroupLanguage = dialogView.findViewById(R.id.radioGroupLanguage);
        RadioButton radioSystemLanguage = dialogView.findViewById(R.id.radioSystemLanguage);
        RadioButton radioEnglish = dialogView.findViewById(R.id.radioEnglish);
        RadioButton radioSpanish = dialogView.findViewById(R.id.radioSpanish);
        RadioButton radioFrench = dialogView.findViewById(R.id.radioFrench);
        RadioButton radioMarathi = dialogView.findViewById(R.id.radioMarathi);
        RadioButton radioHindi = dialogView.findViewById(R.id.radioHindi);
        
        // Set the current selection
        String currentLanguage = LanguageHelper.getLanguageCode(requireContext());
        switch (currentLanguage) {
            case LanguageHelper.LANGUAGE_SYSTEM:
                radioSystemLanguage.setChecked(true);
                break;
            case LanguageHelper.LANGUAGE_ENGLISH:
                radioEnglish.setChecked(true);
                break;
            case LanguageHelper.LANGUAGE_SPANISH:
                radioSpanish.setChecked(true);
                break;
            case LanguageHelper.LANGUAGE_FRENCH:
                radioFrench.setChecked(true);
                break;
            case LanguageHelper.LANGUAGE_MARATHI:
                radioMarathi.setChecked(true);
                break;
            case LanguageHelper.LANGUAGE_HINDI:
                radioHindi.setChecked(true);
                break;
        }
        
        // Create and show the dialog
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.language_settings)
                .setView(dialogView)
                .setPositiveButton(R.string.apply, (dialogInterface, i) -> {
                    // Get the selected language
                    String selectedLanguage;
                    int checkedRadioButtonId = radioGroupLanguage.getCheckedRadioButtonId();
                    
                    if (checkedRadioButtonId == R.id.radioSystemLanguage) {
                        selectedLanguage = LanguageHelper.LANGUAGE_SYSTEM;
                    } else if (checkedRadioButtonId == R.id.radioEnglish) {
                        selectedLanguage = LanguageHelper.LANGUAGE_ENGLISH;
                    } else if (checkedRadioButtonId == R.id.radioSpanish) {
                        selectedLanguage = LanguageHelper.LANGUAGE_SPANISH;
                    } else if (checkedRadioButtonId == R.id.radioFrench) {
                        selectedLanguage = LanguageHelper.LANGUAGE_FRENCH;
                    } else if (checkedRadioButtonId == R.id.radioMarathi) {
                        selectedLanguage = LanguageHelper.LANGUAGE_MARATHI;
                    } else if (checkedRadioButtonId == R.id.radioHindi) {
                        selectedLanguage = LanguageHelper.LANGUAGE_HINDI;
                    } else {
                        // Default to system language
                        selectedLanguage = LanguageHelper.LANGUAGE_SYSTEM;
                    }
                    
                    // Don't restart if the language is already set
                    if (currentLanguage.equals(selectedLanguage)) {
                        Toast.makeText(requireContext(), "Language already set to " + LanguageHelper.getLanguageName(requireContext()), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    
                    // Save the language preference
                    LanguageHelper.setLanguage(requireContext(), selectedLanguage);
                    
                    // Force clear adapter and fragments first
                    if (viewPager != null && pagerAdapter != null) {
                        try {
                            // Clear fragments
                            for (Fragment fragment : getChildFragmentManager().getFragments()) {
                                if (fragment instanceof FoodCategoryFragment) {
                                    ((FoodCategoryFragment) fragment).clearData();
                                }
                            }
                        } catch (Exception e) {
                            System.out.println("Error clearing fragments: " + e.getMessage());
                        }
                    }
                    
                    Toast.makeText(requireContext(), R.string.language_applied, Toast.LENGTH_LONG).show();
                    
                    // Use a Handler to give time for the language to be applied
                    new android.os.Handler().postDelayed(() -> {
                        try {
                            // Get the current activity
                            if (getActivity() != null) {
                                // Restart the activity to apply the language change
                                Intent intent = getActivity().getIntent();
                                getActivity().finish();
                                startActivity(intent);
                            }
                        } catch (Exception e) {
                            System.out.println("Error restarting activity: " + e.getMessage());
                            // Force a complete UI refresh as a fallback
                            onLanguageChanged();
                        }
                    }, 500);
                })
                .setNegativeButton(R.string.cancel, null)
                .create();
                
        dialog.show();
    }

    /**
     * Loads Indian food items to the database
     */
    private void loadIndianFoodItems() {
        // Using the SQLite helper instead of Firebase
        databaseHelper.add50IndianFoodItems(new FoodSQLiteHelper.FirebaseCallback<String>() {
            @Override
            public void onSuccess(String result) {                
                if (isAdded()) {
                    Toast.makeText(requireContext(), "Indian food items loaded!", Toast.LENGTH_SHORT).show();
                    
                    // Update the UI with new items
                    refreshMenu();
                }
            }
            
            @Override
            public void onError(Exception e) {
                if (isAdded()) {
                    Toast.makeText(requireContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    /**
     * Add Indian food items to the database
     */
    private void addIndianFoodItems() {
        // Using the SQLite helper instead of Firebase
        databaseHelper.add50IndianFoodItems(new FoodSQLiteHelper.FirebaseCallback<String>() {
                @Override
                public void onSuccess(String result) {
                    if (isAdded()) {
                        Toast.makeText(requireContext(), "Successfully added Indian food items", Toast.LENGTH_SHORT).show();
                        
                        // Update UI after adding items
                        refreshMenu();
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    if (isAdded()) {
                        Toast.makeText(requireContext(), 
                                "Error adding Indian food items: " + e.getMessage(), 
                                Toast.LENGTH_SHORT).show();
                    }
                }
            });
    }

    /**
     * Update food item images
     */
    private void updateFoodItemImages() {
        // Not applicable for SQLite, just refresh the menu
        refreshMenu();
    }

    // Implementing MenuFragmentListener interface
    @Override
    public void onEditFoodItem(FoodItem foodItem) {
        // Now we'll implement editing directly in the MenuFragment
        showEditFoodItemDialog(foodItem);
    }

    @Override
    public void onDeleteFoodItem(FoodItem foodItem) {
        // Now we'll implement deletion directly in the MenuFragment
        showDeleteFoodItemDialog(foodItem);
    }

    @Override
    public void onFoodItemDetails(FoodItem foodItem) {
        // This can still show details
        showFoodItemDetails(foodItem);
    }
    
    /**
     * Shows dialog to add a new food item
     */
    private void showAddFoodItemDialog() {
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
        String[] categories = getResources().getStringArray(R.array.food_categories);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_dropdown_item_1line, categories);
        spinnerCategory.setAdapter(adapter);
        spinnerCategory.setText(categories[0], false);

        // Build and show the dialog
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.add_food_item)
                .setView(dialogView)
                .setPositiveButton(R.string.apply, null) // Set to null to handle manually
                .setNegativeButton(R.string.cancel, null)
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
                    Toast.makeText(requireContext(), R.string.fill_required_fields, Toast.LENGTH_SHORT).show();
                    return;
                }

                double price;
                try {
                    price = Double.parseDouble(priceStr);
                } catch (NumberFormatException e) {
                    Toast.makeText(requireContext(), R.string.enter_valid_price, Toast.LENGTH_SHORT).show();
                    return;
                }

                // Check if a food item with the same name already exists
                databaseHelper.checkFoodItemNameExists(name, new FoodSQLiteHelper.FoodNameExistsCallback() {
                    @Override
                    public void onResult(boolean exists) {
                        if (exists) {
                            Toast.makeText(requireContext(), 
                                R.string.food_item_exists, 
                                Toast.LENGTH_LONG).show();
                            return;
                        }
                        
                        dialog.dismiss();

                        // Generate a unique ID for the food item
                        String id = UUID.randomUUID().toString();

                        // Save item without image
                        saveFoodItem(id, name, price, category, "", description, available);
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        Toast.makeText(requireContext(), 
                            getString(R.string.error_checking_duplicate, e.getMessage()), 
                            Toast.LENGTH_SHORT).show();
                    }
                });
            });
        });

        dialog.show();
    }

    /**
     * Shows dialog to edit an existing food item
     */
    private void showEditFoodItemDialog(FoodItem item) {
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
        String[] categories = getResources().getStringArray(R.array.food_categories);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_dropdown_item_1line, categories);
        spinnerCategory.setAdapter(adapter);

        // Fill in existing values
        etName.setText(item.getName());
        etPrice.setText(String.valueOf(item.getPrice()));
        etDescription.setText(item.getDescription());
        spinnerCategory.setText(item.getCategory(), false);
        switchAvailable.setChecked(item.isAvailable());

        // Build and show the dialog
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.edit_food_item)
                .setView(dialogView)
                .setPositiveButton(R.string.update, null) // Set to null to handle manually
                .setNegativeButton(R.string.cancel, null)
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
                    Toast.makeText(requireContext(), R.string.fill_required_fields, Toast.LENGTH_SHORT).show();
                    return;
                }

                double price;
                try {
                    price = Double.parseDouble(priceStr);
                } catch (NumberFormatException e) {
                    Toast.makeText(requireContext(), R.string.enter_valid_price, Toast.LENGTH_SHORT).show();
                    return;
                }

                // Check if name is changed and if it conflicts with another food item
                if (!name.equals(item.getName())) {
                    databaseHelper.checkFoodItemNameExists(name, new FoodSQLiteHelper.FoodNameExistsCallback() {
                        @Override
                        public void onResult(boolean exists) {
                            if (exists) {
                                Toast.makeText(requireContext(), 
                                    R.string.food_item_exists, 
                                    Toast.LENGTH_LONG).show();
                                return;
                            }
                            
                            // Name not in use, proceed with update
                            updateFoodItem(item.getId(), name, price, category, item.getImageUrl(), description, available);
                            dialog.dismiss();
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            Toast.makeText(requireContext(), 
                                getString(R.string.error_checking_duplicate, e.getMessage()), 
                                Toast.LENGTH_SHORT).show();
                        }
                    });
                } else {
                    // Name unchanged, no need to check for duplicates
                    updateFoodItem(item.getId(), name, price, category, item.getImageUrl(), description, available);
                    dialog.dismiss();
                }
            });
        });

        dialog.show();
    }
    
    /**
     * Shows dialog to confirm deletion of a food item
     */
    private void showDeleteFoodItemDialog(FoodItem item) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_food_item)
                .setMessage(getString(R.string.confirm_delete_food, item.getName()))
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    databaseHelper.deleteFoodItem(item.getId(), new FoodSQLiteHelper.FirebaseCallback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            Toast.makeText(requireContext(), 
                                    R.string.food_item_deleted, 
                                    Toast.LENGTH_SHORT).show();
                            
                            // Refresh all fragments
                            refreshMenu();
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            Toast.makeText(requireContext(), 
                                    getString(R.string.error_deleting_food_item, e.getMessage()), 
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
    
    /**
     * Saves a new food item to the database
     */
    private void saveFoodItem(String id, String name, double price, String category, 
                         String imageUrl, String description, boolean available) {
        FoodItem newItem = new LocalizedMenuItem(id, name, price, category, imageUrl, available, description);
        
        // Try with a different method signature - more likely to be saveFoodItem instead of addFoodItem
        databaseHelper.saveFoodItem(newItem, new FoodSQLiteHelper.FirebaseCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                Toast.makeText(requireContext(), 
                        R.string.food_item_added, 
                        Toast.LENGTH_SHORT).show();
                
                // Refresh all fragments
                refreshMenu();
            }
            
            @Override
            public void onError(Exception e) {
                Toast.makeText(requireContext(), 
                        getString(R.string.error_adding_food_item, e.getMessage()), 
                        Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    /**
     * Updates an existing food item in the database
     */
    private void updateFoodItem(String id, String name, double price, String category, 
                           String imageUrl, String description, boolean available) {
        FoodItem updatedItem = new LocalizedMenuItem(id, name, price, category, imageUrl, available, description);
        
        databaseHelper.updateFoodItem(updatedItem, new FoodSQLiteHelper.OnFoodItemUpdatedListener() {
            @Override
            public void onFoodItemUpdated(FoodItem foodItem) {
                Toast.makeText(requireContext(), 
                        R.string.food_item_updated, 
                        Toast.LENGTH_SHORT).show();
                
                // Refresh all fragments
                refreshMenu();
            }
            
            @Override
            public void onError(Exception e) {
                Toast.makeText(requireContext(), 
                        getString(R.string.error_updating_food_item, e.getMessage()), 
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Shows message directing the user to use Menu Management from Dashboard
     * This method is now obsolete as we handle operations directly in MenuFragment
     */
    private void showMenuManagementMessage() {
        // Instead of showing a message, just show the add/edit dialog
        // This is kept for compatibility
    }

    /**
     * Shows details about a food item for customers
     */
    private void showFoodItemDetails(FoodItem foodItem) {
        if (foodItem == null) return;
        
        // Create a custom dialog view
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_food_item_details, null);
        
        // Get views from the dialog layout
        ImageView imageFood = dialogView.findViewById(R.id.imageFoodDetail);
        TextView textName = dialogView.findViewById(R.id.textFoodNameDetail);
        TextView textPrice = dialogView.findViewById(R.id.textFoodPriceDetail);
        TextView textCategory = dialogView.findViewById(R.id.textFoodCategoryDetail);
        TextView textDescription = dialogView.findViewById(R.id.textFoodDescriptionDetail);
        MaterialButton btnAddToCart = dialogView.findViewById(R.id.btnAddToCart);
        
        // Use localized text if available
        String title, category, description;
        if (foodItem instanceof LocalizedMenuItem) {
            LocalizedMenuItem localizedItem = (LocalizedMenuItem) foodItem;
            title = localizedItem.getLocalizedName(requireContext());
            category = localizedItem.getLocalizedCategory(requireContext());
            description = localizedItem.getLocalizedDescription(requireContext());
        } else {
            title = foodItem.getName();
            category = foodItem.getCategory();
            description = foodItem.getDescription();
        }
        
        // Create an Indian Rupee formatter
        NumberFormat rupeeFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        rupeeFormat.setMaximumFractionDigits(0); // No decimal places for rupees
        
        // Set text values
        textName.setText(title);
        textPrice.setText(rupeeFormat.format(foodItem.getPrice()));
        textCategory.setText(category);
        textDescription.setText(description);
        
        // Hide the image view as per user's request
        if (imageFood != null) {
            imageFood.setVisibility(View.GONE);
        }
        
        // Create the dialog
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setView(dialogView)
                .setPositiveButton(R.string.close, null)
                .create();
                
        // Set Add to Cart button click listener
        if (btnAddToCart != null) {
            btnAddToCart.setOnClickListener(v -> {
                Toast.makeText(requireContext(), 
                        getString(R.string.added_to_cart, foodItem.getName()), 
                        Toast.LENGTH_SHORT).show();
                dialog.dismiss();
                
                // Here you would add logic to add the item to a cart
                // For example, call a method to add the item to a cart database
                // addToCart(foodItem);
            });
        }
        
        // Show the dialog
        dialog.show();
    }

    /**
     * Called when the app language has been changed
     */
    @Override
    public void onLanguageChanged() {
        System.out.println("====== LANGUAGE CHANGED IN MENU FRAGMENT ======");
        System.out.println("Current language: " + Locale.getDefault().getLanguage());
        
        // Reload the categories array with new language
        categories = getResources().getStringArray(R.array.food_categories);
        
        // Force reset language cache in all fragments
        try {
            for (Fragment fragment : getChildFragmentManager().getFragments()) {
                if (fragment instanceof FoodCategoryFragment) {
                    FoodCategoryFragment categoryFragment = (FoodCategoryFragment) fragment;
                    // Reset language cache, which forces a data refresh
                    categoryFragment.onLanguageChanged();
                }
            }
        } catch (Exception e) {
            System.out.println("Error resetting language cache in fragments: " + e.getMessage());
            e.printStackTrace();
        }
        
        // Force clear all existing data first
        clearAllFragmentData();
        
        // Create a completely new adapter with the updated language
        if (pagerAdapter != null) {
            // Force recreate the adapter to ensure fragments are recreated with new language
            pagerAdapter = new MenuPagerAdapter(requireActivity(), categories);
            viewPager.setAdapter(pagerAdapter);
            
            // Set the MenuFragmentListener for each fragment
            for (int i = 0; i < pagerAdapter.getItemCount(); i++) {
                try {
                    FoodCategoryFragment fragment = (FoodCategoryFragment) pagerAdapter.createFragment(i);
                    fragment.setMenuListener(this);
                } catch (Exception e) {
                    System.out.println("Error setting listener for fragment at position " + i + ": " + e.getMessage());
                }
            }
            
            // Update tab text with new language
            new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
                if (position >= 0 && position < categories.length) {
                    tab.setText(categories[position]);
                }
            }).attach();
        }
        
        // Delay the refresh to ensure UI has time to update
        new android.os.Handler().postDelayed(() -> {
            // Force reset all food category fragments
            try {
                for (Fragment fragment : getChildFragmentManager().getFragments()) {
                    if (fragment instanceof FoodCategoryFragment) {
                        FoodCategoryFragment categoryFragment = (FoodCategoryFragment) fragment;
                        // Force reload data with new language
                        categoryFragment.loadFoodItems();
                    }
                }
            } catch (Exception e) {
                System.out.println("Error reloading data in fragments: " + e.getMessage());
                e.printStackTrace();
            }
        }, 1000);
    }

    /**
     * Clear data from all child fragments
     */
    private void clearAllFragmentData() {
        if (getChildFragmentManager() != null) {
            Log.d(TAG, "Clearing data from all fragments");
            
            // First clear data from existing fragments
            for (Fragment fragment : getChildFragmentManager().getFragments()) {
                if (fragment instanceof FoodCategoryFragment) {
                    ((FoodCategoryFragment) fragment).clearData();
                    Log.d(TAG, "Cleared data from fragment: " + fragment.getClass().getSimpleName());
                }
            }
            
            // Reset the adapter
            if (viewPager != null) {
                try {
                    // Recreate and reset the adapter
                    pagerAdapter = new MenuPagerAdapter(requireActivity(), categories);
                    
                    // Set the MenuFragmentListener for each fragment
                    for (int i = 0; i < pagerAdapter.getItemCount(); i++) {
                        try {
                            FoodCategoryFragment fragment = (FoodCategoryFragment) pagerAdapter.createFragment(i);
                            fragment.setMenuListener(this);
                        } catch (Exception e) {
                            Log.e(TAG, "Error setting listener for fragment at position " + i + ": " + e.getMessage());
                        }
                    }
                    
                    // Apply the new adapter
                    viewPager.setAdapter(pagerAdapter);
                    
                    // Reconnect TabLayout
                    if (tabLayout != null) {
                        try {
                            TabLayoutMediator mediator = new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
                                if (position >= 0 && position < categories.length) {
                                    tab.setText(categories[position]);
                                }
                            });
                            
                            // Detach any existing mediator first
                            try {
                                mediator.detach();
                            } catch (Exception e) {
                                // Ignore, might not be attached yet
                            }
                            
                            // Attach the new mediator
                            mediator.attach();
                        } catch (Exception e) {
                            Log.e(TAG, "Error setting up TabLayoutMediator: " + e.getMessage());
                        }
                    }
                    
                    Log.d(TAG, "Successfully reset adapter and fragments");
                } catch (Exception e) {
                    Log.e(TAG, "Error recreating adapter: " + e.getMessage());
                }
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshMenu();
    }
    
    /**
     * Refreshes the menu by recreating the adapter and fragments
     */
    private void refreshMenu() {
        try {
            if (!isAdded()) {
                return;
            }
            
            Log.d(TAG, "Refreshing menu...");
            
            // Reload the categories array
            categories = getResources().getStringArray(R.array.food_categories);
            
            // Create a new adapter with the updated data
            if (pagerAdapter == null) {
                pagerAdapter = new MenuPagerAdapter(requireActivity(), categories);
                viewPager.setAdapter(pagerAdapter);
                
                // Link TabLayout with ViewPager2
                new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
                    if (position >= 0 && position < categories.length) {
                        tab.setText(categories[position]);
                    }
                }).attach();
                
                // Set listener for when pages are selected
                viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
                    @Override
                    public void onPageSelected(int position) {
                        super.onPageSelected(position);
                        Log.d(TAG, "Page selected: " + position);
                    }
                });
            }
            
            // Set a final timer to check if food items loaded successfully
            new android.os.Handler().postDelayed(this::checkForEmptyMenu, 5000);
            
        } catch (Exception e) {
            Log.e(TAG, "Error refreshing menu: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Check if the menu is empty after initial load and force reload if needed
     */
    private void checkForEmptyMenu() {
        if (!isAdded()) {
            return;
        }
        
        // Check if fragments are loaded properly
        boolean hasEmptyFragments = true;
        
        try {
            for (Fragment fragment : getChildFragmentManager().getFragments()) {
                if (fragment instanceof FoodCategoryFragment) {
                    FoodCategoryFragment categoryFragment = (FoodCategoryFragment) fragment;
                    if (categoryFragment.hasFoodItems()) {
                        // At least one category has food items
                        hasEmptyFragments = false;
                        break;
                    }
                }
            }
            
            if (hasEmptyFragments) {
                Log.d(TAG, "All menu categories appear to be empty. Forcing reload...");
                
                // Force create food items directly
                FoodSQLiteHelper foodHelper = new FoodSQLiteHelper(requireContext());
                foodHelper.createSampleFoodItems(new FoodSQLiteHelper.FirebaseCallback<String>() {
                    @Override
                    public void onSuccess(String result) {
                        // Then load all food items with a small delay to ensure database operations complete
                        requireView().postDelayed(() -> {
                            foodHelper.getAllFoodItems(new FoodSQLiteHelper.OnFoodItemsLoadedListener() {
                                @Override
                                public void onFoodItemsLoaded(List<FoodItem> updatedItems) {
                                    Log.d(TAG, "Loaded " + updatedItems.size() + " food items after adding samples");
                                    refreshMenu();
                                }
                                
                                @Override
                                public void onError(Exception e) {
                                    Log.e(TAG, "Error reloading items after adding samples", e);
                                }
                            });
                        }, 500);
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        Log.e(TAG, "Error adding sample items", e);
                    }
                });
            }
        } catch (Exception e) {
            Log.e(TAG, "Error checking for empty menu: " + e.getMessage());
        }
    }

    /**
     * Opens a dialog to allow the user to select a language.
     */
    private void openLanguageDialog() {
        // Get language names and codes
        String[] languages = getResources().getStringArray(R.array.languages);
        String[] languageCodes = getResources().getStringArray(R.array.language_codes);
        
        // Find current language index
        String currentLanguage = LanguageHelper.getLanguageCode(requireContext());
        int currentIndex = 0;
        for (int i = 0; i < languageCodes.length; i++) {
            if (languageCodes[i].equals(currentLanguage)) {
                currentIndex = i;
                break;
            }
        }
        
        // Initialize the language dialog
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.select_language)
                .setSingleChoiceItems(languages, currentIndex, (dialog1, which) -> {
                    String selectedLanguage = languageCodes[which];
                    
                    // If the same language is selected, no need to change
                    if (selectedLanguage.equals(currentLanguage)) {
                        dialog1.dismiss();
                        return;
                    }
                    
                    // Set the selected language
                    LanguageHelper.setLanguage(requireContext(), selectedLanguage);
                    
                    // Force clear all cached language data in LocalizedMenuItem instances
                    forceResetAllFoodItemLanguageCache();
                    
                    // Force clear adapter and fragments first
                    if (viewPager != null && pagerAdapter != null) {
                        try {
                            // Clear fragments
                            for (Fragment fragment : getChildFragmentManager().getFragments()) {
                                if (fragment instanceof FoodCategoryFragment) {
                                    ((FoodCategoryFragment) fragment).clearData();
                                }
                            }
                        } catch (Exception e) {
                            System.out.println("Error clearing fragments: " + e.getMessage());
                        }
                    }
                    
                    Toast.makeText(requireContext(), R.string.language_applied, Toast.LENGTH_LONG).show();
                    
                    // Use a Handler to give time for the language to be applied
                    new android.os.Handler().postDelayed(() -> {
                        try {
                            dialog1.dismiss();
                            
                            // Trigger complete recreation of the activity to apply the language change
                            if (getActivity() != null) {
                                Intent intent = getActivity().getIntent();
                                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                                getActivity().finish();
                                startActivity(intent);
                            } else {
                                // Fallback - force refresh the current UI
                                onLanguageChanged();
                            }
                        } catch (Exception e) {
                            System.out.println("Error restarting activity: " + e.getMessage());
                            e.printStackTrace();
                            // Force a complete UI refresh as a fallback
                            onLanguageChanged();
                        }
                    }, 500);
                })
                .setNegativeButton(R.string.cancel, null)
                .create();
                
        dialog.show();
    }
    
    /**
     * Force reset language cache in all loaded food items
     */
    private void forceResetAllFoodItemLanguageCache() {
        try {
            // First get all fragments
            for (Fragment fragment : getChildFragmentManager().getFragments()) {
                if (fragment instanceof FoodCategoryFragment) {
                    FoodCategoryFragment categoryFragment = (FoodCategoryFragment) fragment;
                    // The resetAllFoodItemLanguageCache() method no longer exists in SQLite version
                    // Just clear the fragment's data which is equivalent for SQLite implementation
                    categoryFragment.clearData();
                }
            }
            
            System.out.println("Forced reset of all food item language caches");
        } catch (Exception e) {
            System.out.println("Error resetting food item language cache: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Force load food items and ensure they exist in the database
     * Only Indian food items will be loaded
     */
    private void forceLoadFoodItems() {
        // Create a new instance of the FoodSQLiteHelper
        FoodSQLiteHelper foodHelper = new FoodSQLiteHelper(requireContext());
        
        // First clear all existing food items to ensure we only have Indian items
        foodHelper.clearAllFoodItems(new FoodSQLiteHelper.FirebaseCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                Log.d(TAG, "Successfully cleared all existing food items");
                
                // Now add Indian food items
                foodHelper.add50IndianFoodItems(new FoodSQLiteHelper.FirebaseCallback<String>() {
                    @Override
                    public void onSuccess(String result) {
                        Log.d(TAG, "Successfully added Indian food items: " + result);
                        
                        // Refresh the menu to display the newly added items
                        refreshMenu();
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        Log.e(TAG, "Error adding Indian food items", e);
                        
                        // Try again with createSampleItemsForCategory as a fallback
                        for (int i = 0; i < categories.length; i++) {
                            createSampleItemsForCategory(categories[i], i, categories.length);
                        }
                    }
                });
            }
            
            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error clearing food items", e);
                
                // Fallback to the original implementation if clearing fails
                foodHelper.getAllFoodItems(new FoodSQLiteHelper.OnFoodItemsLoadedListener() {
                    @Override
                    public void onFoodItemsLoaded(List<FoodItem> items) {
                        if (items == null || items.isEmpty()) {
                            // No items found, create Indian food items for each category
                            Log.d(TAG, "No food items found, creating Indian food items");
                            for (int i = 0; i < categories.length; i++) {
                                createSampleItemsForCategory(categories[i], i, categories.length);
                            }
                        } else {
                            // Items found
                            Log.d(TAG, "Found " + items.size() + " food items");
                            
                            // Attempt to replace existing items with Indian items
                            foodHelper.add50IndianFoodItems(new FoodSQLiteHelper.FirebaseCallback<String>() {
                                @Override
                                public void onSuccess(String result) {
                                    Log.d(TAG, "Added Indian food items to existing items");
                                    refreshMenu();
                                }
                                
                                @Override
                                public void onError(Exception e) {
                                    Log.e(TAG, "Error adding Indian food items to existing items", e);
                                    refreshMenu();
                                }
                            });
                        }
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        Log.e(TAG, "Error loading food items", e);
                        
                        // Still try to create Indian food items
                        for (int i = 0; i < categories.length; i++) {
                            createSampleItemsForCategory(categories[i], i, categories.length);
                        }
                    }
                });
            }
        });
    }
    
    /**
     * Create sample items for a specific category
     */
    private void createSampleItemsForCategory(String category, int index, int total) {
        FoodSQLiteHelper foodHelper = new FoodSQLiteHelper(requireContext());
        
        // Use add50IndianFoodItems to ensure only Indian food items are created
        foodHelper.add50IndianFoodItems(new FoodSQLiteHelper.FirebaseCallback<String>() {
            @Override
            public void onSuccess(String result) {
                Log.d(TAG, "Created Indian food items for category: " + category);
                
                // Refresh menu after creating items
                if (index == total - 1) {
                    refreshMenu();
                }
            }
            
            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error creating Indian food items for category: " + category, e);
            }
        });
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
        inflater.inflate(R.menu.menu_fragment_options, menu);
        super.onCreateOptionsMenu(menu, inflater);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_refresh_images) {
            refreshMenu();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /**
     * Shows the update result to the user
     */
    private void showUpdateResult(final String message) {
        if (getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            });
        }
    }

    /**
     * Reload the menu with fresh data from SQLite
     */
    private void reloadMenu() {
        try {
            if (!isAdded()) {
                return;
            }
            
            Log.d(TAG, "Reloading menu with fresh data...");
            
            // Force clear all cached language data in LocalizedMenuItem instances
            forceResetAllFoodItemLanguageCache();
            
            // Clear fragments
            clearAllFragmentData();
            
            // Force load food items from SQLite
            forceLoadFoodItems();
            
            // Refresh the UI
            refreshMenu();
            
        } catch (Exception e) {
            Log.e(TAG, "Error reloading menu: " + e.getMessage());
            e.printStackTrace();
        }
    }
} 