# Hotel Management Application

## Overview

This is a comprehensive hotel management application designed to manage rooms, tables, food orders, and staff. The application has been updated to use SQLite for food order functionality instead of Firebase Firestore.

## SQLite Migration

### Why SQLite?

This update replaces Firebase Firestore with SQLite for food order management to:
1. Eliminate dependency on external Firestore services
2. Allow the application to function fully offline
3. Simplify the deployment process
4. Reduce operational costs

### Key Components

The SQLite implementation consists of two main classes:

1. **FoodOrderDBHelper**: Manages the SQLite database operations including:
   - Creating the database and tables
   - Basic CRUD operations for food orders
   - Specialized query methods
   
2. **FoodOrderSQLiteHelper**: Provides the same interface as the previous FoodOrderFirebaseHelper, but using SQLite for storage.

### How It Works

The implementation maintains the same interface as the Firestore version to minimize changes required in the rest of the application:

```java
// Using the SQLite implementation
FoodOrderSQLiteHelper helper = new FoodOrderSQLiteHelper(context);

// Creating an order
helper.createOrder(order, new FoodOrderSQLiteHelper.FirebaseCallback<String>() {
    @Override
    public void onSuccess(String orderId) {
        // Handle success
    }
    
    @Override
    public void onError(Exception e) {
        // Handle error
    }
});
```

### Real-time Updates

Since SQLite doesn't have built-in real-time update capabilities like Firestore, the implementation simulates this using a polling mechanism:

```java
// Register a real-time update listener
helper.listenForKitchenOrders(new FoodOrderSQLiteHelper.OrdersUpdateListener() {
    @Override
    public void onOrdersUpdated(List<FoodOrderModel> orders) {
        // Update UI with the latest orders (called every 5 seconds)
    }
});

// Don't forget to stop listening when no longer needed
@Override
protected void onDestroy() {
    super.onDestroy();
    helper.stopListening();
}
```

## Migration Guide

A comprehensive migration guide is available in the `docs/SQLite_Migration_Guide.md` file. This guide includes:

- Step-by-step instructions for migrating from Firestore to SQLite
- Code examples showing before and after migration
- Testing procedures
- Troubleshooting tips
- A rollback plan

## Features

- Food order management with SQLite database
- Real-time UI updates via polling mechanism
- Order status tracking with timestamps
- Order filtering by status, table, or room
- Comprehensive error handling
- Transaction support

## Getting Started

1. Clone the repository
2. Open the project in Android Studio
3. Build and run the application

## Requirements

- Android 5.0 (API level 21) or higher
- Android Studio 4.0 or higher

## License

This project is licensed under the MIT License - see the LICENSE.md file for details. 