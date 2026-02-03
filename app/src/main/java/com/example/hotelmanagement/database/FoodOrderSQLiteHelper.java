package com.example.hotelmanagement.database;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import androidx.annotation.NonNull;

import com.example.hotelmanagement.models.FoodOrderModel;
import com.google.firebase.Timestamp;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * SQLite implementation to replace FoodOrderFirebaseHelper.
 * This class provides the same interface as FoodOrderFirebaseHelper but uses SQLite instead.
 */
public class FoodOrderSQLiteHelper {
    private static final String TAG = "FoodOrderSQLiteHelper";
    
    private final Context context;
    private final FoodOrderDBHelper dbHelper;
    private final Executor executor;
    private final Handler mainHandler;
    
    // Map to hold registered listeners
    private final Map<String, List<OrdersUpdateListener>> updateListeners = new HashMap<>();
    
    public FoodOrderSQLiteHelper(Context context) {
        this.context = context;
        this.dbHelper = FoodOrderDBHelper.getInstance(context);
        this.executor = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }
    
    /**
     * Constructor without context - for cases where context isn't needed
     */
    public FoodOrderSQLiteHelper() {
        this.context = null;
        this.dbHelper = null;
        this.executor = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
        Log.w(TAG, "FoodOrderSQLiteHelper initialized without context. Some operations won't work!");
    }
    
    /**
     * Create a new food order
     */
    public void createOrder(FoodOrderModel order, FirebaseCallback<String> callback) {
        if (dbHelper == null) {
            if (callback != null) {
                callback.onError(new Exception("FoodOrderSQLiteHelper not properly initialized with context"));
            }
            return;
        }
        
        executor.execute(() -> {
            try {
                // Generate a unique ID if not already set
                if (order.getOrderId() == null || order.getOrderId().isEmpty()) {
                    order.setOrderId(UUID.randomUUID().toString());
                }
                
                // Set order time if not already set
                if (order.getOrderTime() == null) {
                    order.setOrderTime(new Timestamp(new Date()));
                }
                
                // Ensure quantities are always stored as Integer objects
                normalizeOrderItemQuantities(order);
                
                // Add to database
                boolean success = dbHelper.addFoodOrder(order);
                
                if (success) {
                    mainHandler.post(() -> {
                        if (callback != null) {
                            callback.onSuccess(order.getOrderId());
                        }
                        // Notify listeners of the change
                        notifyUpdateListeners();
                    });
                } else {
                    mainHandler.post(() -> {
                        if (callback != null) {
                            callback.onError(new Exception("Failed to create order in database"));
                        }
                    });
                }
            } catch (Exception e) {
                Log.e(TAG, "Error creating order", e);
                mainHandler.post(() -> {
                    if (callback != null) {
                        callback.onError(e);
                    }
                });
            }
        });
    }
    
