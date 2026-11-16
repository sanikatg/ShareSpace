package com.example.sharespace.model;

public class MemberWorkload {
    private String userId;
    private String name;
    private String email;
    private String role;
    private int taskCount;
    private int completedCount;
    private int pendingCount;
    private int overdueCount;

    public MemberWorkload(String userId, String name, String email, String role, int taskCount, int completedCount, int pendingCount, int overdueCount) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.role = role;
        this.taskCount = taskCount;
        this.completedCount = completedCount;
        this.pendingCount = pendingCount;
        this.overdueCount = overdueCount;
    }

    public String getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getRole() {
        return role;
    }

    public int getTaskCount() {
        return taskCount;
    }

    public int getCompletedCount() {
        return completedCount;
    }

    public int getPendingCount() {
        return pendingCount;
    }

    public int getOverdueCount() {
        return overdueCount;
    }
}
