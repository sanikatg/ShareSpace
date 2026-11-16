package com.example.sharespace;

public class Workspace {
    private final String name;
    private final int memberCount;
    private final int taskCount;

    public Workspace(String name, int memberCount, int taskCount) {
        this.name = name;
        this.memberCount = memberCount;
        this.taskCount = taskCount;
    }

    public String getName() { return name; }
    public int getMemberCount() { return memberCount; }
    public int getTaskCount() { return taskCount; }
}