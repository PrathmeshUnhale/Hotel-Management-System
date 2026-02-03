package com.example.hotelmanagement.firebase;

import android.content.Context;
import android.os.Handler;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.hotelmanagement.managers.TableRoomManager;
import com.example.hotelmanagement.models.FoodOrderModel;
import com.example.hotelmanagement.models.OrderNotification;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.UUID;

/**
 * Helper class for interacting with Firebase for food orders
 */
public class FoodOrderFirebaseHelper {
    private static final String TAG = "FoodOrderFirebaseHelper";
    private final FirebaseFirestore db;
    private static final String ORDERS_COLLECTION = "food_orders";
    private static final String NOTIFICATIONS_COLLECTION = "order_notifications";
    private final Context context;
    
    // Callback interface for Firebase operations
    public interface FirebaseCallback<T> {
        void onSuccess(T result);
        void onError(Exception exception);
    }
    
    // Simplified callback for notifications that only has onSuccess
    public interface NotificationCallback {
        void onSuccess(Void result);
    }
    
    // Listener interface for orders loading
    public interface OnOrdersLoadedListener {
        void onOrdersLoaded(List<FoodOrderModel> orders);
        void onError(Exception e);
    }
    
    // Callback interface for order list operations
    public interface OrderListCallback {
        void onOrdersLoaded(List<FoodOrderModel> orders);
        void onError(Exception e);
    }
    
    // Listener interface for real-time updates
    public interface OrdersUpdateListener {
        void onOrdersUpdated(List<FoodOrderModel> orders);
    }
    
    // Simplified callback for operations that only need success notification
    public interface SimpleCallback {
        void onSuccess();
    }
    
    // Callback interface for order update operations
    public interface OnOrderOperationListener {
        void onSuccess(Void aVoid);
        void onFailure(@NonNull Exception e);
    }
    
    // Update the OnOrderStatusUpdatedListener interface for better error handling
    public interface OnOrderStatusUpdatedListener {
        void onOrderStatusUpdated();
        void onError(String errorMessage);
    }
    
    private ListenerRegistration ordersListener;
    
    public FoodOrderFirebaseHelper(Context context) {
        this.context = context;
        this.db = FirebaseFirestore.getInstance();
    }
    
    /**
     * Constructor without context - for cases where context isn't needed
     * This constructor is used when we only need Firebase operations
     */
    public FoodOrderFirebaseHelper() {
        this.context = null;
        this.db = FirebaseFirestore.getInstance();
    }
    
    // Create a new food order
    public void createOrder(FoodOrderModel order, FirebaseCallback<String> callback) {
        try {
            // Generate a unique ID if not already set
            if (order.getOrderId() == null || order.getOrderId().isEmpty()) {
                order.setOrderId(UUID.randomUUID().toString());
            }
            
            // Add debug logging for table/room numbers
            Log.d(TAG, "Creating order with ID: " + order.getOrderId());
            Log.d(TAG, "Table Number: " + (order.getTableNumber() != null ? order.getTableNumber() : "null"));
            Log.d(TAG, "Room Number: " + (order.getRoomNumber() != null ? order.getRoomNumber() : "null"));
            Log.d(TAG, "Order Status: " + order.getStatus());
            
            // Log the quantity types before normalization
            if (order.getItems() != null) {
                Log.d(TAG, "Order items before normalization:");
                for (Map<String, Object> item : order.getItems()) {
                    Object quantity = item.get("quantity");
                    String itemName = (String) item.get("name");
                    Log.d(TAG, "  Item: " + itemName + 
                          ", Quantity: " + quantity + 
                          ", Type: " + (quantity != null ? quantity.getClass().getName() : "null"));
                }
            }
            
            // Ensure quantities are always stored as Integer objects
            normalizeOrderItemQuantities(order);
            
            // Log the quantity types after normalization
            if (order.getItems() != null) {
                Log.d(TAG, "Order items after normalization:");
                for (Map<String, Object> item : order.getItems()) {
                    Object quantity = item.get("quantity");
                    String itemName = (String) item.get("name");
                    Log.d(TAG, "  Item: " + itemName + 
                          ", Quantity: " + quantity + 
                          ", Type: " + (quantity != null ? quantity.getClass().getName() : "null"));
                }
            }
            
            // Update table/room status to occupied if applicable
            if (context != null) {
                TableRoomManager tableRoomManager = TableRoomManager.getInstance(context);
                TablesFirebaseHelper tablesFirebaseHelper = new TablesFirebaseHelper(context);
                RoomsFirebaseHelper roomsFirebaseHelper = new RoomsFirebaseHelper(context);
                
                // Check if it's a table order
                if (order.getTableNumber() != null && !order.getTableNumber().isEmpty()) {
                    // Update in TableRoomManager
                    tableRoomManager.allocateTableOrRoom(order.getTableNumber(), true);
                    
                    // Also explicitly update in Firebase
                    tablesFirebaseHelper.updateTableStatus(order.getTableNumber(), true, new TablesFirebaseHelper.TablesCallback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            Log.d(TAG, "Table " + order.getTableNumber() + " marked as occupied in Firebase");
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            Log.e(TAG, "Error marking table " + order.getTableNumber() + " as occupied in Firebase", e);
                        }
                    });
                    
                    Log.d(TAG, "Table " + order.getTableNumber() + " marked as occupied");
                }
                
                // Check if it's a room order
                if (order.getRoomNumber() != null && !order.getRoomNumber().isEmpty()) {
                    // Update in TableRoomManager
                    tableRoomManager.allocateTableOrRoom(order.getRoomNumber(), false);
                    
                    // Also explicitly update in Firebase
                    roomsFirebaseHelper.updateRoomStatus(order.getRoomNumber(), true, new RoomsFirebaseHelper.RoomsCallback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            Log.d(TAG, "Room " + order.getRoomNumber() + " marked as occupied in Firebase");
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            Log.e(TAG, "Error marking room " + order.getRoomNumber() + " as occupied in Firebase", e);
                        }
                    });
                    
