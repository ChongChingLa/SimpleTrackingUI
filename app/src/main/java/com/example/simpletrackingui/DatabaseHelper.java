package com.example.simpletrackingui;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "paymentDB";
    private static final int DB_VERSION = 6; 

    public DatabaseHelper(Context context){
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, email TEXT UNIQUE, phone TEXT, address TEXT, password TEXT, image BLOB)");
        db.execSQL("CREATE TABLE payments(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, amount REAL, paid_amount REAL DEFAULT 0, type TEXT, duedate TEXT, status TEXT, user_id INTEGER, firebase_key TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion){
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE payments ADD COLUMN user_id INTEGER DEFAULT 0");
        }
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE users ADD COLUMN image BLOB");
        }
        if (oldVersion < 5) {
            db.execSQL("ALTER TABLE payments ADD COLUMN paid_amount REAL DEFAULT 0");
        }
        if (oldVersion < 6) {
            db.execSQL("ALTER TABLE payments ADD COLUMN firebase_key TEXT");
        }
    }

    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
            return password;
        }
    }

    public boolean addUser(String name, String email, String phone, String address, String password){
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        cv.put("email", email);
        cv.put("phone", phone);
        cv.put("address", address);
        cv.put("password", hashPassword(password));
        long result = db.insert("users", null, cv);
        return result != -1;
    }

    public int getUserIdByEmail(String email){
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id FROM users WHERE email=?", new String[]{email});
        int id = -1;
        if (cursor.moveToFirst()) {
            id = cursor.getInt(0);
        }
        cursor.close();
        return id;
    }

    public Cursor getAllUsers() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM users", null);
    }

    public boolean deleteUser(int userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        // Delete all payments associated with this user first
        db.delete("payments", "user_id=?", new String[]{String.valueOf(userId)});
        // Delete the user record
        int result = db.delete("users", "id=?", new String[]{String.valueOf(userId)});
        return result > 0;
    }

    public boolean deleteUserByEmail(String email) {
        SQLiteDatabase db = this.getWritableDatabase();
        int userId = getUserIdByEmail(email);
        if (userId != -1) {
            return deleteUser(userId);
        }
        return false;
    }

    // ... (Keep other methods as they were)
    public boolean updateUserImage(int userId, byte[] image) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("image", image);
        int result = db.update("users", cv, "id=?", new String[]{String.valueOf(userId)});
        return result > 0;
    }

    public int getUserId(String email, String password){
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id FROM users WHERE email=? AND password=?", new String[]{email, hashPassword(password)});
        int id = -1;
        if (cursor.moveToFirst()) {
            id = cursor.getInt(0);
        }
        cursor.close();
        return id;
    }

    public String getUserEmailById(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT email FROM users WHERE id=?", new String[]{String.valueOf(userId)});
        String email = null;
        if (cursor.moveToFirst()) {
            email = cursor.getString(0);
        }
        cursor.close();
        return email;
    }

    public boolean checkUserEmailAndPhone(String email, String phone) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id FROM users WHERE email=? AND phone=?", new String[]{email, phone});
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }

    public boolean updatePassword(String email, String newPassword) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("password", hashPassword(newPassword));
        int result = db.update("users", cv, "email=?", new String[]{email});
        return result > 0;
    }

    public Cursor getUserDetails(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM users WHERE id=?", new String[]{String.valueOf(userId)});
    }

    public boolean addPaymentWithFullDetails(String name, double amount, double paidAmount, String type, String duedate, String status, int userId, String firebaseKey){
        SQLiteDatabase db = this.getWritableDatabase();
        if (firebaseKey != null) {
            Cursor cursor = db.rawQuery("SELECT id FROM payments WHERE firebase_key=?", new String[]{firebaseKey});
            if (cursor.getCount() > 0) {
                ContentValues cv = new ContentValues();
                cv.put("name", name);
                cv.put("amount", amount);
                cv.put("paid_amount", paidAmount);
                cv.put("type", type);
                cv.put("duedate", duedate);
                cv.put("status", status);
                db.update("payments", cv, "firebase_key=?", new String[]{firebaseKey});
                cursor.close();
                return true;
            }
            cursor.close();
        }
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        cv.put("amount", amount);
        cv.put("paid_amount", paidAmount);
        cv.put("type", type);
        cv.put("duedate", duedate);
        cv.put("status", status);
        cv.put("user_id", userId);
        cv.put("firebase_key", firebaseKey);
        long result = db.insert("payments", null, cv);
        return result != -1;
    }

    public boolean updatePaymentStatus(int id, String newStatus) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("status", newStatus);
        int result = db.update("payments", cv, "id=?", new String[]{String.valueOf(id)});
        return result > 0;
    }

    public boolean deductCreditAmount(int id, double payingNow) {
        SQLiteDatabase db = this.getWritableDatabase();
        Cursor cursor = db.rawQuery("SELECT amount, paid_amount FROM payments WHERE id=?", new String[]{String.valueOf(id)});
        if (cursor.moveToFirst()) {
            double currentBalance = cursor.getDouble(0);
            double totalPaidSoFar = cursor.getDouble(1);
            double newBalance = currentBalance - payingNow;
            double newTotalPaid = totalPaidSoFar + payingNow;
            ContentValues cv = new ContentValues();
            cv.put("paid_amount", newTotalPaid);
            if (newBalance <= 0) {
                cv.put("amount", 0);
                cv.put("status", "Paid");
            } else {
                cv.put("amount", newBalance);
            }
            int result = db.update("payments", cv, "id=?", new String[]{String.valueOf(id)});
            cursor.close();
            return result > 0;
        }
        cursor.close();
        return false;
    }

    public boolean addCreditAmount(int id, double additionalAmount) {
        SQLiteDatabase db = this.getWritableDatabase();
        Cursor cursor = db.rawQuery("SELECT amount, status FROM payments WHERE id=?", new String[]{String.valueOf(id)});
        if (cursor.moveToFirst()) {
            double currentAmount = cursor.getDouble(0);
            String currentStatus = cursor.getString(1);
            double newAmount = currentAmount + additionalAmount;
            ContentValues cv = new ContentValues();
            cv.put("amount", newAmount);
            if (newAmount > 0 && "Paid".equalsIgnoreCase(currentStatus)) {
                cv.put("status", "Pending");
            }
            int result = db.update("payments", cv, "id=?", new String[]{String.valueOf(id)});
            cursor.close();
            return result > 0;
        }
        cursor.close();
        return false;
    }

    public boolean deletePayment(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int result = db.delete("payments", "id=?", new String[]{String.valueOf(id)});
        return result > 0;
    }

    public Cursor getAllPayments(int userId){
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM payments WHERE user_id=?", new String[]{String.valueOf(userId)});
    }
}
