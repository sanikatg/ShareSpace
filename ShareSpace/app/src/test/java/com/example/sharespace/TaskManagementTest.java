package com.example.sharespace;

import com.example.sharespace.model.Task;
import com.example.sharespace.util.DateTimeUtils;
import com.example.sharespace.util.UserUtils;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.*;

public class TaskManagementTest {

    @Test
    public void testTaskCreationAndDefaults() {
        long now = System.currentTimeMillis();
        long deadline = now + 86400000L * 3;

        Task task = new Task("t100", "ws_engineering", "Write Unit Tests",
                "Add comprehensive test coverage for Task management logic.",
                "usr_alice", "usr_demo", now, deadline,
                Task.PRIORITY_HIGH, Task.STATUS_PENDING, now, 0);

        assertEquals("t100", task.getTaskId());
        assertEquals("ws_engineering", task.getWorkspaceId());
        assertEquals("Write Unit Tests", task.getTitle());
        assertEquals("Add comprehensive test coverage for Task management logic.", task.getDescription());
        assertEquals("usr_alice", task.getAssignedTo());
        assertEquals("usr_demo", task.getCreatedBy());
        assertEquals(now, task.getStartDate());
        assertEquals(deadline, task.getDeadline());
        assertEquals(Task.PRIORITY_HIGH, task.getPriority());
        assertEquals(Task.STATUS_PENDING, task.getStatus());
        assertEquals(0, task.getCompletedAt());
    }

    @Test
    public void testTaskStatusUpdateAndCompletedAtTimestamp() {
        long now = System.currentTimeMillis();
        Task task = new Task("t101", "ws_default", "Design Database", "Create Firestore schema",
                "usr_demo", "usr_demo", now, now + 86400000L, Task.PRIORITY_MEDIUM, Task.STATUS_PENDING, now, 0);

        assertEquals(Task.STATUS_PENDING, task.getStatus());
        assertEquals(0, task.getCompletedAt());

        // Update status to IN_PROGRESS
        task.setStatus(Task.STATUS_IN_PROGRESS);
        assertEquals(Task.STATUS_IN_PROGRESS, task.getStatus());
        assertEquals(0, task.getCompletedAt());

        // Update status to COMPLETED
        long completionTime = System.currentTimeMillis();
        task.setStatus(Task.STATUS_COMPLETED);
        task.setCompletedAt(completionTime);

        assertEquals(Task.STATUS_COMPLETED, task.getStatus());
        assertEquals(completionTime, task.getCompletedAt());
        assertTrue(task.getCompletedAt() > 0);
    }

    @Test
    public void testTaskFilteringByStatus() {
        long now = System.currentTimeMillis();

        List<Task> tasks = new ArrayList<>();
        tasks.add(new Task("t1", "ws1", "Task 1", "Desc 1", "u1", "u1", now, now + 1000, Task.PRIORITY_LOW, Task.STATUS_PENDING, now, 0));
        tasks.add(new Task("t2", "ws1", "Task 2", "Desc 2", "u1", "u1", now, now + 1000, Task.PRIORITY_MEDIUM, Task.STATUS_IN_PROGRESS, now, 0));
        tasks.add(new Task("t3", "ws1", "Task 3", "Desc 3", "u1", "u1", now, now + 1000, Task.PRIORITY_HIGH, Task.STATUS_COMPLETED, now, now));
        tasks.add(new Task("t4", "ws1", "Task 4", "Desc 4", "u1", "u1", now, now + 1000, Task.PRIORITY_HIGH, Task.STATUS_PENDING, now, 0));

        List<Task> pendingTasks = new ArrayList<>();
        List<Task> inProgressTasks = new ArrayList<>();
        List<Task> completedTasks = new ArrayList<>();

        for (Task t : tasks) {
            if (Task.STATUS_PENDING.equals(t.getStatus())) {
                pendingTasks.add(t);
            } else if (Task.STATUS_IN_PROGRESS.equals(t.getStatus())) {
                inProgressTasks.add(t);
            } else if (Task.STATUS_COMPLETED.equals(t.getStatus())) {
                completedTasks.add(t);
            }
        }

        assertEquals(2, pendingTasks.size());
        assertEquals(1, inProgressTasks.size());
        assertEquals(1, completedTasks.size());
    }

    @Test
    public void testDateTimeUtilsSameDayAndFormatting() {
        Calendar cal1 = Calendar.getInstance();
        cal1.set(2025, Calendar.MAY, 20, 9, 30);

        Calendar cal2 = Calendar.getInstance();
        cal2.set(2025, Calendar.MAY, 20, 18, 45);

        Calendar calDifferentDay = Calendar.getInstance();
        calDifferentDay.set(2025, Calendar.MAY, 21, 9, 30);

        assertTrue(DateTimeUtils.isSameDay(cal1.getTimeInMillis(), cal2.getTimeInMillis()));
        assertFalse(DateTimeUtils.isSameDay(cal1.getTimeInMillis(), calDifferentDay.getTimeInMillis()));

        String formattedDate = DateTimeUtils.formatDate(cal1.getTimeInMillis());
        assertNotNull(formattedDate);
        assertTrue(formattedDate.contains("May") || formattedDate.contains("05") || formattedDate.contains("2025"));
    }

    @Test
    public void testUserUtilsInitials() {
        assertEquals("AJ", UserUtils.getUserInitials("Alice Johnson"));
        assertEquals("DU", UserUtils.getUserInitials("Demo User (You)"));
        assertEquals("U", UserUtils.getUserInitials(""));
        assertEquals("U", UserUtils.getUserInitials(null));
    }
}
