package com.example.hotelmanagement.fragments;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.StaffAdapter;
import com.example.hotelmanagement.dialogs.AddStaffDialog;
import com.example.hotelmanagement.firebase.StaffFirebaseHelper;
import com.example.hotelmanagement.models.StaffModel;
import com.example.hotelmanagement.database.StaffDBHelper;
import com.example.hotelmanagement.database.AttendanceDBHelper;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class StaffListFragment extends Fragment implements StaffAdapter.OnStaffItemClickListener {
    private RecyclerView recyclerView;
    private StaffAdapter adapter;
    private FloatingActionButton fabAdd;
    private SearchView searchView;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private StaffFirebaseHelper firebaseHelper;
    private StaffDBHelper staffDBHelper;
    private AttendanceDBHelper attendanceDBHelper;
    private List<StaffModel> allStaffList = new ArrayList<>();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                           Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_staff_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        // Initialize Firebase helper
        firebaseHelper = new StaffFirebaseHelper(requireContext());
        // Initialize SQLite database helper
        staffDBHelper = StaffDBHelper.getInstance(requireContext());
        // Initialize Attendance database helper
        attendanceDBHelper = AttendanceDBHelper.getInstance(requireContext());
        setupViews(view);
        loadStaffList();
    }

    private void setupViews(View view) {
        // Initialize views
        recyclerView = view.findViewById(R.id.recycler_view);
        searchView = view.findViewById(R.id.search_view);
        progressBar = view.findViewById(R.id.progress_bar);
        tvEmpty = view.findViewById(R.id.tv_empty);
        fabAdd = view.findViewById(R.id.fab_add);

        // Configure RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new StaffAdapter(requireContext(), new ArrayList<>());
        adapter.setOnStaffItemClickListener(this);
        recyclerView.setAdapter(adapter);

        // Set up search functionality
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                filterStaff(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                filterStaff(newText);
                return true;
            }
        });

        // Set up add button
        fabAdd.setOnClickListener(v -> showAddStaffDialog());
    }

    private void filterStaff(String query) {
        if (query.isEmpty()) {
            adapter.updateData(allStaffList);
        } else {
            String lowerCaseQuery = query.toLowerCase();
            List<StaffModel> filteredList = allStaffList.stream()
                    .filter(staff -> 
                            staff.getName().toLowerCase().contains(lowerCaseQuery) ||
                            staff.getPosition().toLowerCase().contains(lowerCaseQuery) ||
                            staff.getDepartment().toLowerCase().contains(lowerCaseQuery))
                    .collect(Collectors.toList());
            adapter.updateData(filteredList);
        }
        updateEmptyView();
    }

    private void loadStaffList() {
        showLoading(true);
        firebaseHelper.getAllStaff(new StaffFirebaseHelper.FirebaseCallback<List<StaffModel>>() {
            @Override
            public void onSuccess(List<StaffModel> result) {
                try {
                    // Clear existing staff in local DB first to avoid duplicates
                    staffDBHelper.clearAllStaff();
                    
                    // Update local database with all staff members from Firebase
                    for (StaffModel staff : result) {
                        staffDBHelper.addStaff(staff);
                    }
                    
                    showLoading(false);
                    allStaffList = result;
                    adapter.updateData(allStaffList);
                    updateEmptyView();
                } catch (Exception e) {
                    Log.e("StaffListFragment", "Error syncing staff: " + e.getMessage(), e);
                    showLoading(false);
                    Toast.makeText(requireContext(), "Error updating staff database", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(Exception exception) {
                showLoading(false);
                Toast.makeText(requireContext(), "Error loading staff: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
                updateEmptyView();
            }
        });
    }

    private void updateEmptyView() {
        if (adapter.getItemCount() == 0) {
            tvEmpty.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    private void showLoading(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        if (isLoading) {
            recyclerView.setVisibility(View.GONE);
            tvEmpty.setVisibility(View.GONE);
        }
    }

    private void showAddStaffDialog() {
        AddStaffDialog dialog = new AddStaffDialog(requireContext(), new AddStaffDialog.StaffDialogListener() {
            @Override
            public void onStaffAdded(StaffModel staff) {
                showLoading(true);
                firebaseHelper.addStaff(staff, new StaffFirebaseHelper.FirebaseCallback<String>() {
                    @Override
                    public void onSuccess(String result) {
                        // Also add to local SQLite database for attendance tracking
                        staffDBHelper.addStaff(staff);
                        
                        loadStaffList(); // Reload the list after adding
                        Toast.makeText(requireContext(), "Staff added successfully", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(Exception exception) {
                        showLoading(false);
                        Toast.makeText(requireContext(), "Error adding staff: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
        dialog.show();
    }

    @Override
    public void onStaffItemClick(StaffModel staff) {
        // View staff details (You can implement this later)
        Toast.makeText(requireContext(), "Selected: " + staff.getName(), Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onDeleteClick(StaffModel staff) {
        showLoading(true);
        
        if (staff == null || staff.getId() == null || staff.getId().isEmpty()) {
            Toast.makeText(requireContext(), "Invalid staff data, cannot delete", Toast.LENGTH_SHORT).show();
            showLoading(false);
            return;
        }
        
        firebaseHelper.deleteStaff(staff.getId(), new StaffFirebaseHelper.FirebaseCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean result) {
                try {
                    // Also delete from local SQLite database for attendance tracking
                    staffDBHelper.deleteStaff(staff.getId());
                    
                    // Delete all attendance records for this staff member
                    attendanceDBHelper.deleteAttendanceByStaffId(staff.getId());
                    
                    loadStaffList(); // Reload the list after deleting
                    Toast.makeText(requireContext(), "Staff deleted successfully", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Log.e("StaffListFragment", "Error deleting staff from local DB: " + e.getMessage(), e);
                    showLoading(false);
                    Toast.makeText(requireContext(), "Error deleting staff from database", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(Exception exception) {
                showLoading(false);
                Toast.makeText(requireContext(), "Error deleting staff: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onEditClick(StaffModel staff) {
        AddStaffDialog dialog = new AddStaffDialog(requireContext(), staff, new AddStaffDialog.StaffDialogListener() {
            @Override
            public void onStaffAdded(StaffModel updatedStaff) {
                showLoading(true);
                firebaseHelper.updateStaff(updatedStaff, new StaffFirebaseHelper.FirebaseCallback<Boolean>() {
                    @Override
                    public void onSuccess(Boolean result) {
                        try {
                            // Also update in local SQLite database for attendance tracking
                            staffDBHelper.updateStaff(updatedStaff);
                            
                            // Update staff name in all attendance records
                            attendanceDBHelper.updateStaffNameInAttendance(updatedStaff.getId(), updatedStaff.getName());
                            
                            loadStaffList(); // Reload the list after updating
                            Toast.makeText(requireContext(), "Staff updated successfully", Toast.LENGTH_SHORT).show();
                        } catch (Exception e) {
                            Log.e("StaffListFragment", "Error updating staff in DB: " + e.getMessage(), e);
                            showLoading(false);
                            Toast.makeText(requireContext(), "Error updating staff info", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onError(Exception exception) {
                        showLoading(false);
                        Toast.makeText(requireContext(), "Error updating staff: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
        dialog.show();
    }
} 