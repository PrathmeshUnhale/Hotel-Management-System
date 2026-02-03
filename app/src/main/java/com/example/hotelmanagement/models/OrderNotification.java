package com.example.hotelmanagement.models;

import com.google.firebase.Timestamp;

/**
 * Model class representing a notification about a food order status change
 */
public class OrderNotification {
    private String id;
    private String orderId;
    private String title;
    private String message;
    private String type;
    private Timestamp timestamp;
    private boolean read;
    private String recipientId;

    // Default constructor for Firebase
    public OrderNotification() {
    }

    public OrderNotification(String id, String orderId, String message, 
                            String type, Timestamp timestamp, boolean read, String recipientId) {
        this.id = id;
        this.orderId = orderId;
        this.message = message;
        this.type = type;
        this.timestamp = timestamp;
        this.read = read;
        this.recipientId = recipientId;
    }

    // Getters and Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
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

    public Timestamp getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Timestamp timestamp) {
        this.timestamp = timestamp;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public String getRecipientId() {
        return recipientId;
    }

    public void setRecipientId(String recipientId) {
        this.recipientId = recipientId;
    }
} 