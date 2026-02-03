package com.example.hotelmanagement.firebase;

import android.util.Log;

import androidx.annotation.NonNull;

import com.example.hotelmanagement.models.Bill;
import com.example.hotelmanagement.activities.FinanceDashboardActivity.BillCategory;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Date;
import java.text.SimpleDateFormat;
import java.util.Locale;

/**
 * Helper class for managing bills in Firebase Realtime Database
 */
public class BillFirebaseHelper {
    private static final String TAG = "BillFirebaseHelper";
    private final DatabaseReference databaseRef;

    /**
     * Default constructor
     */
    public BillFirebaseHelper() {
        this.databaseRef = FirebaseDatabase.getInstance().getReference();
    }

    /**
     * Add a new bill to Firebase
     * @param bill The bill to add
     * @param callback Callback for success/failure
     */
    public void addBill(Bill bill, BillCallback callback) {
        try {
            DatabaseReference billsRef = databaseRef.child("bills");
            
            // Generate a new key if the bill ID is null or empty
            String billId = (bill.getId() != null && !bill.getId().isEmpty()) ? 
                    bill.getId() : 
                    billsRef.push().getKey();
            
            // Ensure bill ID is set
            bill.setId(billId);
            
            // Convert bill to a map
            Map<String, Object> billMap = convertBillToMap(bill);
            
            // Save to Firebase
            billsRef.child(billId).setValue(billMap)
                    .addOnSuccessListener(aVoid -> {
                        Log.d(TAG, "Bill added successfully: " + billId);
                        callback.onSuccess(billId);
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error adding bill: " + e.getMessage());
                        callback.onError(e);
                    });
        } catch (Exception e) {
            Log.e(TAG, "Error in addBill: " + e.getMessage());
            callback.onError(e);
        }
    }

