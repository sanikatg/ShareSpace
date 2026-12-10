package com.example.sharespace;

public class Workspace {
    private final String id;
    private final String name;
    private final int memberCount;
    private final int taskCount;

    public Workspace(String id, String name, int memberCount, int taskCount) {
        this.id = id;
        this.name = name;
        this.memberCount = memberCount;
        this.taskCount = taskCount;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public int getMemberCount() { return memberCount; }
    public int getTaskCount() { return taskCount; }
}