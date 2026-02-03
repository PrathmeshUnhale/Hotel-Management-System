package com.example.hotelmanagement;

import java.util.HashMap;
import java.util.Map;

public class Reservation {
    // Status Constants
    public static final String STATUS_CONFIRMED = "CONFIRMED";
    public static final String STATUS_CHECKED_IN = "CHECKED_IN";
    public static final String STATUS_CHECKED_OUT = "CHECKED_OUT";
    public static final String STATUS_CANCELLED = "CANCELLED";

    // Payment Status Constants
    public static final String PAYMENT_PENDING = "PENDING";
    public static final String PAYMENT_COMPLETED = "COMPLETED";
    public static final String PAYMENT_REFUNDED = "REFUNDED";

    // Room Types
    public static final String ROOM_TYPE_STANDARD = "STANDARD";
    public static final String ROOM_TYPE_DELUXE = "DELUXE";
    public static final String ROOM_TYPE_SUITE = "SUITE";

    // Room availability status
    public static final String ROOM_AVAILABLE = "AVAILABLE";
    public static final String ROOM_OCCUPIED = "OCCUPIED";
    public static final String ROOM_MAINTENANCE = "MAINTENANCE";

    // Static map to store room information
    private static final Map<Integer, RoomInfo> rooms = new HashMap<>();

    // Initialize rooms
    static {
        // Initialize Standard Rooms (101-110)
        for (int i = 101; i <= 110; i++) {
            rooms.put(i, new RoomInfo(i, ROOM_TYPE_STANDARD, ROOM_AVAILABLE));
        }

        // Initialize Deluxe Rooms (201-210)
        for (int i = 201; i <= 210; i++) {
            rooms.put(i, new RoomInfo(i, ROOM_TYPE_DELUXE, ROOM_AVAILABLE));
        }

        // Initialize Suite Rooms (301-310)
        for (int i = 301; i <= 310; i++) {
            rooms.put(i, new RoomInfo(i, ROOM_TYPE_SUITE, ROOM_AVAILABLE));
        }
    }

    private int id;
    private String guestName;
    private String phoneNumber;
    private int roomNumber;
    private String roomType;
    private String checkInDate;
    private String checkOutDate;
    private String status;
    private double totalPrice;
    private String paymentStatus;

    // Constructor
    public Reservation() {
        this.status = STATUS_CONFIRMED;
        this.paymentStatus = PAYMENT_PENDING;
    }

    // Static methods for room management
    public static boolean isRoomAvailable(int roomNumber) {
        RoomInfo room = rooms.get(roomNumber);
        return room != null && room.getStatus().equals(ROOM_AVAILABLE);
    }

    public static String getRoomTypeByNumber(int roomNumber) {
        RoomInfo room = rooms.get(roomNumber);
        return room != null ? room.getRoomType() : null;
    }

    public static void setRoomStatus(int roomNumber, String status) {
        RoomInfo room = rooms.get(roomNumber);
        if (room != null) {
            room.setStatus(status);
        }
    }

    public static Map<Integer, RoomInfo> getAvailableRooms(String roomType) {
        Map<Integer, RoomInfo> availableRooms = new HashMap<>();
        for (Map.Entry<Integer, RoomInfo> entry : rooms.entrySet()) {
            RoomInfo room = entry.getValue();
            if (room.getStatus().equals(ROOM_AVAILABLE) &&
                    (roomType == null || room.getRoomType().equals(roomType))) {
                availableRooms.put(entry.getKey(), room);
            }
        }
        return availableRooms;
    }

    // New methods for room occupancy management
    public boolean occupyRoom() {
        if (roomNumber <= 0) {
            return false;
        }

        RoomInfo room = rooms.get(roomNumber);
        if (room != null && room.getStatus().equals(ROOM_AVAILABLE)) {
            room.setStatus(ROOM_OCCUPIED);
            this.status = STATUS_CHECKED_IN;
            return true;
        }
        return false;
    }

    public boolean deallocateRoom() {
        if (roomNumber <= 0) {
            return false;
        }

        RoomInfo room = rooms.get(roomNumber);
        if (room != null && room.getStatus().equals(ROOM_OCCUPIED)) {
            room.setStatus(ROOM_AVAILABLE);
            this.status = STATUS_CHECKED_OUT;
            return true;
        }
        return false;
    }

    public boolean cancelReservation() {
        if (this.status.equals(STATUS_CONFIRMED)) {
            RoomInfo room = rooms.get(roomNumber);
            if (room != null) {
                room.setStatus(ROOM_AVAILABLE);
            }
            this.status = STATUS_CANCELLED;
            return true;
        }
        return false;
    }

    // Method to check if a room exists
    public static boolean isValidRoom(int roomNumber) {
        return rooms.containsKey(roomNumber);
    }

    // Method to get room price based on type (you can adjust the prices as needed)
    public static double getRoomPrice(int roomNumber) {
        RoomInfo room = rooms.get(roomNumber);
        if (room != null) {
            switch (room.getRoomType()) {
                case ROOM_TYPE_STANDARD:
                    return 100.0;
                case ROOM_TYPE_DELUXE:
                    return 200.0;
                case ROOM_TYPE_SUITE:
                    return 300.0;
                default:
                    return 0.0;
            }
        }
        return 0.0;
    }

    // Getters and Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getGuestName() {
        return guestName;
    }

    public void setGuestName(String guestName) {
        this.guestName = guestName;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public int getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(int roomNumber) {
        this.roomNumber = roomNumber;
    }

    public String getRoomType() {
        return roomType;
    }

    public void setRoomType(String roomType) {
        this.roomType = roomType;
    }

    public String getCheckInDate() {
        return checkInDate;
    }

    public void setCheckInDate(String checkInDate) {
        this.checkInDate = checkInDate;
    }

    public String getCheckOutDate() {
        return checkOutDate;
    }

    public void setCheckOutDate(String checkOutDate) {
        this.checkOutDate = checkOutDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public double getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(double totalPrice) {
        this.totalPrice = totalPrice;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    // Utility methods
    public boolean isActive() {
        return status.equals(STATUS_CONFIRMED) || status.equals(STATUS_CHECKED_IN);
    }

    public boolean isCheckedIn() {
        return status.equals(STATUS_CHECKED_IN);
    }

    public boolean isCheckedOut() {
        return status.equals(STATUS_CHECKED_OUT);
    }

    public boolean isCancelled() {
        return status.equals(STATUS_CANCELLED);
    }

    public boolean isPaymentCompleted() {
        return paymentStatus.equals(PAYMENT_COMPLETED);
    }

    public boolean isPaymentPending() {
        return paymentStatus.equals(PAYMENT_PENDING);
    }

    public boolean isPaymentRefunded() {
        return paymentStatus.equals(PAYMENT_REFUNDED);
    }

    // Inner class to store room information
    public static class RoomInfo {
        private final int roomNumber;
        private final String roomType;
        private String status;

        public RoomInfo(int roomNumber, String roomType, String status) {
            this.roomNumber = roomNumber;
            this.roomType = roomType;
            this.status = status;
        }

        public int getRoomNumber() { return roomNumber; }
        public String getRoomType() { return roomType; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }
}