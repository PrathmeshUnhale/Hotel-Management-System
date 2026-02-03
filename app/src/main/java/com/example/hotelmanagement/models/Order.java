package com.example.hotelmanagement.models;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.database.Exclude;
import com.google.firebase.database.IgnoreExtraProperties;

import java.util.List;
import java.util.Objects;

@IgnoreExtraProperties
public class Order {
    private String orderId;
    private String tableNumber;
    private String status;
    private List<OrderItem> items;
    private double totalAmount;
    private String timestamp;
    private String customerName;
    private String paymentMethod;
    private boolean isPaid;

    // Default constructor required for Firebase
    public Order() {
    }

    public Order(String orderId, String tableNumber, String status, List<OrderItem> items, 
                double totalAmount, String timestamp, String customerName, String paymentMethod) {
        this.orderId = orderId;
        this.tableNumber = tableNumber;
        this.status = status;
        this.items = items;
        this.totalAmount = totalAmount;
        this.timestamp = timestamp;
        this.customerName = customerName;
        this.paymentMethod = paymentMethod;
        this.isPaid = false;
    }

    // Getters and Setters
    @NonNull
    public String getOrderId() {
        return orderId != null ? orderId : "";
    }

    public void setOrderId(@NonNull String orderId) {
        this.orderId = orderId;
    }

    @NonNull
    public String getTableNumber() {
        return tableNumber != null ? tableNumber : "";
    }

    public void setTableNumber(@NonNull String tableNumber) {
        this.tableNumber = tableNumber;
    }

    @NonNull
    public String getStatus() {
        return status != null ? status : "Pending";
    }

    public void setStatus(@NonNull String status) {
        this.status = status;
    }

    @Nullable
    public List<OrderItem> getItems() {
        return items;
    }

    public void setItems(@Nullable List<OrderItem> items) {
        this.items = items;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(double totalAmount) {
        this.totalAmount = totalAmount;
    }

    @NonNull
    public String getTimestamp() {
        return timestamp != null ? timestamp : "";
    }

    public void setTimestamp(@NonNull String timestamp) {
        this.timestamp = timestamp;
    }

    @Nullable
    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(@Nullable String customerName) {
        this.customerName = customerName;
    }

    @Nullable
    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(@Nullable String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public boolean isPaid() {
        return isPaid;
    }

    public void setPaid(boolean paid) {
        isPaid = paid;
    }

    @Exclude
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    @Exclude
    public double calculateTotal() {
        if (items == null) return 0.0;
        return items.stream()
                .mapToDouble(item -> item.getPrice() * item.getQuantity())
                .sum();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Order order = (Order) o;
        return Double.compare(order.totalAmount, totalAmount) == 0 &&
                isPaid == order.isPaid &&
                Objects.equals(orderId, order.orderId) &&
                Objects.equals(tableNumber, order.tableNumber) &&
                Objects.equals(status, order.status) &&
                Objects.equals(items, order.items) &&
                Objects.equals(timestamp, order.timestamp) &&
                Objects.equals(customerName, order.customerName) &&
                Objects.equals(paymentMethod, order.paymentMethod);
    }

    @Override
    public int hashCode() {
        return Objects.hash(orderId, tableNumber, status, items, totalAmount, 
                          timestamp, customerName, paymentMethod, isPaid);
    }
} 