package com.example.hotelmanagement.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.EmployeeAdapter;
import com.example.hotelmanagement.models.Employee;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class EmployeeManagementFragment extends Fragment {

    private RecyclerView employeesRecyclerView;
    private SwipeRefreshLayout swipeRefreshLayout;
    private LinearLayout emptyStateView;
    private FloatingActionButton fabAddEmployee;
    private EmployeeAdapter employeeAdapter;
    private FirebaseFirestore db;
    private List<Employee> employeeList;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_employee_management, container, false);

        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        
        // Initialize views
        employeesRecyclerView = view.findViewById(R.id.employeesRecyclerView);
        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayout);
        emptyStateView = view.findViewById(R.id.emptyStateView);
        fabAddEmployee = view.findViewById(R.id.fabAddEmployee);

        // Setup RecyclerView
        employeeList = new ArrayList<>();
        employeeAdapter = new EmployeeAdapter(employeeList);
        employeesRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        employeesRecyclerView.setAdapter(employeeAdapter);

        // Setup refresh listener
        swipeRefreshLayout.setOnRefreshListener(this::loadEmployees);

        // Setup FAB click listener
        fabAddEmployee.setOnClickListener(v -> showAddEmployeeDialog());

        // Load initial data
        loadEmployees();

        return view;
    }

    private void loadEmployees() {
        swipeRefreshLayout.setRefreshing(true);
        
        db.collection("employees")
                .get()
                .addOnCompleteListener(task -> {
                    swipeRefreshLayout.setRefreshing(false);
                    
                    if (task.isSuccessful()) {
                        employeeList.clear();
                        
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Employee employee = document.toObject(Employee.class);
                            employee.setId(document.getId());
                            employeeList.add(employee);
                        }
                        
                        employeeAdapter.notifyDataSetChanged();
                        updateEmptyState();
                    } else {
                        Toast.makeText(getContext(), "Error loading employees: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void updateEmptyState() {
        if (employeeList.isEmpty()) {
            employeesRecyclerView.setVisibility(View.GONE);
            emptyStateView.setVisibility(View.VISIBLE);
        } else {
            employeesRecyclerView.setVisibility(View.VISIBLE);
            emptyStateView.setVisibility(View.GONE);
        }
    }

    private void showAddEmployeeDialog() {
        // TODO: Implement dialog to add a new employee
        Toast.makeText(getContext(), "Add employee feature coming soon", Toast.LENGTH_SHORT).show();
    }
} 