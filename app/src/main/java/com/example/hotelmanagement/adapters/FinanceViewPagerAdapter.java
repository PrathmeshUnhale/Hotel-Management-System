package com.example.hotelmanagement.adapters;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.example.hotelmanagement.fragments.FinanceFragment;
import com.example.hotelmanagement.fragments.FoodBillsFragment;
import com.example.hotelmanagement.fragments.RoomBillsFragment;

public class FinanceViewPagerAdapter extends FragmentStateAdapter {

    private static final int NUM_TABS = 3;
    
    public static final int TAB_OVERALL = 0;
    public static final int TAB_FOOD_BILLS = 1;
    public static final int TAB_ROOM_BILLS = 2;

    public FinanceViewPagerAdapter(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case TAB_OVERALL:
                return new FinanceFragment();
            case TAB_FOOD_BILLS:
                return new FoodBillsFragment();
            case TAB_ROOM_BILLS:
                return new RoomBillsFragment();
            default:
                return new FinanceFragment();
        }
    }

    @Override
    public int getItemCount() {
        return NUM_TABS;
    }
} 