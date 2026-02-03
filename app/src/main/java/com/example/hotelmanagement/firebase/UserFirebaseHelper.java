package com.example.hotelmanagement.firebase;

import android.util.Log;

import com.example.hotelmanagement.models.UserModel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

/**
 * Helper class for interacting with Firebase for user operations
 */
public class UserFirebaseHelper {
    private static final String TAG = "UserFirebaseHelper";
    private final FirebaseFirestore db;
    private static final String USERS_COLLECTION = "users";
    
    // Interface for user loading callback
    public interface OnUserLoadedListener {
        void onUserLoaded(Map<String, Object> userInfo);
        void onError(Exception e);
    }
    
    public UserFirebaseHelper() {
        this.db = FirebaseFirestore.getInstance();
    }
    
    /**
     * Get user information from Firestore
     * @param userId User ID to fetch information for
     * @param listener Callback listener for user loading
     */
    public void getUserInfo(String userId, OnUserLoadedListener listener) {
        if (userId == null || userId.isEmpty()) {
            FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
            if (currentUser != null) {
                userId = currentUser.getUid();
            } else {
                listener.onError(new Exception("No user ID provided and no current user logged in"));
                return;
            }
        }
        
        // Create a final copy of userId for use in lambda expressions
        final String finalUserId = userId;
        
        db.collection(USERS_COLLECTION)
                .document(finalUserId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Map<String, Object> userData = documentSnapshot.getData();
                        listener.onUserLoaded(userData != null ? userData : new HashMap<>());
                    } else {
                        // User document doesn't exist, create a basic one
                        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                        Map<String, Object> userData = new HashMap<>();
                        
                        if (user != null) {
                            userData.put("uid", user.getUid());
                            userData.put("email", user.getEmail());
                            userData.put("name", user.getDisplayName() != null ? 
                                    user.getDisplayName() : "Staff Member");
                            userData.put("role", "staff");
                            
                            // Save the user data using finalUserId
                            saveUserInfo(finalUserId, userData, new OnUserLoadedListener() {
                                @Override
                                public void onUserLoaded(Map<String, Object> userInfo) {
                                    listener.onUserLoaded(userInfo);
                                }
                                
                                @Override
                                public void onError(Exception e) {
                                    // Still return the data even if save failed
                                    listener.onUserLoaded(userData);
                                }
                            });
                        } else {
                            // Create an empty map if no user is logged in
                            listener.onUserLoaded(new HashMap<>());
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error getting user data", e);
                    listener.onError(e);
                });
    }
    
    /**
     * Save user information to Firestore
     * @param userId User ID to save information for
     * @param userData User data to save
     * @param listener Callback listener for user saving
     */
    public void saveUserInfo(String userId, Map<String, Object> userData, OnUserLoadedListener listener) {
        if (userId == null || userId.isEmpty()) {
            FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
            if (currentUser != null) {
                userId = currentUser.getUid();
            } else {
                listener.onError(new Exception("No user ID provided and no current user logged in"));
                return;
            }
        }
        
        // Create a final copy for lambda expressions
        final String finalUserId = userId;
        
        db.collection(USERS_COLLECTION)
                .document(finalUserId)
                .set(userData)
                .addOnSuccessListener(aVoid -> listener.onUserLoaded(userData))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error saving user data", e);
                    listener.onError(e);
                });
    }
    
    /**
     * Update specific fields in user information
     * @param userId User ID to update information for
     * @param updates Map of field updates
     * @param listener Callback listener for user updating
     */
    public void updateUserInfo(String userId, Map<String, Object> updates, OnUserLoadedListener listener) {
        if (userId == null || userId.isEmpty()) {
            FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
            if (currentUser != null) {
                userId = currentUser.getUid();
            } else {
                listener.onError(new Exception("No user ID provided and no current user logged in"));
                return;
            }
        }
        
        // Create a final copy for lambda expressions
        final String finalUserId = userId;
        
        db.collection(USERS_COLLECTION)
                .document(finalUserId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    // Get the updated user data
                    getUserInfo(finalUserId, listener);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating user data", e);
                    listener.onError(e);
                });
    }
    
    /**
     * Get current user information from shared preferences or Firebase Auth
     * @return UserModel object for the current user, or null if not logged in
     */
    public UserModel getCurrentUserFromPrefs() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            return null;
        }
        
        // Create basic user model from FirebaseUser
        UserModel userModel = new UserModel();
        userModel.setUserId(currentUser.getUid());
        userModel.setEmail(currentUser.getEmail());
        userModel.setFullName(currentUser.getDisplayName() != null ? 
                currentUser.getDisplayName() : "Staff Member");
        userModel.setRole("staff"); // Default role
        
        return userModel;
    }
} 