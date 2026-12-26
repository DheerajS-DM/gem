package com.gem.assistant.db;

public class CalendarEvent {
    public long id;
    public String title;
    public String date;       // YYYY-MM-DD
    public String startTime;  // HH:MM
    public String endTime;    // HH:MM
    public String notes;
    public long updatedAt;    // Epoch ms for Last-Write-Wins sync
    public boolean deleted;

    public CalendarEvent(long id, String title, String date, String startTime, String endTime, String notes, long updatedAt, boolean deleted) {
        this.id = id;
        this.title = title;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.notes = notes;
        this.updatedAt = updatedAt;
        this.deleted = deleted;
    }

    public CalendarEvent(String title, String date, String startTime, String endTime, String notes) {
        this(0, title, date, startTime, endTime, notes, System.currentTimeMillis(), false);
    }
}
