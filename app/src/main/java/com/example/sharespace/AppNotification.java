package com.example.sharespace;

public class AppNotification {
    private final String id;
    private final String message;
    private final String time;
    private final String type; // assigned, deadline, completed, overdue
    private boolean read;

    public AppNotification(String id, String message, String time, String type, boolean read) {
        this.id = id;
        this.message = message;
        this.time = time;
        this.type = type;
        this.read = read;
    }

    public String getId() { return id; }
    public String getMessage() { return message; }
    public String getTime() { return time; }
    public String getType() { return type; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
}
