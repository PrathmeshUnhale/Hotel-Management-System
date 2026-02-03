package com.example.hotelmanagement.activities;

import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.NotificationsAdapter;
import com.example.hotelmanagement.firebase.FoodOrderFirebaseHelper;
import com.example.hotelmanagement.models.OrderNotification;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class StaffNotificationsActivity extends AppCompatActivity {
    private RecyclerView notificationsRecyclerView;
    private TextView emptyView;
    private SwipeRefreshLayout swipeRefreshLayout;
    private String staffId;
    private NotificationsAdapter adapter;
    private List<Map<String, Object>> notificationMaps = new ArrayList<>();
    private FoodOrderFirebaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_notifications);

        // Get staff ID from intent
        staffId = getIntent().getStringExtra("staffId");
        if (staffId == null) {
            Toast.makeText(this, "Error: Staff ID not provided", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize database helper
        dbHelper = new FoodOrderFirebaseHelper(this);

        // Set up toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Notifications");
        }

        // Initialize views
        notificationsRecyclerView = findViewById(R.id.notificationsRecyclerView);
        emptyView = findViewById(R.id.emptyView);
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout);

        // Set up RecyclerView
        notificationsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NotificationsAdapter(this, notificationMaps, notification -> {
            // Mark notification as read when clicked
            String notificationId = (String) notification.get("id");
            dbHelper.markNotificationAsRead(notificationId, () -> {
                notification.put("read", true);
                adapter.notifyDataSetChanged();
                Toast.makeText(this, "Marked as read", Toast.LENGTH_SHORT).show();
            });
        });
        notificationsRecyclerView.setAdapter(adapter);

        // Set up swipe refresh
        swipeRefreshLayout.setOnRefreshListener(this::loadNotifications);

        // Load notifications
        loadNotifications();
    }

    private void loadNotifications() {
        dbHelper.getStaffNotifications(staffId, new FoodOrderFirebaseHelper.FirebaseCallback<List<OrderNotification>>() {
            @Override
            public void onSuccess(List<OrderNotification> notifications) {
                notificationMaps.clear();
                
                if (notifications.isEmpty()) {
                    emptyView.setVisibility(View.VISIBLE);
                    notificationsRecyclerView.setVisibility(View.GONE);
                } else {
                    // Convert OrderNotification objects to Map objects for the adapter
                    for (OrderNotification notification : notifications) {
                        Map<String, Object> notificationMap = new HashMap<>();
                        notificationMap.put("id", notification.getId());
                        notificationMap.put("message", notification.getMessage());
                        notificationMap.put("timestamp", notification.getTimestamp());
                        notificationMap.put("read", notification.isRead());
                        notificationMaps.add(notificationMap);
                    }
                    
                    emptyView.setVisibility(View.GONE);
                    notificationsRecyclerView.setVisibility(View.VISIBLE);
                    adapter.notifyDataSetChanged();
                }

                swipeRefreshLayout.setRefreshing(false);
            }
            
            @Override
            public void onError(Exception exception) {
                Toast.makeText(StaffNotificationsActivity.this, "Error loading notifications: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
                swipeRefreshLayout.setRefreshing(false);
            }
        });
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
} 