package com.example.sharespace;

public class AppNotification {
    private final String message;
    private final String time;
    private final String type; // assigned, deadline, completed, overdue

    public AppNotification(String message, String time, String type) {
        this.message = message;
        this.time = time;
        this.type = type;
    }

    public String getMessage() { return message; }
    public String getTime() { return time; }
    public String getType() { return type; }
}