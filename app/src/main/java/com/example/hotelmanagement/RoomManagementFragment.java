package com.example.hotelmanagement;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.cardview.widget.CardView;

import com.example.hotelmanagement.activities.AdminLoginActivity;
import com.example.hotelmanagement.database.AdminRoomDBHelper;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.utils.ColorTemplate;

import java.util.ArrayList;
import java.util.List;

public class RoomManagementFragment extends Fragment {

    private AdminRoomDBHelper dbHelper;
    private TextView totalRoomsText, occupiedRoomsText, availableRoomsText;
    private TextView todayCheckInsText, todayCheckOutsText;
    private PieChart roomOccupancyChart;
    
    // Shared preferences constants for admin login
    private static final String PREF_NAME = "AdminLoginPrefs";
    private static final String KEY_IS_LOGGED_IN = "isAdminLoggedIn";

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                           Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_room_management, container, false);
        
        // Check if user is authenticated as admin
        if (!isAdminLoggedIn()) {
            // Redirect to admin login
            redirectToAdminLogin();
            // Return an empty view since we're redirecting
            return view;
        }
        
        initializeViews(view);
        setupCharts();
        updateDashboardData();
        
        return view;
    }

    /**
     * Check if admin is logged in
     * @return true if admin is logged in, false otherwise
     */
    private boolean isAdminLoggedIn() {
        SharedPreferences prefs = requireActivity().getSharedPreferences(PREF_NAME, AppCompatActivity.MODE_PRIVATE);
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false);
    }
    
    /**
     * Redirect to admin login activity
     */
    private void redirectToAdminLogin() {
        Intent intent = new Intent(requireActivity(), AdminLoginActivity.class);
        startActivity(intent);
        // Show a toast message about the redirect
        Toast.makeText(requireContext(), 
                "Room management requires admin authentication", 
                Toast.LENGTH_LONG).show();
    }

    private void initializeViews(View view) {
        dbHelper = new AdminRoomDBHelper(getContext());
        
        totalRoomsText = view.findViewById(R.id.total_rooms_text);
        occupiedRoomsText = view.findViewById(R.id.occupied_rooms_text);
        availableRoomsText = view.findViewById(R.id.available_rooms_text);
        todayCheckInsText = view.findViewById(R.id.today_checkins_text);
        todayCheckOutsText = view.findViewById(R.id.today_checkouts_text);
        roomOccupancyChart = view.findViewById(R.id.room_occupancy_chart);
    }

    private void setupCharts() {
        roomOccupancyChart.getDescription().setEnabled(false);
        roomOccupancyChart.setDrawHoleEnabled(true);
        roomOccupancyChart.setHoleColor(android.R.color.white);
        roomOccupancyChart.setTransparentCircleRadius(60f);
        roomOccupancyChart.setHoleRadius(58f);
        roomOccupancyChart.setDrawCenterText(true);
        roomOccupancyChart.setCenterText("Room\nOccupancy");
    }

    private void updateDashboardData() {
        // Get statistics from admin database
        int totalRooms = dbHelper.getTotalRoomsCount();
        int occupiedRooms = dbHelper.getOccupiedRoomsCount();
        int availableRooms = dbHelper.getAvailableRoomsCount();
        
        // Get today's check-ins and check-outs from database
        int todayCheckouts = dbHelper.getTodayCheckOutsCount();
        int todayBookings = dbHelper.getTodayCheckInsCount();

        // Update TextViews
        totalRoomsText.setText(String.valueOf(totalRooms));
        occupiedRoomsText.setText(String.valueOf(occupiedRooms));
        availableRoomsText.setText(String.valueOf(availableRooms));
        todayCheckInsText.setText(String.valueOf(todayBookings));
        todayCheckOutsText.setText(String.valueOf(todayCheckouts));

        // Update pie chart
        updateOccupancyChart(occupiedRooms, availableRooms);
    }

    private void updateOccupancyChart(int occupied, int available) {
        List<PieEntry> entries = new ArrayList<>();
        entries.add(new PieEntry(occupied, "Occupied"));
        entries.add(new PieEntry(available, "Available"));

        PieDataSet dataSet = new PieDataSet(entries, "Room Status");
        dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
        dataSet.setValueTextSize(14f);

        PieData data = new PieData(dataSet);
        roomOccupancyChart.setData(data);
        roomOccupancyChart.invalidate();
    }

    @Override
    public void onResume() {
        super.onResume();
        
        // Check admin authentication on resume as well
        if (!isAdminLoggedIn()) {
            redirectToAdminLogin();
            return;
        }
        
        // Update data from admin-only database
        updateDashboardData();
    }
} 