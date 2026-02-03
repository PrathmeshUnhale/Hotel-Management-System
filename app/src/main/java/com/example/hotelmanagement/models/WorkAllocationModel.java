package com.example.hotelmanagement.models;

import com.google.firebase.database.Exclude;
import com.google.firebase.database.IgnoreExtraProperties;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

@IgnoreExtraProperties
public class WorkAllocationModel implements Serializable {
    private String id;
    private String staffId;
    private String staffName;
    private String task;
    private String description;
    private String assignDate;
    private String dueDate;
    private String status;        // ASSIGNED, IN_PROGRESS, COMPLETED, CANCELLED
    private String priority;      // LOW, MEDIUM, HIGH
    private long timestamp;
    private String assignedBy;    // Admin who assigned the task
    private String completionNotes;
    private long completionTimestamp;

    // Required empty constructor for Firebase
    public WorkAllocationModel() {
        // Default constructor required for Firebase
    }

    public WorkAllocationModel(String id, String staffId, String staffName, String task, 
                             String description, String dueDate, String priority, String assignedBy) {
        this.id = id;
        this.staffId = staffId;
        this.staffName = staffName;
        this.task = task;
        this.description = description;
        this.assignDate = getCurrentDate();
        this.dueDate = dueDate;
        this.status = "ASSIGNED";
        this.priority = priority;
        this.timestamp = System.currentTimeMillis();
        this.assignedBy = assignedBy;
    }
    
    // Helper method to get current date in YYYY-MM-DD format
    private String getCurrentDate() {
        return new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                .format(new java.util.Date());
    }

    // Convert to Map for Firebase
    @Exclude
    public Map<String, Object> toMap() {
        HashMap<String, Object> result = new HashMap<>();
        result.put("staffId", staffId);
        result.put("staffName", staffName);
        result.put("task", task);
        result.put("description", description);
        result.put("assignDate", assignDate);
        result.put("dueDate", dueDate);
        result.put("status", status);
        result.put("priority", priority);
        result.put("timestamp", timestamp);
        result.put("assignedBy", assignedBy);
        
        if (completionNotes != null) {
            result.put("completionNotes", completionNotes);
        }
        if (completionTimestamp > 0) {
            result.put("completionTimestamp", completionTimestamp);
        }
        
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

    public String getTask() {
        return task;
    }

    public void setTask(String task) {
        this.task = task;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getAssignDate() {
        return assignDate;
    }

    public void setAssignDate(String assignDate) {
        this.assignDate = assignDate;
    }

    public String getDueDate() {
        return dueDate;
    }

    public void setDueDate(String dueDate) {
        this.dueDate = dueDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getAssignedBy() {
        return assignedBy;
    }

    public void setAssignedBy(String assignedBy) {
        this.assignedBy = assignedBy;
    }

    public String getCompletionNotes() {
        return completionNotes;
    }

    public void setCompletionNotes(String completionNotes) {
        this.completionNotes = completionNotes;
    }

    public long getCompletionTimestamp() {
        return completionTimestamp;
    }

    public void setCompletionTimestamp(long completionTimestamp) {
        this.completionTimestamp = completionTimestamp;
    }
} 