package com.example.hotelmanagement.models;

import java.util.Date;

/**
 * Model class representing a notification about a food order status change
 */
public class NotificationModel {
    private int id;
    private String orderId;
    private String type;
    private String message;
    private Date timestamp;
    private boolean read;
    private String recipientId;

    // Default constructor
    public NotificationModel() {
    }

    public NotificationModel(int id, String orderId, String type, String message, 
                            Date timestamp, boolean read, String recipientId) {
        this.id = id;
        this.orderId = orderId;
        this.type = type;
        this.message = message;
        this.timestamp = timestamp;
        this.read = read;
        this.recipientId = recipientId;
    }

    // Getters and Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Date getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Date timestamp) {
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