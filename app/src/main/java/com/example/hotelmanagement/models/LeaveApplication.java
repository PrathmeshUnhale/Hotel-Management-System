package com.example.hotelmanagement.models;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class LeaveApplication {
    private String id;
    private String staffId;
    private Date startDate;
    private Date endDate;
    private String leaveType;
    private String reason;
    private String status; // PENDING, APPROVED, REJECTED
    private Date appliedDate;
    private String approverComments;
    
    // Date format for conversion
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    
    public LeaveApplication() {
        // Required empty constructor for Firebase
    }

    public LeaveApplication(String staffId, Date startDate, Date endDate, String leaveType, String reason) {
        this.staffId = staffId;
        this.startDate = startDate;
        this.endDate = endDate;
        this.leaveType = leaveType;
        this.reason = reason;
        this.status = "PENDING";
        this.appliedDate = new Date();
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

    public Date getStartDate() {
        return startDate;
    }

    public void setStartDate(Date startDate) {
        this.startDate = startDate;
    }

    public String getStartDateString() {
        return startDate != null ? DATE_FORMAT.format(startDate) : null;
    }

    public void setStartDateString(String dateString) {
        if (dateString != null && !dateString.isEmpty()) {
            try {
                this.startDate = DATE_FORMAT.parse(dateString);
            } catch (ParseException e) {
                e.printStackTrace();
            }
        }
    }

    public Date getEndDate() {
        return endDate;
    }

    public void setEndDate(Date endDate) {
        this.endDate = endDate;
    }

    public String getEndDateString() {
        return endDate != null ? DATE_FORMAT.format(endDate) : null;
    }

    public void setEndDateString(String dateString) {
        if (dateString != null && !dateString.isEmpty()) {
            try {
                this.endDate = DATE_FORMAT.parse(dateString);
            } catch (ParseException e) {
                e.printStackTrace();
            }
        }
    }

    public String getLeaveType() {
        return leaveType;
    }

    public void setLeaveType(String leaveType) {
        this.leaveType = leaveType;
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

    public Date getAppliedDate() {
        return appliedDate;
    }

    public void setAppliedDate(Date appliedDate) {
        this.appliedDate = appliedDate;
    }

    public String getAppliedDateString() {
        return appliedDate != null ? DATE_FORMAT.format(appliedDate) : null;
    }

    public void setAppliedDateString(String dateString) {
        if (dateString != null && !dateString.isEmpty()) {
            try {
                this.appliedDate = DATE_FORMAT.parse(dateString);
            } catch (ParseException e) {
                e.printStackTrace();
            }
        }
    }

    public String getApproverComments() {
        return approverComments;
    }

    public void setApproverComments(String approverComments) {
        this.approverComments = approverComments;
    }

    /**
     * Calculate the number of days in this leave application
     * @return Number of days (including start and end dates)
     */
    public int getDays() {
        if (startDate == null || endDate == null) {
            return 0;
        }
        
        long diffInMillies = endDate.getTime() - startDate.getTime();
        // Add 1 to include both start and end date
        return (int) (TimeUnit.DAYS.convert(diffInMillies, TimeUnit.MILLISECONDS) + 1);
    }

    /**
     * Convert to Map for Firebase
     * @return Map representation
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("id", id);
        map.put("staffId", staffId);
        map.put("startDate", getStartDateString());
        map.put("endDate", getEndDateString());
        map.put("leaveType", leaveType);
        map.put("reason", reason);
        map.put("status", status);
        map.put("appliedDate", getAppliedDateString());
        map.put("approverComments", approverComments);
        return map;
    }
} 