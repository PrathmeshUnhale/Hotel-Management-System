package com.example.hotelmanagement.models;

import com.google.firebase.Timestamp;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.ArrayList;
import java.util.Date;

public class FoodOrderModel {
    private String orderId;
    private String tableNumber;
    private String roomNumber;
    private List<Map<String, Object>> items;
    private String status;  // PENDING, PREPARING, READY, DELIVERED, CANCELLED
    private String notes;
    private String waiterId;
    private String waiterName;
    private Timestamp orderTime;
    private Timestamp preparedTime;
    private Timestamp readyTime;
    private Timestamp deliveredTime;
    private Timestamp completedTime;
    private double totalAmount;
    private String billId;
    private String paymentStatus;
    private String paymentMethod;
    private Timestamp paymentTime;

    // Empty constructor for Firebase
    public FoodOrderModel() {
        this.paymentStatus = "PENDING";
        this.orderTime = Timestamp.now();
    }

    public FoodOrderModel(String tableNumber, String roomNumber, List<Map<String, Object>> items, 
                           String notes, String waiterId, String waiterName, double totalAmount) {
        this.orderId = UUID.randomUUID().toString();
        this.tableNumber = tableNumber;
        this.roomNumber = roomNumber;
        this.items = items;
        this.status = "PENDING";
        this.notes = notes;
        this.waiterId = waiterId;
        this.waiterName = waiterName;
        this.orderTime = Timestamp.now();
        this.totalAmount = totalAmount;
    }
    
    // Constructor with quantities already calculated - easier to use from UI code
    public FoodOrderModel(String tableNumber, String roomNumber, List<Map<String, Object>> items, 
                          String notes, String waiterId, String waiterName,
                          List<Map<String, Object>> orderItems, double totalAmount) {
        this.orderId = UUID.randomUUID().toString();
        this.tableNumber = tableNumber;
        this.roomNumber = roomNumber;
        this.items = items;
        this.status = "PENDING";
        this.notes = notes;
        this.waiterId = waiterId;
        this.waiterName = waiterName;
        this.orderTime = Timestamp.now();
        this.totalAmount = totalAmount;
    }
    
    // New constructor with all parameters
    public FoodOrderModel(String orderId, String tableNumber, String roomNumber, 
                         List<Map<String, Object>> items, Timestamp orderTime, 
                         String status, String notes, String waiterName, String waiterId,
                         Timestamp preparedTime, Timestamp readyTime, 
                         Timestamp deliveredTime, Timestamp completedTime, double totalAmount) {
        this.orderId = orderId;
        this.tableNumber = tableNumber;
        this.roomNumber = roomNumber;
        this.items = items;
        this.orderTime = orderTime;
        this.status = status;
        this.notes = notes;
        this.waiterName = waiterName;
        this.waiterId = waiterId;
        this.preparedTime = preparedTime;
        this.readyTime = readyTime;
        this.deliveredTime = deliveredTime;
        this.completedTime = completedTime;
        this.totalAmount = totalAmount;
    }

    // Getters and setters
    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public String getTableNumber() {
        return tableNumber;
    }

