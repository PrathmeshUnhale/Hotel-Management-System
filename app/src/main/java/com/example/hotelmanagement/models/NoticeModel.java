package com.example.hotelmanagement.models;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class NoticeModel {
    private String id;
    private String title;
    private String message;
    private String type; // HOLIDAY, PROMOTION, ANNOUNCEMENT, EVENT, OTHER
    private long timestamp;
    private String postedBy;
    private String postedByName;
    private boolean isActive;
    private String date; // Used for compatibility with old Notice class

    // Default constructor required for Firebase
    public NoticeModel() {
        this.timestamp = System.currentTimeMillis();
    }

    // Constructor for new notice
    public NoticeModel(String title, String message, String type, String postedBy, String postedByName) {
        this.title = title;
        this.message = message;
        this.type = type;
        this.postedBy = postedBy;
        this.postedByName = postedByName;
        this.timestamp = System.currentTimeMillis();
        this.isActive = true;
    }

    // Constructor for compatibility with old Notice class
    public NoticeModel(String id, String title, String type, String message, String date, String postedBy) {
        this.id = id;
        this.title = title;
        this.message = message;
        this.type = type;
        this.postedBy = postedBy;
        this.date = date;
        this.timestamp = System.currentTimeMillis();
        this.isActive = true;
    }

    // Constructor with all fields
    public NoticeModel(String id, String title, String message, String type, long timestamp, 
                     String postedBy, String postedByName, boolean isActive) {
        this.id = id;
        this.title = title;
        this.message = message;
        this.type = type;
        this.timestamp = timestamp;
        this.postedBy = postedBy;
        this.postedByName = postedByName;
        this.isActive = isActive;
    }

    // Convert to Map for Firebase
    public Map<String, Object> toMap() {
        HashMap<String, Object> result = new HashMap<>();
        result.put("title", title);
        result.put("message", message);
        result.put("type", type);
        result.put("timestamp", timestamp);
        result.put("postedBy", postedBy);
        result.put("postedByName", postedByName);
        result.put("isActive", isActive);
        return result;
    }

    // Get formatted date from timestamp
    public String getDate() {
        if (date != null && !date.isEmpty()) {
            return date;
        }
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
        return dateFormat.format(new Date(timestamp));
    }

    // Getters and Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getPostedBy() {
        return postedBy;
    }

    public void setPostedBy(String postedBy) {
        this.postedBy = postedBy;
    }

    public String getPostedByName() {
        return postedByName;
    }

    public void setPostedByName(String postedByName) {
        this.postedByName = postedByName;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }
} 