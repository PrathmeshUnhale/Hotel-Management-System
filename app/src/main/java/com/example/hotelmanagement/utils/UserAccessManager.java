package com.example.hotelmanagement.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.hotelmanagement.database.StaffAuthDBHelper;

/**
 * Utility class to manage user access permissions
 * Helps to determine what features and fragments a user can access based on their role
 */
public class UserAccessManager {
    // Shared preferences constants for staff login
    private static final String PREF_NAME = "StaffLoginPrefs";
    private static final String KEY_IS_LOGGED_IN = "isStaffLoggedIn";
    private static final String KEY_USER_ROLE = "userRole";
    private static final String KEY_USERNAME = "username";
    
    /**
     * Check if a user is logged in
     * @param context Application context
     * @return true if a user is logged in, false otherwise
     */
    public static boolean isUserLoggedIn(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false);
    }
    
    /**
     * Get the role of the currently logged-in user
     * @param context Application context
     * @return Role of the logged-in user, or empty string if no user is logged in
     */
    public static String getUserRole(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_USER_ROLE, "");
    }
    
    /**
     * Get the username of the currently logged-in user
     * @param context Application context
     * @return Username of the logged-in user, or empty string if no user is logged in
     */
    public static String getUsername(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_USERNAME, "");
    }
    
    /**
     * Check if the current user is an admin
     * @param context Application context
     * @return true if the user is an admin, false otherwise
     */
    public static boolean isAdmin(Context context) {
        String userRole = getUserRole(context);
        return StaffAuthDBHelper.ROLE_ADMIN.equals(userRole);
    }
    
    /**
     * Check if the current user is staff
     * @param context Application context
     * @return true if the user is staff, false otherwise
     */
    public static boolean isStaff(Context context) {
        String userRole = getUserRole(context);
        return StaffAuthDBHelper.ROLE_STAFF.equals(userRole);
    }
    
    /**
     * Check if the current user can access a specific feature
     * @param context Application context
     * @param requiredRole The role required to access the feature (admin or staff)
     * @return true if the user can access the feature, false otherwise
     */
    public static boolean canAccessFeature(Context context, String requiredRole) {
        String userRole = getUserRole(context);
        
        // Admin can access everything
        if (StaffAuthDBHelper.ROLE_ADMIN.equals(userRole)) {
            return true;
        }
        
        // Staff can only access staff features
        return StaffAuthDBHelper.ROLE_STAFF.equals(userRole) && 
               StaffAuthDBHelper.ROLE_STAFF.equals(requiredRole);
    }
    
    /**
     * Log out the current user
     * @param context Application context
     */
    public static void logoutUser(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.clear();
        editor.apply();
    }
} 