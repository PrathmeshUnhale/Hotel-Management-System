package com.example.hotelmanagement.models;

import com.google.firebase.database.IgnoreExtraProperties;

import java.util.HashMap;
import java.util.Map;

/**
 * Model class for Staff members, compatible with Firebase Realtime Database
 */
@IgnoreExtraProperties
public class StaffModel {
    private String id;
    private String name;
    private String email;
    private String position;
    private String contact;
    private String role;
    private String department;
    private String joinDate;
    private double salary;
    private String shiftStart;
    private String shiftEnd;
    private String address;
    private int remainingLeaves;
    private boolean isActive;
    private String profileImageUrl;

    // Required empty constructor for Firebase
    public StaffModel() {
    }

    // Constructor with all fields
    public StaffModel(String id, String name, String email, String position, String contact,
                   String role, String department, String joinDate, double salary,
                   String shiftStart, String shiftEnd, String address, int remainingLeaves,
                   boolean isActive) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.position = position;
        this.contact = contact;
        this.role = role;
        this.department = department;
        this.joinDate = joinDate;
        this.salary = salary;
        this.shiftStart = shiftStart;
        this.shiftEnd = shiftEnd;
        this.address = address;
        this.remainingLeaves = remainingLeaves;
        this.isActive = isActive;
        this.profileImageUrl = ""; // Default empty URL
    }

    // Convert to Map for Firebase
    public Map<String, Object> toMap() {
        HashMap<String, Object> result = new HashMap<>();
        result.put("id", id);
        result.put("name", name);
        result.put("email", email);
        result.put("position", position);
        result.put("contact", contact);
        result.put("role", role);
        result.put("department", department);
        result.put("joinDate", joinDate);
        result.put("salary", salary);
        result.put("shiftStart", shiftStart);
        result.put("shiftEnd", shiftEnd);
        result.put("address", address);
        result.put("remainingLeaves", remainingLeaves);
        result.put("isActive", isActive);
        result.put("profileImageUrl", profileImageUrl);
        return result;
    }

    // Getters and Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public String getContact() {
        return contact;
    }

    public void setContact(String contact) {
        this.contact = contact;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getJoinDate() {
        return joinDate;
    }

    public void setJoinDate(String joinDate) {
        this.joinDate = joinDate;
    }

    public double getSalary() {
        return salary;
    }

    public void setSalary(double salary) {
        this.salary = salary;
    }

    public String getShiftStart() {
        return shiftStart;
    }

    public void setShiftStart(String shiftStart) {
        this.shiftStart = shiftStart;
    }

    public String getShiftEnd() {
        return shiftEnd;
    }

    public void setShiftEnd(String shiftEnd) {
        this.shiftEnd = shiftEnd;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public int getRemainingLeaves() {
        return remainingLeaves;
    }

    public void setRemainingLeaves(int remainingLeaves) {
        this.remainingLeaves = remainingLeaves;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    public String getProfileImageUrl() {
        return profileImageUrl;
    }

    public void setProfileImageUrl(String profileImageUrl) {
        this.profileImageUrl = profileImageUrl;
    }

    public String getStatus() {
        return isActive ? "Active" : "Inactive";
    }
    
    public void setStatus(String status) {
        this.isActive = status != null && status.equalsIgnoreCase("Active");
    }

    @Override
    public String toString() {
        return "StaffModel{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", position='" + position + '\'' +
                ", department='" + department + '\'' +
                ", isActive=" + isActive +
                '}';
    }
} 