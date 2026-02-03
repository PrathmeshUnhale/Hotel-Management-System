package com.example.hotelmanagement.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.firebase.StaffFirebaseHelper;
import com.example.hotelmanagement.models.StaffModel;
import com.example.hotelmanagement.database.StaffDBHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

public class AddStaffFragment extends Fragment {

    private EditText edtName, edtEmail, edtPosition, edtDepartment, edtContact;
    private Button btnAddStaff;
    private ProgressBar progressBar;
    private StaffFirebaseHelper firebaseHelper;
    private StaffDBHelper staffDBHelper;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_add_staff, container, false);

        initializeViews(view);
        setupListeners();

        return view;
    }

    private void initializeViews(View view) {
        edtName = view.findViewById(R.id.edtName);
        edtEmail = view.findViewById(R.id.edtEmail);
        edtPosition = view.findViewById(R.id.edtPosition);
        edtDepartment = view.findViewById(R.id.edtDepartment);
        edtContact = view.findViewById(R.id.edtContact);
        btnAddStaff = view.findViewById(R.id.btnAddStaff);
        progressBar = view.findViewById(R.id.progressBar);
        
        // Initialize Firebase helper
        firebaseHelper = new StaffFirebaseHelper(requireContext());
        // Initialize StaffDBHelper for local database
        staffDBHelper = StaffDBHelper.getInstance(requireContext());
    }

    private void setupListeners() {
        btnAddStaff.setOnClickListener(v -> addStaff());
    }

    private void addStaff() {
        String name = edtName.getText().toString().trim();
        String email = edtEmail.getText().toString().trim();
        String position = edtPosition.getText().toString().trim();
        String department = edtDepartment.getText().toString().trim();
        String contact = edtContact.getText().toString().trim();

        if (name.isEmpty() || email.isEmpty() || position.isEmpty() || department.isEmpty()) {
            Toast.makeText(getContext(), "Please fill all required fields", Toast.LENGTH_SHORT).show();
            return;
        }

        // Show progress
        setLoading(true);

        // Get current date for join date
        String joinDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        
        // Create a new StaffModel object with all required fields
        StaffModel staff = new StaffModel(
            UUID.randomUUID().toString(), // Generate a unique ID
            name,
            email,
            position,
            contact,
            "Staff", // Default role
            department,
            joinDate,
            0.0, // Default salary
            "09:00", // Default shift start
            "17:00", // Default shift end
            "", // Default address
            12, // Default remaining leaves
            true // Default active status
        );
        
        // Add it to Firebase
        firebaseHelper.addStaff(staff, new StaffFirebaseHelper.FirebaseCallback<String>() {
            @Override
            public void onSuccess(String result) {
                if (isAdded()) {
                    // Also add to local SQLite database for attendance tracking
                    staffDBHelper.addStaff(staff);
                    
                    requireActivity().runOnUiThread(() -> {
                        setLoading(false);
                        Toast.makeText(getContext(), "Staff added successfully", Toast.LENGTH_SHORT).show();
                        clearFields();
                    });
                }
            }

            @Override
            public void onError(Exception exception) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        setLoading(false);
                        Toast.makeText(getContext(), "Error adding staff: " + exception.getMessage(), 
                                Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }
    
    private void setLoading(boolean isLoading) {
        if (progressBar != null) {
            progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        }
        btnAddStaff.setEnabled(!isLoading);
    }

    private void clearFields() {
        edtName.setText("");
        edtEmail.setText("");
        edtPosition.setText("");
        edtDepartment.setText("");
        edtContact.setText("");
        edtName.requestFocus();
    }
} 