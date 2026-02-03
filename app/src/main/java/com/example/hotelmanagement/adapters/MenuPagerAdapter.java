package com.example.hotelmanagement.adapters;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.example.hotelmanagement.fragments.FoodCategoryFragment;

import java.util.ArrayList;
import java.util.List;

public class MenuPagerAdapter extends FragmentStateAdapter {
    
    private final String[] categories;
    private final List<FoodCategoryFragment> fragmentCache = new ArrayList<>();
    
    public MenuPagerAdapter(@NonNull FragmentActivity fragmentActivity, String[] categories) {
        super(fragmentActivity);
        this.categories = categories;
        
        // Initialize the fragment cache
        resetFragmentCache();
    }
    
    /**
     * Reset the fragment cache - used when adapter is reapplied
     */
    private void resetFragmentCache() {
        fragmentCache.clear();
        for (int i = 0; i < categories.length; i++) {
            fragmentCache.add(null);
        }
    }
    
    @NonNull
    @Override
    public Fragment createFragment(int position) {
        // Return a new fragment instance for the given category
        if (position < 0 || position >= categories.length) {
            // Safety check to prevent index out of bounds
            return new FoodCategoryFragment();
        }
        
        if (fragmentCache.get(position) == null) {
            fragmentCache.set(position, FoodCategoryFragment.newInstance(categories[position]));
        }
        return fragmentCache.get(position);
    }
    
    @Override
    public int getItemCount() {
        return categories.length;
    }
    
    /**
     * Refreshes all fragments in the cache
     */
    public void refreshAllFragments() {
        for (FoodCategoryFragment fragment : fragmentCache) {
            if (fragment != null) {
                fragment.loadFoodItems();
            }
        }
    }
} 