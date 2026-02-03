package com.example.hotelmanagement.models;

import com.google.firebase.Timestamp;

import java.io.Serializable;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Model class representing a hotel room booking
 */
public class RoomBookingModel implements Serializable {
    // Booking status constants
    public static final String STATUS_CONFIRMED = "CONFIRMED";
    public static final String STATUS_CHECKED_IN = "CHECKED_IN";
    public static final String STATUS_CHECKED_OUT = "CHECKED_OUT";
    public static final String STATUS_CANCELLED = "CANCELLED";
    
    // Payment status constants
    public static final String PAYMENT_PENDING = "PENDING";
    public static final String PAYMENT_PARTIAL = "PARTIAL";
    public static final String PAYMENT_COMPLETED = "COMPLETED";
    public static final String PAYMENT_REFUNDED = "REFUNDED";
    
    // Booking ID
    private String bookingId;
    
    // Guest information
    private String guestName;
    private String guestPhone;
    private String guestEmail;
    private String guestIdType;  // Passport, Driver's License, etc.
    private String guestIdNumber;
    private int numGuests;
    
    // Room information
    private String roomNumber;
    private String roomType;
    private double roomRate;
    
    // Booking dates
    private Timestamp checkInDate;
    private Timestamp checkOutDate;
    private Timestamp bookingDate;
    private int numNights;
    
    // Status information
    private String bookingStatus;
    private String paymentStatus;
    
    // Payment information
    private double totalAmount;
    private double paidAmount;
    private double pendingAmount;
    private String paymentMethod;
    private Map<String, Object> paymentDetails;
    
    // Special requests and notes
    private String specialRequests;
    private String staffNotes;
    
    // Default constructor required for Firebase
    public RoomBookingModel() {
        // Initialize with defaults
        this.bookingId = UUID.randomUUID().toString();
        this.bookingDate = Timestamp.now();
        this.bookingStatus = STATUS_CONFIRMED;
        this.paymentStatus = PAYMENT_PENDING;
        this.numGuests = 1;
        this.numNights = 1;
        this.totalAmount = 0.0;
        this.paidAmount = 0.0;
        this.pendingAmount = 0.0;
        this.paymentDetails = new HashMap<>();
    }
    
    // Constructor with essential fields
    public RoomBookingModel(String guestName, String guestPhone, String roomNumber, 
                           String roomType, Timestamp checkInDate, Timestamp checkOutDate) {
        this();
        this.guestName = guestName;
        this.guestPhone = guestPhone;
        this.roomNumber = roomNumber;
        this.roomType = roomType;
        this.checkInDate = checkInDate;
        this.checkOutDate = checkOutDate;
        
        // Calculate nights and total amount
        calculateNightsAndAmount();
    }
    
    // Calculate number of nights and total amount
    public void calculateNightsAndAmount() {
        if (checkInDate != null && checkOutDate != null) {
            // Calculate number of nights
            long diffInMillis = checkOutDate.toDate().getTime() - checkInDate.toDate().getTime();
            this.numNights = (int) TimeUnit.DAYS.convert(diffInMillis, TimeUnit.MILLISECONDS);
            if (this.numNights < 1) this.numNights = 1; // Minimum 1 night
            
            // Calculate total amount
            double ratePerNight = (roomRate > 0) ? roomRate : getRateFromType();
            this.totalAmount = ratePerNight * numNights;
            
            // Update pending amount
            this.pendingAmount = this.totalAmount - this.paidAmount;
        }
    }
    
    // Helper method to get room rate based on room type
    private double getRateFromType() {
        switch (roomType) {
            case RoomModel.TYPE_STANDARD:
                return RoomModel.PRICE_STANDARD;
            case RoomModel.TYPE_DELUXE:
                return RoomModel.PRICE_DELUXE;
            case RoomModel.TYPE_SUITE:
                return RoomModel.PRICE_SUITE;
            default:
                return RoomModel.PRICE_STANDARD;
        }
    }
    
    // Check if a booking is active (confirmed or checked-in)
    public boolean isActive() {
        return STATUS_CONFIRMED.equals(bookingStatus) || STATUS_CHECKED_IN.equals(bookingStatus);
    }
    