                    Log.d(TAG, "Room " + order.getRoomNumber() + " marked as occupied");
                }
            }
            
            // Create document in Firestore
            db.collection(ORDERS_COLLECTION)
                    .document(order.getOrderId())
                    .set(order)
                    .addOnSuccessListener(aVoid -> {
                        // Log success
                        Log.d(TAG, "Order created successfully: " + order.getOrderId());
                        
                        // Notify callback
                        if (callback != null) {
                            callback.onSuccess(order.getOrderId());
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error creating order: " + e.getMessage(), e);
                        
                        if (callback != null) {
                            callback.onError(e);
                        }
                    });
        } catch (Exception e) {
            Log.e(TAG, "Exception creating order: " + e.getMessage(), e);
            
            if (callback != null) {
                callback.onError(e);
            }
        }
    }
    
    /**
     * Get all pending orders for kitchen (PENDING, PREPARING, READY)
     * @param callback Callback to handle the result
     */
    public void getPendingOrders(FirebaseCallback<List<FoodOrderModel>> callback) {
        try {
            Log.d(TAG, "Getting pending orders for kitchen");
            
            // Create a query for orders with kitchen-relevant statuses
            db.collection(ORDERS_COLLECTION)
                    .whereIn("status", Arrays.asList("PENDING", "PREPARING", "READY"))
                    .orderBy("orderTime", Query.Direction.DESCENDING)
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        List<FoodOrderModel> ordersList = new ArrayList<>();
                        
                        for (DocumentSnapshot document : queryDocumentSnapshots) {
                            FoodOrderModel order = document.toObject(FoodOrderModel.class);
                            if (order != null) {
                                // Ensure order ID is set
                                if (order.getOrderId() == null) {
                                    order.setOrderId(document.getId());
                                }
                                
                                // Explicitly normalize quantities to fix Firebase type conversion issues
                                normalizeOrderItemQuantities(order);
                                
                                Log.d(TAG, "Loaded order: " + order.getOrderId() + 
                                      ", Status: " + order.getStatus() + 
                                      ", Items: " + (order.getItems() != null ? order.getItems().size() : 0));
                                
                                // Debug log for quantities
                                if (order.getItems() != null) {
                                    for (Map<String, Object> item : order.getItems()) {
                                        Object quantity = item.get("quantity");
                                        String itemName = (String) item.get("name");
                                        Log.d(TAG, "  Item: " + itemName + 
                                              ", Quantity: " + quantity + 
                                              ", Type: " + (quantity != null ? quantity.getClass().getName() : "null"));
                                    }
                                }
                                
                                ordersList.add(order);
                            }
                        }
                        
                        Log.d(TAG, "Found " + ordersList.size() + " pending orders");
                        callback.onSuccess(ordersList);
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error getting pending orders", e);
                        callback.onError(e);
                    });
        } catch (Exception e) {
            Log.e(TAG, "Exception in getPendingOrders", e);
            callback.onError(e);
        }
    }
    
    // Get all orders for management view
    public void getAllOrders(OnOrdersLoadedListener listener) {
        Log.d(TAG, "getAllOrders: Fetching all orders from Firestore...");
        
        // Handle potential null listener
        if (listener == null) {
            Log.e(TAG, "getAllOrders: Listener is null!");
            return;
        }
        
        db.collection(ORDERS_COLLECTION)
                .orderBy("orderTime", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<FoodOrderModel> ordersList = new ArrayList<>();
                    Log.d(TAG, "getAllOrders: Got " + queryDocumentSnapshots.size() + " documents from Firestore");
                    
                    for (DocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            FoodOrderModel order = document.toObject(FoodOrderModel.class);
                            if (order != null) {
                                // Make sure order ID is set properly
                                if (order.getOrderId() == null) {
                                    order.setOrderId(document.getId());
                                }
                                
                                ordersList.add(order);
                            } else {
                                Log.w(TAG, "getAllOrders: Failed to parse document " + document.getId());
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "getAllOrders: Error parsing document " + document.getId(), e);
                        }
                    }
                    
                    Log.d(TAG, "getAllOrders: Successfully loaded " + ordersList.size() + " orders");
                    listener.onOrdersLoaded(ordersList);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "getAllOrders: Error getting all orders", e);
                    
                    listener.onError(e);
                });
    }
    
    // Get orders by status
    public void getOrdersByStatus(String status, OrderListCallback callback) {
        db.collection(ORDERS_COLLECTION)
                .whereEqualTo("status", status)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<FoodOrderModel> orders = new ArrayList<>();
                    for (DocumentSnapshot document : queryDocumentSnapshots) {
                        FoodOrderModel order = document.toObject(FoodOrderModel.class);
                        if (order != null) {
                            orders.add(order);
                        }
                    }
                    callback.onOrdersLoaded(orders);
                })
                .addOnFailureListener(e -> {
                    // Use Firebase-only approach when error occurs
                    Log.e(TAG, "Error getting orders by status: " + e.getMessage());
                    callback.onError(e);
                });
    }
    
    // Get orders assigned to a specific waiter
    public void getWaiterOrders(String waiterId, FirebaseCallback<List<FoodOrderModel>> callback) {
        db.collection(ORDERS_COLLECTION)
                .whereEqualTo("waiterId", waiterId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<FoodOrderModel> ordersList = new ArrayList<>();
                    for (DocumentSnapshot document : queryDocumentSnapshots) {
                        FoodOrderModel order = document.toObject(FoodOrderModel.class);
                        if (order != null) {
                            ordersList.add(order);
                        }
                    }
                    
                    callback.onSuccess(ordersList);
                })
                .addOnFailureListener(e -> {
                    // Use Firebase-only approach when error occurs
                    Log.e(TAG, "Error getting waiter orders: " + e.getMessage());
                    callback.onError(e);
                });
    }
    
    // Listener for real-time kitchen orders updates
    public void listenForKitchenOrders(OrdersUpdateListener listener) {
        // Remove any existing listener first
        if (ordersListener != null) {
            ordersListener.remove();
        }
        
        ordersListener = db.collection(ORDERS_COLLECTION)
                .whereIn("status", List.of("PENDING", "PREPARING", "READY", "DELIVERED"))
                .orderBy("orderTime", Query.Direction.ASCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Error listening for kitchen orders", error);
                        return;
                    }
                    
                    if (value != null) {
                        List<FoodOrderModel> orders = new ArrayList<>();
                        for (DocumentSnapshot document : value) {
                            FoodOrderModel order = document.toObject(FoodOrderModel.class);
                            if (order != null) {
                                // Ensure order ID is set properly
                                if (order.getOrderId() == null) {
                                    order.setOrderId(document.getId());
                                }
                                
                                // Log order details for debugging
                                Log.d(TAG, "Kitchen Order: ID=" + order.getOrderId() + 
                                      ", Status=" + order.getStatus() + 
                                      ", Table=" + order.getTableNumber() + 
                                      ", Room=" + order.getRoomNumber());
                                
                                // Include all orders that are not PAID
                                if (!order.getStatus().equals("PAID")) {
                                    
                                    // Normalize quantities to fix Firebase type conversion issues
                                    normalizeOrderItemQuantities(order);
                                    
                                    orders.add(order);
                                } else {
                                    Log.d(TAG, "Order " + order.getOrderId() + " excluded from kitchen view: is paid");
                                }
                            }
                        }
                        Log.d(TAG, "Kitchen orders loaded: " + orders.size() + " orders");
                        listener.onOrdersUpdated(orders);
                    }
                });
    }
    
    // Listener for real-time waiter orders updates
    public void listenForWaiterOrders(String waiterId, OrdersUpdateListener listener) {
        // Remove any existing listener first
        if (ordersListener != null) {
            ordersListener.remove();
        }
        
        ordersListener = db.collection(ORDERS_COLLECTION)
                .whereEqualTo("waiterId", waiterId)
                .orderBy("orderTime", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Error listening for waiter orders", error);
                        return;
                    }
                    
                    if (value != null) {
                        List<FoodOrderModel> orders = new ArrayList<>();
                        for (DocumentSnapshot document : value) {
                            FoodOrderModel order = document.toObject(FoodOrderModel.class);
                            if (order != null) {
                                // Include all orders that are not PAID
                                if (!order.getStatus().equals("PAID")) {
                                    
                                    // Normalize quantities for display
                                    normalizeOrderItemQuantities(order);
                                    
                                    orders.add(order);
                                } else {
                                    Log.d(TAG, "Order " + order.getOrderId() + " excluded from waiter view: is paid");
                                }
                            }
                        }
                        listener.onOrdersUpdated(orders);
                    }
                });
    }
    
    // Listener for real-time hospitality orders updates
    public void listenForHospitalityOrders(OrdersUpdateListener listener) {
        // Remove any existing listener first
        if (ordersListener != null) {
            ordersListener.remove();
        }
        
        ordersListener = db.collection(ORDERS_COLLECTION)
                .whereIn("status", List.of("READY", "DELIVERED", "COMPLETED"))
                .orderBy("orderTime", Query.Direction.ASCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Error listening for hospitality orders", error);
                        return;
                    }
                    
                    if (value != null) {
                        List<FoodOrderModel> orders = new ArrayList<>();
                        for (DocumentSnapshot document : value) {
                            FoodOrderModel order = document.toObject(FoodOrderModel.class);
                            if (order != null) {
                                // Ensure order ID is set properly
                                if (order.getOrderId() == null) {
                                    order.setOrderId(document.getId());
                                }
                                
                                // Normalize quantities to fix Firebase type conversion issues
                                normalizeOrderItemQuantities(order);
                                
                                // Log order details for debugging
                                Log.d(TAG, "Hospitality Order: ID=" + order.getOrderId() + 
                                      ", Status=" + order.getStatus() + 
                                      ", Table=" + order.getTableNumber() + 
                                      ", Room=" + order.getRoomNumber());
                                
                                orders.add(order);
                            }
                        }
                        
                        Log.d(TAG, "Hospitality orders loaded: " + orders.size() + " orders");
                        listener.onOrdersUpdated(orders);
                    }
                });
    }
    
    // Stop listening for real-time updates
    public void stopListening() {
        if (ordersListener != null) {
            ordersListener.remove();
            ordersListener = null;
        }
    }
    
    // Clean up resources
    public void cleanup() {
        stopListening();
    }
    
    // Update order status with string status
    public void updateOrderStatus(String orderId, String newStatus, OnOrderStatusUpdatedListener listener) {
        // Create updates map with the new status
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", newStatus);
        
        // Add appropriate timestamp based on status
        if ("PREPARING".equals(newStatus)) {
            updates.put("preparedTime", Timestamp.now());
        } else if ("READY".equals(newStatus)) {
            updates.put("readyTime", Timestamp.now());
        } else if ("DELIVERED".equals(newStatus)) {
            updates.put("deliveredTime", Timestamp.now());
        } else if ("COMPLETED".equals(newStatus)) {
            updates.put("completedTime", Timestamp.now());
        }
        
        // Call the map-based update method
        updateOrderStatus(orderId, updates, listener);
    }
    
    // Update order status with string status and callback
    public void updateOrderStatus(String orderId, String newStatus, FirebaseCallback<String> callback) {
        // Create updates map with the new status
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", newStatus);
        updates.put("lastUpdated", Timestamp.now());
        
        // Add appropriate timestamp based on status
        if ("PREPARING".equals(newStatus)) {
            updates.put("preparedTime", Timestamp.now());
        } else if ("READY".equals(newStatus)) {
            updates.put("readyTime", Timestamp.now());
        } else if ("DELIVERED".equals(newStatus)) {
            updates.put("deliveredTime", Timestamp.now());
        } else if ("COMPLETED".equals(newStatus)) {
            updates.put("completedTime", Timestamp.now());
        }
        
        // Call the more comprehensive version but handle the callback differently
        DocumentReference orderRef = db.collection(ORDERS_COLLECTION).document(orderId);
        
        // For COMPLETED status, handle the special case to free tables/rooms
        if ("COMPLETED".equals(newStatus)) {
            orderRef.get().addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    FoodOrderModel order = documentSnapshot.toObject(FoodOrderModel.class);
                    
                    // Free tables and rooms associated with this order
                    if (order != null) {
                        // Free table if present
                        if (order.getTableNumber() != null && !order.getTableNumber().isEmpty()) {
                            String tableNumber = order.getTableNumber();
                            db.collection("tables").document(tableNumber).update("occupied", false);
                            
                            // Also update TableRoomManager using the more robust method
                            TableRoomManager manager = TableRoomManager.getInstance(context);
                            manager.forceReleaseTableOrRoom(tableNumber, true);
                            Log.d(TAG, "Table " + tableNumber + " force released via TableRoomManager");
                        }
                        
                        // Free room if present
                        if (order.getRoomNumber() != null && !order.getRoomNumber().isEmpty()) {
                            String roomNumber = order.getRoomNumber();
                            db.collection("rooms").document(roomNumber).update("occupied", false);
                            
                            // Also update TableRoomManager
                            if (context != null) {
                                TableRoomManager manager = TableRoomManager.getInstance(context);
                                manager.releaseTableOrRoom(roomNumber, false);
                            }
                        }
                    }
                }
                
                // Now update the order
                orderRef.update(updates)
                    .addOnSuccessListener(aVoid -> {
                        callback.onSuccess("Order status updated successfully");
                    })
                    .addOnFailureListener(e -> callback.onError(e));
            })
            .addOnFailureListener(e -> callback.onError(e));
        } else {
            // For non-COMPLETED status, just perform the update
            orderRef.update(updates)
                .addOnSuccessListener(aVoid -> {
                    callback.onSuccess("Order status updated successfully");
                })
                .addOnFailureListener(e -> callback.onError(e));
        }
    }
    
    // Update the entire order
    public void updateOrder(FoodOrderModel order, FirebaseCallback<String> callback) {
        // Log the quantity types before normalization
        if (order.getItems() != null) {
            Log.d(TAG, "Order items before update normalization:");
            for (Map<String, Object> item : order.getItems()) {
                Object quantity = item.get("quantity");
                String itemName = (String) item.get("name");
                Log.d(TAG, "  Item: " + itemName + 
                      ", Quantity: " + quantity + 
                      ", Type: " + (quantity != null ? quantity.getClass().getName() : "null"));
            }
        }
        
        // Ensure quantities are always stored as Integer objects
        normalizeOrderItemQuantities(order);
        
        // Log the quantity types after normalization
        if (order.getItems() != null) {
            Log.d(TAG, "Order items after update normalization:");
            for (Map<String, Object> item : order.getItems()) {
                Object quantity = item.get("quantity");
                String itemName = (String) item.get("name");
                Log.d(TAG, "  Item: " + itemName + 
                      ", Quantity: " + quantity + 
                      ", Type: " + (quantity != null ? quantity.getClass().getName() : "null"));
            }
        }
        
        db.collection(ORDERS_COLLECTION)
                .document(order.getOrderId())
                .set(order)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Order updated successfully: " + order.getOrderId());
                    
                    callback.onSuccess(order.getOrderId());
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating order: " + e.getMessage(), e);
                    
                    if (callback != null) {
                        callback.onError(e);
                    }
                });
    }
    
    /**
     * Updates a food order using the OnOrderOperationListener interface
     * @param order The order to update
     * @param listener The listener to receive success or failure callbacks
     */
    public void updateFoodOrder(FoodOrderModel order, OnOrderOperationListener listener) {
        // Log the quantity types before normalization
        if (order.getItems() != null) {
            Log.d(TAG, "Order items before update normalization:");
            for (Map<String, Object> item : order.getItems()) {
                Object quantity = item.get("quantity");
                String itemName = (String) item.get("name");
                Log.d(TAG, "  Item: " + itemName + 
                      ", Quantity: " + quantity + 
                      ", Type: " + (quantity != null ? quantity.getClass().getName() : "null"));
            }
        }
        
        // Ensure quantities are always stored as Integer objects
        normalizeOrderItemQuantities(order);
        
        db.collection(ORDERS_COLLECTION)
                .document(order.getOrderId())
                .set(order)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Order updated successfully: " + order.getOrderId());
                    
                    if (listener != null) {
                        listener.onSuccess(null);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating order: " + e.getMessage(), e);
                    
                    if (listener != null) {
                        listener.onFailure(e);
                    }
                });
    }
    
    // Get completed orders for management view
    public void getCompletedOrders(OrderListCallback callback) {
        db.collection(ORDERS_COLLECTION)
                .whereIn("status", List.of("COMPLETED", "CANCELLED"))
                .orderBy("orderTime", Query.Direction.DESCENDING)
                .limit(100) // Limit to prevent loading too many old orders
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<FoodOrderModel> orders = new ArrayList<>();
                    for (DocumentSnapshot document : queryDocumentSnapshots) {
                        FoodOrderModel order = document.toObject(FoodOrderModel.class);
                        if (order != null) {
                            orders.add(order);
                        }
                    }
                    callback.onOrdersLoaded(orders);
                })
                .addOnFailureListener(e -> callback.onError(e));
    }
    
    /**
     * Get completed orders specifically from hospitality staff for billing
     * These are orders that are 'COMPLETED' and have a waiter assigned
     * @param callback Callback to handle the result
     */
    public void getCompletedOrdersFromHospitality(OrderListCallback callback) {
        try {
            Log.d(TAG, "Getting completed orders from hospitality staff");
            
            // Check for completed orders with status "COMPLETED"
            db.collection(ORDERS_COLLECTION)
                    .whereEqualTo("status", "COMPLETED")
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        List<FoodOrderModel> orders = new ArrayList<>();
                        for (DocumentSnapshot document : queryDocumentSnapshots) {
                            try {
                                FoodOrderModel order = document.toObject(FoodOrderModel.class);
                                // Ensure we have valid items with prices for billing
                                if (order != null && order.getItems() != null && !order.getItems().isEmpty() && 
                                    (order.getPaymentStatus() == null || 
                                     order.getPaymentStatus().equals("PENDING") || 
                                     order.getPaymentStatus().equals("WAITING_FOR_PAYMENT"))) {
                                    orders.add(order);
                                    Log.d(TAG, "Added completed order to list: " + order.getOrderId());
                                } else {
                                    if (order != null) {
                                        Log.d(TAG, "Skipping order that's already processed or has no items: " + order.getOrderId() + 
                                              ", Payment Status: " + order.getPaymentStatus());
                                    }
                                }
                            } catch (Exception e) {
                                Log.e(TAG, "Error parsing order document", e);
                            }
                        }
                        
                        // Also check for orders with status "DELIVERED", as these may be ready for payment too
                        db.collection(ORDERS_COLLECTION)
                                .whereEqualTo("status", "DELIVERED")
                                .get()
                                .addOnSuccessListener(deliveredSnapshots -> {
                                    for (DocumentSnapshot document : deliveredSnapshots) {
                                        try {
                                            FoodOrderModel order = document.toObject(FoodOrderModel.class);
                                            // Ensure we have valid items with prices for billing
                                            if (order != null && order.getItems() != null && !order.getItems().isEmpty() && 
                                                (order.getPaymentStatus() == null || 
                                                 order.getPaymentStatus().equals("PENDING") || 
                                                 order.getPaymentStatus().equals("WAITING_FOR_PAYMENT"))) {
                                                orders.add(order);
                                                Log.d(TAG, "Added delivered order to list: " + order.getOrderId());
                                            } else {
                                                if (order != null) {
                                                    Log.d(TAG, "Skipping order that's already processed or has no items: " + order.getOrderId() + 
                                                          ", Payment Status: " + order.getPaymentStatus());
                                                }
                                            }
                                        } catch (Exception e) {
                                            Log.e(TAG, "Error parsing order document", e);
                                        }
                                    }
                                    
                                    Log.d(TAG, "Completed loading hospitality orders. Total orders: " + orders.size());
                                    if (callback != null) {
                                        callback.onOrdersLoaded(orders);
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Error getting delivered orders", e);
                                    if (callback != null) {
                                        callback.onError(e);
                                    }
                                });
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error getting completed orders", e);
                        if (callback != null) {
                            callback.onError(e);
                        }
                    });
        } catch (Exception e) {
            Log.e(TAG, "Exception in getCompletedOrdersFromHospitality", e);
            if (callback != null) {
                callback.onError(e);
            }
        }
    }

    // Delete an order
    public void deleteOrder(String orderId, SimpleCallback callback) {
        DocumentReference orderRef = db.collection(ORDERS_COLLECTION).document(orderId);
        
        orderRef.delete()
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to delete order: " + e.getMessage());
                    // We don't call onError since the SimpleCallback doesn't have it
                });
    }
    
    // Add a notification for an order
    public void addOrderNotification(String orderId, String type, String message, 
                                   String recipientId, NotificationCallback callback) {
        DocumentReference notificationRef = db.collection(NOTIFICATIONS_COLLECTION).document();
        
        Map<String, Object> notification = new HashMap<>();
        notification.put("orderId", orderId);
        notification.put("type", type);
        notification.put("message", message);
        notification.put("timestamp", Timestamp.now());
        notification.put("read", false);
        notification.put("recipientId", recipientId);
        
        notificationRef.set(notification)
                .addOnSuccessListener(aVoid -> {
                    callback.onSuccess(null);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to add notification: " + e.getMessage());
                    // We don't call onError since the NotificationCallback doesn't have it
                });
    }
    
    // Get staff notifications
    public void getStaffNotifications(String staffId, FirebaseCallback<List<OrderNotification>> callback) {
        db.collection(NOTIFICATIONS_COLLECTION)
                .whereEqualTo("recipientId", staffId)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<OrderNotification> notifications = new ArrayList<>();
                    for (DocumentSnapshot document : queryDocumentSnapshots) {
                        Map<String, Object> data = document.getData();
                        if (data != null) {
                            OrderNotification notification = new OrderNotification();
                            notification.setId(document.getId());
                            notification.setOrderId((String) data.get("orderId"));
                            notification.setType((String) data.get("type"));
                            notification.setMessage((String) data.get("message"));
                            notification.setTimestamp((Timestamp) data.get("timestamp"));
                            notification.setRead((Boolean) data.get("read"));
                            notification.setRecipientId((String) data.get("recipientId"));
                            
                            notifications.add(notification);
                        }
                    }
                    callback.onSuccess(notifications);
                })
                .addOnFailureListener(callback::onError);
    }
    
    // Mark a notification as read
    public void markNotificationAsRead(String notificationId, SimpleCallback callback) {
        DocumentReference notificationRef = db.collection(NOTIFICATIONS_COLLECTION).document(notificationId);
        
        Map<String, Object> updates = new HashMap<>();
        updates.put("read", true);
        
        notificationRef.update(updates)
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to mark notification as read: " + e.getMessage());
                    // We don't call onError since the SimpleCallback doesn't have it
                });
    }
    
    // Batch delete completed orders that are older than a certain number of days
    public void batchDeleteOldCompletedOrders(int olderThanDays, FirebaseCallback<Integer> callback) {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, -olderThanDays);
        Timestamp cutoffDate = new Timestamp(calendar.getTime());
        
        db.collection(ORDERS_COLLECTION)
                .whereIn("status", List.of("COMPLETED", "CANCELLED"))
                .whereLessThan("orderTime", cutoffDate)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (queryDocumentSnapshots.isEmpty()) {
                        callback.onSuccess(0);
                        return;
                    }
                    
                    List<DocumentSnapshot> documentsToDelete = queryDocumentSnapshots.getDocuments();
                    int totalToDelete = documentsToDelete.size();
                    AtomicInteger deletedCount = new AtomicInteger(0);
                    
                    for (DocumentSnapshot document : documentsToDelete) {
                        document.getReference().delete()
                                .addOnSuccessListener(aVoid -> {
                                    int count = deletedCount.incrementAndGet();
                                    if (count == totalToDelete) {
                                        callback.onSuccess(totalToDelete);
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Error deleting old order: " + e.getMessage(), e);
                                    int count = deletedCount.incrementAndGet();
                                    if (count == totalToDelete) {
                                        callback.onSuccess(count);
                                    }
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error querying old orders: " + e.getMessage(), e);
                    callback.onError(e);
                });
    }

    /**
     * Clear all completed and delivered orders
     * @param callback Simple callback for notification of completion
     */
    public void clearCompletedOrders(SimpleCallback callback) {
        try {
            Log.d(TAG, "Clearing completed and delivered orders");
            
            // First, get all completed orders
            db.collection(ORDERS_COLLECTION)
                    .whereIn("status", Arrays.asList("COMPLETED", "DELIVERED"))
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        final int totalOrders = queryDocumentSnapshots.size();
                        
                        Log.d(TAG, "Found " + totalOrders + " completed/delivered orders to delete");
                        
                        if (totalOrders == 0) {
                            callback.onSuccess();
                            return;
                        }
                        
                        final AtomicInteger processedCount = new AtomicInteger(0);
                        
                        // Delete each order one by one
                        for (DocumentSnapshot document : queryDocumentSnapshots) {
                            document.getReference().delete()
                                    .addOnSuccessListener(aVoid -> {
                                        int current = processedCount.incrementAndGet();
                                        if (current >= totalOrders) {
                                            callback.onSuccess();
                                        }
                                    })
                                    .addOnFailureListener(e -> {
                                        Log.e(TAG, "Error deleting order: " + document.getId(), e);
                                        // Still increment the counter even on failure
                                        int current = processedCount.incrementAndGet();
                                        if (current >= totalOrders) {
                                            callback.onSuccess();
                                        }
                                    });
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error getting completed orders", e);
                        callback.onSuccess(); // Call success anyway to not block the UI
                    });
        } catch (Exception e) {
            Log.e(TAG, "Exception in clearCompletedOrders", e);
            callback.onSuccess(); // Call success to not block the UI
        }
    }

    /**
     * Alias for clearCompletedOrders method to provide backward compatibility
     * @param callback Simple callback for notification of completion
     */
    public void deleteCompletedOrders(SimpleCallback callback) {
        clearCompletedOrders(callback);
    }

    /**
     * Helper method to ensure all item quantities in the order are stored as Integer objects
     * This solves issues with inconsistent quantity types in Firebase
     */
    private void normalizeOrderItemQuantities(FoodOrderModel order) {
        if (order != null && order.getItems() != null) {
            List<Map<String, Object>> items = order.getItems();
            
            for (Map<String, Object> item : items) {
                // Handle the quantity field
                Object quantityObj = item.get("quantity");
                
                if (quantityObj != null) {
                    int quantity = 1; // Default value
                    
                    // Convert from various possible types to int
                    if (quantityObj instanceof Integer) {
                        quantity = (Integer) quantityObj;
                    } else if (quantityObj instanceof Long) {
                        quantity = ((Long) quantityObj).intValue();
                    } else if (quantityObj instanceof Double) {
                        quantity = ((Double) quantityObj).intValue();
                    } else if (quantityObj instanceof String) {
                        try {
                            quantity = Integer.parseInt((String) quantityObj);
                        } catch (NumberFormatException e) {
                            Log.e(TAG, "Error parsing quantity string: " + quantityObj);
                        }
                    } else if (quantityObj instanceof Number) {
                        quantity = ((Number) quantityObj).intValue();
                    }
                    
                    // Ensure quantity is at least 1
                    if (quantity < 1) quantity = 1;
                    
                    // Log original quantity for debugging
                    Log.d(TAG, "Normalizing quantity for item '" + item.get("name") + 
                          "' from " + quantityObj + " (" + quantityObj.getClass().getName() + ") to " + quantity);
                    
                    // Store as Integer object - explicitly create a new Integer to avoid type conversion issues
                    Integer integerQuantity = Integer.valueOf(quantity);
                    item.put("quantity", integerQuantity);
                    
                    // Also update subtotal if price exists
                    if (item.containsKey("price")) {
                        Object priceObj = item.get("price");
                        double price = 0.0;
                        
                        if (priceObj instanceof Number) {
                            price = ((Number) priceObj).doubleValue();
                        } else if (priceObj instanceof String) {
                            try {
                                price = Double.parseDouble((String) priceObj);
                            } catch (NumberFormatException e) {
                                Log.e(TAG, "Error parsing price string: " + priceObj);
                            }
                        }
                        
                        // Calculate subtotal with correct quantity
                        double subtotal = price * quantity;
                        item.put("subtotal", subtotal);
                        
                        // Log for debugging
                        Log.d(TAG, "Updated subtotal for item '" + item.get("name") + 
                              "' to " + subtotal + " (price: " + price + " × quantity: " + quantity + ")");
                    }
                } else {
                    // If quantity is missing, add a default value of 1
                    Log.w(TAG, "Missing quantity for item '" + item.get("name") + "', setting default (1)");
                    item.put("quantity", Integer.valueOf(1));
                }
            }
        }
    }

    /**
     * Get orders by room number
     * @param roomNumber Room number to filter by
     * @param callback Callback to handle the result
     */
    public void getOrdersByRoomNumber(String roomNumber, OrderListCallback callback) {
        try {
            if (roomNumber == null || roomNumber.isEmpty()) {
                callback.onError(new IllegalArgumentException("Room number cannot be null or empty"));
                return;
            }
            
            Log.d(TAG, "Getting orders for room number: " + roomNumber);
            
            // Query Firestore for orders with the specified room number
            db.collection(ORDERS_COLLECTION)
                    .whereEqualTo("roomNumber", roomNumber)
                    .orderBy("orderTime", Query.Direction.DESCENDING)
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        List<FoodOrderModel> ordersList = new ArrayList<>();
                        
                        for (DocumentSnapshot document : queryDocumentSnapshots) {
                            FoodOrderModel order = document.toObject(FoodOrderModel.class);
                            if (order != null) {
                                // Ensure order ID is set
                                if (order.getOrderId() == null) {
                                    order.setOrderId(document.getId());
                                }
                                
                                // Normalize quantities
                                normalizeOrderItemQuantities(order);
                                
                                ordersList.add(order);
                            }
                        }
                        
                        Log.d(TAG, "Found " + ordersList.size() + " orders for room number: " + roomNumber);
                        callback.onOrdersLoaded(ordersList);
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error getting orders for room number: " + roomNumber, e);
                        callback.onError(e);
                    });
        } catch (Exception e) {
            Log.e(TAG, "Exception getting orders for room number: " + roomNumber, e);
            callback.onError(e);
        }
    }
    
    /**
     * Get orders by table number
     * @param tableNumber Table number to filter by
     * @param callback Callback to handle the result
     */
    public void getOrdersByTableNumber(String tableNumber, OrderListCallback callback) {
        try {
            if (tableNumber == null || tableNumber.isEmpty()) {
                callback.onError(new IllegalArgumentException("Table number cannot be null or empty"));
                return;
            }
            
            Log.d(TAG, "Getting orders for table number: " + tableNumber);
            
            // Query Firestore for orders with the specified table number
            db.collection(ORDERS_COLLECTION)
                    .whereEqualTo("tableNumber", tableNumber)
                    .orderBy("orderTime", Query.Direction.DESCENDING)
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        List<FoodOrderModel> ordersList = new ArrayList<>();
                        
                        for (DocumentSnapshot document : queryDocumentSnapshots) {
                            FoodOrderModel order = document.toObject(FoodOrderModel.class);
                            if (order != null) {
                                // Ensure order ID is set
                                if (order.getOrderId() == null) {
                                    order.setOrderId(document.getId());
                                }
                                
                                // Normalize quantities
                                normalizeOrderItemQuantities(order);
                                
                                ordersList.add(order);
                            }
                        }
                        
                        Log.d(TAG, "Found " + ordersList.size() + " orders for table number: " + tableNumber);
                        callback.onOrdersLoaded(ordersList);
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error getting orders for table number: " + tableNumber, e);
                        callback.onError(e);
                    });
        } catch (Exception e) {
            Log.e(TAG, "Exception getting orders for table number: " + tableNumber, e);
            callback.onError(e);
        }
    }
    
    /**
     * Get the latest order for a specific room or table
     * @param roomNumber Room number (can be null if table number is provided)
     * @param tableNumber Table number (can be null if room number is provided)
     * @param callback Callback to handle the result
     */
    public void getLatestOrder(String roomNumber, String tableNumber, FirebaseCallback<FoodOrderModel> callback) {
        try {
            if ((roomNumber == null || roomNumber.isEmpty()) && (tableNumber == null || tableNumber.isEmpty())) {
                callback.onError(new IllegalArgumentException("Both room number and table number cannot be null or empty"));
                return;
            }
            
            // Build the query based on the provided parameters
            Query query = db.collection(ORDERS_COLLECTION);
            
            if (roomNumber != null && !roomNumber.isEmpty()) {
                query = query.whereEqualTo("roomNumber", roomNumber);
            } else {
                query = query.whereEqualTo("tableNumber", tableNumber);
            }
            
            // Order by orderTime to get the most recent order first
            query = query.orderBy("orderTime", Query.Direction.DESCENDING).limit(1);
            
            query.get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (queryDocumentSnapshots.isEmpty()) {
                        callback.onError(new Exception("No orders found"));
                        return;
                    }
                    
                    DocumentSnapshot document = queryDocumentSnapshots.getDocuments().get(0);
                    FoodOrderModel order = document.toObject(FoodOrderModel.class);
                    
                    if (order != null) {
                        // Ensure order ID is set
                        if (order.getOrderId() == null) {
                            order.setOrderId(document.getId());
                        }
                        
                        // Normalize quantities
                        normalizeOrderItemQuantities(order);
                        
                        callback.onSuccess(order);
                    } else {
                        callback.onError(new Exception("Failed to parse order"));
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error getting latest order", e);
                    callback.onError(e);
                });
        } catch (Exception e) {
            Log.e(TAG, "Exception getting latest order", e);
            callback.onError(e);
        }
    }

    /**
     * Check if a table has any active orders
     * @param tableNumber The table number to check
     * @param callback Callback with boolean result
     */
    public void checkTableHasActiveOrders(String tableNumber, FirebaseCallback<Boolean> callback) {
        if (tableNumber == null || tableNumber.isEmpty()) {
            if (callback != null) {
                callback.onSuccess(false);
            }
            return;
        }
        
        // Query orders for this table that have in-progress statuses
        db.collection(ORDERS_COLLECTION)
            .whereEqualTo("tableNumber", tableNumber)
            .whereIn("status", Arrays.asList("PENDING", "PREPARING", "READY", "DELIVERED"))
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                boolean hasActiveOrders = !queryDocumentSnapshots.isEmpty();
                Log.d(TAG, "Table " + tableNumber + " active orders check: " + hasActiveOrders);
                if (callback != null) {
                    callback.onSuccess(hasActiveOrders);
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error checking table orders: " + e.getMessage(), e);
                if (callback != null) {
                    callback.onError(e);
                }
            });
    }
    
    /**
     * Check if a room has any active orders
     * @param roomNumber Room number to check
     * @param callback Callback to handle the result
     */
    public void checkRoomHasActiveOrders(String roomNumber, FirebaseCallback<Boolean> callback) {
        if (roomNumber == null || roomNumber.isEmpty()) {
            callback.onSuccess(false);
            return;
        }

        db.collection("food_orders")
            .whereEqualTo("roomNumber", roomNumber)
            .whereNotIn("status", Arrays.asList("COMPLETED", "CANCELLED"))
            .get()
            .addOnSuccessListener(querySnapshot -> {
                boolean hasActiveOrders = !querySnapshot.isEmpty();
                callback.onSuccess(hasActiveOrders);
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error checking room active orders", e);
                callback.onError(e);
            });
    }

    // Create a new order with robust checking for existing orders using transaction
    public void createOrderWithCheck(FoodOrderModel order, FirebaseCallback<String> callback) {
        try {
            // Generate a unique ID if not already set
            if (order.getOrderId() == null || order.getOrderId().isEmpty()) {
                order.setOrderId(UUID.randomUUID().toString());
            }
            
            // Ensure quantities are always stored as Integer objects
            normalizeOrderItemQuantities(order);
            
            // First sync TableRoomManager to get most up-to-date data
            if (context != null) {
                TableRoomManager tableRoomManager = TableRoomManager.getInstance(context);
                tableRoomManager.syncWithFirestore(new TableRoomManager.OnSyncCompleteListener() {
                    @Override
                    public void onSyncComplete() {
                        Log.d(TAG, "TableRoomManager synced before creating order");
                        // Check table/room status after sync
                        performOrderCreationWithFirestoreTransaction(order, callback);
                    }
                });
            } else {
                // No context available, proceed with direct check
                performOrderCreationWithFirestoreTransaction(order, callback);
            }
        } catch (Exception e) {
            Log.e(TAG, "Exception in createOrderWithCheck: " + e.getMessage(), e);
            if (callback != null) {
                callback.onError(e);
            }
        }
    }
    
    // Use a multi-step approach to check availability and create orders
    private void performOrderCreationWithFirestoreTransaction(FoodOrderModel order, FirebaseCallback<String> callback) {
        // Check location availability
        String tableNumber = order.getTableNumber();
        String roomNumber = order.getRoomNumber();
        
        if (tableNumber != null && !tableNumber.isEmpty()) {
            // Step 1: First check if there are active orders for this table OUTSIDE the transaction
            db.collection(ORDERS_COLLECTION)
                .whereEqualTo("tableNumber", tableNumber)
                .whereNotIn("status", Arrays.asList("COMPLETED", "CANCELLED", "CANCELED", "PAID"))
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    boolean hasActiveOrders = !querySnapshot.isEmpty();
                    
                    if (hasActiveOrders) {
                        // Table already has active orders, cannot create a new one
                        Log.w(TAG, "Table " + tableNumber + " already has active orders. Cannot create new order.");
                        if (callback != null) {
                            callback.onError(new Exception("Table " + tableNumber + 
                                    " already has active orders. Please complete them first."));
                        }
                        return;
                    }
                    
                    // Step 2: Now that we know there are no active orders, proceed with transaction
                    // to check table status and create the order atomically
                    db.runTransaction(transaction -> {
                        // Check the table status in Firebase
                        DocumentReference tableRef = db.collection("tables").document(tableNumber);
                        DocumentSnapshot tableSnapshot = transaction.get(tableRef);
                        
                        if (tableSnapshot.exists()) {
                            Boolean isOccupied = tableSnapshot.getBoolean("occupied");
                            if (isOccupied != null && isOccupied) {
                                throw new FirebaseFirestoreException("Table " + tableNumber + 
                                        " is already marked as occupied in Firebase.",
                                        FirebaseFirestoreException.Code.ABORTED);
                            }
                        }
                        
                        // Check if the table is allocated in the TableRoomManager
                        if (context != null) {
                            TableRoomManager manager = TableRoomManager.getInstance(context);
                            if (manager.isTableAllocated(tableNumber)) {
                                throw new FirebaseFirestoreException("Table " + tableNumber + 
                                        " is already allocated in TableRoomManager.",
                                        FirebaseFirestoreException.Code.ABORTED);
                            }
                        }
                        
                        // If we reach here, the table is available
                        
                        // Create the order
                        DocumentReference orderRef = db.collection(ORDERS_COLLECTION).document(order.getOrderId());
                        transaction.set(orderRef, order);
                        
                        // Update the table status to occupied
                        Map<String, Object> tableUpdate = new HashMap<>();
                        tableUpdate.put("occupied", true);
                        transaction.set(tableRef, tableUpdate, SetOptions.merge());
                        
                        return order.getOrderId();
                    }).addOnSuccessListener(result -> {
                        Log.d(TAG, "Transaction success: Created order " + result + " for table " + tableNumber);
                        
                        // Also update TableRoomManager if context available
                        if (context != null) {
                            TableRoomManager manager = TableRoomManager.getInstance(context);
                            manager.allocateTableOrRoom(tableNumber, true);
                            
                            // Also update using TablesFirebaseHelper
                            TablesFirebaseHelper tablesHelper = new TablesFirebaseHelper(context);
                            tablesHelper.updateTableStatus(tableNumber, true, new TablesFirebaseHelper.TablesCallback<Void>() {
                                @Override
                                public void onSuccess(Void result) {
                                    Log.d(TAG, "Successfully updated table " + tableNumber + " status to occupied in Firebase");
                                }
                                
                                @Override
                                public void onError(Exception e) {
                                    Log.e(TAG, "Error updating table " + tableNumber + " status in Firebase", e);
                                }
                            });
                        }
                        
                        if (callback != null) {
                            callback.onSuccess(result);
                        }
                        
                    }).addOnFailureListener(e -> {
                        Log.e(TAG, "Transaction failure: " + e.getMessage(), e);
                        if (callback != null) {
                            callback.onError(e);
                        }
                    });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Query failure: " + e.getMessage(), e);
                    if (callback != null) {
                        callback.onError(e);
                    }
                });
        } else if (roomNumber != null && !roomNumber.isEmpty()) {
            // Step 1: First check if there are active orders for this room OUTSIDE the transaction
            db.collection(ORDERS_COLLECTION)
                .whereEqualTo("roomNumber", roomNumber)
                .whereNotIn("status", Arrays.asList("COMPLETED", "CANCELLED", "CANCELED", "PAID"))
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    boolean hasActiveOrders = !querySnapshot.isEmpty();
                    
                    if (hasActiveOrders) {
                        // Room already has active orders, cannot create a new one
                        Log.w(TAG, "Room " + roomNumber + " already has active orders. Cannot create new order.");
                        if (callback != null) {
                            callback.onError(new Exception("Room " + roomNumber + 
                                    " already has active orders. Please complete them first."));
                        }
                        return;
                    }
                    
                    // Step 2: Now that we know there are no active orders, proceed with transaction
                    // to check room status and create the order atomically
                    db.runTransaction(transaction -> {
                        // Check the room status in Firebase
                        DocumentReference roomRef = db.collection("rooms").document(roomNumber);
                        DocumentSnapshot roomSnapshot = transaction.get(roomRef);
                        
                        if (roomSnapshot.exists()) {
                            Boolean isOccupied = roomSnapshot.getBoolean("occupied");
                            if (isOccupied != null && isOccupied) {
                                throw new FirebaseFirestoreException("Room " + roomNumber + 
                                        " is already marked as occupied in Firebase.",
                                        FirebaseFirestoreException.Code.ABORTED);
                            }
                        }
                        
                        // Check if the room is allocated in the TableRoomManager
                        if (context != null) {
                            TableRoomManager manager = TableRoomManager.getInstance(context);
                            if (manager.isRoomAllocated(roomNumber)) {
                                throw new FirebaseFirestoreException("Room " + roomNumber + 
                                        " is already allocated in TableRoomManager.",
                                        FirebaseFirestoreException.Code.ABORTED);
                            }
                        }
                        
                        // If we reach here, the room is available
                        
                        // Create the order
                        DocumentReference orderRef = db.collection(ORDERS_COLLECTION).document(order.getOrderId());
                        transaction.set(orderRef, order);
                        
                        // Update the room status to occupied
                        Map<String, Object> roomUpdate = new HashMap<>();
                        roomUpdate.put("occupied", true);
                        transaction.set(roomRef, roomUpdate, SetOptions.merge());
                        
                        return order.getOrderId();
                    }).addOnSuccessListener(result -> {
                        Log.d(TAG, "Transaction success: Created order " + result + " for room " + roomNumber);
                        
                        // Also update TableRoomManager if context available
                        if (context != null) {
                            TableRoomManager manager = TableRoomManager.getInstance(context);
                            manager.allocateTableOrRoom(roomNumber, false);
                            
                            // Also update using RoomsFirebaseHelper
                            RoomsFirebaseHelper roomsHelper = new RoomsFirebaseHelper(context);
                            roomsHelper.updateRoomStatus(roomNumber, true, new RoomsFirebaseHelper.RoomsCallback<Void>() {
                                @Override
                                public void onSuccess(Void result) {
                                    Log.d(TAG, "Successfully updated room " + roomNumber + " status to occupied in Firebase");
                                }
                                
                                @Override
                                public void onError(Exception e) {
                                    Log.e(TAG, "Error updating room " + roomNumber + " status in Firebase", e);
                                }
                            });
                        }
                        
                        if (callback != null) {
                            callback.onSuccess(result);
                        }
                        
                    }).addOnFailureListener(e -> {
                        Log.e(TAG, "Transaction failure: " + e.getMessage(), e);
                        if (callback != null) {
                            callback.onError(e);
                        }
                    });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Query failure: " + e.getMessage(), e);
                    if (callback != null) {
                        callback.onError(e);
                    }
                });
        } else {
            // No table or room specified, just create the order
            createOrder(order, callback);
        }
    }

    // Helper method to send notifications
    private void sendStatusUpdateNotification(String orderId, String newStatus) {
        // Send notifications based on status change
        String notificationType = "STATUS_CHANGED";
        String message;
        String recipientId;
        
        switch (newStatus) {
            case "PREPARING":
                message = "Order #" + orderId + " is now being prepared";
                recipientId = "waiters"; // Notify all waiters
                break;
            case "READY":
                message = "Order #" + orderId + " is ready for pickup";
                recipientId = "waiters"; // Notify all waiters
                break;
            case "DELIVERED":
                message = "Order #" + orderId + " has been delivered";
                recipientId = "kitchen_staff"; // Notify kitchen staff
                break;
            case "COMPLETED":
                message = "Order #" + orderId + " has been completed";
                recipientId = "management"; // Notify management
                break;
            default:
                message = "Order #" + orderId + " status changed to " + newStatus;
                recipientId = "all"; // Notify all staff
        }
        
        // Add notification
        addOrderNotification(orderId, notificationType, message, recipientId, 
                result -> Log.d(TAG, "Notification sent for status change to " + newStatus));
    }

    /**
     * Update an order's payment status
     * @param orderId Order ID to update
     * @param paymentStatus New payment status
     * @param callback Callback for result
     */
    public void updateOrderPaymentStatus(String orderId, String paymentStatus, FirebaseCallback<String> callback) {
        if (orderId == null || paymentStatus == null) {
            if (callback != null) {
                callback.onError(new IllegalArgumentException("Order ID or payment status is null"));
            }
            return;
        }
        
        // First get the current order to check table/room number
        db.collection(ORDERS_COLLECTION).document(orderId).get().addOnSuccessListener(documentSnapshot -> {
            if (!documentSnapshot.exists()) {
                if (callback != null) {
                    callback.onError(new Exception("Order not found"));
                }
                return;
            }
            
            FoodOrderModel order = documentSnapshot.toObject(FoodOrderModel.class);
            if (order == null) {
                if (callback != null) {
                    callback.onError(new Exception("Failed to parse order"));
                }
                return;
            }
            
            // Update SQLite first if this is a payment completion
            if ("COMPLETED".equals(paymentStatus) || "PAID".equals(paymentStatus)) {
                // Force release table/room resources in SQLite and local memory
                forceReleaseTableAndRoom(order);
                
                // If we have a SQLite database helper for orders, update it there too
                try {
                    if (context != null) {
                        // Update any potential local SQLite database first
                        android.database.sqlite.SQLiteDatabase db = 
                            android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(
                                context.getDatabasePath("hotel_management.db"), null);
                                
                        android.content.ContentValues values = new android.content.ContentValues();
                        values.put("payment_status", paymentStatus);
                        values.put("last_updated", System.currentTimeMillis());
                        
                        // Update both orders and order_items tables
                        db.update("food_orders", values, "order_id = ?", new String[]{orderId});
                        db.close();
                        
                        Log.d(TAG, "Order payment status updated in SQLite: " + orderId + " to " + paymentStatus);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error updating order payment status in SQLite", e);
                }
            }
            
            // Then update in Firestore
            Map<String, Object> updates = new HashMap<>();
            updates.put("paymentStatus", paymentStatus);
            updates.put("lastUpdated", Timestamp.now());
            
            // Update all flags needed for completion
            if ("COMPLETED".equals(paymentStatus) || "PAID".equals(paymentStatus)) {
                updates.put("status", "PAID");
                updates.put("completedTime", Timestamp.now());
                updates.put("paymentTime", Timestamp.now());
            }
            
            // Update the payment status in Firebase
            DocumentReference orderRef = db.collection(ORDERS_COLLECTION).document(orderId);
            orderRef.update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Order payment status updated successfully in Firestore: " + orderId + " to " + paymentStatus);
                    
                    // If payment is complete, perform one more check to ensure table/room released
                    if ("COMPLETED".equals(paymentStatus) || "PAID".equals(paymentStatus)) {
                        // Perform another force release after a short delay to ensure it's done
                        new Handler().postDelayed(() -> {
                            forceReleaseTableAndRoom(order);
                            
                            // Also update any room or table documents directly
                            if (order.getTableNumber() != null && !order.getTableNumber().isEmpty()) {
                                String tableNumber = order.getTableNumber();
                                db.collection("tables").document(tableNumber)
                                    .update("occupied", false, "lastUpdated", Timestamp.now())
                                    .addOnSuccessListener(v -> 
                                        Log.d(TAG, "Final check: Table " + tableNumber + " update success"))
                                    .addOnFailureListener(e -> 
                                        Log.e(TAG, "Final check: Failed to update table " + tableNumber));
                            }
                            
                            if (order.getRoomNumber() != null && !order.getRoomNumber().isEmpty()) {
                                String roomNumber = order.getRoomNumber();
                                db.collection("rooms").document(roomNumber)
                                    .update("occupied", false, "lastUpdated", Timestamp.now())
                                    .addOnSuccessListener(v -> 
                                        Log.d(TAG, "Final check: Room " + roomNumber + " update success"))
                                    .addOnFailureListener(e -> 
                                        Log.e(TAG, "Final check: Failed to update room " + roomNumber));
                            }
                        }, 1000); // 1 second delay
                    }
                    
                    if (callback != null) {
                        callback.onSuccess("Order payment status updated successfully");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating order payment status in Firestore", e);
                    
                    if (callback != null) {
                        callback.onError(e);
                    }
                });
        }).addOnFailureListener(e -> {
            Log.e(TAG, "Error getting order for payment status update", e);
            
            if (callback != null) {
                callback.onError(e);
            }
        });
    }

    // Update order status with map of updates
    public void updateOrderStatus(String orderId, Map<String, Object> updates, OnOrderStatusUpdatedListener listener) {
        if (orderId == null) {
            if (listener != null) {
                listener.onError("Order ID is null");
            }
            return;
        }
        
        // Get the document reference
        DocumentReference orderRef = db.collection(ORDERS_COLLECTION).document(orderId);
        
        // Check if this is a completion update by looking for "status" = "COMPLETED"
        Object statusObj = updates.get("status");
        boolean isCompletionUpdate = statusObj != null && "COMPLETED".equals(statusObj.toString());
        
        // If this is a completion update, first get the order to handle table/room freeing
        if (isCompletionUpdate) {
            orderRef.get().addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    FoodOrderModel order = documentSnapshot.toObject(FoodOrderModel.class);
                    
                    // Force release tables and rooms
                    if (order != null) {
                        // Free table if present
                        if (order.getTableNumber() != null && !order.getTableNumber().isEmpty()) {
                            String tableNumber = order.getTableNumber();
                            
                            // Update Firebase Realtime Database
                            DatabaseReference tableRef = FirebaseDatabase.getInstance().getReference("tables").child(tableNumber);
                            tableRef.updateChildren(new HashMap<String, Object>() {{
                                put("occupied", false);
                                put("status", "AVAILABLE");
                                put("currentOrderId", "");
                                put("lastUpdated", System.currentTimeMillis());
                            }});
                            
                            // Update TableRoomManager
                            if (context != null) {
                                TableRoomManager manager = TableRoomManager.getInstance(context);
                                manager.forceReleaseTableOrRoom(tableNumber, true);
                            }
                        }
                        
                        // Free room if present
                        if (order.getRoomNumber() != null && !order.getRoomNumber().isEmpty()) {
                            String roomNumber = order.getRoomNumber();
                            
                            // Update Firebase Realtime Database
                            DatabaseReference roomRef = FirebaseDatabase.getInstance().getReference("rooms").child(roomNumber);
                            roomRef.updateChildren(new HashMap<String, Object>() {{
                                put("occupied", false);
                                put("status", "AVAILABLE");
                                put("currentOrderId", "");
                                put("currentBookingId", "");
                                put("lastUpdated", System.currentTimeMillis());
                            }});
                            
                            // Update TableRoomManager
                            if (context != null) {
                                TableRoomManager manager = TableRoomManager.getInstance(context);
                                manager.forceReleaseTableOrRoom(roomNumber, false);
                            }
                        }
                    }
                }
                
                // Now update the order status
                performOrderStatusUpdate(orderRef, updates, listener);
            }).addOnFailureListener(e -> {
                Log.e(TAG, "Error getting order before completion: " + e.getMessage());
                // Still attempt to update the status
                performOrderStatusUpdate(orderRef, updates, listener);
            });
        } else {
            // Not a completion update, just perform the update directly
            performOrderStatusUpdate(orderRef, updates, listener);
        }
    }
    
    // Helper method to perform the actual update
    private void performOrderStatusUpdate(DocumentReference orderRef, Map<String, Object> updates, OnOrderStatusUpdatedListener listener) {
        // Update the document
        orderRef.update(updates)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "Order status updated successfully");
                
                // Get the new status if available
                String newStatus = updates.containsKey("status") ? 
                    updates.get("status").toString() : null;
                
                // Send notification if status was updated
                if (newStatus != null) {
                    sendStatusUpdateNotification(orderRef.getId(), newStatus);
                }
                
                if (listener != null) {
                    listener.onOrderStatusUpdated();
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error updating order status: " + e.getMessage());
                if (listener != null) {
                    listener.onError(e.getMessage());
                }
            });
    }
    
    // Force release table and room for a food order
    public void forceReleaseTableAndRoom(FoodOrderModel order) {
        if (order == null) {
            return;
        }
        
        // Release table if it exists
        if (order.getTableNumber() != null && !order.getTableNumber().isEmpty()) {
            String tableNumber = order.getTableNumber();
            
            // 1. First use SQLite which is more reliable for local state
            if (context != null) {
                // Get the TableStatusDBHelper to directly update SQLite
                com.example.hotelmanagement.database.TableStatusDBHelper tableStatusDBHelper = 
                    com.example.hotelmanagement.database.TableStatusDBHelper.getInstance(context);
                
                // Update table status in SQLite directly
                boolean sqliteSuccess = tableStatusDBHelper.updateTableStatus(tableNumber, false, null);
                Log.d(TAG, "Table " + tableNumber + " freed via SQLite: " + (sqliteSuccess ? "SUCCESS" : "FAILED"));
                
                // Also clear any orders associated with this table
                boolean clearSuccess = tableStatusDBHelper.clearTableStatusForOrder(order.getOrderId());
                Log.d(TAG, "Cleared orders for table " + tableNumber + " via SQLite: " + (clearSuccess ? "SUCCESS" : "FAILED"));
                
                // Update TableRoomManager using the more robust method
                TableRoomManager manager = TableRoomManager.getInstance(context);
                manager.forceReleaseTableOrRoom(tableNumber, true);
                Log.d(TAG, "Table " + tableNumber + " force released via TableRoomManager");
            }
            
            // 2. Then update Firestore for cloud sync
            TablesFirebaseHelper tablesHelper = new TablesFirebaseHelper(context);
            tablesHelper.updateTableStatus(tableNumber, false, new TablesFirebaseHelper.TablesCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    Log.d(TAG, "Table " + tableNumber + " freed via TablesFirebaseHelper");
                }
                
                @Override
                public void onError(Exception e) {
                    Log.e(TAG, "Error freeing table " + tableNumber + " via TablesFirebaseHelper", e);
                    
                    // Fallback: Direct update to Firestore if helper failed
                    try {
                        db.collection("tables").document(tableNumber)
                            .update("occupied", false, "lastUpdated", Timestamp.now())
                            .addOnSuccessListener(aVoid -> Log.d(TAG, "Table " + tableNumber + " freed via direct Firestore update"))
                            .addOnFailureListener(ex -> Log.e(TAG, "Error in direct Firestore table update: " + ex.getMessage()));
                    } catch (Exception ex) {
                        Log.e(TAG, "Exception in direct table update fallback: " + ex.getMessage());
                    }
                }
            });
            
            // 3. Final failsafe - direct Firestore batch update with multiple fields
            try {
                WriteBatch batch = db.batch();
                DocumentReference tableRef = db.collection("tables").document(tableNumber);
                
                Map<String, Object> updates = new HashMap<>();
                updates.put("occupied", false);
                updates.put("status", "AVAILABLE");
                updates.put("currentOrderId", "");
                updates.put("lastUpdated", Timestamp.now());
                updates.put("lastPaymentTime", Timestamp.now());
                
                batch.update(tableRef, updates);
                batch.commit()
                    .addOnSuccessListener(aVoid -> Log.d(TAG, "Table " + tableNumber + " freed via failsafe batch update"))
                    .addOnFailureListener(e -> Log.e(TAG, "Failsafe batch update for table failed: " + e.getMessage()));
            } catch (Exception e) {
                Log.e(TAG, "Exception in failsafe table update: " + e.getMessage());
            }
        }
        
        // Release room if it exists
        if (order.getRoomNumber() != null && !order.getRoomNumber().isEmpty()) {
            String roomNumber = order.getRoomNumber();
            
            // 1. First use SQLite for local room status
            if (context != null) {
                // Get the room status helper (or equivalent)
                try {
                    // Update local SQLite database
                    android.database.sqlite.SQLiteDatabase db = 
                        android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(
                            context.getDatabasePath("hotel_management.db"), null);
                    
                    android.content.ContentValues values = new android.content.ContentValues();
                    values.put("occupied", 0); // 0 = false
                    values.put("current_order_id", "");
                    values.put("last_updated", System.currentTimeMillis());
                    
                    int rows = db.update("rooms", values, "room_number = ?", new String[]{roomNumber});
                    db.close();
                    
                    Log.d(TAG, "Room " + roomNumber + " freed via SQLite: " + (rows > 0 ? "SUCCESS" : "FAILED"));
                } catch (Exception e) {
                    Log.e(TAG, "Error updating room status in SQLite", e);
                }
                
                // Update TableRoomManager using the more robust method
                TableRoomManager manager = TableRoomManager.getInstance(context);
                manager.forceReleaseTableOrRoom(roomNumber, false);
                Log.d(TAG, "Room " + roomNumber + " force released via TableRoomManager");
            }
            
            // 2. Then update Firestore for cloud sync
            RoomsFirebaseHelper roomsHelper = new RoomsFirebaseHelper(context);
            roomsHelper.updateRoomStatus(roomNumber, false, new RoomsFirebaseHelper.RoomsCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    Log.d(TAG, "Room " + roomNumber + " freed via RoomsFirebaseHelper");
                }
                
                @Override
                public void onError(Exception e) {
                    Log.e(TAG, "Error freeing room " + roomNumber + " via RoomsFirebaseHelper", e);
                    
                    // Fallback: Direct update to Firestore if helper failed
                    try {
                        db.collection("rooms").document(roomNumber)
                            .update("occupied", false, "lastUpdated", Timestamp.now())
                            .addOnSuccessListener(aVoid -> Log.d(TAG, "Room " + roomNumber + " freed via direct Firestore update"))
                            .addOnFailureListener(ex -> Log.e(TAG, "Error in direct Firestore room update: " + ex.getMessage()));
                    } catch (Exception ex) {
                        Log.e(TAG, "Exception in direct room update fallback: " + ex.getMessage());
                    }
                }
            });
            
            // 3. Final failsafe - direct Firestore batch update with multiple fields
            try {
                WriteBatch batch = db.batch();
                DocumentReference roomRef = db.collection("rooms").document(roomNumber);
                
                Map<String, Object> updates = new HashMap<>();
                updates.put("occupied", false);
                updates.put("status", "AVAILABLE");
                updates.put("currentOrderId", "");
                updates.put("lastUpdated", Timestamp.now());
                updates.put("lastPaymentTime", Timestamp.now());
                
                batch.update(roomRef, updates);
                batch.commit()
                    .addOnSuccessListener(aVoid -> Log.d(TAG, "Room " + roomNumber + " freed via failsafe batch update"))
                    .addOnFailureListener(e -> Log.e(TAG, "Failsafe batch update for room failed: " + e.getMessage()));
            } catch (Exception e) {
                Log.e(TAG, "Exception in failsafe room update: " + e.getMessage());
            }
        }
    }

    /**
     * Update specific fields of an order
     * @param orderId Order ID to update
     * @param updates Map of field names to new values
     * @param callback Callback to handle success/failure
     */
    public void updateOrderFields(String orderId, Map<String, Object> updates, FirebaseCallback<Void> callback) {
        if (orderId == null || orderId.isEmpty() || updates == null || updates.isEmpty()) {
            if (callback != null) {
                callback.onError(new IllegalArgumentException("Invalid order ID or updates"));
            }
            return;
        }
        
        DocumentReference orderRef = db.collection(ORDERS_COLLECTION).document(orderId);
        orderRef.update(updates)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "Order fields updated successfully: " + orderId);
                if (callback != null) {
                    callback.onSuccess(null);
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error updating order fields: " + e.getMessage(), e);
                if (callback != null) {
                    callback.onError(e);
                }
            });
    }
} 