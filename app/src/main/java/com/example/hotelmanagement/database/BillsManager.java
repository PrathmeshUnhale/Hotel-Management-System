package com.example.hotelmanagement.database;

import android.content.Context;
import android.util.Log;

import com.example.hotelmanagement.models.BillModel;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.HashSet;
import java.util.Set;

/**
 * Manager class for handling bill transactions from both room and food bill databases
 * This provides a unified interface for accessing bill data
 */
public class BillsManager {
    private static final String TAG = "BillsManager";
    
    private RoomBillsDBHelper roomBillsDBHelper;
    private FoodBillsDBHelper foodBillsDBHelper;
    private Context context;
    
    // Singleton instance
    private static BillsManager instance;
    
    /**
     * Get singleton instance of BillsManager
     * @param context Application context
     * @return BillsManager instance
     */
    public static synchronized BillsManager getInstance(Context context) {
        if (instance == null) {
            instance = new BillsManager(context.getApplicationContext());
        }
        return instance;
    }
    
    /**
     * Private constructor for singleton pattern
     * @param context Application context
     */
    private BillsManager(Context context) {
        this.context = context;
        roomBillsDBHelper = new RoomBillsDBHelper(context);
        foodBillsDBHelper = new FoodBillsDBHelper(context);
    }
    
    /**
     * Interface for bill operations callbacks
     */
    public interface BillCallback {
        void onSuccess(String billId);
        void onError(Exception e);
    }
    
    /**
     * Interface for bill list operations callbacks
     */
    public interface BillsListCallback {
        void onSuccess(List<BillModel> bills);
        void onError(Exception e);
    }
    
    /**
     * Add a new bill to the appropriate database based on bill type
     * @param bill The bill to add
     * @param callback Callback for the operation result
     */
    public void addBill(BillModel bill, BillCallback callback) {
        if (bill == null) {
            callback.onError(new IllegalArgumentException("Bill cannot be null"));
            return;
        }
        
        try {
            // Make sure payment method is normalized before saving
            bill.setPaymentMethod(normalizePaymentMethod(bill.getPaymentMethod()));
            
            // Log the bill details before saving
            Log.d(TAG, "Adding bill to SQLite: ID=" + bill.getBillId() + 
                  ", isRoomBill=" + bill.isRoomBill() + 
                  ", PaymentMethod=" + bill.getPaymentMethod() + 
                  ", Amount=" + bill.getTotalAmount());
            
            String billId;
            if (bill.isRoomBill()) {
                billId = roomBillsDBHelper.addBill(bill);
                Log.d(TAG, "Room bill saved to SQLite: " + billId);
            } else {
                // For food bills, ensure we have the proper flag set
                bill.setRoomBill(false);
                billId = foodBillsDBHelper.addBill(bill);
                Log.d(TAG, "Food bill saved to SQLite: " + billId);
            }
            
            if (billId != null) {
                callback.onSuccess(billId);
            } else {
                callback.onError(new Exception("Failed to add bill to database"));
            }
        } catch (Exception e) {
            Log.e(TAG, "Error adding bill: " + e.getMessage(), e);
            callback.onError(e);
        }
    }
    
