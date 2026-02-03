package com.example.hotelmanagement.fragments;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.adapters.NoticeAdapter;
import com.example.hotelmanagement.models.NoticeModel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Fragment for admins to manage notices (post, view, deactivate)
 * This should be used in the dashboard activity
 */
public class NoticeManagementFragment extends Fragment implements NoticeAdapter.OnNoticeClickListener {

    private RecyclerView noticesRecyclerView;
    private SwipeRefreshLayout swipeRefreshLayout;
    private FloatingActionButton fabAddNotice;
    private View emptyStateView;
    
    private NoticeAdapter noticeAdapter;
    private DatabaseReference noticesRef;
    private FirebaseAuth firebaseAuth;
    
    private final String[] noticeTypes = {"GENERAL", "IMPORTANT", "HOLIDAY", "ANNOUNCEMENT"};

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_notice_management, container, false);
        
        initializeViews(view);
        setupFirebase();
        setupRecyclerView();
        setupListeners();
        loadNotices();
        
        return view;
    }
    
    private void initializeViews(View view) {
        noticesRecyclerView = view.findViewById(R.id.noticesRecyclerView);
        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayout);
        fabAddNotice = view.findViewById(R.id.fabAddNotice);
        emptyStateView = view.findViewById(R.id.emptyStateView);
    }
    
    private void setupFirebase() {
        firebaseAuth = FirebaseAuth.getInstance();
        noticesRef = FirebaseDatabase.getInstance().getReference("notices");
    }
    
    private void setupRecyclerView() {
        noticeAdapter = new NoticeAdapter(requireContext(), this);
        noticesRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        noticesRecyclerView.setAdapter(noticeAdapter);
    }
    
    private void setupListeners() {
        fabAddNotice.setOnClickListener(v -> showAddNoticeDialog());
        
        swipeRefreshLayout.setOnRefreshListener(this::loadNotices);
    }
    
    private void loadNotices() {
        swipeRefreshLayout.setRefreshing(true);
        
        noticesRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<NoticeModel> notices = new ArrayList<>();
                
                for (DataSnapshot noticeSnapshot : snapshot.getChildren()) {
                    NoticeModel notice = noticeSnapshot.getValue(NoticeModel.class);
                    if (notice != null) {
                        notice.setId(noticeSnapshot.getKey());
                        notices.add(notice);
                    }
                }
                
                updateUI(notices);
                swipeRefreshLayout.setRefreshing(false);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(requireContext(), "Failed to load notices: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                swipeRefreshLayout.setRefreshing(false);
            }
        });
    }
    
    private void updateUI(List<NoticeModel> notices) {
        noticeAdapter.setNotices(notices);
        
        if (notices.isEmpty()) {
            emptyStateView.setVisibility(View.VISIBLE);
            noticesRecyclerView.setVisibility(View.GONE);
        } else {
            emptyStateView.setVisibility(View.GONE);
            noticesRecyclerView.setVisibility(View.VISIBLE);
        }
    }
    
    private void showAddNoticeDialog() {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_notice, null);
        
        EditText etTitle = dialogView.findViewById(R.id.etTitle);
        AutoCompleteTextView actvType = dialogView.findViewById(R.id.actvType);
        EditText etMessage = dialogView.findViewById(R.id.etMessage);
        
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(requireContext(), 
                android.R.layout.simple_dropdown_item_1line, noticeTypes);
        actvType.setAdapter(typeAdapter);
        actvType.setText(noticeTypes[0], false);
        
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Add New Notice")
                .setView(dialogView)
                .setPositiveButton("Add", (dialog, which) -> {
                    String title = etTitle.getText().toString().trim();
                    String type = actvType.getText().toString().trim();
                    String message = etMessage.getText().toString().trim();
                    
                    if (title.isEmpty() || type.isEmpty() || message.isEmpty()) {
                        Toast.makeText(requireContext(), "Please fill all fields", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    
                    addNotice(title, type, message);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
    
    private void addNotice(String title, String type, String message) {
        String currentUserId = firebaseAuth.getCurrentUser() != null ? 
                firebaseAuth.getCurrentUser().getUid() : "Unknown";
        String currentDate = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(new Date());
        
        NoticeModel notice = new NoticeModel(null, title, type, message, currentDate, currentUserId);
        
        String noticeId = noticesRef.push().getKey();
        if (noticeId != null) {
            noticesRef.child(noticeId).setValue(notice)
                    .addOnSuccessListener(aVoid -> 
                            Toast.makeText(requireContext(), "Notice added successfully", Toast.LENGTH_SHORT).show())
                    .addOnFailureListener(e -> 
                            Toast.makeText(requireContext(), "Failed to add notice: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        }
    }
    
    private void showDeleteNoticeDialog(NoticeModel notice) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Notice")
                .setMessage("Are you sure you want to delete this notice?")
                .setPositiveButton("Delete", (dialog, which) -> deleteNotice(notice))
                .setNegativeButton("Cancel", null)
                .show();
    }
    
    private void deleteNotice(NoticeModel notice) {
        if (notice.getId() != null) {
            noticesRef.child(notice.getId()).removeValue()
                    .addOnSuccessListener(aVoid -> {
                        Snackbar.make(requireView(), "Notice deleted", Snackbar.LENGTH_LONG)
                                .setAction("UNDO", v -> undoDelete(notice))
                                .show();
                    })
                    .addOnFailureListener(e -> 
                            Toast.makeText(requireContext(), "Failed to delete notice: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        }
    }
    
    private void undoDelete(NoticeModel notice) {
        if (notice.getId() != null) {
            noticesRef.child(notice.getId()).setValue(notice)
                    .addOnSuccessListener(aVoid -> 
                            Toast.makeText(requireContext(), "Notice restored", Toast.LENGTH_SHORT).show())
                    .addOnFailureListener(e -> 
                            Toast.makeText(requireContext(), "Failed to restore notice: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        }
    }

    @Override
    public void onNoticeClick(NoticeModel notice, int position) {
        showNoticeDetailsDialog(notice);
    }
    
    private void showNoticeDetailsDialog(NoticeModel notice) {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_notice_details, null);
        
        TextView tvTitle = dialogView.findViewById(R.id.tvTitle);
        TextView tvType = dialogView.findViewById(R.id.tvType);
        TextView tvDate = dialogView.findViewById(R.id.tvDate);
        TextView tvMessage = dialogView.findViewById(R.id.tvMessage);
        TextView tvPostedBy = dialogView.findViewById(R.id.tvPostedBy);
        
        tvTitle.setText(notice.getTitle());
        tvType.setText(notice.getType());
        tvDate.setText(notice.getDate());
        tvMessage.setText(notice.getMessage());
        tvPostedBy.setText("Posted by: " + notice.getPostedBy());
        
        new MaterialAlertDialogBuilder(requireContext())
                .setView(dialogView)
                .setPositiveButton("Close", null)
                .show();
    }

    @Override
    public void onNoticeLongClick(NoticeModel notice, int position, View view) {
        showDeleteNoticeDialog(notice);
    }
} 