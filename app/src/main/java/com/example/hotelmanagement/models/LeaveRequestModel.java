package com.example.hotelmanagement.models;

import java.util.HashMap;
import java.util.Map;

public class LeaveRequestModel {
    private String id;
    private String staffId;
    private String staffName;
    private String leaveType; // SICK, CASUAL, ANNUAL, UNPAID
    private String startDate; // YYYY-MM-DD format
    private String endDate;   // YYYY-MM-DD format
    private int days;
    private String reason;
    private String status;    // PENDING, APPROVED, REJECTED
    private String reviewedBy; // ID of the manager who reviewed
    private String reviewedByName; // Name of the manager who reviewed
    private String reviewNotes;
    private long requestTimestamp;
    private long reviewTimestamp;
    
    // Default constructor required for Firebase
    public LeaveRequestModel() {
    }
    
    // Constructor for new leave request
    public LeaveRequestModel(String staffId, String staffName, String leaveType, 
                           String startDate, String endDate, int days, String reason) {
        this.staffId = staffId;
        this.staffName = staffName;
        this.leaveType = leaveType;
        this.startDate = startDate;
        this.endDate = endDate;
        this.days = days;
        this.reason = reason;
        this.status = "PENDING";
        this.requestTimestamp = System.currentTimeMillis();
    }
    
    // Constructor with all fields
    public LeaveRequestModel(String id, String staffId, String staffName, String leaveType, 
                           String startDate, String endDate, int days, String reason,
                           String status, String reviewedBy, String reviewedByName, 
                           String reviewNotes, long requestTimestamp, long reviewTimestamp) {
        this.id = id;
        this.staffId = staffId;
        this.staffName = staffName;
        this.leaveType = leaveType;
        this.startDate = startDate;
        this.endDate = endDate;
        this.days = days;
        this.reason = reason;
        this.status = status;
        this.reviewedBy = reviewedBy;
        this.reviewedByName = reviewedByName;
        this.reviewNotes = reviewNotes;
        this.requestTimestamp = requestTimestamp;
        this.reviewTimestamp = reviewTimestamp;
    }
    
    // Convert to Map for Firebase
    public Map<String, Object> toMap() {
        HashMap<String, Object> result = new HashMap<>();
        result.put("staffId", staffId);
        result.put("staffName", staffName);
        result.put("leaveType", leaveType);
        result.put("startDate", startDate);
        result.put("endDate", endDate);
        result.put("days", days);
        result.put("reason", reason);
        result.put("status", status);
        result.put("reviewedBy", reviewedBy);
        result.put("reviewedByName", reviewedByName);
        result.put("reviewNotes", reviewNotes);
        result.put("requestTimestamp", requestTimestamp);
        result.put("reviewTimestamp", reviewTimestamp);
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
    
    public String getLeaveType() {
        return leaveType;
    }
    
    public void setLeaveType(String leaveType) {
        this.leaveType = leaveType;
    }
    
    public String getStartDate() {
        return startDate;
    }
    
    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }
    
    public String getEndDate() {
        return endDate;
    }
    
    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }
    
    public int getDays() {
        return days;
    }
    
    public void setDays(int days) {
        this.days = days;
    }
    
    public String getReason() {
        return reason;
    }
    
    public void setReason(String reason) {
        this.reason = reason;
    }
    
    public String getStatus() {
        return status;
    }
    
    public void setStatus(String status) {
        this.status = status;
    }
    
    public String getReviewedBy() {
        return reviewedBy;
    }
    
    public void setReviewedBy(String reviewedBy) {
        this.reviewedBy = reviewedBy;
    }
    
    public String getReviewedByName() {
        return reviewedByName;
    }
    
    public void setReviewedByName(String reviewedByName) {
        this.reviewedByName = reviewedByName;
    }
    
    public String getReviewNotes() {
        return reviewNotes;
    }
    
    public void setReviewNotes(String reviewNotes) {
        this.reviewNotes = reviewNotes;
    }
    
    public long getRequestTimestamp() {
        return requestTimestamp;
    }
    
    public void setRequestTimestamp(long requestTimestamp) {
        this.requestTimestamp = requestTimestamp;
    }
    
    public long getReviewTimestamp() {
        return reviewTimestamp;
    }
    
    public void setReviewTimestamp(long reviewTimestamp) {
        this.reviewTimestamp = reviewTimestamp;
    }
} 