    /**
     * Get a bill by its ID
     * @param billId The bill ID
     * @param isRoomBill Whether this is a room bill or not
     * @param callback Callback for the operation result
     */
    public void getBillById(String billId, boolean isRoomBill, BillsListCallback callback) {
        try {
            BillModel bill;
            if (isRoomBill) {
                bill = roomBillsDBHelper.getBillById(billId);
            } else {
                bill = foodBillsDBHelper.getBillById(billId);
            }
            
            List<BillModel> bills = new ArrayList<>();
            if (bill != null) {
                bills.add(bill);
                callback.onSuccess(bills);
            } else {
                callback.onSuccess(bills); // Empty list if bill not found
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting bill: " + e.getMessage(), e);
            callback.onError(e);
        }
    }
    
    /**
     * Get all bills of a specific type
     * @param isRoomBill Whether to get room bills or food bills
     * @param callback Callback for the operation result
     */
    public void getAllBills(boolean isRoomBill, BillsListCallback callback) {
        try {
            List<BillModel> bills;
            if (isRoomBill) {
                Log.d(TAG, "Getting all room bills");
                bills = roomBillsDBHelper.getAllBills();
                Log.d(TAG, "Retrieved " + bills.size() + " room bills");
            } else {
                Log.d(TAG, "Getting all food bills");
                bills = foodBillsDBHelper.getAllBills();
                Log.d(TAG, "Retrieved " + bills.size() + " food bills");
                
                // Log details of each food bill for debugging
                for (int i = 0; i < bills.size() && i < 5; i++) {
                    BillModel bill = bills.get(i);
                    Log.d(TAG, "Food bill " + i + ": ID=" + bill.getBillId() + 
                         ", OrderID=" + bill.getOrderId() + 
                         ", Amount=" + bill.getTotalAmount() +
                         ", isRoomBill=" + bill.isRoomBill() +
                         ", PaymentMethod=" + bill.getPaymentMethod() +
                         ", Timestamp=" + bill.getTimestamp());
                }
            }
            
            callback.onSuccess(bills);
        } catch (Exception e) {
            Log.e(TAG, "Error getting bills: " + e.getMessage(), e);
            callback.onError(e);
        }
    }
    
    /**
     * Get all bills (both room and food)
     * @param callback Callback for the operation result
     */
    public void getAllBills(BillsListCallback callback) {
        try {
            Log.d(TAG, "Getting all bills from both databases");
            
            // Get room bills
            List<BillModel> roomBills = roomBillsDBHelper.getAllBills();
            Log.d(TAG, "Found " + roomBills.size() + " room bills");
            
            // Get food bills
            List<BillModel> foodBills = foodBillsDBHelper.getAllBills();
            Log.d(TAG, "Found " + foodBills.size() + " food bills");
            
            // Combine and return all bills
            List<BillModel> allBills = new ArrayList<>();
            allBills.addAll(roomBills);
            allBills.addAll(foodBills);
            
            Log.d(TAG, "Returning " + allBills.size() + " total bills");
            callback.onSuccess(allBills);
        } catch (Exception e) {
            Log.e(TAG, "Error getting all bills: " + e.getMessage(), e);
            callback.onError(e);
        }
    }
    
    /**
     * Get bills by date range (both room and food bills)
     * @param startDate Start date
     * @param endDate End date
     * @param callback Callback for the operation result
     */
    public void getBillsByDateRange(Date startDate, Date endDate, BillsListCallback callback) {
        try {
            Log.d(TAG, "Getting bills by date range: " + startDate + " to " + endDate);
            
            // Get room bills by date range
            List<BillModel> roomBills = roomBillsDBHelper.getBillsByDateRange(startDate, endDate);
            Log.d(TAG, "Found " + roomBills.size() + " room bills in date range");
            
            // Get food bills by date range
            List<BillModel> foodBills = foodBillsDBHelper.getBillsByDateRange(startDate, endDate);
            Log.d(TAG, "Found " + foodBills.size() + " food bills in date range");
            
            // Combine all bills
            List<BillModel> allBills = new ArrayList<>();
            allBills.addAll(roomBills);
            allBills.addAll(foodBills);
            
            // Sort by timestamp (newest first)
            allBills.sort((a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
            
            Log.d(TAG, "Returning " + allBills.size() + " total bills in date range");
            callback.onSuccess(allBills);
        } catch (Exception e) {
            Log.e(TAG, "Error getting bills by date range: " + e.getMessage(), e);
            callback.onError(e);
        }
    }
    
    /**
     * Get bills by date range for a specific bill type (room or food)
     * @param startDate Start date
     * @param endDate End date
     * @param isRoomBill Whether to get room bills (true) or food bills (false)
     * @param callback Callback for the operation result
     */
    public void getBillsByDateRange(Date startDate, Date endDate, boolean isRoomBill, BillsListCallback callback) {
        try {
            List<BillModel> bills;
            if (isRoomBill) {
                Log.d(TAG, "Getting room bills by date range: " + startDate + " to " + endDate);
                bills = roomBillsDBHelper.getBillsByDateRange(startDate, endDate);
            } else {
                Log.d(TAG, "Getting food bills by date range: " + startDate + " to " + endDate);
                bills = foodBillsDBHelper.getBillsByDateRange(startDate, endDate);
            }
            
            // Sort by timestamp (newest first)
            bills.sort((a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
            
            Log.d(TAG, "Found " + bills.size() + " bills in date range");
            callback.onSuccess(bills);
        } catch (Exception e) {
            Log.e(TAG, "Error getting bills by date range: " + e.getMessage(), e);
            callback.onError(e);
        }
    }
    
    /**
     * Get bills by payment method for a specific bill type
     * @param paymentMethod Payment method to filter by
     * @param isRoomBill Whether to get room bills or food bills
     * @param callback Callback for the operation result
     */
    public void getBillsByPaymentMethod(String paymentMethod, boolean isRoomBill, BillsListCallback callback) {
        try {
            List<BillModel> bills;
            if (isRoomBill) {
                bills = roomBillsDBHelper.getBillsByPaymentMethod(paymentMethod);
            } else {
                bills = foodBillsDBHelper.getBillsByPaymentMethod(paymentMethod);
            }
            
            // Further filtering to handle possible null payment methods
            if (bills != null && paymentMethod != null) {
                List<BillModel> filteredBills = new ArrayList<>();
                for (BillModel bill : bills) {
                    // Skip null bills or bills with null payment methods if filtering for a non-null method
                    if (bill == null) continue;
                    
                    String billPaymentMethod = bill.getPaymentMethod();
                    // If payment method is null but we're filtering for "CASH" (as default), include it
                    if (billPaymentMethod == null && "CASH".equalsIgnoreCase(paymentMethod)) {
                        filteredBills.add(bill);
                    } 
                    // If bill has a payment method and it matches (case-insensitive)
                    else if (billPaymentMethod != null && billPaymentMethod.toUpperCase().contains(paymentMethod.toUpperCase())) {
                        filteredBills.add(bill);
                    }
                }
                callback.onSuccess(filteredBills);
            } else {
                callback.onSuccess(bills != null ? bills : new ArrayList<>());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting bills by payment method: " + e.getMessage(), e);
            callback.onError(e);
        }
    }
    
    /**
     * Get bills by payment method from both databases
     * @param paymentMethod Payment method to filter by
     * @param callback Callback for the operation result
     */
    public void getBillsByPaymentMethod(String paymentMethod, BillsListCallback callback) {
        try {
            List<BillModel> roomBills = roomBillsDBHelper.getBillsByPaymentMethod(paymentMethod);
            List<BillModel> foodBills = foodBillsDBHelper.getBillsByPaymentMethod(paymentMethod);
            
            List<BillModel> allBills = new ArrayList<>();
            allBills.addAll(roomBills);
            allBills.addAll(foodBills);
            
            callback.onSuccess(allBills);
        } catch (Exception e) {
            Log.e(TAG, "Error getting bills by payment method: " + e.getMessage(), e);
            callback.onError(e);
        }
    }
    
    /**
     * Get bills by date range and payment method for a specific bill type
     * @param startDate Start date
     * @param endDate End date
     * @param paymentMethod Payment method
     * @param isRoomBill Whether to get room bills or food bills
     * @param callback Callback for the operation result
     */
    public void getBillsByDateAndPaymentMethod(Date startDate, Date endDate, String paymentMethod, 
                                             boolean isRoomBill, BillsListCallback callback) {
        try {
            List<BillModel> bills;
            if (isRoomBill) {
                bills = roomBillsDBHelper.getBillsByDateAndPaymentMethod(startDate, endDate, paymentMethod);
            } else {
                bills = foodBillsDBHelper.getBillsByDateAndPaymentMethod(startDate, endDate, paymentMethod);
            }
            
            callback.onSuccess(bills);
        } catch (Exception e) {
            Log.e(TAG, "Error getting bills by date and payment method: " + e.getMessage(), e);
            callback.onError(e);
        }
    }
    
    /**
     * Get bills by date range and payment method from both databases
     * @param startDate Start date
     * @param endDate End date
     * @param paymentMethod Payment method
     * @param callback Callback for the operation result
     */
    public void getBillsByDateAndPaymentMethod(Date startDate, Date endDate, String paymentMethod, 
                                             BillsListCallback callback) {
        try {
            List<BillModel> roomBills = roomBillsDBHelper.getBillsByDateAndPaymentMethod(startDate, endDate, paymentMethod);
            List<BillModel> foodBills = foodBillsDBHelper.getBillsByDateAndPaymentMethod(startDate, endDate, paymentMethod);
            
            List<BillModel> allBills = new ArrayList<>();
            allBills.addAll(roomBills);
            allBills.addAll(foodBills);
            
            callback.onSuccess(allBills);
        } catch (Exception e) {
            Log.e(TAG, "Error getting bills by date and payment method: " + e.getMessage(), e);
            callback.onError(e);
        }
    }
    
    /**
     * Update payment status of a bill
     * @param billId Bill ID
     * @param status New payment status
     * @param isRoomBill Whether this is a room bill or not
     * @param callback Callback for the operation result
     */
    public void updatePaymentStatus(String billId, String status, boolean isRoomBill, BillCallback callback) {
        try {
            boolean success;
            if (isRoomBill) {
                success = roomBillsDBHelper.updatePaymentStatus(billId, status);
            } else {
                success = foodBillsDBHelper.updatePaymentStatus(billId, status);
            }
            
            if (success) {
                callback.onSuccess(billId);
            } else {
                callback.onError(new Exception("Failed to update payment status"));
            }
        } catch (Exception e) {
            Log.e(TAG, "Error updating payment status: " + e.getMessage(), e);
            callback.onError(e);
        }
    }
    
    /**
     * Delete a bill from the database
     * @param billId Bill ID to delete
     * @param isRoomBill Whether this is a room bill or not
     * @param callback Callback for the operation result
     */
    public void deleteBill(String billId, boolean isRoomBill, BillCallback callback) {
        try {
            boolean success;
            if (isRoomBill) {
                success = roomBillsDBHelper.deleteBill(billId);
            } else {
                success = foodBillsDBHelper.deleteBill(billId);
            }
            
            if (success) {
                callback.onSuccess(billId);
            } else {
                callback.onError(new Exception("Failed to delete bill"));
            }
        } catch (Exception e) {
            Log.e(TAG, "Error deleting bill: " + e.getMessage(), e);
            callback.onError(e);
        }
    }
    
    /**
     * Synchronize bills between room bills and food bills databases
     * @param callback Callback for the operation result
     */
    public void syncBills(BillsListCallback callback) {
        try {
            // Get all bills from both databases
            List<BillModel> roomBills = roomBillsDBHelper.getAllBills();
            List<BillModel> foodBills = foodBillsDBHelper.getAllBills();
            
            // Combine all bills
            List<BillModel> allBills = new ArrayList<>();
            allBills.addAll(roomBills);
            allBills.addAll(foodBills);
            
            Log.d(TAG, "Synced " + allBills.size() + " total bills");
            callback.onSuccess(allBills);
        } catch (Exception e) {
            Log.e(TAG, "Error synchronizing bills: " + e.getMessage(), e);
            callback.onError(e);
        }
    }
    
    /**
     * Normalize payment method to one of the standard types
     * @param paymentMethod The payment method to normalize
     * @return Normalized payment method (CASH, CARD, or ONLINE)
     */
    public static String normalizePaymentMethod(String paymentMethod) {
        if (paymentMethod == null) return "CASH"; // Default to cash
        
        String upperMethod = paymentMethod.toUpperCase().trim();
        
        if (upperMethod.equals("CASH") || 
            upperMethod.contains("CASH") || 
            upperMethod.equals("COD")) {
            return "CASH";
        } 
        else if (upperMethod.equals("CARD") || 
                upperMethod.contains("CARD") || 
                upperMethod.contains("CREDIT") || 
                upperMethod.contains("DEBIT") || 
                upperMethod.contains("VISA") || 
                upperMethod.contains("MASTER")) {
            return "CARD";
        } 
        else if (upperMethod.equals("ONLINE") || 
                upperMethod.contains("ONLINE") || 
                upperMethod.contains("UPI") || 
                upperMethod.contains("PAYTM") || 
                upperMethod.contains("GPAY") || 
                upperMethod.contains("GOOGLE PAY") ||
                upperMethod.contains("PHONEPAY") || 
                upperMethod.contains("PHONEPE") ||
                upperMethod.contains("DIGITAL")) {
            return "ONLINE";
        }
        
        return "CASH"; // Default for unrecognized methods
    }
    
    /**
     * Save a bill to the local database
     * @param bill Bill to save
     * @param callback Callback for the operation result
     */
    public void saveBill(BillModel bill, BillCallback callback) {
        if (bill == null) {
            callback.onError(new IllegalArgumentException("Bill cannot be null"));
            return;
        }
        
        try {
            String billId;
            if (bill.isRoomBill()) {
                billId = roomBillsDBHelper.addBill(bill);
            } else {
                billId = foodBillsDBHelper.addBill(bill);
            }
            
            if (billId != null) {
                callback.onSuccess(billId);
            } else {
                callback.onError(new Exception("Failed to save bill to database"));
            }
        } catch (Exception e) {
            Log.e(TAG, "Error saving bill: " + e.getMessage(), e);
            callback.onError(e);
        }
    }
} 