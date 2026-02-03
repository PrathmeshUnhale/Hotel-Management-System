package com.example.hotelmanagement.models;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.database.Exclude;
import com.google.firebase.database.IgnoreExtraProperties;

import java.util.Objects;

@IgnoreExtraProperties
public class OrderItem {
    private String itemId;
    private String name;
    private int quantity;
    private double price;
    private String notes;
    private String category;
    private boolean isSpecialRequest;

    // Default constructor required for Firebase
    public OrderItem() {
    }

    public OrderItem(String itemId, String name, int quantity, double price, 
                    String notes, String category, boolean isSpecialRequest) {
        this.itemId = itemId;
        this.name = name;
        this.quantity = quantity;
        this.price = price;
        this.notes = notes;
        this.category = category;
        this.isSpecialRequest = isSpecialRequest;
    }

    // Getters and Setters
    @NonNull
    public String getItemId() {
        return itemId != null ? itemId : "";
    }

    public void setItemId(@NonNull String itemId) {
        this.itemId = itemId;
    }

    @NonNull
    public String getName() {
        return name != null ? name : "";
    }

    public void setName(@NonNull String name) {
        this.name = name;
    }

    public int getQuantity() {
        return Math.max(quantity, 0);
    }

    public void setQuantity(int quantity) {
        this.quantity = Math.max(quantity, 0);
    }

    public double getPrice() {
        return Math.max(price, 0.0);
    }

    public void setPrice(double price) {
        this.price = Math.max(price, 0.0);
    }

    @Nullable
    public String getNotes() {
        return notes;
    }

    public void setNotes(@Nullable String notes) {
        this.notes = notes;
    }

    @Nullable
    public String getCategory() {
        return category;
    }

    public void setCategory(@Nullable String category) {
        this.category = category;
    }

    public boolean isSpecialRequest() {
        return isSpecialRequest;
    }

    public void setSpecialRequest(boolean specialRequest) {
        isSpecialRequest = specialRequest;
    }

    @Exclude
    public double getSubtotal() {
        return getPrice() * getQuantity();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        OrderItem orderItem = (OrderItem) o;
        return quantity == orderItem.quantity &&
                Double.compare(orderItem.price, price) == 0 &&
                isSpecialRequest == orderItem.isSpecialRequest &&
                Objects.equals(itemId, orderItem.itemId) &&
                Objects.equals(name, orderItem.name) &&
                Objects.equals(notes, orderItem.notes) &&
                Objects.equals(category, orderItem.category);
    }

    @Override
    public int hashCode() {
        return Objects.hash(itemId, name, quantity, price, notes, category, isSpecialRequest);
    }
} 