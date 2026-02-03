# SQLite Migration Guide

## Overview

This guide provides instructions for migrating the Hotel Management application from Firebase Firestore to SQLite database. This migration is necessary to ensure the application can function without requiring Firestore access.

## Background

The existing application uses Firestore for storing various data including food items, food orders, room bookings, and user information. This migration will focus on converting the food order functionality to use SQLite instead of Firestore, while maintaining the same application behavior and interfaces.

## New Components

The migration introduces the following new components:

1. `FoodOrderDBHelper.java` - SQLite database helper for food orders
2. `FoodOrderSQLiteHelper.java` - Replacement for FoodOrderFirebaseHelper with same interface

## Migration Steps

### 1. Set Up SQLite Database Tables

The `FoodOrderDBHelper` class handles creating and managing the SQLite database tables. This class is already implemented and includes:

- Table creation for food orders
- CRUD operations for food order data
- Methods for querying orders by status, table number, or room number

### 2. Replace FoodOrderFirebaseHelper with FoodOrderSQLiteHelper

The `FoodOrderSQLiteHelper` is a drop-in replacement for `FoodOrderFirebaseHelper`, with the same interface but using SQLite for storage instead of Firestore.

#### Example:

**Before:**
```java
import com.example.hotelmanagement.firebase.FoodOrderFirebaseHelper;

// Initialize helper
private FoodOrderFirebaseHelper foodOrderHelper;
foodOrderHelper = new FoodOrderFirebaseHelper(this);

// Use helper
foodOrderHelper.createOrder(order, new FoodOrderFirebaseHelper.FirebaseCallback<String>() {
    @Override
    public void onSuccess(String result) {
        // Handle success
    }
    
    @Override
    public void onError(Exception exception) {
        // Handle error
    }
});
```

**After:**
```java
import com.example.hotelmanagement.database.FoodOrderSQLiteHelper;

// Initialize helper
private FoodOrderSQLiteHelper foodOrderHelper;
foodOrderHelper = new FoodOrderSQLiteHelper(this);

// Use helper
foodOrderHelper.createOrder(order, new FoodOrderSQLiteHelper.FirebaseCallback<String>() {
    @Override
    public void onSuccess(String result) {
        // Handle success
    }
    
    @Override
    public void onError(Exception exception) {
        // Handle error
    }
});
```

### 3. Update Files That Use FoodOrderFirebaseHelper

The following files need to be updated to use FoodOrderSQLiteHelper:

1. `ProcessFoodOrderActivity.java`
2. `KitchenFragment.java`
3. `KitchenStaffFragment.java`
4. `OrderSummaryFragment.java`
5. `HospitalityStaffFragment.java`
6. `FoodOrdersFragment.java`
7. `StaffNotificationsActivity.java`
8. `ProcessFoodPaymentActivity.java`
9. `KitchenActivity.java`
10. `FoodManagementActivity.java`
11. `DynamicTable.java`
12. `DashboardActivity.java`
13. `ModifyOrderDialog.java`

For each file:
1. Change the import statement from `FoodOrderFirebaseHelper` to `FoodOrderSQLiteHelper`
2. Update the type declarations from `FoodOrderFirebaseHelper` to `FoodOrderSQLiteHelper`
3. Update the constructor calls from `new FoodOrderFirebaseHelper()` to `new FoodOrderSQLiteHelper()`
4. Ensure callback interfaces use the `FoodOrderSQLiteHelper` version (they have the same signatures)

### 4. Update Real-time Listeners

Firestore provides real-time updates through listeners. In the SQLite implementation, we simulate this behavior using a polling mechanism. Update any code that expects real-time updates to use the polling approach:

**Example:**
```java
// Before (using Firestore listener)
firebaseHelper.listenForKitchenOrders(new FoodOrderFirebaseHelper.OrdersUpdateListener() {
    @Override
    public void onOrdersUpdated(List<FoodOrderModel> orders) {
        // Handle updates
    }
});

// After (using SQLite polling)
sqliteHelper.listenForKitchenOrders(new FoodOrderSQLiteHelper.OrdersUpdateListener() {
    @Override
    public void onOrdersUpdated(List<FoodOrderModel> orders) {
        // Handle updates (called every 5 seconds)
    }
});
```

### 5. Clean Up Firestore Dependencies

Once the migration is complete and tested, you can remove the Firestore-specific dependencies from the app to reduce its size. However, keep in mind that other parts of the app still use Firebase features.

## Testing the Migration

### Test Cases

1. **Creating Food Orders**
   - Create a new food order
   - Verify it appears in the list of orders
   - Check that all order details are saved correctly

2. **Updating Order Status**
   - Change an order's status
   - Verify the status update is reflected in the UI
   - Check that timestamps are updated correctly

3. **Querying Orders**
   - Get all orders
   - Filter orders by status
   - Get orders for a specific table or room

4. **Real-time Updates**
   - Create an order in one part of the app
   - Verify it appears in other parts without requiring a manual refresh

### Troubleshooting

- If orders don't appear after creation, check the SQLite database implementation
- If updates don't propagate, check the polling mechanism in `FoodOrderSQLiteHelper`
- If the app crashes, look for type mismatches in callback interfaces

## Migration Checklist

- [ ] Import new SQLite helper classes
- [ ] Replace all instances of `FoodOrderFirebaseHelper` with `FoodOrderSQLiteHelper`
- [ ] Update imports in all affected files
- [ ] Test order creation
- [ ] Test order updates
- [ ] Test order queries
- [ ] Test real-time updates
- [ ] Verify transactions with other parts of the app

## Rollback Plan

If issues are encountered with the SQLite implementation:

1. Revert the changes in affected files to use `FoodOrderFirebaseHelper`
2. Remove the SQLite helper classes
3. Test to ensure Firestore functionality works again

## Future Considerations

- Consider migrating other Firebase components to SQLite (Tables, Rooms, Users)
- Add data synchronization if the app needs to work both offline and online
- Implement proper data migration for existing Firestore data 