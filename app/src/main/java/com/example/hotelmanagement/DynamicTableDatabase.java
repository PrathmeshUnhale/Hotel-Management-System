package com.example.hotelmanagement;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DynamicTableDatabase extends SQLiteOpenHelper {
    private final int tableNumber;
    private final String DATABASE_NAME;
    private final String TABLE_NAME;
    private static final String COLUMN_SRNO = "Sr_No";
    private static final String COLUMN_ITEM_NAME = "Item_Name";
    private static final String COLUMN_RATE = "Rate";
    private static final String COLUMN_QUANTITY = "Quantity";
    private static final String COLUMN_AMOUNT = "Amount";
    private static final String TABLE_STATUS = "table_status";
    private static final int DATABASE_VERSION = 1;

    public DynamicTableDatabase(Context context, int tableNumber) {
        super(context, "table_" + tableNumber + ".db", null, DATABASE_VERSION);
        this.tableNumber = tableNumber;
        this.DATABASE_NAME = "table_" + tableNumber + ".db";
        this.TABLE_NAME = "table_" + tableNumber;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Create main table for items
        String CREATE_ITEMS_TABLE = "CREATE TABLE " + TABLE_NAME + "("
                + COLUMN_SRNO + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_ITEM_NAME + " TEXT NOT NULL, "
                + COLUMN_RATE + " DECIMAL(10,2) NOT NULL, "
                + COLUMN_QUANTITY + " INTEGER NOT NULL, "
                + COLUMN_AMOUNT + " DECIMAL(10,2) NOT NULL)";

        // Create table status table
        String CREATE_STATUS_TABLE = "CREATE TABLE " + TABLE_STATUS
                + "(id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "is_occupied INTEGER DEFAULT 0, "
                + "last_updated DATETIME DEFAULT CURRENT_TIMESTAMP)";

        db.execSQL(CREATE_ITEMS_TABLE);
        db.execSQL(CREATE_STATUS_TABLE);

        // Initialize table status
        ContentValues values = new ContentValues();
        values.put("is_occupied", 0);
        db.insert(TABLE_STATUS, null, values);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NAME);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_STATUS);
        onCreate(db);
    }

    public void addItem(String item_name, String rate, String quantity, String amt) {
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            ContentValues values = new ContentValues();
            values.put(COLUMN_ITEM_NAME, item_name);
            values.put(COLUMN_RATE, Double.parseDouble(rate));
            values.put(COLUMN_QUANTITY, Integer.parseInt(quantity));
            values.put(COLUMN_AMOUNT, Double.parseDouble(amt));
            db.insert(TABLE_NAME, null, values);

            // Update table status to occupied
            ContentValues statusValues = new ContentValues();
            statusValues.put("is_occupied", 1);
            statusValues.put("last_updated", System.currentTimeMillis());
            db.update(TABLE_STATUS, statusValues, null, null);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            db.close();
        }
    }

    public String getData() {
        SQLiteDatabase db = this.getReadableDatabase();
        StringBuilder data = new StringBuilder();

        try {
            String query = "SELECT * FROM " + TABLE_NAME + " ORDER BY " + COLUMN_SRNO;
            Cursor cursor = db.rawQuery(query, null);

            while (cursor.moveToNext()) {
                int srno = cursor.getInt(0);
                String item = cursor.getString(1);
                double rate = cursor.getDouble(2);
                int quantity = cursor.getInt(3);
                double amount = cursor.getDouble(4);

                data.append(String.format("\n Sr_No: %d, Item Name: %s, Rate: ₹%.2f, Quantity: %d, Amount: ₹%.2f\n",
                        srno, item, rate, quantity, amount));
            }
            cursor.close();
        } catch (Exception e) {
            e.printStackTrace();
            return "Error fetching data";
        } finally {
            db.close();
        }

        return data.toString();
    }

    public String sumAmount() {
        SQLiteDatabase db = this.getReadableDatabase();
        String data = "Total: ₹0.00";

        try {
            String query = "SELECT SUM(Amount) as total FROM " + TABLE_NAME;
            Cursor cursor = db.rawQuery(query, null);

            if (cursor.moveToFirst()) {
                double total = cursor.getDouble(0);
                data = String.format("Total: ₹%.2f", total);
            }
            cursor.close();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            db.close();
        }

        return data;
    }

    public void truncateTable() {
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            // Clear all items
            db.delete(TABLE_NAME, null, null);

            // Reset table status
            ContentValues values = new ContentValues();
            values.put("is_occupied", 0);
            values.put("last_updated", System.currentTimeMillis());
            db.update(TABLE_STATUS, values, null, null);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            db.close();
        }
    }

    public boolean isOccupied() {
        SQLiteDatabase db = this.getReadableDatabase();
        boolean occupied = false;

        try {
            String query = "SELECT is_occupied FROM " + TABLE_STATUS + " LIMIT 1";
            Cursor cursor = db.rawQuery(query, null);

            if (cursor.moveToFirst()) {
                occupied = cursor.getInt(0) == 1;
            }
            cursor.close();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            db.close();
        }

        return occupied;
    }

    public int getItemCount() {
        SQLiteDatabase db = this.getReadableDatabase();
        int count = 0;

        try {
            String query = "SELECT COUNT(*) FROM " + TABLE_NAME;
            Cursor cursor = db.rawQuery(query, null);

            if (cursor.moveToFirst()) {
                count = cursor.getInt(0);
            }
            cursor.close();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            db.close();
        }

        return count;
    }

    public int getTableNumber() {
        return tableNumber;
    }

    public String getTableName() {
        return TABLE_NAME;
    }

    /**
     * Alias for truncateTable() - clears all items and resets table status
     */
    public void clearAll() {
        truncateTable();
    }
}