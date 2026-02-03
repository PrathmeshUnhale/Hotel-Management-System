package com.example.hotelmanagement.models;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * Model class representing a hotel room
 */
public class RoomModel implements Serializable {
    // Room types
    public static final String TYPE_STANDARD = "STANDARD";
    public static final String TYPE_DELUXE = "DELUXE";
    public static final String TYPE_SUITE = "SUITE";

    // Room status
    public static final String STATUS_AVAILABLE = "AVAILABLE";
    public static final String STATUS_OCCUPIED = "OCCUPIED";
    public static final String STATUS_MAINTENANCE = "MAINTENANCE";
    public static final String STATUS_CLEANING = "CLEANING";
    
    // Room pricing (per night)
    public static final double PRICE_STANDARD = 1200.0;  // Rs. 1200
    public static final double PRICE_DELUXE = 2500.0;    // Rs. 2500
    public static final double PRICE_SUITE = 5000.0;     // Rs. 5000
    
    // Room configurations
    private static final Map<String, Integer> roomRanges = new HashMap<>();
    
    static {
        // Room number ranges for each type
        roomRanges.put(TYPE_STANDARD, 10); // Rooms 101-110
        roomRanges.put(TYPE_DELUXE, 5);    // Rooms 201-205
        roomRanges.put(TYPE_SUITE, 5);     // Rooms 301-305
    }
    
    private String roomNumber;
    private String roomType;
    private String status;
    private double pricePerNight;
    private int maxOccupants;
    private String features;
    private String description;
    
    // Default constructor required for Firebase
    public RoomModel() {
        // Initialize default values
        this.status = STATUS_AVAILABLE;
        this.maxOccupants = 2;
    }
    
    // Constructor with required fields
    public RoomModel(String roomNumber, String roomType) {
        this();
        this.roomNumber = roomNumber;
        this.roomType = roomType;
        
        // Set type-specific values
        initializeRoomTypeData();
    }
    
    // Full constructor
    public RoomModel(String roomNumber, String roomType, String status, 
                     double pricePerNight, int maxOccupants, 
                     String features, String description) {
        this.roomNumber = roomNumber;
        this.roomType = roomType;
        this.status = status;
        this.pricePerNight = pricePerNight;
        this.maxOccupants = maxOccupants;
        this.features = features;
        this.description = description;
    }
    
    // Helper method to initialize type-specific data
    private void initializeRoomTypeData() {
        switch (roomType) {
            case TYPE_STANDARD:
                this.pricePerNight = PRICE_STANDARD;
                this.maxOccupants = 2;
                this.features = "TV, AC, Wi-Fi, Attached Bathroom";
                this.description = "Cozy standard room with all basic amenities";
                break;
            case TYPE_DELUXE:
                this.pricePerNight = PRICE_DELUXE;
                this.maxOccupants = 3;
                this.features = "TV, AC, Wi-Fi, Mini Refrigerator, Tea/Coffee Maker, Attached Bathroom";
                this.description = "Spacious deluxe room with premium amenities";
                break;
            case TYPE_SUITE:
                this.pricePerNight = PRICE_SUITE;
                this.maxOccupants = 4;
                this.features = "TV, AC, Wi-Fi, Mini Refrigerator, Tea/Coffee Maker, Kitchenette, Living Area, Dining Area, Attached Bathroom with Bathtub";
                this.description = "Luxurious suite with separate living area and premium amenities";
                break;
            default:
                this.pricePerNight = PRICE_STANDARD;
                this.maxOccupants = 2;
                this.features = "TV, AC, Wi-Fi, Attached Bathroom";
                this.description = "Comfortable room with standard amenities";
        }
    }
    
    // Static utility methods
    
    /**
     * Get the price per night for a specific room type
     * @param roomType The type of room
     * @return The price per night
     */
    public static double getPriceForType(String roomType) {
        switch (roomType) {
            case TYPE_STANDARD: return PRICE_STANDARD;
            case TYPE_DELUXE: return PRICE_DELUXE;
            case TYPE_SUITE: return PRICE_SUITE;
            default: return PRICE_STANDARD;
        }
    }
    
