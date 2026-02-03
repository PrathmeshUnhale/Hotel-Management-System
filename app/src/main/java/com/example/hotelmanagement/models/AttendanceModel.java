package com.example.hotelmanagement.models;

import java.util.HashMap;
import java.util.Map;

public class AttendanceModel {
    private String id;
    private String staffId;
    private String staffName;
    private String date;
    private String checkInTime;
    private String checkOutTime;
    private String status; // PRESENT, ABSENT, LATE, HALF_DAY
    private String notes;
    private String location; // For location-based attendance
    
    // Default constructor required for Firebase
    public AttendanceModel() {
    }
    
    public AttendanceModel(String staffId, String staffName, String date, String status) {
        this.staffId = staffId;
        this.staffName = staffName;
        this.date = date;
        this.status = status;
    }
    
    // Constructor with all fields
    public AttendanceModel(String id, String staffId, String staffName, String date, 
                         String checkInTime, String checkOutTime, String status, 
                         String notes, String location) {
        this.id = id;
        this.staffId = staffId;
        this.staffName = staffName;
        this.date = date;
        this.checkInTime = checkInTime;
        this.checkOutTime = checkOutTime;
        this.status = status;
        this.notes = notes;
        this.location = location;
    }
    
    // Convert to Map for Firebase
    public Map<String, Object> toMap() {
        HashMap<String, Object> result = new HashMap<>();
        result.put("staffId", staffId);
        result.put("staffName", staffName);
        result.put("date", date);
        result.put("checkInTime", checkInTime);
        result.put("checkOutTime", checkOutTime);
        result.put("status", status);
        result.put("notes", notes);
        result.put("location", location);
        return result;
    }
    
    // Getters and Setters
    public String getId() {
        return id;
    }
    
    public void setId(String id) {
        this.id = id;
    }
    
    public String getStaffId() {
        return staffId;
    }
    
    public void setStaffId(String staffId) {
        this.staffId = staffId;
    }
    
    public String getStaffName() {
        return staffName;
    }
    
    public void setStaffName(String staffName) {
        this.staffName = staffName;
    }
    
    public String getDate() {
        return date;
    }
    
    public void setDate(String date) {
        this.date = date;
    }
    
    public String getCheckInTime() {
        return checkInTime;
    }
    
    public void setCheckInTime(String checkInTime) {
        this.checkInTime = checkInTime;
    }
    
    public String getCheckOutTime() {
        return checkOutTime;
    }
    
    public void setCheckOutTime(String checkOutTime) {
        this.checkOutTime = checkOutTime;
    }
    
    public String getStatus() {
        return status;
    }
    
    public void setStatus(String status) {
        this.status = status;
    }
    
    public String getNotes() {
        return notes;
    }
    
    public void setNotes(String notes) {
        this.notes = notes;
    }
    
    public String getLocation() {
        return location;
    }
    
    public void setLocation(String location) {
        this.location = location;
    }
} 