    // Convert string date to Timestamp
    public static Timestamp stringToTimestamp(String dateString) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            Date date = sdf.parse(dateString);
            return new Timestamp(date);
        } catch (ParseException e) {
            return Timestamp.now();
        }
    }
    
    // Convert Timestamp to string date
    public static String timestampToString(Timestamp timestamp) {
        if (timestamp == null) return "";
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        return sdf.format(timestamp.toDate());
    }
    
    // Convert to Map for Firebase
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("bookingId", bookingId);
        map.put("guestName", guestName);
        map.put("guestPhone", guestPhone);
        map.put("guestEmail", guestEmail);
        map.put("guestIdType", guestIdType);
        map.put("guestIdNumber", guestIdNumber);
        map.put("numGuests", numGuests);
        map.put("roomNumber", roomNumber);
        map.put("roomType", roomType);
        map.put("roomRate", roomRate);
        map.put("checkInDate", checkInDate);
        map.put("checkOutDate", checkOutDate);
        map.put("bookingDate", bookingDate);
        map.put("numNights", numNights);
        map.put("bookingStatus", bookingStatus);
        map.put("paymentStatus", paymentStatus);
        map.put("totalAmount", totalAmount);
        map.put("paidAmount", paidAmount);
        map.put("pendingAmount", pendingAmount);
        map.put("paymentMethod", paymentMethod);
        map.put("paymentDetails", paymentDetails);
        map.put("specialRequests", specialRequests);
        map.put("staffNotes", staffNotes);
        return map;
    }
    
    // Create from Map from Firebase
    public static RoomBookingModel fromMap(Map<String, Object> map) {
        RoomBookingModel booking = new RoomBookingModel();
        
        booking.bookingId = (String) map.get("bookingId");
        booking.guestName = (String) map.get("guestName");
        booking.guestPhone = (String) map.get("guestPhone");
        booking.guestEmail = (String) map.get("guestEmail");
        booking.guestIdType = (String) map.get("guestIdType");
        booking.guestIdNumber = (String) map.get("guestIdNumber");
        
        // Handle numeric fields which might be Long from Firebase
        Object numGuestsObj = map.get("numGuests");
        if (numGuestsObj instanceof Long) {
            booking.numGuests = ((Long) numGuestsObj).intValue();
        } else if (numGuestsObj instanceof Integer) {
            booking.numGuests = (Integer) numGuestsObj;
        }
        
        booking.roomNumber = (String) map.get("roomNumber");
        booking.roomType = (String) map.get("roomType");
        
        Object roomRateObj = map.get("roomRate");
        if (roomRateObj instanceof Double) {
            booking.roomRate = (Double) roomRateObj;
        } else if (roomRateObj instanceof Long) {
            booking.roomRate = ((Long) roomRateObj).doubleValue();
        }
        
        booking.checkInDate = (Timestamp) map.get("checkInDate");
        booking.checkOutDate = (Timestamp) map.get("checkOutDate");
        booking.bookingDate = (Timestamp) map.get("bookingDate");
        
        Object numNightsObj = map.get("numNights");
        if (numNightsObj instanceof Long) {
            booking.numNights = ((Long) numNightsObj).intValue();
        } else if (numNightsObj instanceof Integer) {
            booking.numNights = (Integer) numNightsObj;
        }
        
        booking.bookingStatus = (String) map.get("bookingStatus");
        booking.paymentStatus = (String) map.get("paymentStatus");
        
        Object totalAmountObj = map.get("totalAmount");
        if (totalAmountObj instanceof Double) {
            booking.totalAmount = (Double) totalAmountObj;
        } else if (totalAmountObj instanceof Long) {
            booking.totalAmount = ((Long) totalAmountObj).doubleValue();
        }
        
        Object paidAmountObj = map.get("paidAmount");
        if (paidAmountObj instanceof Double) {
            booking.paidAmount = (Double) paidAmountObj;
        } else if (paidAmountObj instanceof Long) {
            booking.paidAmount = ((Long) paidAmountObj).doubleValue();
        }
        
        Object pendingAmountObj = map.get("pendingAmount");
        if (pendingAmountObj instanceof Double) {
            booking.pendingAmount = (Double) pendingAmountObj;
        } else if (pendingAmountObj instanceof Long) {
            booking.pendingAmount = ((Long) pendingAmountObj).doubleValue();
        }
        
        booking.paymentMethod = (String) map.get("paymentMethod");
        
        Object paymentDetailsObj = map.get("paymentDetails");
        if (paymentDetailsObj instanceof Map) {
            booking.paymentDetails = (Map<String, Object>) paymentDetailsObj;
        } else {
            booking.paymentDetails = new HashMap<>();
        }
        
        booking.specialRequests = (String) map.get("specialRequests");
        booking.staffNotes = (String) map.get("staffNotes");
        
        return booking;
    }
    
    // Getters and Setters
    public String getBookingId() {
        return bookingId;
    }

    public void setBookingId(String bookingId) {
        this.bookingId = bookingId;
    }

    public String getGuestName() {
        return guestName;
    }

    public void setGuestName(String guestName) {
        this.guestName = guestName;
    }

    public String getGuestPhone() {
        return guestPhone;
    }

    public void setGuestPhone(String guestPhone) {
        this.guestPhone = guestPhone;
    }

    public String getGuestEmail() {
        return guestEmail;
    }

    public void setGuestEmail(String guestEmail) {
        this.guestEmail = guestEmail;
    }

    public String getGuestIdType() {
        return guestIdType;
    }

    public void setGuestIdType(String guestIdType) {
        this.guestIdType = guestIdType;
    }

    public String getGuestIdNumber() {
        return guestIdNumber;
    }

    public void setGuestIdNumber(String guestIdNumber) {
        this.guestIdNumber = guestIdNumber;
    }

    public int getNumGuests() {
        return numGuests;
    }

    public void setNumGuests(int numGuests) {
        this.numGuests = numGuests;
    }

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
    }

    public double getRoomRate() {
        return roomRate;
    }

    public void setRoomRate(double roomRate) {
        this.roomRate = roomRate;
        calculateNightsAndAmount(); // Recalculate amount when rate changes
    }

    public Timestamp getCheckInDate() {
        return checkInDate;
    }

    public void setCheckInDate(Timestamp checkInDate) {
        this.checkInDate = checkInDate;
        calculateNightsAndAmount(); // Recalculate when date changes
    }

    public Timestamp getCheckOutDate() {
        return checkOutDate;
    }

    public void setCheckOutDate(Timestamp checkOutDate) {
        this.checkOutDate = checkOutDate;
        calculateNightsAndAmount(); // Recalculate when date changes
    }

    public Timestamp getBookingDate() {
        return bookingDate;
    }

    public void setBookingDate(Timestamp bookingDate) {
        this.bookingDate = bookingDate;
    }

    public int getNumNights() {
        return numNights;
    }

    public void setNumNights(int numNights) {
        this.numNights = numNights;
    }

    public String getBookingStatus() {
        return bookingStatus;
    }

    public void setBookingStatus(String bookingStatus) {
        this.bookingStatus = bookingStatus;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(double totalAmount) {
        this.totalAmount = totalAmount;
        this.pendingAmount = totalAmount - paidAmount;
    }

    public double getPaidAmount() {
        return paidAmount;
    }

    public void setPaidAmount(double paidAmount) {
        this.paidAmount = paidAmount;
        this.pendingAmount = totalAmount - paidAmount;
        
        // Update payment status based on payment amount
        if (paidAmount >= totalAmount) {
            this.paymentStatus = PAYMENT_COMPLETED;
        } else if (paidAmount > 0) {
            this.paymentStatus = PAYMENT_PARTIAL;
        } else {
            this.paymentStatus = PAYMENT_PENDING;
        }
    }

    public double getPendingAmount() {
        return pendingAmount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public Map<String, Object> getPaymentDetails() {
        return paymentDetails;
    }

    public void setPaymentDetails(Map<String, Object> paymentDetails) {
        this.paymentDetails = paymentDetails;
    }

    public String getSpecialRequests() {
        return specialRequests;
    }

    public void setSpecialRequests(String specialRequests) {
        this.specialRequests = specialRequests;
    }

    public String getStaffNotes() {
        return staffNotes;
    }

    public void setStaffNotes(String staffNotes) {
        this.staffNotes = staffNotes;
    }
} 