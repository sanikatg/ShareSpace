package com.example.sharespace.model;

import com.google.firebase.firestore.IgnoreExtraProperties;

@IgnoreExtraProperties
public class Workspace {
    private String workspaceId;
    private String workspaceName;
    private String description;
    private String createdBy;
    private long createdAt;
    private String workspaceType;

    public Workspace() {
        // Required empty constructor for Firestore deserialization
    }

    public Workspace(String workspaceId, String workspaceName, String description, String createdBy, long createdAt, String workspaceType) {
        this.workspaceId = workspaceId;
        this.workspaceName = workspaceName;
        this.description = description;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
        this.workspaceType = workspaceType;
    }

    public String getWorkspaceId() {
        return workspaceId;
    }

    public void setWorkspaceId(String workspaceId) {
        this.workspaceId = workspaceId;
    }

    public String getWorkspaceName() {
        return workspaceName;
    }

    public void setWorkspaceName(String workspaceName) {
        this.workspaceName = workspaceName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public String getWorkspaceType() {
        return workspaceType;
    }

    public void setWorkspaceType(String workspaceType) {
        this.workspaceType = workspaceType;
    }
}
