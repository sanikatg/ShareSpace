package com.example.sharespace;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class Task {
    private final String id, workspaceId, title, description;
    private final String assignedTo, assignedToName, createdBy;
    private final String priority; // High, Medium, Low
    private final String status;   // To Do, In Progress, Completed
    private final long deadlineMillis;

    public Task(String id, String workspaceId, String title, String description,
                String assignedTo, String assignedToName, String createdBy,
                String priority, String status, long deadlineMillis) {
        this.id = id;
        this.workspaceId = workspaceId;
        this.title = title;
        this.description = description;
        this.assignedTo = assignedTo;
        this.assignedToName = assignedToName;
        this.createdBy = createdBy;
        this.priority = priority;
        this.status = status;
        this.deadlineMillis = deadlineMillis;
    }

    public String getId() { return id; }
    public String getWorkspaceId() { return workspaceId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getAssignedTo() { return assignedTo; }
    public String getAssignedToName() { return assignedToName; }
    public String getCreatedBy() { return createdBy; }
    public String getPriority() { return priority; }
    public String getStatus() { return status; }
    public long getDeadlineMillis() { return deadlineMillis; }

    public boolean isCompleted() { return "Completed".equals(status); }

    public boolean isOverdue() {
        return !isCompleted() && deadlineMillis > 0 && deadlineMillis < System.currentTimeMillis();
    }

    // Friendly deadline text: Today, Tomorrow, Overdue, or a date
    public String getDeadline() {
        if (deadlineMillis == 0) return "No deadline";
        String date = new SimpleDateFormat("d MMM yyyy", Locale.getDefault())
                .format(new Date(deadlineMillis));
        if (isOverdue()) return "Overdue · " + date;
        long days = Math.round((startOfDay(deadlineMillis) - startOfDay(System.currentTimeMillis()))
                / 86400000.0);
        if (days == 0) return "Today";
        if (days == 1) return "Tomorrow";
        return date;
    }

    private static long startOfDay(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }
}