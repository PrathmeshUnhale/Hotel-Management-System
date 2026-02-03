package com.example.hotelmanagement.utils;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import com.example.hotelmanagement.database.BillsManager;
import com.example.hotelmanagement.database.FoodBillsDBHelper;
import com.example.hotelmanagement.models.BillModel;
import com.example.hotelmanagement.models.FoodOrderModel;
import com.google.firebase.Timestamp;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.DataSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Helper class for handling Food Order Transactions
 * This class ensures proper saving of food bill transactions after order completion
 */
public class FoodTransactionHandler {
    private static final String TAG = "FoodTransactionHandler";
    
    private final Context context;
    private final FoodBillsDBHelper foodBillsDBHelper;
    private final BillsManager billsManager;
    private final DatabaseReference mDatabase;
    
    public FoodTransactionHandler(Context context) {
        this.context = context;
        this.foodBillsDBHelper = new FoodBillsDBHelper(context);
        this.billsManager = BillsManager.getInstance(context);
        this.mDatabase = FirebaseDatabase.getInstance().getReference();
    }
    
    /**
     * Interface for transaction callbacks
     */
    public interface TransactionCallback {
        void onSuccess(String billId);
        void onError(Exception e);
    }
    
    /**
     * Interface for existence check callbacks
     */
    public interface ExistenceCheckCallback {
        void onResult(boolean exists);
        void onError(Exception e);
    }
    
    /**
     * Interface for bill retrieval callbacks
     */
    public interface BillRetrievalCallback {
        void onBillRetrieved(BillModel bill);
        void onNotFound();
        void onError(Exception e);
    }
    
    /**
     * Save a completed food order transaction to SQLite database and Firebase Realtime Database
     * @param order The completed food order
     * @param paymentMethod Payment method used
     * @param callback Callback for transaction result
     */
    public void saveTransaction(FoodOrderModel order, String paymentMethod, TransactionCallback callback) {
        try {
            if (order == null) {
                callback.onError(new IllegalArgumentException("Food order cannot be null"));
                return;
            }
            
            Log.d(TAG, "Saving food bill transaction for order: " + order.getOrderId());
            
            // Create a bill from the order
            BillModel bill = createBillFromOrder(order, paymentMethod);
            
            // Save to SQLite database
            String billId = foodBillsDBHelper.addBill(bill);
            
            if (billId != null) {
                Log.d(TAG, "Food bill transaction saved successfully with ID: " + billId);
                
                // Save to Firebase Realtime Database
                Map<String, Object> billValues = billToMap(bill);
                mDatabase.child("bills").child("food").child(billId).setValue(billValues)
                    .addOnSuccessListener(aVoid -> {
                        Log.d(TAG, "Bill saved to Firebase Realtime Database: " + billId);
                        callback.onSuccess(billId);
                    })
                    .addOnFailureListener(e -> {
                        // Continue anyway since we already saved to SQLite directly
                        Log.w(TAG, "Error saving bill to Firebase, but SQLite save succeeded: " + e.getMessage());
                        callback.onSuccess(billId);
                    });
            } else {
                Log.e(TAG, "Failed to save food bill transaction to SQLite");
                callback.onError(new Exception("Failed to save food bill transaction"));
            }
        } catch (Exception e) {
            Log.e(TAG, "Error saving food bill transaction: " + e.getMessage(), e);
            callback.onError(e);
        }
    }
    
    /**
     * Convert a BillModel to a Map for saving to Firebase Realtime Database
     */
    private Map<String, Object> billToMap(BillModel bill) {
        Map<String, Object> map = new HashMap<>();
        map.put("billId", bill.getBillId());
        map.put("orderId", bill.getOrderId());
        map.put("tableNumber", bill.getTableNumber());
        map.put("roomNumber", bill.getRoomNumber());
        map.put("isRoomBill", bill.isRoomBill());
        map.put("subtotal", bill.getSubtotal());
        map.put("cgstRate", bill.getCgstRate());
        map.put("cgstAmount", bill.getCgstAmount());
        map.put("sgstRate", bill.getSgstRate());
        map.put("sgstAmount", bill.getSgstAmount());
        map.put("taxAmount", bill.getTaxAmount());
        map.put("totalAmount", bill.getTotalAmount());
        map.put("staffId", bill.getStaffId());
        map.put("staffName", bill.getStaffName());
        map.put("paymentMethod", bill.getPaymentMethod());
        map.put("paymentStatus", bill.getPaymentStatus());
        map.put("timestamp", bill.getTimestamp());
        map.put("items", bill.getItems());
        map.put("businessName", bill.getBusinessName());
        map.put("businessAddress", bill.getBusinessAddress());
        map.put("businessGSTIN", bill.getBusinessGSTIN());
        return map;
    }
    
