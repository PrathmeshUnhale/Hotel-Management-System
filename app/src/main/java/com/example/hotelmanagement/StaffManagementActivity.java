package com.example.hotelmanagement;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.example.hotelmanagement.fragments.StaffListFragment;
import com.example.hotelmanagement.fragments.AddStaffFragment;
import com.example.hotelmanagement.fragments.AttendanceFragment;
import com.example.hotelmanagement.fragments.LeaveManagementFragment;
import com.example.hotelmanagement.fragments.MyLeavesFragment;
import com.example.hotelmanagement.fragments.PayrollFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.database.FirebaseDatabase;

public class StaffManagementActivity extends AppCompatActivity 
        implements BottomNavigationView.OnNavigationItemSelectedListener {

    private BottomNavigationView bottomNav;
    private static final String TAG = "StaffManagementActivity";
    private boolean isAdmin = true; // Default to admin view, should be set from intent

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_management);

        // Get user role from intent
        boolean openLeaveManagement = false;
        if (getIntent() != null && getIntent().getExtras() != null) {
            isAdmin = getIntent().getBooleanExtra("isAdmin", true);
            openLeaveManagement = getIntent().getBooleanExtra("openLeaveManagement", false);
        }

        // Initialize Firebase if needed
        try {
            FirebaseDatabase.getInstance().setPersistenceEnabled(true);
        } catch (Exception e) {
            // Already initialized, ignore
        }

        // Setup action bar
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Staff Management");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        setupViews();
        
        // Load appropriate fragment
        if (openLeaveManagement) {
            loadLeaveManagementFragment();
        } else {
            loadFragment(new StaffListFragment()); // Load default fragment
        }
    }

    private void setupViews() {
        bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setOnNavigationItemSelectedListener(this);
    }

    @SuppressLint("NonConstantResourceId")
    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int itemId = item.getItemId();
        String title = "Staff Management";
        
        if (itemId == R.id.nav_staff_list) {
            loadFragment(new StaffListFragment());
            title = "Staff List";
            return true;
        } else if (itemId == R.id.nav_add_staff) {
            loadFragment(new AddStaffFragment());
            title = "Add Staff";
            return true;
        } else if (itemId == R.id.nav_attendance) {
            loadFragment(new AttendanceFragment());
            title = "Attendance";
            return true;
        } else if (itemId == R.id.nav_leave_management) {
            // If admin, show all leave requests for approval/rejection
            // If regular staff, show their own leave requests
            Fragment leaveFragment = isAdmin ? new LeaveManagementFragment() : new MyLeavesFragment();
            loadFragment(leaveFragment);
            title = isAdmin ? "Leave Management" : "My Leaves";
            return true;
        } else if (itemId == R.id.nav_payroll) {
            loadFragment(new PayrollFragment());
            title = "Payroll";
            return true;
        }
        
        // Update action bar title
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(title);
        }
        
        return false;
    }

    private boolean loadFragment(Fragment fragment) {
        if (fragment != null) {
            try {
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, fragment)
                        .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                        .commit();
                return true;
            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(this, "Error loading fragment: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                return false;
            }
        }
        return false;
    }
    
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
    
    // Public method for other fragments to access directly
    public void loadLeaveManagementFragment() {
        Fragment fragment = isAdmin ? new LeaveManagementFragment() : new MyLeavesFragment();
        loadFragment(fragment);
        // Update the selected item in bottom navigation
        bottomNav.setSelectedItemId(R.id.nav_leave_management);
    }
} 