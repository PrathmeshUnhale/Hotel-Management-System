package com.example.hotelmanagement.models;

public class LeaveRequest {
    private long id;          // Unique identifier for the leave request
    private String staffId;   // Staff member's ID
    private String startDate; // Start date of leave
    private String endDate;   // End date of leave
    private String leaveType; // Type of leave (e.g., Annual, Sick)
    private String reason;    // Reason for leave
    private String status;    // Status of the leave request (PENDING, APPROVED, REJECTED)

    // Constructor
    public LeaveRequest(long id, String staffId, String startDate, String endDate,
                        String leaveType, String reason, String status) {
        this.id = id;
        this.staffId = staffId;
        this.startDate = startDate;
        this.endDate = endDate;
        this.leaveType = leaveType;
        this.reason = reason;
        this.status = status;
    }

    // Getters
    public long getId() {
        return id;
    }

    public String getStaffId() {
        return staffId;
    }

    public String getStartDate() {
        return startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public String getLeaveType() {
        return leaveType;
    }

    public String getReason() {
        return reason;
    }

    public String getStatus() {
        return status;
    }

    // Setters (Optional, useful if you need to update fields)
    public void setStatus(String status) {
        this.status = status;
    }

    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }

    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }

    public void setLeaveType(String leaveType) {
        this.leaveType = leaveType;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public void setStaffId(String staffId) {
        this.staffId = staffId;
    }
}