    /**
     * Get the room type based on room number
     * @param roomNumber The room number
     * @return The room type
     */
    public static String getRoomTypeFromNumber(String roomNumber) {
        if (roomNumber == null || roomNumber.isEmpty()) {
            return TYPE_STANDARD;
        }
        
        try {
            int num = Integer.parseInt(roomNumber);
            if (num >= 101 && num <= 110) {
                return TYPE_STANDARD;
            } else if (num >= 201 && num <= 205) {
                return TYPE_DELUXE;
            } else if (num >= 301 && num <= 305) {
                return TYPE_SUITE;
            }
        } catch (NumberFormatException e) {
            // Handle the case where room number isn't numeric
        }
        
        return TYPE_STANDARD;
    }
    
    /**
     * Check if a room number is valid within our hotel configuration
     * @param roomNumber The room number to check
     * @return True if it's a valid room number
     */
    public static boolean isValidRoomNumber(String roomNumber) {
        if (roomNumber == null || roomNumber.isEmpty()) {
            return false;
        }
        
        try {
            int num = Integer.parseInt(roomNumber);
            return (num >= 101 && num <= 110) || // Standard rooms
                   (num >= 201 && num <= 205) || // Deluxe rooms
                   (num >= 301 && num <= 305);   // Suites
        } catch (NumberFormatException e) {
            return false;
        }
    }
    
    /**
     * Get total number of rooms
     * @return Total number of rooms in the hotel
     */
    public static int getTotalRoomCount() {
        int total = 0;
        for (int count : roomRanges.values()) {
            total += count;
        }
        return total;
    }
    
    /**
     * Get number of rooms of a specific type
     * @param roomType The type of room
     * @return The number of rooms of that type
     */
    public static int getRoomCountByType(String roomType) {
        return roomRanges.getOrDefault(roomType, 0);
    }
    
    // Convert to/from Map for Firebase
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("roomNumber", roomNumber);
        map.put("roomType", roomType);
        map.put("status", status);
        map.put("pricePerNight", pricePerNight);
        map.put("maxOccupants", maxOccupants);
        map.put("features", features);
        map.put("description", description);
        return map;
    }
    
    public static RoomModel fromMap(Map<String, Object> map) {
        RoomModel room = new RoomModel();
        room.roomNumber = (String) map.get("roomNumber");
        room.roomType = (String) map.get("roomType");
        room.status = (String) map.get("status");
        
        Object priceObj = map.get("pricePerNight");
        if (priceObj instanceof Double) {
            room.pricePerNight = (Double) priceObj;
        } else if (priceObj instanceof Long) {
            room.pricePerNight = ((Long) priceObj).doubleValue();
        }
        
        Object occupantsObj = map.get("maxOccupants");
        if (occupantsObj instanceof Integer) {
            room.maxOccupants = (Integer) occupantsObj;
        } else if (occupantsObj instanceof Long) {
            room.maxOccupants = ((Long) occupantsObj).intValue();
        }
        
        room.features = (String) map.get("features");
        room.description = (String) map.get("description");
        
        return room;
    }
    
    // Getters and Setters
    public String getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(String roomNumber) {
        this.roomNumber = roomNumber;
    }

    public String getRoomType() {
        return roomType;
    }

    public void setRoomType(String roomType) {
        this.roomType = roomType;
        initializeRoomTypeData(); // Update type-specific data
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public double getPricePerNight() {
        return pricePerNight;
    }

    public void setPricePerNight(double pricePerNight) {
        this.pricePerNight = pricePerNight;
    }

    public int getMaxOccupants() {
        return maxOccupants;
    }

    public void setMaxOccupants(int maxOccupants) {
        this.maxOccupants = maxOccupants;
    }

    public String getFeatures() {
        return features;
    }

    public void setFeatures(String features) {
        this.features = features;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
} 