    /**
     * Get all bills from Firebase
     * @param callback Callback for success/failure
     */
    public void getAllBills(BillsListCallback callback) {
        DatabaseReference billsRef = databaseRef.child("bills");
        billsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<Bill> bills = new ArrayList<>();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    try {
                        Bill bill = snapshotToBill(snapshot);
                        if (bill != null) {
                            bills.add(bill);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing bill: " + e.getMessage());
                    }
                }
                
                callback.onSuccess(bills);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Error getting bills: " + databaseError.getMessage());
                callback.onError(new Exception(databaseError.getMessage()));
            }
        });
    }

    /**
     * Get bills by customer ID
     * @param customerId Customer ID
     * @param callback Callback for success/failure
     */
    public void getBillsByCustomerId(String customerId, BillsListCallback callback) {
        DatabaseReference billsRef = databaseRef.child("bills");
        billsRef.orderByChild("customerId").equalTo(customerId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        List<Bill> bills = new ArrayList<>();
                        for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                            try {
                                Bill bill = snapshotToBill(snapshot);
                                if (bill != null) {
                                    bills.add(bill);
                                }
                            } catch (Exception e) {
                                Log.e(TAG, "Error parsing bill: " + e.getMessage());
                            }
                        }
                        
                        callback.onSuccess(bills);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        Log.e(TAG, "Error getting bills: " + databaseError.getMessage());
                        callback.onError(new Exception(databaseError.getMessage()));
                    }
                });
    }

    /**
     * Update bill status
     * @param billId ID of the bill to update
     * @param status New status
     * @param callback Callback for success/failure
     */
    public void updateBillStatus(String billId, String status, BillCallback callback) {
        DatabaseReference billRef = databaseRef.child("bills").child(billId);
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", status);
        
        billRef.updateChildren(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Bill status updated: " + billId + " to " + status);
                    callback.onSuccess(billId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating bill status: " + e.getMessage());
                    callback.onError(e);
                });
    }

    /**
     * Delete a bill
     * @param billId ID of the bill to delete
     * @param callback Callback for success/failure
     */
    public void deleteBill(String billId, BillCallback callback) {
        DatabaseReference billRef = databaseRef.child("bills").child(billId);
        billRef.removeValue()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Bill deleted: " + billId);
                    callback.onSuccess(billId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deleting bill: " + e.getMessage());
                    callback.onError(e);
                });
    }

    /**
     * Convert a bill object to a map for Firebase
     * @param bill Bill to convert
     * @return Map representation of the bill
     */
    private Map<String, Object> convertBillToMap(Bill bill) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", bill.getId());
        map.put("customerId", bill.getCustomerId());
        map.put("customerName", bill.getCustomerName());
        map.put("amount", bill.getAmount());
        map.put("date", bill.getDate());
        map.put("description", bill.getDescription());
        map.put("status", bill.getStatus());
        map.put("type", bill.getType());
        
        // Add any additional fields here
        
        return map;
    }

    /**
     * Convert a Firebase snapshot to a Bill object
     * @param snapshot DataSnapshot from Firebase
     * @return Bill object
     */
    private Bill snapshotToBill(DataSnapshot snapshot) {
        Bill bill = new Bill();
        
        // Get ID from key if available
        String id = snapshot.getKey();
        if (id != null) {
            bill.setId(id);
        }
        
        // Get individual fields
        if (snapshot.hasChild("customerId")) {
            bill.setCustomerId(snapshot.child("customerId").getValue(String.class));
        }
        
        if (snapshot.hasChild("customerName")) {
            bill.setCustomerName(snapshot.child("customerName").getValue(String.class));
        }
        
        if (snapshot.hasChild("amount")) {
            Object amountObj = snapshot.child("amount").getValue();
            if (amountObj instanceof Double) {
                bill.setAmount((Double) amountObj);
            } else if (amountObj instanceof Long) {
                bill.setAmount(((Long) amountObj).doubleValue());
            } else if (amountObj instanceof String) {
                try {
                    bill.setAmount(Double.parseDouble((String) amountObj));
                } catch (NumberFormatException e) {
                    Log.e(TAG, "Error parsing amount: " + e.getMessage());
                }
            }
        }
        
        if (snapshot.hasChild("date")) {
            bill.setDate(snapshot.child("date").getValue(String.class));
        }
        
        if (snapshot.hasChild("description")) {
            bill.setDescription(snapshot.child("description").getValue(String.class));
        }
        
        if (snapshot.hasChild("status")) {
            bill.setStatus(snapshot.child("status").getValue(String.class));
        }
        
        if (snapshot.hasChild("type")) {
            bill.setType(snapshot.child("type").getValue(String.class));
        }
        
        return bill;
    }
    
    /**
     * Get all bills from Firebase using the BillModel class
     * @param callback Callback for success/failure
     */
    public void getAllBillsV2(OnBillsFetchedListener callback) {
        DatabaseReference billsRef = databaseRef.child("bills");
        billsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<com.example.hotelmanagement.models.BillModel> bills = new ArrayList<>();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    try {
                        com.example.hotelmanagement.models.BillModel bill = 
                            new com.example.hotelmanagement.models.BillModel();
                        
                        // Set the bill ID
                        bill.setBillId(snapshot.getKey());
                        
                        // Map the data from Firebase to BillModel
                        if (snapshot.hasChild("items")) {
                            List<Map<String, Object>> items = new ArrayList<>();
                            for (DataSnapshot itemSnapshot : snapshot.child("items").getChildren()) {
                                Map<String, Object> itemMap = new HashMap<>();
                                for (DataSnapshot field : itemSnapshot.getChildren()) {
                                    itemMap.put(field.getKey(), field.getValue());
                                }
                                items.add(itemMap);
                            }
                            bill.setItems(items);
                        }
                        
                        if (snapshot.hasChild("billTime")) {
                            Object billTimeObj = snapshot.child("billTime").getValue();
                            if (billTimeObj instanceof com.google.firebase.Timestamp) {
                                bill.setBillTime((com.google.firebase.Timestamp) billTimeObj);
                            }
                        }
                        
                        if (snapshot.hasChild("subtotal")) {
                            bill.setSubtotal(snapshot.child("subtotal").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("discountAmount")) {
                            bill.setDiscountAmount(snapshot.child("discountAmount").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("taxAmount")) {
                            bill.setTaxAmount(snapshot.child("taxAmount").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("totalAmount")) {
                            bill.setTotalAmount(snapshot.child("totalAmount").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("cgstRate")) {
                            bill.setCgstRate(snapshot.child("cgstRate").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("sgstRate")) {
                            bill.setSgstRate(snapshot.child("sgstRate").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("cgstAmount")) {
                            bill.setCgstAmount(snapshot.child("cgstAmount").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("sgstAmount")) {
                            bill.setSgstAmount(snapshot.child("sgstAmount").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("tableNumber")) {
                            bill.setTableNumber(snapshot.child("tableNumber").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("roomNumber")) {
                            bill.setRoomNumber(snapshot.child("roomNumber").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("staffName")) {
                            bill.setStaffName(snapshot.child("staffName").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("paymentMethod")) {
                            bill.setPaymentMethod(snapshot.child("paymentMethod").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("paymentStatus")) {
                            bill.setPaymentStatus(snapshot.child("paymentStatus").getValue(String.class));
                        }
                        
                        bills.add(bill);
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing bill: " + e.getMessage(), e);
                    }
                }
                
                callback.onBillsFetched(bills);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Error getting bills: " + databaseError.getMessage());
                callback.onError(new Exception(databaseError.getMessage()));
            }
        });
    }

    /**
     * Get bills by date range
     * @param startDate Start date for the range
     * @param endDate End date for the range
     * @param callback Callback for success/failure
     */
    public void getBillsByDate(Date startDate, Date endDate, OnBillsFetchedListener callback) {
        DatabaseReference billsRef = databaseRef.child("bills");
        billsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<com.example.hotelmanagement.models.BillModel> bills = new ArrayList<>();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    try {
                        com.example.hotelmanagement.models.BillModel bill = 
                            new com.example.hotelmanagement.models.BillModel();
                        
                        // Set the bill ID
                        bill.setBillId(snapshot.getKey());
                        
                        // Get the bill time
                        com.google.firebase.Timestamp billTime = null;
                        if (snapshot.hasChild("billTime")) {
                            Object billTimeObj = snapshot.child("billTime").getValue();
                            if (billTimeObj instanceof com.google.firebase.Timestamp) {
                                billTime = (com.google.firebase.Timestamp) billTimeObj;
                                bill.setBillTime(billTime);
                            }
                        }
                        
                        // Skip bills outside the date range
                        if (billTime != null) {
                            Date billDate = billTime.toDate();
                            if (billDate.before(startDate) || billDate.after(endDate)) {
                                continue; // Skip this bill
                            }
                        }
                        
                        // Map other fields
                        // Map the data from Firebase to BillModel
                        if (snapshot.hasChild("items")) {
                            List<Map<String, Object>> items = new ArrayList<>();
                            for (DataSnapshot itemSnapshot : snapshot.child("items").getChildren()) {
                                Map<String, Object> itemMap = new HashMap<>();
                                for (DataSnapshot field : itemSnapshot.getChildren()) {
                                    itemMap.put(field.getKey(), field.getValue());
                                }
                                items.add(itemMap);
                            }
                            bill.setItems(items);
                        }
                        
                        if (snapshot.hasChild("subtotal")) {
                            bill.setSubtotal(snapshot.child("subtotal").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("discountAmount")) {
                            bill.setDiscountAmount(snapshot.child("discountAmount").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("taxAmount")) {
                            bill.setTaxAmount(snapshot.child("taxAmount").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("totalAmount")) {
                            bill.setTotalAmount(snapshot.child("totalAmount").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("cgstRate")) {
                            bill.setCgstRate(snapshot.child("cgstRate").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("sgstRate")) {
                            bill.setSgstRate(snapshot.child("sgstRate").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("cgstAmount")) {
                            bill.setCgstAmount(snapshot.child("cgstAmount").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("sgstAmount")) {
                            bill.setSgstAmount(snapshot.child("sgstAmount").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("tableNumber")) {
                            bill.setTableNumber(snapshot.child("tableNumber").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("roomNumber")) {
                            bill.setRoomNumber(snapshot.child("roomNumber").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("staffName")) {
                            bill.setStaffName(snapshot.child("staffName").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("paymentMethod")) {
                            bill.setPaymentMethod(snapshot.child("paymentMethod").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("paymentStatus")) {
                            bill.setPaymentStatus(snapshot.child("paymentStatus").getValue(String.class));
                        }
                        
                        bills.add(bill);
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing bill: " + e.getMessage(), e);
                    }
                }
                
                callback.onBillsFetched(bills);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Error getting bills: " + databaseError.getMessage());
                callback.onError(new Exception(databaseError.getMessage()));
            }
        });
    }
    
    /**
     * Get bills by date range and payment method
     * @param startDate Start date for the range
     * @param endDate End date for the range
     * @param paymentMethod Payment method to filter by
     * @param callback Callback for success/failure
     */
    public void getBillsByDateAndPaymentMethod(Date startDate, Date endDate, String paymentMethod, OnBillsFetchedListener callback) {
        DatabaseReference billsRef = databaseRef.child("bills");
        billsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<com.example.hotelmanagement.models.BillModel> bills = new ArrayList<>();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    try {
                        // Check payment method first (quick filter)
                        String billPaymentMethod = snapshot.hasChild("paymentMethod") ? 
                            snapshot.child("paymentMethod").getValue(String.class) : null;
                        
                        // Skip if payment method doesn't match
                        if (billPaymentMethod == null || 
                            !billPaymentMethod.equalsIgnoreCase(paymentMethod)) {
                            continue;
                        }
                        
                        com.example.hotelmanagement.models.BillModel bill = 
                            new com.example.hotelmanagement.models.BillModel();
                        
                        // Set the bill ID
                        bill.setBillId(snapshot.getKey());
                        
                        // Get the bill time for date filtering
                        com.google.firebase.Timestamp billTime = null;
                        if (snapshot.hasChild("billTime")) {
                            Object billTimeObj = snapshot.child("billTime").getValue();
                            if (billTimeObj instanceof com.google.firebase.Timestamp) {
                                billTime = (com.google.firebase.Timestamp) billTimeObj;
                                bill.setBillTime(billTime);
                            }
                        }
                        
                        // Skip bills outside the date range
                        if (billTime != null) {
                            Date billDate = billTime.toDate();
                            if (billDate.before(startDate) || billDate.after(endDate)) {
                                continue; // Skip this bill
                            }
                        }
                        
                        // Map other fields
                        if (snapshot.hasChild("items")) {
                            List<Map<String, Object>> items = new ArrayList<>();
                            for (DataSnapshot itemSnapshot : snapshot.child("items").getChildren()) {
                                Map<String, Object> itemMap = new HashMap<>();
                                for (DataSnapshot field : itemSnapshot.getChildren()) {
                                    itemMap.put(field.getKey(), field.getValue());
                                }
                                items.add(itemMap);
                            }
                            bill.setItems(items);
                        }
                        
                        if (snapshot.hasChild("subtotal")) {
                            bill.setSubtotal(snapshot.child("subtotal").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("discountAmount")) {
                            bill.setDiscountAmount(snapshot.child("discountAmount").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("taxAmount")) {
                            bill.setTaxAmount(snapshot.child("taxAmount").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("totalAmount")) {
                            bill.setTotalAmount(snapshot.child("totalAmount").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("cgstRate")) {
                            bill.setCgstRate(snapshot.child("cgstRate").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("sgstRate")) {
                            bill.setSgstRate(snapshot.child("sgstRate").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("cgstAmount")) {
                            bill.setCgstAmount(snapshot.child("cgstAmount").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("sgstAmount")) {
                            bill.setSgstAmount(snapshot.child("sgstAmount").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("tableNumber")) {
                            bill.setTableNumber(snapshot.child("tableNumber").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("roomNumber")) {
                            bill.setRoomNumber(snapshot.child("roomNumber").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("staffName")) {
                            bill.setStaffName(snapshot.child("staffName").getValue(String.class));
                        }
                        
                        // Payment method is already fetched
                        bill.setPaymentMethod(billPaymentMethod);
                        
                        if (snapshot.hasChild("paymentStatus")) {
                            bill.setPaymentStatus(snapshot.child("paymentStatus").getValue(String.class));
                        }
                        
                        bills.add(bill);
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing bill: " + e.getMessage(), e);
                    }
                }
                
                callback.onBillsFetched(bills);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Error getting bills: " + databaseError.getMessage());
                callback.onError(new Exception(databaseError.getMessage()));
            }
        });
    }

    /**
     * Get a bill by its ID
     * @param billId ID of the bill to fetch
     * @param listener Callback listener
     */
    public void getBillById(String billId, OnBillFetchedListener listener) {
        DatabaseReference billRef = databaseRef.child("bills").child(billId);
        billRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    try {
                        com.example.hotelmanagement.models.BillModel bill = 
                            new com.example.hotelmanagement.models.BillModel();
                        // Set the bill ID
                        bill.setBillId(dataSnapshot.getKey());
                        
                        // Map the data from Firebase to BillModel
                        if (dataSnapshot.hasChild("items")) {
                            List<Map<String, Object>> items = new ArrayList<>();
                            for (DataSnapshot itemSnapshot : dataSnapshot.child("items").getChildren()) {
                                Map<String, Object> itemMap = new HashMap<>();
                                for (DataSnapshot field : itemSnapshot.getChildren()) {
                                    itemMap.put(field.getKey(), field.getValue());
                                }
                                items.add(itemMap);
                            }
                            bill.setItems(items);
                        }
                        
                        if (dataSnapshot.hasChild("billTime")) {
                            Object billTimeObj = dataSnapshot.child("billTime").getValue();
                            if (billTimeObj instanceof com.google.firebase.Timestamp) {
                                bill.setBillTime((com.google.firebase.Timestamp) billTimeObj);
                            }
                        }
                        
                        if (dataSnapshot.hasChild("subtotal")) {
                            bill.setSubtotal(dataSnapshot.child("subtotal").getValue(Double.class));
                        }
                        
                        if (dataSnapshot.hasChild("discountAmount")) {
                            bill.setDiscountAmount(dataSnapshot.child("discountAmount").getValue(Double.class));
                        }
                        
                        if (dataSnapshot.hasChild("taxAmount")) {
                            bill.setTaxAmount(dataSnapshot.child("taxAmount").getValue(Double.class));
                        }
                        
                        if (dataSnapshot.hasChild("totalAmount")) {
                            bill.setTotalAmount(dataSnapshot.child("totalAmount").getValue(Double.class));
                        }
                        
                        if (dataSnapshot.hasChild("cgstRate")) {
                            bill.setCgstRate(dataSnapshot.child("cgstRate").getValue(Double.class));
                        }
                        
                        if (dataSnapshot.hasChild("sgstRate")) {
                            bill.setSgstRate(dataSnapshot.child("sgstRate").getValue(Double.class));
                        }
                        
                        if (dataSnapshot.hasChild("cgstAmount")) {
                            bill.setCgstAmount(dataSnapshot.child("cgstAmount").getValue(Double.class));
                        }
                        
                        if (dataSnapshot.hasChild("sgstAmount")) {
                            bill.setSgstAmount(dataSnapshot.child("sgstAmount").getValue(Double.class));
                        }
                        
                        if (dataSnapshot.hasChild("tableNumber")) {
                            bill.setTableNumber(dataSnapshot.child("tableNumber").getValue(String.class));
                        }
                        
                        if (dataSnapshot.hasChild("roomNumber")) {
                            bill.setRoomNumber(dataSnapshot.child("roomNumber").getValue(String.class));
                        }
                        
                        if (dataSnapshot.hasChild("staffName")) {
                            bill.setStaffName(dataSnapshot.child("staffName").getValue(String.class));
                        }
                        
                        if (dataSnapshot.hasChild("paymentMethod")) {
                            bill.setPaymentMethod(dataSnapshot.child("paymentMethod").getValue(String.class));
                        }
                        
                        if (dataSnapshot.hasChild("paymentStatus")) {
                            bill.setPaymentStatus(dataSnapshot.child("paymentStatus").getValue(String.class));
                        }
                        
                        listener.onBillFetched(bill);
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing bill: " + e.getMessage(), e);
                        listener.onError(e);
                    }
                } else {
                    listener.onBillFetched(null);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Error getting bill: " + databaseError.getMessage());
                listener.onError(new Exception(databaseError.getMessage()));
            }
        });
    }

    /**
     * Save a bill to Firebase - convenience method that uses the OnBillOperationListener
     * @param bill The bill model to save
     * @param listener Callback listener for operation result
     */
    public void saveBill(com.example.hotelmanagement.models.BillModel billModel, OnBillOperationListener listener) {
        try {
            // Convert BillModel to Bill for internal use with addBill
            Bill bill = new Bill();
            bill.setId(billModel.getBillId());
            
            // Add any required fields for the Bill class
            bill.setCustomerId(billModel.getRoomNumber() != null ? billModel.getRoomNumber() : billModel.getTableNumber());
            
            // Set customer name based on bill type
            if (billModel.isRoomBill()) {
                bill.setCustomerName(billModel.getGuestName());
            } else {
                bill.setCustomerName(billModel.getStaffName());
            }
            
            bill.setAmount(billModel.getTotalAmount());
            
            // Use the current date as string for the date field
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            String dateString = dateFormat.format(new Date());
            bill.setDate(dateString);
            
            // Set bill type and description based on isRoomBill flag
            if (billModel.isRoomBill()) {
                bill.setDescription("Room Bill");
                bill.setType("ROOM");
            } else {
                bill.setDescription("Food Order Bill");
                bill.setType("FOOD");
            }
            
            bill.setStatus("PAID");
            
            // Now use the existing addBill method with our BillCallback adapter
            addBill(bill, new BillCallback() {
                @Override
                public void onSuccess(String billId) {
                    listener.onSuccess("Bill saved successfully: " + billId);
                }
                
                @Override
                public void onError(Exception e) {
                    listener.onError(e);
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error in saveBill: " + e.getMessage(), e);
            listener.onError(e);
        }
    }

    /**
     * Interface for callbacks when fetching a list of bills using BillModel
     */
    public interface OnBillsFetchedListener {
        void onBillsFetched(List<com.example.hotelmanagement.models.BillModel> bills);
        void onError(Exception e);
    }

    /**
     * Interface for callbacks when fetching a single bill
     */
    public interface OnBillFetchedListener {
        void onBillFetched(com.example.hotelmanagement.models.BillModel bill);
        void onError(Exception e);
    }

    /**
     * Interface for simplified bill operations
     */
    public interface OnBillOperationListener {
        void onSuccess(String message);
        void onError(Exception e);
    }

    /**
     * Interface for callbacks when calculating revenue
     */
    public interface OnRevenueCalculatedListener {
        void onRevenueCalculated(Map<String, Double> revenueByMethod, double totalRevenue);
        void onError(Exception e);
    }

    /**
     * Calculate revenue from a list of bills, organized by payment method
     * @param bills List of BillModel objects to analyze
     * @param listener Callback for revenue calculation results
     */
    public void calculateRevenue(List<com.example.hotelmanagement.models.BillModel> bills, OnRevenueCalculatedListener listener) {
        try {
            if (bills == null || bills.isEmpty()) {
                listener.onRevenueCalculated(new HashMap<>(), 0.0);
                return;
            }
            
            // Initialize tracking variables
            double totalRevenue = 0.0;
            Map<String, Double> revenueByMethod = new HashMap<>();
            
            // Process each bill
            for (com.example.hotelmanagement.models.BillModel bill : bills) {
                if (bill == null) continue;
                
                double amount = bill.getTotalAmount();
                totalRevenue += amount;
                
                // Track revenue by payment method
                String paymentMethod = bill.getPaymentMethod();
                if (paymentMethod == null) {
                    paymentMethod = "CASH"; // Default to cash
                }
                
                // Normalize payment method to handle case differences and variations
                paymentMethod = paymentMethod.toUpperCase().trim();
                
                // Categorize payment methods into main groups
                if (paymentMethod.contains("CASH")) {
                    paymentMethod = "CASH";
                } else if (paymentMethod.contains("CARD") || paymentMethod.contains("CREDIT") || 
                        paymentMethod.contains("DEBIT")) {
                    paymentMethod = "CARD";
                } else if (paymentMethod.contains("GPAY") || paymentMethod.contains("PHONEPAY") || 
                        paymentMethod.contains("PAYTM") || paymentMethod.contains("ONLINE") || 
                        paymentMethod.contains("UPI")) {
                    paymentMethod = "ONLINE";
                } else {
                    // For unrecognized payment methods, default to cash
                    paymentMethod = "CASH";
                }
                
                // Update the payment method map
                double currentAmount = revenueByMethod.getOrDefault(paymentMethod, 0.0);
                revenueByMethod.put(paymentMethod, currentAmount + amount);
            }
            
            // Return results
            listener.onRevenueCalculated(revenueByMethod, totalRevenue);
            
        } catch (Exception e) {
            Log.e(TAG, "Error calculating revenue: " + e.getMessage(), e);
            listener.onError(e);
        }
    }

    /**
     * Interface for callbacks when adding, updating, or deleting a bill
     */
    public interface BillCallback {
        void onSuccess(String billId);
        void onError(Exception e);
    }

    /**
     * Interface for callbacks when fetching multiple bills
     */
    public interface BillsListCallback {
        void onSuccess(List<Bill> bills);
        void onError(Exception e);
    }

    /**
     * Get bills by date range
     * @param startDate Start date for the range
     * @param endDate End date for the range
     * @param callback Callback for success/failure
     */
    public void getBillsByDateRange(Date startDate, Date endDate, OnBillsFetchedListener callback) {
        DatabaseReference billsRef = databaseRef.child("bills");
        billsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<com.example.hotelmanagement.models.BillModel> bills = new ArrayList<>();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    try {
                        com.example.hotelmanagement.models.BillModel bill = 
                            new com.example.hotelmanagement.models.BillModel();
                        
                        // Set the bill ID
                        bill.setBillId(snapshot.getKey());
                        
                        // Get the bill time
                        com.google.firebase.Timestamp billTime = null;
                        if (snapshot.hasChild("billTime")) {
                            Object billTimeObj = snapshot.child("billTime").getValue();
                            if (billTimeObj instanceof com.google.firebase.Timestamp) {
                                billTime = (com.google.firebase.Timestamp) billTimeObj;
                                bill.setBillTime(billTime);
                            }
                        }
                        
                        // Skip bills outside the date range
                        if (billTime != null) {
                            Date billDate = billTime.toDate();
                            if (billDate.before(startDate) || billDate.after(endDate)) {
                                continue; // Skip this bill
                            }
                        }
                        
                        // Map the data from Firebase to BillModel
                        if (snapshot.hasChild("items")) {
                            List<Map<String, Object>> items = new ArrayList<>();
                            for (DataSnapshot itemSnapshot : snapshot.child("items").getChildren()) {
                                Map<String, Object> itemMap = new HashMap<>();
                                for (DataSnapshot field : itemSnapshot.getChildren()) {
                                    itemMap.put(field.getKey(), field.getValue());
                                }
                                items.add(itemMap);
                            }
                            bill.setItems(items);
                        }
                        
                        if (snapshot.hasChild("subtotal")) {
                            bill.setSubtotal(snapshot.child("subtotal").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("tax")) {
                            bill.setTaxAmount(snapshot.child("tax").getValue(Double.class));
                        } else if (snapshot.hasChild("taxAmount")) {
                            bill.setTaxAmount(snapshot.child("taxAmount").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("discount")) {
                            bill.setDiscountAmount(snapshot.child("discount").getValue(Double.class));
                        } else if (snapshot.hasChild("discountAmount")) {
                            bill.setDiscountAmount(snapshot.child("discountAmount").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("totalAmount")) {
                            bill.setTotalAmount(snapshot.child("totalAmount").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("customerId")) {
                            // BillModel doesn't have setCustomerId, store in appropriate field
                            String customerId = snapshot.child("customerId").getValue(String.class);
                            if (bill.isRoomBill()) {
                                bill.setRoomNumber(customerId);
                            } else {
                                bill.setTableNumber(customerId);
                            }
                        }
                        
                        if (snapshot.hasChild("customerName")) {
                            // BillModel doesn't have setCustomerName, use guestName instead
                            bill.setGuestName(snapshot.child("customerName").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("staffId")) {
                            bill.setStaffId(snapshot.child("staffId").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("staffName")) {
                            bill.setStaffName(snapshot.child("staffName").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("paymentMethod")) {
                            bill.setPaymentMethod(snapshot.child("paymentMethod").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("paymentStatus")) {
                            bill.setPaymentStatus(snapshot.child("paymentStatus").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("isRoomBill")) {
                            bill.setRoomBill(snapshot.child("isRoomBill").getValue(Boolean.class));
                        }
                        
                        bills.add(bill);
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing bill: " + e.getMessage(), e);
                    }
                }
                
                callback.onBillsFetched(bills);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Error getting bills: " + databaseError.getMessage());
                callback.onError(new Exception(databaseError.getMessage()));
            }
        });
    }
    
    /**
     * Get bills by category (room or food)
     * @param isRoomBill Whether to get room bills (true) or food bills (false)
     * @param callback Callback for returning the list of bills
     */
    public void getBillsByCategory(boolean isRoomBill, OnBillsFetchedListener callback) {
        DatabaseReference billsRef = databaseRef.child("bills");
        billsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<com.example.hotelmanagement.models.BillModel> bills = new ArrayList<>();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    try {
                        com.example.hotelmanagement.models.BillModel bill = 
                            new com.example.hotelmanagement.models.BillModel();
                        
                        // Set the bill ID
                        bill.setBillId(snapshot.getKey());
                        
                        // Map the data from Firebase to BillModel
                        if (snapshot.hasChild("items")) {
                            List<Map<String, Object>> items = new ArrayList<>();
                            for (DataSnapshot itemSnapshot : snapshot.child("items").getChildren()) {
                                Map<String, Object> itemMap = new HashMap<>();
                                for (DataSnapshot field : itemSnapshot.getChildren()) {
                                    itemMap.put(field.getKey(), field.getValue());
                                }
                                items.add(itemMap);
                            }
                            bill.setItems(items);
                        }
                        
                        // Extract other fields
                        if (snapshot.hasChild("roomNumber")) {
                            bill.setRoomNumber(snapshot.child("roomNumber").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("roomType")) {
                            bill.setRoomType(snapshot.child("roomType").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("guestName")) {
                            bill.setGuestName(snapshot.child("guestName").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("tableNumber")) {
                            bill.setTableNumber(snapshot.child("tableNumber").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("subtotal")) {
                            bill.setSubtotal(snapshot.child("subtotal").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("discountPercentage")) {
                            bill.setDiscountPercentage(snapshot.child("discountPercentage").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("discountAmount")) {
                            bill.setDiscountAmount(snapshot.child("discountAmount").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("totalAmount")) {
                            bill.setTotalAmount(snapshot.child("totalAmount").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("paymentMethod")) {
                            bill.setPaymentMethod(snapshot.child("paymentMethod").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("billTime")) {
                            Object billTimeObj = snapshot.child("billTime").getValue();
                            if (billTimeObj instanceof com.google.firebase.Timestamp) {
                                bill.setBillTime((com.google.firebase.Timestamp) billTimeObj);
                            }
                        }
                        
                        if (snapshot.hasChild("paymentTime")) {
                            Object paymentTimeObj = snapshot.child("paymentTime").getValue();
                            if (paymentTimeObj instanceof com.google.firebase.Timestamp) {
                                bill.setPaymentTime((com.google.firebase.Timestamp) paymentTimeObj);
                            }
                        }
                        
                        // Get category information
                        boolean isBillRoomBill = false;
                        
                        // Check explicit isRoomBill flag
                        if (snapshot.hasChild("isRoomBill")) {
                            isBillRoomBill = Boolean.TRUE.equals(snapshot.child("isRoomBill").getValue(Boolean.class));
                        }
                        
                        // Also check type field as a backup
                        if (!isBillRoomBill && snapshot.hasChild("type")) {
                            String type = snapshot.child("type").getValue(String.class);
                            if ("ROOM".equalsIgnoreCase(type)) {
                                isBillRoomBill = true;
                            }
                        }
                        
                        // If no explicit flag, infer from other fields
                        if (!isBillRoomBill && !snapshot.hasChild("isRoomBill") && !snapshot.hasChild("type")) {
                            isBillRoomBill = snapshot.hasChild("roomNumber") && 
                                           !snapshot.hasChild("tableNumber") && 
                                           snapshot.hasChild("roomType");
                        }
                        
                        bill.setRoomBill(isBillRoomBill);
                        
                        // Add to list only if category matches
                        if (isBillRoomBill == isRoomBill) {
                            bills.add(bill);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing bill data", e);
                    }
                }
                
                // Sort by time (most recent first)
                bills.sort((a, b) -> {
                    if (a.getBillTime() != null && b.getBillTime() != null) {
                        return b.getBillTime().compareTo(a.getBillTime());
                    } else if (a.getBillTime() != null) {
                        return -1;
                    } else if (b.getBillTime() != null) {
                        return 1;
                    } else {
                        return 0;
                    }
                });
                
                callback.onBillsFetched(bills);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                callback.onError(databaseError.toException());
            }
        });
    }
    
    /**
     * Get bills filtered by date range and category
     * @param startDate Start date
     * @param endDate End date
     * @param isRoomBill Whether to get room bills (true) or food bills (false)
     * @param callback Callback for returning the list of bills
     */
    public void getBillsByDateAndCategory(Date startDate, Date endDate, boolean isRoomBill, OnBillsFetchedListener callback) {
        DatabaseReference billsRef = databaseRef.child("bills");
        billsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<com.example.hotelmanagement.models.BillModel> bills = new ArrayList<>();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    try {
                        com.example.hotelmanagement.models.BillModel bill = 
                            new com.example.hotelmanagement.models.BillModel();
                        
                        // Set the bill ID
                        bill.setBillId(snapshot.getKey());
                        
                        // Get the bill time
                        com.google.firebase.Timestamp billTime = null;
                        if (snapshot.hasChild("billTime")) {
                            Object billTimeObj = snapshot.child("billTime").getValue();
                            if (billTimeObj instanceof com.google.firebase.Timestamp) {
                                billTime = (com.google.firebase.Timestamp) billTimeObj;
                                bill.setBillTime(billTime);
                            }
                        }
                        
                        // Skip bills outside the date range
                        if (billTime != null) {
                            Date billDate = billTime.toDate();
                            if (billDate.before(startDate) || billDate.after(endDate)) {
                                continue; // Skip this bill
                            }
                        }
                        
                        // Get category information
                        boolean isBillRoomBill = false;
                        
                        // Check explicit isRoomBill flag
                        if (snapshot.hasChild("isRoomBill")) {
                            isBillRoomBill = Boolean.TRUE.equals(snapshot.child("isRoomBill").getValue(Boolean.class));
                        }
                        
                        // Also check type field as a backup
                        if (!isBillRoomBill && snapshot.hasChild("type")) {
                            String type = snapshot.child("type").getValue(String.class);
                            if ("ROOM".equalsIgnoreCase(type)) {
                                isBillRoomBill = true;
                            }
                        }
                        
                        // If no explicit flag, infer from other fields
                        if (!isBillRoomBill && !snapshot.hasChild("isRoomBill") && !snapshot.hasChild("type")) {
                            isBillRoomBill = snapshot.hasChild("roomNumber") && 
                                           !snapshot.hasChild("tableNumber") && 
                                           snapshot.hasChild("roomType");
                        }
                        
                        // Skip bills that don't match the category filter
                        if (isBillRoomBill != isRoomBill) {
                            continue;
                        }
                        
                        bill.setRoomBill(isBillRoomBill);

                        // Map the data from Firebase to BillModel
                        if (snapshot.hasChild("items")) {
                            List<Map<String, Object>> items = new ArrayList<>();
                            for (DataSnapshot itemSnapshot : snapshot.child("items").getChildren()) {
                                Map<String, Object> itemMap = new HashMap<>();
                                for (DataSnapshot field : itemSnapshot.getChildren()) {
                                    itemMap.put(field.getKey(), field.getValue());
                                }
                                items.add(itemMap);
                            }
                            bill.setItems(items);
                        }
                        
                        // Extract other fields
                        if (snapshot.hasChild("roomNumber")) {
                            bill.setRoomNumber(snapshot.child("roomNumber").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("roomType")) {
                            bill.setRoomType(snapshot.child("roomType").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("guestName")) {
                            bill.setGuestName(snapshot.child("guestName").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("tableNumber")) {
                            bill.setTableNumber(snapshot.child("tableNumber").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("subtotal")) {
                            bill.setSubtotal(snapshot.child("subtotal").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("discountPercentage")) {
                            bill.setDiscountPercentage(snapshot.child("discountPercentage").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("discountAmount")) {
                            bill.setDiscountAmount(snapshot.child("discountAmount").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("totalAmount")) {
                            bill.setTotalAmount(snapshot.child("totalAmount").getValue(Double.class));
                        }
                        
                        if (snapshot.hasChild("paymentMethod")) {
                            bill.setPaymentMethod(snapshot.child("paymentMethod").getValue(String.class));
                        }
                        
                        if (snapshot.hasChild("paymentTime")) {
                            Object paymentTimeObj = snapshot.child("paymentTime").getValue();
                            if (paymentTimeObj instanceof com.google.firebase.Timestamp) {
                                bill.setPaymentTime((com.google.firebase.Timestamp) paymentTimeObj);
                            }
                        }
                        
                        bills.add(bill);
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing bill data", e);
                    }
                }
                
                // Sort by time (most recent first)
                bills.sort((a, b) -> {
                    if (a.getBillTime() != null && b.getBillTime() != null) {
                        return b.getBillTime().compareTo(a.getBillTime());
                    } else if (a.getBillTime() != null) {
                        return -1;
                    } else if (b.getBillTime() != null) {
                        return 1;
                    } else {
                        return 0;
                    }
                });
                
                callback.onBillsFetched(bills);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                callback.onError(databaseError.toException());
            }
        });
    }

    /**
     * Get bills by date range and category (for FinanceDashboard)
     * @param startDate Start date
     * @param endDate End date
     * @param category The bill category (ALL, ROOM, FOOD)
     * @param callback Callback for the operation result
     */
    public void getBillsByDate(Date startDate, Date endDate, BillCategory category, 
            OnBillsFetchedListener callback) {
        try {
            Log.d(TAG, "Getting bills by date range: " + startDate + " to " + endDate + 
                   ", category: " + category);
            
            // For ALL category, use the regular getBillsByDateRange method
            if (category == BillCategory.ALL) {
                getBillsByDateRange(startDate, endDate, callback);
                return;
            }
            
            // For specific categories, use the getBillsByDateAndCategory method
            boolean isRoomBill = (category == BillCategory.ROOM);
            
            getBillsByDateAndCategory(startDate, endDate, isRoomBill, callback);
        } catch (Exception e) {
            Log.e(TAG, "Error getting bills by date and category: " + e.getMessage(), e);
            callback.onError(e);
        }
    }
} 


