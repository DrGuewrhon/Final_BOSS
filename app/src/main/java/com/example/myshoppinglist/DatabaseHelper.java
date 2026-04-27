package com.example.myshoppinglist;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

// DatabaseHelper נשמר רק לתאימות — הנתונים עברו ל-Firestore
// המחלקה הזו לא בשימוש פעיל יותר
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "myshoppinglist.db";
    private static final int DATABASE_VERSION = 2;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // לא בשימוש — נתונים ב-Firestore
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // לא בשימוש
    }
}