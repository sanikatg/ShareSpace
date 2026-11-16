package com.example.sharespace;

import com.example.sharespace.model.Membership;
import com.example.sharespace.model.NotificationItem;
import com.example.sharespace.model.Task;
import com.example.sharespace.model.User;
import com.example.sharespace.model.Workspace;

import org.junit.Test;
import static org.junit.Assert.*;

public class DataAndAuthTest {

    @Test
    public void testUserModel() {
        long now = System.currentTimeMillis();
        User user = new User();
        user.setUserId("u1");
        user.setName("Alice");
        user.setEmail("alice@example.com");
        user.setProfileImage("https://example.com/avatar.png");
        user.setCreatedAt(now);

        assertEquals("u1", user.getUserId());
        assertEquals("Alice", user.getName());
        assertEquals("alice@example.com", user.getEmail());
        assertEquals("https://example.com/avatar.png", user.getProfileImage());
        assertEquals(now, user.getCreatedAt());

        User paramUser = new User("u2", "Bob", "bob@example.com", "", now);
        assertEquals("u2", paramUser.getUserId());
        assertEquals("Bob", paramUser.getName());
    }

    @Test
    public void testWorkspaceModel() {
        long now = System.currentTimeMillis();
        Workspace ws = new Workspace();
        ws.setWorkspaceId("w1");
        ws.setWorkspaceName("Team A");
        ws.setDescription("Team A Collaboration Space");
        ws.setCreatedBy("u1");
        ws.setCreatedAt(now);
        ws.setWorkspaceType("Engineering");

        assertEquals("w1", ws.getWorkspaceId());
        assertEquals("Team A", ws.getWorkspaceName());
        assertEquals("Team A Collaboration Space", ws.getDescription());
        assertEquals("u1", ws.getCreatedBy());
        assertEquals(now, ws.getCreatedAt());
        assertEquals("Engineering", ws.getWorkspaceType());
    }

    @Test
    public void testMembershipModel() {
        long now = System.currentTimeMillis();
        Membership m = new Membership("m1", "w1", "u1", Membership.ROLE_ADMIN, now);

        assertEquals("m1", m.getMembershipId());
        assertEquals("w1", m.getWorkspaceId());
        assertEquals("u1", m.getUserId());
        assertEquals(Membership.ROLE_ADMIN, m.getRole());
        assertEquals(now, m.getJoinedAt());
    }

    @Test
    public void testTaskModel() {
        long now = System.currentTimeMillis();
        Task task = new Task("t1", "w1", "Fix Login Bug", "Fix auth token refresh crash",
                "u2", "u1", now, now + 86400000L, Task.PRIORITY_HIGH, Task.STATUS_PENDING, now, 0);

        assertEquals("t1", task.getTaskId());
        assertEquals("w1", task.getWorkspaceId());
        assertEquals("Fix Login Bug", task.getTitle());
        assertEquals("Fix auth token refresh crash", task.getDescription());
        assertEquals("u2", task.getAssignedTo());
        assertEquals("u1", task.getCreatedBy());
        assertEquals(now, task.getStartDate());
        assertEquals(now + 86400000L, task.getDeadline());
        assertEquals(Task.PRIORITY_HIGH, task.getPriority());
        assertEquals(Task.STATUS_PENDING, task.getStatus());
        assertEquals(now, task.getCreatedAt());
        assertEquals(0, task.getCompletedAt());
    }

    @Test
    public void testNotificationItemModel() {
        long now = System.currentTimeMillis();
        NotificationItem item = new NotificationItem("n1", "u1", "w1", "t1", "Task assigned to you", false, now);

        assertEquals("n1", item.getNotificationId());
        assertEquals("u1", item.getUserId());
        assertEquals("w1", item.getWorkspaceId());
        assertEquals("t1", item.getTaskId());
        assertEquals("Task assigned to you", item.getMessage());
        assertFalse(item.isRead());
        assertEquals(now, item.getCreatedAt());

        item.setRead(true);
        assertTrue(item.isRead());
    }
}