    /**
     * Get all pending orders for kitchen (PENDING, PREPARING, READY)
     */
    public void getPendingOrders(FirebaseCallback<List<FoodOrderModel>> callback) {
        if (dbHelper == null) {
            if (callback != null) {
                callback.onError(new Exception("FoodOrderSQLiteHelper not properly initialized with context"));
            }
            return;
        }
        
        executor.execute(() -> {
            try {
                List<FoodOrderModel> orders = dbHelper.getPendingOrders();
                
                mainHandler.post(() -> {
                    if (callback != null) {
                        callback.onSuccess(orders);
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "Error getting pending orders", e);
                mainHandler.post(() -> {
                    if (callback != null) {
                        callback.onError(e);
                    }
                });
            }
        });
    }
    
    /**
     * Get orders by specific status
     */
    public void getOrdersByStatus(String status, OrderListCallback callback) {
        if (dbHelper == null) {
            if (callback != null) {
                callback.onError(new Exception("FoodOrderSQLiteHelper not properly initialized with context"));
            }
            return;
        }
        
        executor.execute(() -> {
            try {
                List<FoodOrderModel> orders = dbHelper.getFoodOrdersByStatus(status);
                
                mainHandler.post(() -> {
                    if (callback != null) {
                        callback.onOrdersLoaded(orders);
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "Error getting orders by status", e);
                mainHandler.post(() -> {
                    if (callback != null) {
                        callback.onError(e);
                    }
                });
            }
        });
    }
    
    /**
     * Get all orders
     */
    public void getAllOrders(OnOrdersLoadedListener listener) {
        if (dbHelper == null) {
            if (listener != null) {
                listener.onError(new Exception("FoodOrderSQLiteHelper not properly initialized with context"));
            }
            return;
        }
        
        executor.execute(() -> {
            try {
                List<FoodOrderModel> orders = dbHelper.getAllFoodOrders();
                
                mainHandler.post(() -> {
                    if (listener != null) {
                        listener.onOrdersLoaded(orders);
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "Error getting all orders", e);
                mainHandler.post(() -> {
                    if (listener != null) {
                        listener.onError(e);
                    }
                });
            }
        });
    }
    
    /**
     * Get order by ID
     */
    public void getOrder(String orderId, FirebaseCallback<FoodOrderModel> callback) {
        if (dbHelper == null) {
            if (callback != null) {
                callback.onError(new Exception("FoodOrderSQLiteHelper not properly initialized with context"));
            }
            return;
        }
        
        executor.execute(() -> {
            try {
                FoodOrderModel order = dbHelper.getFoodOrder(orderId);
                
                mainHandler.post(() -> {
                    if (callback != null) {
                        if (order != null) {
                            callback.onSuccess(order);
                        } else {
                            callback.onError(new Exception("Order not found with ID: " + orderId));
                        }
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "Error getting order by ID", e);
                mainHandler.post(() -> {
                    if (callback != null) {
                        callback.onError(e);
                    }
                });
            }
        });
    }
    
    /**
     * Update order status
     */
    public void updateOrderStatus(String orderId, String newStatus, FirebaseCallback<String> callback) {
        if (dbHelper == null) {
            if (callback != null) {
                callback.onError(new Exception("FoodOrderSQLiteHelper not properly initialized with context"));
            }
            return;
        }
        
        executor.execute(() -> {
            try {
                boolean success = dbHelper.updateOrderStatus(orderId, newStatus);
                
                if (success) {
                    mainHandler.post(() -> {
                        if (callback != null) {
                            callback.onSuccess("Order status updated to " + newStatus);
                        }
                        // Notify listeners of the change
                        notifyUpdateListeners();
                    });
                } else {
                    mainHandler.post(() -> {
                        if (callback != null) {
                            callback.onError(new Exception("Failed to update order status"));
                        }
                    });
                }
            } catch (Exception e) {
                Log.e(TAG, "Error updating order status", e);
                mainHandler.post(() -> {
                    if (callback != null) {
                        callback.onError(e);
                    }
                });
            }
        });
    }
    
    /**
     * Update order status with different callback type
     */
    public void updateOrderStatus(String orderId, String newStatus, OnOrderStatusUpdatedListener listener) {
        updateOrderStatus(orderId, newStatus, new FirebaseCallback<String>() {
            @Override
            public void onSuccess(String result) {
                if (listener != null) {
                    listener.onOrderStatusUpdated();
                }
            }
            
            @Override
            public void onError(Exception exception) {
                if (listener != null) {
                    listener.onError(exception.getMessage());
                }
            }
        });
    }
    
    /**
     * Update entire order
     */
    public void updateOrder(FoodOrderModel order, OnOrderOperationListener listener) {
        if (dbHelper == null) {
            if (listener != null) {
                listener.onFailure(new Exception("FoodOrderSQLiteHelper not properly initialized with context"));
            }
            return;
        }
        
        executor.execute(() -> {
            try {
                // Normalize order item quantities
                normalizeOrderItemQuantities(order);
                
                boolean success = dbHelper.updateFoodOrder(order);
                
                if (success) {
                    mainHandler.post(() -> {
                        if (listener != null) {
                            listener.onSuccess(null);
                        }
                        // Notify listeners of the change
                        notifyUpdateListeners();
                    });
                } else {
                    mainHandler.post(() -> {
                        if (listener != null) {
                            listener.onFailure(new Exception("Failed to update order"));
                        }
                    });
                }
            } catch (Exception e) {
                Log.e(TAG, "Error updating order", e);
                mainHandler.post(() -> {
                    if (listener != null) {
                        listener.onFailure(e);
                    }
                });
            }
        });
    }
    
    /**
     * Delete order
     */
    public void deleteOrder(String orderId, OnOrderOperationListener listener) {
        if (dbHelper == null) {
            if (listener != null) {
                listener.onFailure(new Exception("FoodOrderSQLiteHelper not properly initialized with context"));
            }
            return;
        }
        
        executor.execute(() -> {
            try {
                boolean success = dbHelper.deleteFoodOrder(orderId);
                
                if (success) {
                    mainHandler.post(() -> {
                        if (listener != null) {
                            listener.onSuccess(null);
                        }
                        // Notify listeners of the change
                        notifyUpdateListeners();
                    });
                } else {
                    mainHandler.post(() -> {
                        if (listener != null) {
                            listener.onFailure(new Exception("Failed to delete order"));
                        }
                    });
                }
            } catch (Exception e) {
                Log.e(TAG, "Error deleting order", e);
                mainHandler.post(() -> {
                    if (listener != null) {
                        listener.onFailure(e);
                    }
                });
            }
        });
    }
    
    /**
     * Get orders by table number
     */
    public void getOrdersByTableNumber(String tableNumber, OrderListCallback callback) {
        if (dbHelper == null) {
            if (callback != null) {
                callback.onError(new Exception("FoodOrderSQLiteHelper not properly initialized with context"));
            }
            return;
        }
        
        executor.execute(() -> {
            try {
                List<FoodOrderModel> orders = dbHelper.getFoodOrdersByTableNumber(tableNumber);
                
                mainHandler.post(() -> {
                    if (callback != null) {
                        callback.onOrdersLoaded(orders);
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "Error getting orders by table number", e);
                mainHandler.post(() -> {
                    if (callback != null) {
                        callback.onError(e);
                    }
                });
            }
        });
    }
    
    /**
     * Get orders by room number
     */
    public void getOrdersByRoomNumber(String roomNumber, OrderListCallback callback) {
        if (dbHelper == null) {
            if (callback != null) {
                callback.onError(new Exception("FoodOrderSQLiteHelper not properly initialized with context"));
            }
            return;
        }
        
        executor.execute(() -> {
            try {
                List<FoodOrderModel> orders = dbHelper.getFoodOrdersByRoomNumber(roomNumber);
                
                mainHandler.post(() -> {
                    if (callback != null) {
                        callback.onOrdersLoaded(orders);
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "Error getting orders by room number", e);
                mainHandler.post(() -> {
                    if (callback != null) {
                        callback.onError(e);
                    }
                });
            }
        });
    }
    
    /**
     * Set up real-time listener for kitchen orders
     * Note: This method simulates real-time updates by polling the database every few seconds
     */
    public void listenForKitchenOrders(OrdersUpdateListener listener) {
        if (dbHelper == null) {
            Log.e(TAG, "FoodOrderSQLiteHelper not properly initialized with context");
            return;
        }
        
        String listenerId = UUID.randomUUID().toString();
        
        // Add to the map of listeners
        if (!updateListeners.containsKey("kitchen")) {
            updateListeners.put("kitchen", new ArrayList<>());
        }
        updateListeners.get("kitchen").add(listener);
        
        // Start a poller if this is the first listener
        if (updateListeners.get("kitchen").size() == 1) {
            startOrdersPoller();
        }
    }
    
    // Polling thread to simulate Firestore real-time updates
    private Runnable pollRunnable;
    private Handler pollHandler;
    
    private void startOrdersPoller() {
        if (pollHandler == null) {
            pollHandler = new Handler(Looper.getMainLooper());
        }
        
        if (pollRunnable == null) {
            pollRunnable = new Runnable() {
                @Override
                public void run() {
                    notifyUpdateListeners();
                    // Schedule next poll
                    pollHandler.postDelayed(this, 5000); // Poll every 5 seconds
                }
            };
            
            // Start the first poll
            pollHandler.post(pollRunnable);
        }
    }
    
    private void stopOrdersPoller() {
        if (pollHandler != null && pollRunnable != null) {
            pollHandler.removeCallbacks(pollRunnable);
            pollRunnable = null;
        }
    }
    
    private void notifyUpdateListeners() {
        if (dbHelper == null || updateListeners.isEmpty()) {
            return;
        }
        
        // Get all orders that should be notified
        executor.execute(() -> {
            try {
                List<FoodOrderModel> pendingOrders = dbHelper.getPendingOrders();
                
                // Notify kitchen listeners
                if (updateListeners.containsKey("kitchen")) {
                    final List<OrdersUpdateListener> listeners = updateListeners.get("kitchen");
                    if (listeners != null && !listeners.isEmpty()) {
                        mainHandler.post(() -> {
                            for (OrdersUpdateListener listener : listeners) {
                                listener.onOrdersUpdated(pendingOrders);
                            }
                        });
                    }
                }
                
                // Other listener types can be handled here in the future
            } catch (Exception e) {
                Log.e(TAG, "Error notifying update listeners", e);
            }
        });
    }
    
    /**
     * Stop listening for updates
     */
    public void stopListening() {
        updateListeners.clear();
        stopOrdersPoller();
    }
    
    /**
     * Cleanup resources
     */
    public void cleanup() {
        stopListening();
    }
    
    /**
     * Helper method to ensure all item quantities are normalized as Integer objects
     */
    private void normalizeOrderItemQuantities(FoodOrderModel order) {
        if (order.getItems() == null) return;
        
        for (Map<String, Object> item : order.getItems()) {
            // Handle quantity normalization
            Object quantity = item.get("quantity");
            if (quantity != null) {
                int normalizedQuantity;
                
                if (quantity instanceof Integer) {
                    normalizedQuantity = (Integer) quantity;
                } else if (quantity instanceof Long) {
                    normalizedQuantity = ((Long) quantity).intValue();
                } else if (quantity instanceof Double) {
                    normalizedQuantity = ((Double) quantity).intValue();
                } else if (quantity instanceof String) {
                    try {
                        normalizedQuantity = Integer.parseInt((String) quantity);
                    } catch (NumberFormatException e) {
                        normalizedQuantity = 1;
                    }
                } else if (quantity instanceof Number) {
                    normalizedQuantity = ((Number) quantity).intValue();
                } else {
                    normalizedQuantity = 1;
                }
                
                item.put("quantity", normalizedQuantity);
            } else {
                // Default quantity if none provided
                item.put("quantity", 1);
            }
        }
    }
    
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
} 