    public void setTableNumber(String tableNumber) {
        this.tableNumber = tableNumber;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(String roomNumber) {
        this.roomNumber = roomNumber;
    }

    public List<Map<String, Object>> getItems() {
        return items;
    }

    public void setItems(List<Map<String, Object>> items) {
        this.items = items;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        // Debug log
        System.out.println("MODEL_DEBUG: Changing status from " + this.status + " to " + status);
        
        // Set the new status
        this.status = status;
        
        // Make sure timestamps are properly set based on status
        if (status.equals("PENDING")) {
            this.preparedTime = null;
            this.readyTime = null;
            this.deliveredTime = null;
            this.completedTime = null;
        } else if (status.equals("PREPARING") && this.preparedTime == null) {
            this.preparedTime = Timestamp.now();
            this.readyTime = null;
            this.deliveredTime = null;
            this.completedTime = null;
        } else if (status.equals("READY") && this.readyTime == null) {
            this.readyTime = Timestamp.now();
            this.deliveredTime = null;
            this.completedTime = null;
        } else if (status.equals("DELIVERED") && this.deliveredTime == null) {
            this.deliveredTime = Timestamp.now();
            this.completedTime = null;
        } else if (status.equals("COMPLETED") && this.completedTime == null) {
            this.completedTime = Timestamp.now();
        }
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getWaiterId() {
        return waiterId;
    }

    public void setWaiterId(String waiterId) {
        this.waiterId = waiterId;
    }

    public String getWaiterName() {
        return waiterName;
    }

    public void setWaiterName(String waiterName) {
        this.waiterName = waiterName;
    }

    public Timestamp getOrderTime() {
        return orderTime;
    }

    public void setOrderTime(Timestamp orderTime) {
        this.orderTime = orderTime;
    }

    public Timestamp getPreparedTime() {
        return preparedTime;
    }

    public void setPreparedTime(Timestamp preparedTime) {
        this.preparedTime = preparedTime;
    }

    public Timestamp getReadyTime() {
        return readyTime;
    }

    public void setReadyTime(Timestamp readyTime) {
        this.readyTime = readyTime;
    }

    public Timestamp getDeliveredTime() {
        return deliveredTime;
    }

    public void setDeliveredTime(Timestamp deliveredTime) {
        this.deliveredTime = deliveredTime;
    }

    public Timestamp getCompletedTime() {
        return completedTime;
    }

    public void setCompletedTime(Timestamp completedTime) {
        this.completedTime = completedTime;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(double totalAmount) {
        this.totalAmount = totalAmount;
    }
    
    // Getter and setter for billId
    public String getBillId() {
        return billId;
    }
    
    public void setBillId(String billId) {
        this.billId = billId;
    }

    public String getPaymentStatus() {
        return paymentStatus != null ? paymentStatus : "PENDING";
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }
    
    // Getter and setter for paymentMethod
    public String getPaymentMethod() {
        return paymentMethod;
    }
    
    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }
    
    // Getter and setter for paymentTime
    public Timestamp getPaymentTime() {
        return paymentTime;
    }
    
    public void setPaymentTime(Timestamp paymentTime) {
        this.paymentTime = paymentTime;
    }

    public boolean isReadyForHospitality() {
        return "READY".equals(status);
    }

    // Helper method to get ready time as Date
    public Date getReadyTimeAsDate() {
        return readyTime != null ? readyTime.toDate() : null;
    }

    // Helper method to get delivered time as Date
    public Date getDeliveredTimeAsDate() {
        return deliveredTime != null ? deliveredTime.toDate() : null;
    }

    // Method to check if kitchen staff can handle this status
    public boolean canKitchenHandleStatus(String newStatus) {
        // Kitchen can handle all statuses except COMPLETED
        return !newStatus.equals("COMPLETED");
    }

    // Method to check if hospitality staff can handle this status
    public boolean canHospitalityHandleStatus(String newStatus) {
        // Hospitality can only handle statuses after READY
        return newStatus.equals("DELIVERED") || 
               newStatus.equals("COMPLETED");
    }

    // Method to check if status transition is valid
    public boolean isValidStatusTransition(String newStatus) {
        if (newStatus == null || this.status == null) {
            return false;
        }
        
        switch (this.status) {
            case "PENDING":
                return newStatus.equals("PREPARING") || newStatus.equals("CANCELLED");
            case "PREPARING":
                return newStatus.equals("READY") || newStatus.equals("CANCELLED");
            case "READY":
                return newStatus.equals("DELIVERED") || newStatus.equals("CANCELLED");
            case "DELIVERED":
                return newStatus.equals("COMPLETED") || newStatus.equals("CANCELLED");
            case "COMPLETED":
            case "CANCELLED":
                return false; // Terminal states
            default:
                return false;
        }
    }
    
    /**
     * Get the next logical status in the workflow
     * @return The next status or null if at terminal state
     */
    public String getNextStatus() {
        switch (this.status) {
            case "PENDING":
                return "PREPARING";
            case "PREPARING":
                return "READY";
            case "READY":
                return "DELIVERED";
            case "DELIVERED":
                return "COMPLETED";
            case "COMPLETED":
            case "CANCELLED":
                return null; // Terminal states
            default:
                return null;
        }
    }
    
    /**
     * Check if this order is in a terminal state (completed or cancelled)
     * @return true if order is in a terminal state
     */
    public boolean isTerminalState() {
        return "COMPLETED".equals(status) || "CANCELLED".equals(status);
    }
    
    /**
     * Check if this order is active (not in a terminal state)
     * @return true if order is active
     */
    public boolean isActive() {
        return !isTerminalState();
    }
} 