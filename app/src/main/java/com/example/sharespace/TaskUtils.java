package com.example.sharespace;

import android.app.Activity;
import android.widget.Toast;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TaskUtils {

    // Firestore document -> Task object
    public static Task fromDoc(DocumentSnapshot d) {
        Long deadline = d.getLong("deadline");
        return new Task(
                d.getId(),
                nz(d.getString("workspaceId")),
                nz(d.getString("title")),
                nz(d.getString("description")),
                nz(d.getString("assignedTo")),
                nz(d.getString("assignedToName")),
                nz(d.getString("createdBy")),
                displayPriority(d.getString("priority")),
                displayStatus(d.getString("status")),
                deadline == null ? 0 : deadline);
    }

    private static String nz(String s) { return s == null ? "" : s; }

    private static String displayPriority(String p) {
        if ("HIGH".equals(p)) return "High";
        if ("MEDIUM".equals(p)) return "Medium";
        return "Low";
    }

    private static String displayStatus(String s) {
        if ("COMPLETED".equals(s)) return "Completed";
        if ("IN_PROGRESS".equals(s)) return "In Progress";
        return "To Do";
    }

    // Open tasks first by deadline, completed tasks last
    public static void sortByDeadline(List<Task> list) {
        list.sort((a, b) -> {
            if (a.isCompleted() != b.isCompleted()) return a.isCompleted() ? 1 : -1;
            return Long.compare(a.getDeadlineMillis(), b.getDeadlineMillis());
        });
    }

    public static long endOfToday() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 23);
        c.set(Calendar.MINUTE, 59);
        c.set(Calendar.SECOND, 59);
        c.set(Calendar.MILLISECOND, 999);
        return c.getTimeInMillis();
    }

    // Fields of a NOTIFICATIONS document
    public static Map<String, Object> notificationData(String id, String userId,
                                                       String workspaceId, String taskId,
                                                       String message) {
        Map<String, Object> n = new HashMap<>();
        n.put("notificationId", id);
        n.put("userId", userId);
        n.put("workspaceId", workspaceId);
        n.put("taskId", taskId);
        n.put("message", message);
        n.put("isRead", false);
        n.put("createdAt", FieldValue.serverTimestamp());
        return n;
    }

    // ---------- Task action dialog ----------

    // The dialog only reports what the user chose; it never touches Firebase.
    public interface ActionListener {
        void onStatus(String newStatus); // PENDING, IN_PROGRESS or COMPLETED

        default void onDelete() { }      // only used by Admin screens
    }

    // Tap on a task: change status (assignee or Admin) or delete (Admin)
    public static void chooseAction(Activity activity, Task task, boolean isAdmin,
                                    ActionListener listener) {
        String myUid = new AuthRepository().getUid();
        if (myUid == null) return;

        boolean isAssignee = myUid.equals(task.getAssignedTo());
        if (!isAdmin && !isAssignee) {
            Toast.makeText(activity, "Only the assignee or an Admin can update this task",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        List<String> options = new ArrayList<>(Arrays.asList(
                "Mark as To Do", "Mark as In Progress", "Mark as Completed"));
        if (isAdmin) options.add("Delete task");

        new MaterialAlertDialogBuilder(activity)
                .setTitle(task.getTitle())
                .setItems(options.toArray(new String[0]), (dialog, which) -> {
                    if (which == 0) listener.onStatus("PENDING");
                    else if (which == 1) listener.onStatus("IN_PROGRESS");
                    else if (which == 2) listener.onStatus("COMPLETED");
                    else confirmDelete(activity, task, listener);
                })
                .show();
    }

    private static void confirmDelete(Activity activity, Task task, ActionListener listener) {
        new MaterialAlertDialogBuilder(activity)
                .setTitle("Delete task?")
                .setMessage("\"" + task.getTitle() + "\" will be removed for everyone.")
                .setPositiveButton("Delete", (d, w) -> listener.onDelete())
                .setNegativeButton("Cancel", null)
                .show();
    }
}