# Firebase Realtime Database Migration

This document explains how we've migrated from Firebase Firestore to Firebase Realtime Database for room and table status management in the Hotel Management app.

## Why the Migration?

Firebase Firestore access was restricted, so we switched to Firebase Realtime Database which provides similar functionality but with a different API.

## Migration Strategy

We used an adapter pattern approach to minimize changes to the existing codebase:

1. Created new helper classes that use Realtime Database:
   - `RoomsRealtimeDBHelper.java`
   - `TablesRealtimeDBHelper.java`

2. Modified the existing Firestore helpers to delegate their operations to the new Realtime Database helpers:
   - `RoomsFirebaseHelper.java` now delegates to `RoomsRealtimeDBHelper`
   - `TablesFirebaseHelper.java` now delegates to `TablesRealtimeDBHelper`

3. Updated key methods in `RoomBookingFirebaseHelper` to use the new Realtime DB helpers.

## Data Structure

### Realtime Database Structure

```
/rooms
   /room_number_1
      occupied: boolean
      status: "AVAILABLE" | "OCCUPIED"
      lastUpdated: timestamp
      currentBookingId: string
      checkedOutTimestamp: timestamp
   /room_number_2
      ...

/tables
   /table_number_1
      occupied: boolean
      status: "AVAILABLE" | "OCCUPIED"
      lastUpdated: timestamp
      currentOrderId: string
   /table_number_2
      ...
```

## Files Changed

1. New files:
   - `RoomsRealtimeDBHelper.java`
   - `TablesRealtimeDBHelper.java`

2. Modified files:
   - `RoomsFirebaseHelper.java`
   - `TablesFirebaseHelper.java`
   - `RoomBookingFirebaseHelper.java` - Updated methods:
     - `updateRoomStatus()`
     - `updateRoomStatusAsync()`
     - `verifyRoomAvailability()`

## How to Use

No changes are needed in the application code that uses these helpers. The `RoomsFirebaseHelper` and `TablesFirebaseHelper` interfaces remain the same, but now they use Firebase Realtime Database under the hood.

## Additional Setup Required

Make sure your Firebase project has Realtime Database enabled and the appropriate security rules set up. The default database location should be used unless specified otherwise in your Firebase configuration.

## Future Work

If more Firebase Firestore functionality needs to be migrated to Realtime Database, the same pattern can be followed for other helper classes. 