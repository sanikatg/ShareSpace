package com.example.sharespace;

import android.text.format.DateUtils;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class NotificationRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    // My notifications, newest first
    public void loadMyNotifications(String uid, RepoCallback<List<AppNotification>> cb) {
        db.collection("notifications").whereEqualTo("userId", uid).get()
                .addOnSuccessListener(snap -> {
                    List<DocumentSnapshot> docs = new ArrayList<>(snap.getDocuments());
                    docs.sort((a, b) -> Long.compare(millis(b), millis(a)));

                    List<AppNotification> list = new ArrayList<>();
                    long now = System.currentTimeMillis();
                    for (DocumentSnapshot d : docs) {
                        String message = d.getString("message");
                        if (message == null) continue;

                        // A just-written server timestamp can still be null
                        String time = d.getTimestamp("createdAt") == null ? "Just now"
                                : DateUtils.getRelativeTimeSpanString(millis(d), now,
                                DateUtils.MINUTE_IN_MILLIS).toString();

                        list.add(new AppNotification(d.getId(), message, time,
                                typeOf(message), Boolean.TRUE.equals(d.getBoolean("isRead"))));
                    }
                    cb.onSuccess(list);
                })
                .addOnFailureListener(cb::onError);
    }

    public void markRead(String id, RepoCallback<Void> cb) {
        db.collection("notifications").document(id).update("isRead", true)
                .addOnSuccessListener(a -> cb.onSuccess(null))
                .addOnFailureListener(cb::onError);
    }

    public void markAllRead(List<String> ids, RepoCallback<Void> cb) {
        WriteBatch batch = db.batch();
        for (String id : ids) {
            batch.update(db.collection("notifications").document(id), "isRead", true);
        }
        batch.commit()
                .addOnSuccessListener(a -> cb.onSuccess(null))
                .addOnFailureListener(cb::onError);
    }

    // Creates "due today", "due tomorrow" and "overdue" notifications for my open tasks.
    // Each one has a fixed id per task, so running this again never creates duplicates.
    public void generateReminders(String uid, RepoCallback<Void> cb) {
        db.collection("notifications").whereEqualTo("userId", uid).get()
                .addOnSuccessListener(existingSnap -> {
                    Set<String> existing = new HashSet<>();
                    for (DocumentSnapshot d : existingSnap.getDocuments()) existing.add(d.getId());

                    db.collection("tasks").whereEqualTo("assignedTo", uid).get()
                            .addOnSuccessListener(taskSnap -> {
                                WriteBatch batch = db.batch();
                                int added = 0;
                                long today = startOfDay(System.currentTimeMillis());

                                for (DocumentSnapshot d : taskSnap.getDocuments()) {
                                    Task t = TaskUtils.fromDoc(d);
                                    if (t.isCompleted() || t.getDeadlineMillis() == 0) continue;

                                    String id = null, message = null;
                                    if (t.isOverdue()) {
                                        id = t.getId() + "_overdue";
                                        message = "Task overdue: " + t.getTitle();
                                    } else {
                                        long days = Math.round(
                                                (startOfDay(t.getDeadlineMillis()) - today) / 86400000.0);
                                        if (days == 1) {
                                            id = t.getId() + "_tomorrow";
                                            message = "Task deadline tomorrow: " + t.getTitle();
                                        } else if (days == 0) {
                                            id = t.getId() + "_today";
                                            message = "Task deadline today: " + t.getTitle();
                                        }
                                    }
                                    if (id == null || existing.contains(id)) continue;

                                    batch.set(db.collection("notifications").document(id),
                                            TaskUtils.notificationData(id, uid, t.getWorkspaceId(),
                                                    t.getId(), message));
                                    added++;
                                }

                                if (added == 0) {
                                    cb.onSuccess(null);
                                    return;
                                }
                                batch.commit()
                                        .addOnSuccessListener(a -> cb.onSuccess(null))
                                        .addOnFailureListener(cb::onError);
                            })
                            .addOnFailureListener(cb::onError);
                })
                .addOnFailureListener(cb::onError);
    }

    private long millis(DocumentSnapshot d) {
        Timestamp t = d.getTimestamp("createdAt");
        return t == null ? Long.MAX_VALUE : t.toDate().getTime();
    }

    // The notification type is worked out from the message text
    private String typeOf(String message) {
        if (message.startsWith("Task overdue")) return "overdue";
        if (message.startsWith("Task deadline")) return "deadline";
        if (message.contains(" completed: ")) return "completed";
        return "assigned";
    }

    private long startOfDay(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }
}