    /**
     * Create a bill model from a food order
     * @param order The food order
     * @param paymentMethod Payment method used
     * @return Bill model with all required fields set
     */
    private BillModel createBillFromOrder(FoodOrderModel order, String paymentMethod) {
        BillModel bill = new BillModel();
        
        // Generate a unique bill ID if not already present
        String billId = order.getBillId();
        if (billId == null || billId.isEmpty()) {
            billId = UUID.randomUUID().toString();
        }
        bill.setBillId(billId);
        
        // Set order details
        bill.setOrderId(order.getOrderId());
        bill.setTableNumber(order.getTableNumber());
        bill.setRoomNumber(order.getRoomNumber());
        bill.setItems(order.getItems());
        
        // Explicitly set as food bill (not room bill)
        bill.setRoomBill(false);
        
        // Calculate financial values
        double subtotal = order.getTotalAmount();
        bill.setSubtotal(subtotal);
        
        // Apply default tax rates (CGST and SGST)
        double cgstRate = 2.5; // Default 2.5%
        double sgstRate = 2.5; // Default 2.5%
        bill.setCgstRate(cgstRate);
        bill.setSgstRate(sgstRate);
        
        // Calculate tax amounts
        double cgstAmount = subtotal * (cgstRate / 100);
        double sgstAmount = subtotal * (sgstRate / 100);
        bill.setCgstAmount(cgstAmount);
        bill.setSgstAmount(sgstAmount);
        bill.setTaxAmount(cgstAmount + sgstAmount);
        
        // Calculate total (subtotal + tax)
        bill.setTotalAmount(subtotal + bill.getTaxAmount());
        
        // Set staff details if available
        bill.setStaffId(order.getWaiterId());
        bill.setStaffName(order.getWaiterName());
        
        // Normalize payment method
        String normalizedPaymentMethod = BillsManager.normalizePaymentMethod(paymentMethod);
        bill.setPaymentMethod(normalizedPaymentMethod);
        
        // Mark bill as completed
        bill.setPaymentStatus("COMPLETED");
        
        // Set timestamps
        Timestamp now = Timestamp.now();
        bill.setBillTime(now);
        bill.setPaymentTime(now);
        bill.setTimestamp(now.toDate().getTime());
        
        // Set business details
        bill.setBusinessName("HOTEL MANAGEMENT");
        bill.setBusinessAddress("123 Main Street, City, India");
        bill.setBusinessGSTIN("22AAAAA0000A1Z5");
        
        return bill;
    }
    
    /**
     * Asynchronously check if a transaction exists for an order
     * @param orderId Order ID to check
     * @param callback Callback with the result
     */
    public void checkTransactionExists(String orderId, ExistenceCheckCallback callback) {
        try {
            // First check in the local SQLite database
            SQLiteDatabase db = foodBillsDBHelper.getReadableDatabase();
            
            String query = "SELECT bill_id FROM food_bills WHERE order_id = ?";
            Cursor cursor = db.rawQuery(query, new String[] { orderId });
            
            boolean existsInSQLite = cursor != null && cursor.getCount() > 0;
            
            if (cursor != null) {
                cursor.close();
            }
            
            // If found in SQLite, return true immediately
            if (existsInSQLite) {
                callback.onResult(true);
                return;
            }
            
            // If not found in SQLite, check Firebase Realtime Database
            mDatabase.child("bills").child("food").orderByChild("orderId").equalTo(orderId)
                .limitToFirst(1)
                .get()
                .addOnSuccessListener(dataSnapshot -> {
                    boolean existsInFirebase = dataSnapshot.exists() && dataSnapshot.getChildrenCount() > 0;
                    callback.onResult(existsInFirebase);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error checking Firebase for bill: " + e.getMessage(), e);
                    // Fall back to SQLite result if Firebase check fails
                    callback.onResult(existsInSQLite);
                });
        } catch (Exception e) {
            Log.e(TAG, "Error checking if transaction exists: " + e.getMessage(), e);
            callback.onError(e);
        }
    }
    
