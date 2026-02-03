package com.example.hotelmanagement.models;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * Model class for user information
 */
public class UserModel implements Serializable {
    private String userId;
    private String email;
    private String fullName;
    private String role;
    private String phoneNumber;
    private String profilePicUrl;

    /**
     * Default constructor for Firebase
     */
    public UserModel() {
        // Required empty constructor for Firebase
    }

    /**
     * Constructor with basic user info
     */
    public UserModel(String userId, String email, String fullName, String role) {
        this.userId = userId;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
    }

    // Convert user data map to UserModel
    public static UserModel fromMap(Map<String, Object> userData) {
        if (userData == null) return null;
        
        UserModel user = new UserModel();
        user.setUserId((String) userData.get("uid"));
        user.setEmail((String) userData.get("email"));
        user.setFullName((String) userData.get("name"));
        user.setRole((String) userData.get("role"));
        user.setPhoneNumber((String) userData.get("phoneNumber"));
        user.setProfilePicUrl((String) userData.get("profilePicUrl"));
        
        return user;
    }

    // Convert UserModel to map for Firebase
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("uid", userId);
        map.put("email", email);
        map.put("name", fullName);
        map.put("role", role);
        if (phoneNumber != null) map.put("phoneNumber", phoneNumber);
        if (profilePicUrl != null) map.put("profilePicUrl", profilePicUrl);
        
        return map;
    }

    // Getters and setters
    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getProfilePicUrl() {
        return profilePicUrl;
    }

    public void setProfilePicUrl(String profilePicUrl) {
        this.profilePicUrl = profilePicUrl;
    }
} 