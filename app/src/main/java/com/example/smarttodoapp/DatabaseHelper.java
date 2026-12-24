package com.example.smarttodoapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.security.SecureRandom;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.util.Arrays;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "SmartTodo.db";
    private static final int DB_VERSION = 1;

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        db.execSQL(
                "CREATE TABLE users (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "name TEXT NOT NULL," +
                        "email TEXT UNIQUE NOT NULL," +
                        "password_hash TEXT NOT NULL," +
                        "salt TEXT NOT NULL)"
        );

        db.execSQL(
                "CREATE TABLE tasks (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "user_id INTEGER NOT NULL," +
                        "title TEXT NOT NULL," +
                        "notes TEXT," +
                        "completed INTEGER DEFAULT 0," +
                        "FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE)"
        );

        db.execSQL("PRAGMA foreign_keys=ON");
    }

    @Override
    public void onUpgrade(
            SQLiteDatabase db,
            int oldVersion,
            int newVersion) {

        db.execSQL("DROP TABLE IF EXISTS tasks");
        db.execSQL("DROP TABLE IF EXISTS users");
        onCreate(db);
    }

    // Password hashing using PBKDF2

    private byte[] hashPassword(String password, byte[] salt)
            throws Exception {

        PBEKeySpec spec = new PBEKeySpec(
                password.toCharArray(),
                salt,
                120000,
                256
        );

        try {
            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance(
                            "PBKDF2WithHmacSHA1"
                    );

            return factory.generateSecret(spec).getEncoded();

        } finally {
            spec.clearPassword();
        }
    }

    private String toHex(byte[] bytes) {

        StringBuilder result = new StringBuilder();

        for (byte b : bytes) {
            result.append(String.format("%02x", b & 0xff));
        }

        return result.toString();
    }

    private byte[] fromHex(String hex) {

        byte[] result = new byte[hex.length() / 2];

        for (int i = 0; i < result.length; i++) {
            result[i] = (byte) Integer.parseInt(
                    hex.substring(i * 2, i * 2 + 2),
                    16
            );
        }

        return result;
    }

    // Register user

    public boolean registerUser(
            String name,
            String email,
            String password) {

        SQLiteDatabase db = getWritableDatabase();

        try {

            byte[] salt = new byte[16];

            new SecureRandom().nextBytes(salt);

            byte[] hash = hashPassword(password, salt);

            ContentValues values = new ContentValues();

            values.put("name", name);
            values.put("email", email.toLowerCase());
            values.put("password_hash", toHex(hash));
            values.put("salt", toHex(salt));

            long result = db.insert(
                    "users",
                    null,
                    values
            );

            return result != -1;

        } catch (Exception e) {

            return false;
        }
    }

    // Login verification

    public int loginUser(String email, String password) {

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, password_hash, salt FROM users WHERE email=?",
                new String[]{email.toLowerCase()}
        );

        try {

            if (cursor.moveToFirst()) {

                int userId = cursor.getInt(0);

                String storedHash = cursor.getString(1);

                String storedSalt = cursor.getString(2);

                byte[] calculatedHash = hashPassword(
                        password,
                        fromHex(storedSalt)
                );

                if (java.security.MessageDigest.isEqual(
                        calculatedHash,
                        fromHex(storedHash))) {

                    return userId;
                }
            }

        } catch (Exception e) {

            return -1;

        } finally {

            cursor.close();
        }

        return -1;
    }

    public String getUserName(int userId) {

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT name FROM users WHERE id=?",
                new String[]{String.valueOf(userId)}
        );

        try {
            if (cursor.moveToFirst()) {
                return cursor.getString(0);
            }
            return "User";
        } finally {
            cursor.close();
        }
    }

    // Add task

    public boolean addTask(
            int userId,
            String title,
            String notes) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("user_id", userId);
        values.put("title", title);
        values.put("notes", notes);
        values.put("completed", 0);

        return db.insert("tasks", null, values) != -1;
    }

    // Get user-specific tasks

    public Cursor getTasks(int userId) {

        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
                "SELECT id, title, notes, completed " +
                        "FROM tasks WHERE user_id=? ORDER BY id DESC",
                new String[]{String.valueOf(userId)}
        );
    }

    // Update completion status

    public boolean updateTaskStatus(int taskId, int userId,
                                    boolean completed) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("completed", completed ? 1 : 0);

        return db.update(
                "tasks",
                values,
                "id=? AND user_id=?",
                new String[]{
                        String.valueOf(taskId),
                        String.valueOf(userId)
                }
        ) > 0;
    }

    // Delete task

    public boolean deleteTask(int taskId, int userId) {

        SQLiteDatabase db = getWritableDatabase();

        return db.delete(
                "tasks",
                "id=? AND user_id=?",
                new String[]{
                        String.valueOf(taskId),
                        String.valueOf(userId)
                }
        ) > 0;
    }
}