    /**
     * Synchronously check if a transaction exists (SQLite only)
     * This method is kept for backward compatibility
     * @param orderId Order ID to check
     * @return true if transaction exists in SQLite, false otherwise
     */
    public boolean transactionExists(String orderId) {
        try {
            // First check in the local SQLite database
            SQLiteDatabase db = foodBillsDBHelper.getReadableDatabase();
            
            String query = "SELECT bill_id FROM food_bills WHERE order_id = ?";
            Cursor cursor = db.rawQuery(query, new String[] { orderId });
            
            boolean exists = cursor != null && cursor.getCount() > 0;
            
            if (cursor != null) {
                cursor.close();
            }
            
            return exists;
        } catch (Exception e) {
            Log.e(TAG, "Error checking if transaction exists: " + e.getMessage(), e);
            return false;
        }
    }
    
    /**
     * Retrieve a bill by bill ID from Firebase Realtime Database
     * @param billId Bill ID to retrieve
     * @param callback Callback with the result
     */
    public void getBillById(String billId, BillRetrievalCallback callback) {
        try {
            // Check SQLite first
            BillModel localBill = foodBillsDBHelper.getBillById(billId);
            if (localBill != null) {
                callback.onBillRetrieved(localBill);
                return;
            }
            
            // If not found in SQLite, check Firebase
            mDatabase.child("bills").child("food").child(billId).get()
                .addOnSuccessListener(dataSnapshot -> {
                    if (dataSnapshot.exists()) {
                        try {
                            // Convert Firebase data to BillModel
                            BillModel bill = new BillModel();
                            bill.setBillId(dataSnapshot.child("billId").getValue(String.class));
                            bill.setOrderId(dataSnapshot.child("orderId").getValue(String.class));
                            bill.setTableNumber(dataSnapshot.child("tableNumber").getValue(String.class));
                            bill.setRoomNumber(dataSnapshot.child("roomNumber").getValue(String.class));
                            bill.setRoomBill(dataSnapshot.child("isRoomBill").getValue(Boolean.class));
                            
                            if (dataSnapshot.child("subtotal").exists()) {
                                bill.setSubtotal(dataSnapshot.child("subtotal").getValue(Double.class));
                            }
                            if (dataSnapshot.child("totalAmount").exists()) {
                                bill.setTotalAmount(dataSnapshot.child("totalAmount").getValue(Double.class));
                            }
                            if (dataSnapshot.child("paymentMethod").exists()) {
                                bill.setPaymentMethod(dataSnapshot.child("paymentMethod").getValue(String.class));
                            }
                            if (dataSnapshot.child("paymentStatus").exists()) {
                                bill.setPaymentStatus(dataSnapshot.child("paymentStatus").getValue(String.class));
                            }
                            if (dataSnapshot.child("timestamp").exists()) {
                                Long timestamp = dataSnapshot.child("timestamp").getValue(Long.class);
                                if (timestamp != null) {
                                    bill.setTimestamp(timestamp);
                                    bill.setBillTime(new Timestamp(new java.util.Date(timestamp)));
                                }
                            }
                            
                            // Items require special handling as they're complex objects
                            if (dataSnapshot.child("items").exists()) {
                                // Create a list of maps for the items
                                List<Map<String, Object>> items = new ArrayList<>();
                                for (DataSnapshot itemSnapshot : dataSnapshot.child("items").getChildren()) {
                                    Map<String, Object> item = new HashMap<>();
                                    item.put("name", itemSnapshot.child("name").getValue(String.class));
                                    item.put("price", itemSnapshot.child("price").getValue(Double.class));
                                    item.put("quantity", itemSnapshot.child("quantity").getValue(Double.class));
                                    items.add(item);
                                }
                                bill.setItems(items);
                            }
                            
                            callback.onBillRetrieved(bill);
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing bill from Firebase: " + e.getMessage(), e);
                            callback.onError(e);
                        }
                    } else {
                        callback.onNotFound();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error retrieving bill from Firebase: " + e.getMessage(), e);
                    callback.onError(e);
                });
        } catch (Exception e) {
            Log.e(TAG, "Error retrieving bill: " + e.getMessage(), e);
            callback.onError(e);
        }
    }
    
    /**
     * Retrieve a bill by order ID from Firebase Realtime Database
     * @param orderId Order ID to retrieve the bill for
     * @param callback Callback with the result
     */
    public void getBillByOrderId(String orderId, BillRetrievalCallback callback) {
        try {
            // Check SQLite first using a direct query
            SQLiteDatabase db = foodBillsDBHelper.getReadableDatabase();
            String query = "SELECT bill_id FROM food_bills WHERE order_id = ?";
            Cursor cursor = db.rawQuery(query, new String[]{orderId});
            
            if (cursor != null && cursor.moveToFirst()) {
                int billIdIndex = cursor.getColumnIndex("bill_id");
                if (billIdIndex >= 0) {
                    String billId = cursor.getString(billIdIndex);
                    cursor.close();
                    
                    // Get the full bill using the bill ID
                    BillModel localBill = foodBillsDBHelper.getBillById(billId);
                    if (localBill != null) {
                        callback.onBillRetrieved(localBill);
                        return;
                    }
                } else {
                    if (cursor != null) cursor.close();
                }
            } else {
                if (cursor != null) cursor.close();
            }
            
            // If not found in SQLite, check Firebase
            mDatabase.child("bills").child("food").orderByChild("orderId").equalTo(orderId)
                .limitToFirst(1)
                .get()
                .addOnSuccessListener(dataSnapshot -> {
                    if (dataSnapshot.exists() && dataSnapshot.getChildrenCount() > 0) {
                        // Get the first (and should be only) child
                        DataSnapshot billSnapshot = dataSnapshot.getChildren().iterator().next();
                        try {
                            // Convert Firebase data to BillModel
                            BillModel bill = new BillModel();
                            bill.setBillId(billSnapshot.child("billId").getValue(String.class));
                            bill.setOrderId(billSnapshot.child("orderId").getValue(String.class));
                            bill.setTableNumber(billSnapshot.child("tableNumber").getValue(String.class));
                            bill.setRoomNumber(billSnapshot.child("roomNumber").getValue(String.class));
                            bill.setRoomBill(billSnapshot.child("isRoomBill").getValue(Boolean.class));
                            
                            if (billSnapshot.child("subtotal").exists()) {
                                bill.setSubtotal(billSnapshot.child("subtotal").getValue(Double.class));
                            }
                            if (billSnapshot.child("totalAmount").exists()) {
                                bill.setTotalAmount(billSnapshot.child("totalAmount").getValue(Double.class));
                            }
                            if (billSnapshot.child("paymentMethod").exists()) {
                                bill.setPaymentMethod(billSnapshot.child("paymentMethod").getValue(String.class));
                            }
                            if (billSnapshot.child("paymentStatus").exists()) {
                                bill.setPaymentStatus(billSnapshot.child("paymentStatus").getValue(String.class));
                            }
                            if (billSnapshot.child("timestamp").exists()) {
                                Long timestamp = billSnapshot.child("timestamp").getValue(Long.class);
                                if (timestamp != null) {
                                    bill.setTimestamp(timestamp);
                                    bill.setBillTime(new Timestamp(new java.util.Date(timestamp)));
                                }
                            }
                            
                            callback.onBillRetrieved(bill);
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing bill from Firebase: " + e.getMessage(), e);
                            callback.onError(e);
                        }
                    } else {
                        callback.onNotFound();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error retrieving bill from Firebase: " + e.getMessage(), e);
                    callback.onError(e);
                });
        } catch (Exception e) {
            Log.e(TAG, "Error retrieving bill by order ID: " + e.getMessage(), e);
            callback.onError(e);
        }
    }
    
    /**
     * Remove test transactions from the food bills database
     * @param callback Callback for operation result
     */
    public void removeTestTransactions(TransactionCallback callback) {
        try {
            Log.d(TAG, "Starting removal of test food transactions");
            SQLiteDatabase db = foodBillsDBHelper.getWritableDatabase();
            
            // Begin transaction for better performance
            db.beginTransaction();
            
            int deletedCount = 0;
            
            try {
                // Delete bills that have "test" in various fields (case insensitive)
                String query1 = "DELETE FROM food_bills WHERE " +
                        "LOWER(business_name) LIKE ? OR " +
                        "LOWER(notes) LIKE ? OR " +
                        "LOWER(order_id) LIKE ?";
                
                String[] args1 = new String[] {
                        "%test%",
                        "%test%",
                        "%test%"
                };
                
                deletedCount += db.delete("food_bills", 
                        "LOWER(business_name) LIKE ? OR " +
                        "LOWER(notes) LIKE ? OR " +
                        "LOWER(order_id) LIKE ?", 
                        args1);
                
                // Delete bills with very small amounts that are likely test transactions
                // (e.g., amounts like 1.00, 0.01, 123.45 that are used for testing)
                String query2 = "DELETE FROM food_bills WHERE " +
                        "total_amount IN (1.0, 0.01, 123.45, 99.99, 1.23, 4.56, 7.89) OR " +
                        "subtotal IN (1.0, 0.01, 123.45, 99.99, 1.23, 4.56, 7.89)";
                
                db.execSQL(query2);
                
                // Delete bills created for debugging purposes (usually with specific timestamps)
                // For example, bills created on January 1st, 2023 (which might be a date used for testing)
                long testDateMillis = new java.text.SimpleDateFormat("yyyy-MM-dd").parse("2023-01-01").getTime();
                
                String query3 = "DELETE FROM food_bills WHERE timestamp = ?";
                String[] args3 = new String[] { String.valueOf(testDateMillis) };
                deletedCount += db.delete("food_bills", "timestamp = ?", args3);
                
                // Delete transactions with empty items (often test transactions)
                deletedCount += db.delete("food_bills", "bill_id NOT IN (SELECT DISTINCT bill_id FROM food_bill_items)", null);
                
                // Set the transaction as successful
                db.setTransactionSuccessful();
                
                Log.d(TAG, "Successfully removed " + deletedCount + " test food transactions");
                
                // Also clean up from Firebase Realtime Database
                cleanupTestTransactionsFromFirebase(callback);
            } finally {
                // End transaction
                db.endTransaction();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error removing test food transactions: " + e.getMessage(), e);
            callback.onError(e);
        }
    }
    
    /**
     * Clean up test transactions from Firebase Realtime Database
     */
    private void cleanupTestTransactionsFromFirebase(TransactionCallback callback) {
        try {
            // Query for bills with "test" in various fields
            mDatabase.child("bills").child("food")
                .orderByChild("billId")
                .startAt("test")
                .endAt("test\uf8ff")
                .get()
                .addOnSuccessListener(dataSnapshot -> {
                    if (dataSnapshot.exists()) {
                        Log.d(TAG, "Found " + dataSnapshot.getChildrenCount() + " test transactions in Firebase");
                        
                        // Store references to the bills to be deleted
                        List<DatabaseReference> refsToDelete = new ArrayList<>();
                        
                        // Gather all references that need to be deleted
                        for (DataSnapshot billSnapshot : dataSnapshot.getChildren()) {
                            refsToDelete.add(billSnapshot.getRef());
                        }
                        
                        // Also check for test notes
                        mDatabase.child("bills").child("food")
                            .orderByChild("notes")
                            .startAt("test")
                            .endAt("test\uf8ff")
                            .get()
                            .addOnSuccessListener(notesSnapshot -> {
                                if (notesSnapshot.exists()) {
                                    for (DataSnapshot billSnapshot : notesSnapshot.getChildren()) {
                                        refsToDelete.add(billSnapshot.getRef());
                                    }
                                }
                                
                                // Delete all gathered references
                                if (!refsToDelete.isEmpty()) {
                                    for (DatabaseReference ref : refsToDelete) {
                                        ref.removeValue();
                                    }
                                    Log.d(TAG, "Removed " + refsToDelete.size() + " test transactions from Firebase");
                                }
                                
                                callback.onSuccess("Test transactions removed successfully");
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Error querying test transactions by notes: " + e.getMessage(), e);
                                // Still report success for the ones we've processed
                                callback.onSuccess("Partial cleanup completed");
                            });
                    } else {
                        Log.d(TAG, "No test transactions found in Firebase");
                        callback.onSuccess("No test transactions found");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error querying test transactions by ID: " + e.getMessage(), e);
                    callback.onError(e);
                });
        } catch (Exception e) {
            Log.e(TAG, "Error cleaning up test transactions from Firebase: " + e.getMessage(), e);
            callback.onError(e);
        }
    }
} 