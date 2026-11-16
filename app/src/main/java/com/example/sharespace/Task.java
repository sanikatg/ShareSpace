package com.example.sharespace;

public class Task {
    private final String title;
    private final String deadline;
    private final String priority; // High, Medium, Low
    private final String status;   // To Do, In Progress, Completed

    public Task(String title, String deadline, String priority, String status) {
        this.title = title;
        this.deadline = deadline;
        this.priority = priority;
        this.status = status;
    }

    public String getTitle() { return title; }
    public String getDeadline() { return deadline; }
    public String getPriority() { return priority; }
    public String getStatus() { return status; }
}