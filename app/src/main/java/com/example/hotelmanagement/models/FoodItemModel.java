package com.example.hotelmanagement.models;

import android.os.Parcel;
import android.os.Parcelable;

import java.util.UUID;

public class FoodItemModel implements Parcelable {
    private String itemId;
    private String name;
    private double price;
    private String description;
    private String category;
    private String imageUrl;
    private boolean isAvailable;
    private int quantity;

    // Empty constructor required for Firebase
    public FoodItemModel() {
        this.quantity = 1; // Default quantity
    }

    public FoodItemModel(String name, double price, String description, String category, String imageUrl) {
        this.itemId = UUID.randomUUID().toString();
        this.name = name;
        this.price = price;
        this.description = description;
        this.category = category;
        this.imageUrl = imageUrl;
        this.isAvailable = true;
        this.quantity = 1; // Default quantity
    }

    // Parcelable implementation
    protected FoodItemModel(Parcel in) {
        itemId = in.readString();
        name = in.readString();
        price = in.readDouble();
        description = in.readString();
        category = in.readString();
        imageUrl = in.readString();
        isAvailable = in.readByte() != 0;
        quantity = in.readInt();
    }

    public static final Creator<FoodItemModel> CREATOR = new Creator<FoodItemModel>() {
        @Override
        public FoodItemModel createFromParcel(Parcel in) {
            return new FoodItemModel(in);
        }

        @Override
        public FoodItemModel[] newArray(int size) {
            return new FoodItemModel[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(itemId);
        dest.writeString(name);
        dest.writeDouble(price);
        dest.writeString(description);
        dest.writeString(category);
        dest.writeString(imageUrl);
        dest.writeByte((byte) (isAvailable ? 1 : 0));
        dest.writeInt(quantity);
    }

    // Getters and setters
    public String getItemId() {
        return itemId;
    }

    public void setItemId(String itemId) {
        this.itemId = itemId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public boolean isAvailable() {
        return isAvailable;
    }

    public void setAvailable(boolean available) {
        isAvailable = available;
    }
    
    public int getQuantity() {
        return quantity;
    }
    
    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }
} 