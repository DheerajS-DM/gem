package com.gem.assistant.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class AppDbHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "assistant.db";
    private static final int DB_VERSION = 1;

    private static final String TABLE_EVENTS = "events";
    private static final String TABLE_CHAT = "chat_messages";

    public AppDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_EVENTS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "title TEXT NOT NULL, "
                + "date TEXT NOT NULL, "
                + "start_time TEXT, "
                + "end_time TEXT, "
                + "notes TEXT, "
                + "updated_at INTEGER NOT NULL DEFAULT 0, "
                + "deleted INTEGER NOT NULL DEFAULT 0)");

        db.execSQL("CREATE TABLE " + TABLE_CHAT + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "role TEXT NOT NULL, "
                + "content TEXT NOT NULL, "
                + "timestamp INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_EVENTS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CHAT);
        onCreate(db);
    }

    public long insertEvent(CalendarEvent event) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("title", event.title);
        cv.put("date", event.date);
        cv.put("start_time", event.startTime == null ? "" : event.startTime);
        cv.put("end_time", event.endTime == null ? "" : event.endTime);
        cv.put("notes", event.notes == null ? "" : event.notes);
        cv.put("updated_at", event.updatedAt > 0 ? event.updatedAt : System.currentTimeMillis());
        cv.put("deleted", event.deleted ? 1 : 0);
        return db.insert(TABLE_EVENTS, null, cv);
    }

    public List<CalendarEvent> getEventsByDate(String dateIso) {
        List<CalendarEvent> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT id, title, date, start_time, end_time, notes, updated_at, deleted FROM " + TABLE_EVENTS
                        + " WHERE date = ? AND deleted = 0 ORDER BY start_time ASC",
                new String[]{dateIso})) {
            while (c.moveToNext()) {
                list.add(new CalendarEvent(
                        c.getLong(0), c.getString(1), c.getString(2),
                        c.getString(3), c.getString(4), c.getString(5),
                        c.getLong(6), c.getInt(7) == 1
                ));
            }
        }
        return list;
    }

    public int updateEventByTitleAndDate(CalendarEvent event) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("start_time", event.startTime == null ? "" : event.startTime);
        cv.put("end_time", event.endTime == null ? "" : event.endTime);
        cv.put("notes", event.notes == null ? "" : event.notes);
        cv.put("updated_at", System.currentTimeMillis());
        return db.update(TABLE_EVENTS, cv, "LOWER(title) = LOWER(?) AND date = ? AND deleted = 0",
                new String[]{event.title, event.date});
    }

    public void deleteEvent(long id) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("deleted", 1);
        cv.put("updated_at", System.currentTimeMillis());
        db.update(TABLE_EVENTS, cv, "id = ?", new String[]{String.valueOf(id)});
    }

    public void deleteEventByTitleAndDate(String title, String dateIso) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("deleted", 1);
        cv.put("updated_at", System.currentTimeMillis());
        db.update(TABLE_EVENTS, cv, "LOWER(title) = LOWER(?) AND date = ?",
                new String[]{title, dateIso});
    }

    public long insertChatMessage(ChatMessage msg) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("role", msg.role);
        cv.put("content", msg.content);
        cv.put("timestamp", msg.timestamp);
        return db.insert(TABLE_CHAT, null, cv);
    }

    public List<ChatMessage> getRecentMessages(int limit) {
        List<ChatMessage> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT id, role, content, timestamp FROM (SELECT * FROM " + TABLE_CHAT
                        + " ORDER BY timestamp DESC LIMIT ?) ORDER BY timestamp ASC",
                new String[]{String.valueOf(limit)})) {
            while (c.moveToNext()) {
                list.add(new ChatMessage(c.getLong(0), c.getString(1), c.getString(2), c.getLong(3)));
            }
        }
        return list;
    }

    public void clearChatHistory() {
        getWritableDatabase().delete(TABLE_CHAT, null, null);
    }

    public void clearAllData() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_EVENTS, null, null);
        db.delete(TABLE_CHAT, null, null);
    }
}
