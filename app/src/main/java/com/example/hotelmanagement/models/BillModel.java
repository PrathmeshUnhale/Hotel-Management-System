package com.example.hotelmanagement.models;

import com.google.firebase.Timestamp;
import java.io.Serializable;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class BillModel implements Serializable {
    private String billId;
    private String orderId;
    private String tableNumber;
    private String roomNumber;
    private List<Map<String, Object>> items;
    private double subtotal;
    private double discountPercentage;
    private double discountAmount;
    private double cgstRate;
    private double cgstAmount;
    private double sgstRate;
    private double sgstAmount;
    private double taxAmount;
    private double totalAmount;
    private String paymentMethod; // CASH, CARD, ONLINE
    private String paymentStatus; // PENDING, COMPLETED
    private Timestamp billTime;
    private Timestamp paymentTime;
    private String notes;
    private String staffId;
    private String staffName;
    private String businessName;
    private String businessAddress;
    private String businessGSTIN;
    private String businessPhone;
    private String businessEmail;
    private double gstAmount;
    private double gstRate;
    private long timestamp;
    private String gstNumber;
    private boolean isRoomBill; // Indicates if this is a room bill or food bill
    private String guestName; // Name of the guest for room bills
    private String bookingId; // Associated booking ID for room bills
    private String roomType; // Type of room for room bills
    private int daysStayed; // Number of days stayed for room bills
    private Timestamp checkInDate; // Check-in date for room bills
    private Timestamp checkOutDate; // Check-out date for room bills

    // Empty constructor for Firebase
    public BillModel() {
        // Initialize default values
        this.cgstRate = 6.0; // Updated to reflect 12% GST (6% CGST + 6% SGST)
        this.sgstRate = 6.0;
    }

    public BillModel(FoodOrderModel order, double discountPercentage, String paymentMethod) {
        this.billId = UUID.randomUUID().toString();
        this.orderId = order.getOrderId();
        this.tableNumber = order.getTableNumber();
        this.roomNumber = order.getRoomNumber();
        this.items = order.getItems();
        
        // Calculate subtotal from items to ensure it's correct
        this.subtotal = calculateSubtotalFromItems(this.items);
        
        this.discountPercentage = discountPercentage;
        this.discountAmount = calculateDiscountAmount(subtotal, discountPercentage);
        
        // Apply Indian GST rates (6% each for CGST and SGST, total 12%)
        this.cgstRate = 6.0;  // Changed from 9.0% to 6.0% to match the standard 12% tax rate
        this.sgstRate = 6.0;  // Changed from 9.0% to 6.0% to match the standard 12% tax rate
        double amountAfterDiscount = subtotal - this.discountAmount;
        this.cgstAmount = calculateGSTAmount(amountAfterDiscount, this.cgstRate);
        this.sgstAmount = calculateGSTAmount(amountAfterDiscount, this.sgstRate);
        this.taxAmount = this.cgstAmount + this.sgstAmount;
        
        this.totalAmount = amountAfterDiscount + this.taxAmount;
        this.paymentMethod = paymentMethod;
        this.paymentStatus = "PENDING";
        this.billTime = Timestamp.now();
        this.notes = order.getNotes();
        this.staffId = order.getWaiterId();
        this.staffName = order.getWaiterName();
        
        // Set business details
        this.businessName = "HOTEL MANAGEMENT";
        this.businessAddress = "123 Main Street, City, India";
        this.businessGSTIN = "22AAAAA0000A1Z5"; // Example GSTIN
        this.gstNumber = this.businessGSTIN; // Ensure gstNumber is also set
        this.businessPhone = "+91-234-567-8901";
        this.businessEmail = "info@hotelmanagement.com";
        
        // Set timestamp
        this.timestamp = System.currentTimeMillis();
    }
    
    // Calculate subtotal directly from items
    private double calculateSubtotalFromItems(List<Map<String, Object>> items) {
        double total = 0.0;
        if (items != null) {
            for (Map<String, Object> item : items) {
                try {
                    // Handle different numeric types
                    Number quantityNum = (Number) item.get("quantity");
                    Number priceNum = (Number) item.get("price");
                    
                    if (quantityNum != null && priceNum != null) {
                        double quantity = quantityNum.doubleValue();
                        double price = priceNum.doubleValue();
                        total += (quantity * price);
                    }
                } catch (Exception e) {
                    // Skip item if error
                }
            }
        }
        return total;
    }

    private double calculateDiscountAmount(double subtotal, double discountPercentage) {
        return subtotal * (discountPercentage / 100.0);
    }

    private double calculateGSTAmount(double amountAfterDiscount, double gstRate) {
        return amountAfterDiscount * (gstRate / 100.0);
    }

    private double calculateTaxAmount(double amountAfterDiscount) {
        // Using CGST and SGST rates (total 18%)
        return calculateGSTAmount(amountAfterDiscount, cgstRate) + 
               calculateGSTAmount(amountAfterDiscount, sgstRate);
    }

    public void completePayment() {
        this.paymentStatus = "COMPLETED";
        this.paymentTime = Timestamp.now();
    }

    // Getters and setters
    public String getBillId() {
        return billId;
    }

    public void setBillId(String billId) {
        this.billId = billId;
    }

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
        // Recalculate subtotal when items are set
        if (items != null) {
            this.subtotal = calculateSubtotalFromItems(items);
            recalculateTaxAndTotal();
        }
    }

    public double getSubtotal() {
        // If subtotal is 0 or negative, try to recalculate from items
        if (subtotal <= 0 && items != null && !items.isEmpty()) {
            subtotal = calculateSubtotalFromItems(items);
            recalculateTaxAndTotal();
        }
        return subtotal;
    }

    public void setSubtotal(double subtotal) {
        this.subtotal = subtotal;
        // Recalculate dependent amounts
        recalculateTaxAndTotal();
    }

    public double getDiscountPercentage() {
        return discountPercentage;
    }

    public void setDiscountPercentage(double discountPercentage) {
        this.discountPercentage = discountPercentage;
        // Recalculate discount amount and total
        this.discountAmount = calculateDiscountAmount(this.subtotal, discountPercentage);
        recalculateTaxAndTotal();
    }

    public double getDiscountAmount() {
        return discountAmount;
    }
    
    /**
     * Sets the discount amount directly
     * Note: This will not recalculate the discount percentage
     * @param discountAmount the discount amount to set
     */
    public void setDiscountAmount(double discountAmount) {
        this.discountAmount = discountAmount;
        recalculateTaxAndTotal();
    }
    
    public double getCgstRate() {
        return cgstRate;
    }
    
    public void setCgstRate(double cgstRate) {
        this.cgstRate = cgstRate;
        recalculateTaxAndTotal();
    }
    
    public double getCgstAmount() {
        return cgstAmount;
    }
    
    /**
     * Sets the CGST amount directly
     * @param cgstAmount the CGST amount to set
     */
    public void setCgstAmount(double cgstAmount) {
        this.cgstAmount = cgstAmount;
        this.taxAmount = this.cgstAmount + this.sgstAmount;
        this.totalAmount = (subtotal - discountAmount) + this.taxAmount;
    }
    
    public double getSgstRate() {
        return sgstRate;
    }
    
    public void setSgstRate(double sgstRate) {
        this.sgstRate = sgstRate;
        recalculateTaxAndTotal();
    }
    
    public double getSgstAmount() {
        return sgstAmount;
    }
    
    /**
     * Sets the SGST amount directly
     * @param sgstAmount the SGST amount to set
     */
    public void setSgstAmount(double sgstAmount) {
        this.sgstAmount = sgstAmount;
        this.taxAmount = this.cgstAmount + this.sgstAmount;
        this.totalAmount = (subtotal - discountAmount) + this.taxAmount;
    }

    public double getTaxAmount() {
        return taxAmount;
    }
    
    /**
     * Sets the total tax amount directly
     * Note: This will not update CGST and SGST amounts
     * @param taxAmount the total tax amount to set
     */
    public void setTaxAmount(double taxAmount) {
        this.taxAmount = taxAmount;
        this.totalAmount = (subtotal - discountAmount) + this.taxAmount;
    }

    public double getTotalAmount() {
        return totalAmount;
    }
    
    /**
     * Sets the total amount directly
     * @param totalAmount the total amount to set
     */
    public void setTotalAmount(double totalAmount) {
        this.totalAmount = totalAmount;
    }
    
    private void recalculateTaxAndTotal() {
        try {
            // Calculate discount amount if it hasn't been set explicitly
            if (discountAmount <= 0 && discountPercentage > 0) {
                discountAmount = calculateDiscountAmount(subtotal, discountPercentage);
            }
            
            // Calculate amount after discount
            double amountAfterDiscount = subtotal - discountAmount;
            if (amountAfterDiscount < 0) amountAfterDiscount = 0; // Prevent negative values
            
            // Calculate tax amounts
            cgstAmount = calculateGSTAmount(amountAfterDiscount, cgstRate);
            sgstAmount = calculateGSTAmount(amountAfterDiscount, sgstRate);
            taxAmount = cgstAmount + sgstAmount;
            
            // Calculate total
            totalAmount = amountAfterDiscount + taxAmount;
            
            // Ensure values are not NaN or infinite
            if (Double.isNaN(totalAmount) || Double.isInfinite(totalAmount)) {
                totalAmount = subtotal; // Revert to subtotal as a fallback
            }
            
            if (Double.isNaN(taxAmount) || Double.isInfinite(taxAmount)) {
                taxAmount = 0;
            }
            
            if (Double.isNaN(discountAmount) || Double.isInfinite(discountAmount)) {
                discountAmount = 0;
            }
        } catch (Exception e) {
            // If any calculation fails, use safe values
            if (totalAmount <= 0) totalAmount = subtotal;
            if (taxAmount < 0) taxAmount = 0;
            if (discountAmount < 0) discountAmount = 0;
        }
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
        if (paymentStatus.equals("COMPLETED") && this.paymentTime == null) {
            this.paymentTime = Timestamp.now();
        }
    }

    public Timestamp getBillTime() {
        return billTime;
    }

    public void setBillTime(Timestamp billTime) {
        this.billTime = billTime;
    }

    public Timestamp getPaymentTime() {
        return paymentTime;
    }

    public void setPaymentTime(Timestamp paymentTime) {
        this.paymentTime = paymentTime;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getStaffId() {
        return staffId;
    }

    public void setStaffId(String staffId) {
        this.staffId = staffId;
    }

    public String getStaffName() {
        return staffName;
    }

    public void setStaffName(String staffName) {
        this.staffName = staffName;
    }
    
    public String getBusinessName() {
        return businessName;
    }
    
    public void setBusinessName(String businessName) {
        this.businessName = businessName;
    }
    
    public String getBusinessAddress() {
        return businessAddress;
    }
    
    public void setBusinessAddress(String businessAddress) {
        this.businessAddress = businessAddress;
    }
    
    public String getBusinessGSTIN() {
        return businessGSTIN;
    }
    
    public void setBusinessGSTIN(String businessGSTIN) {
        this.businessGSTIN = businessGSTIN;
    }
    
    public String getBusinessPhone() {
        return businessPhone;
    }
    
    public void setBusinessPhone(String businessPhone) {
        this.businessPhone = businessPhone;
    }
    
    public String getBusinessEmail() {
        return businessEmail;
    }
    
    public void setBusinessEmail(String businessEmail) {
        this.businessEmail = businessEmail;
    }

    public double getGstAmount() {
        return gstAmount;
    }

    public void setGstAmount(double gstAmount) {
        this.gstAmount = gstAmount;
    }

    public double getGstRate() {
        return gstRate;
    }

    public void setGstRate(double gstRate) {
        this.gstRate = gstRate;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getGstNumber() {
        return gstNumber;
    }

    public void setGstNumber(String gstNumber) {
        this.gstNumber = gstNumber;
    }
    
    public boolean isRoomBill() {
        return isRoomBill;
    }
    
    public void setRoomBill(boolean roomBill) {
        isRoomBill = roomBill;
    }
    
    public String getGuestName() {
        return guestName;
    }
    
    public void setGuestName(String guestName) {
        this.guestName = guestName;
    }
    
    public String getBookingId() {
        return bookingId;
    }
    
    public void setBookingId(String bookingId) {
        this.bookingId = bookingId;
    }
    
    public String getRoomType() {
        return roomType;
    }
    
    public void setRoomType(String roomType) {
        this.roomType = roomType;
    }
    
    public int getDaysStayed() {
        return daysStayed;
    }
    
    public void setDaysStayed(int daysStayed) {
        this.daysStayed = daysStayed;
    }

    public Timestamp getCheckInDate() {
        return checkInDate;
    }
    
    public void setCheckInDate(Timestamp checkInDate) {
        this.checkInDate = checkInDate;
    }
    
    public Timestamp getCheckOutDate() {
        return checkOutDate;
    }
    
    public void setCheckOutDate(Timestamp checkOutDate) {
        this.checkOutDate = checkOutDate;
    }
} 