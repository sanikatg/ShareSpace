package com.example.sharespace;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.google.firebase.firestore.WriteBatch;

public class TaskRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository authRepo = new AuthRepository();

    // Tasks assigned to this user, across all workspaces, earliest deadline first
    public void loadMyTasks(String uid, RepoCallback<List<Task>> cb) {
        db.collection("tasks").whereEqualTo("assignedTo", uid).get()
                .addOnSuccessListener(snap -> {
                    List<Task> list = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) list.add(TaskUtils.fromDoc(d));
                    TaskUtils.sortByDeadline(list);
                    cb.onSuccess(list);
                })
                .addOnFailureListener(cb::onError);
    }

    // All tasks of one workspace, earliest deadline first
    public void loadWorkspaceTasks(String workspaceId, RepoCallback<List<Task>> cb) {
        db.collection("tasks").whereEqualTo("workspaceId", workspaceId).get()
                .addOnSuccessListener(snap -> {
                    List<Task> list = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) list.add(TaskUtils.fromDoc(d));
                    TaskUtils.sortByDeadline(list);
                    cb.onSuccess(list);
                })
                .addOnFailureListener(cb::onError);
    }

    // Creates the task and, in the same batch, notifies the assignee
    public void createTask(String workspaceId, String title, String description,
                           String assigneeId, String assigneeName, String priority,
                           long startMillis, long deadlineMillis, RepoCallback<Void> cb) {
        String myUid = authRepo.getUid();
        if (myUid == null) {
            cb.onError(new UserMessageException("Please log in again."));
            return;
        }

        DocumentReference taskRef = db.collection("tasks").document();
        Map<String, Object> task = new HashMap<>();
        task.put("taskId", taskRef.getId());
        task.put("workspaceId", workspaceId);
        task.put("title", title);
        task.put("description", description);
        task.put("assignedTo", assigneeId);
        task.put("assignedToName", assigneeName);
        task.put("createdBy", myUid);
        task.put("startDate", startMillis);
        task.put("deadline", deadlineMillis);
        task.put("priority", priority.toUpperCase());
        task.put("status", "PENDING");
        task.put("createdAt", FieldValue.serverTimestamp());

        WriteBatch batch = db.batch();
        batch.set(taskRef, task);

        // Tell the assignee, unless they assigned it to themselves
        if (!assigneeId.equals(myUid)) {
            DocumentReference nRef = db.collection("notifications").document();
            batch.set(nRef, TaskUtils.notificationData(nRef.getId(), assigneeId, workspaceId,
                    taskRef.getId(), "New task assigned to you: " + title));
        }

        batch.commit()
                .addOnSuccessListener(a -> cb.onSuccess(null))
                .addOnFailureListener(cb::onError);
    }

    // newStatus is PENDING, IN_PROGRESS or COMPLETED
    public void updateStatus(Task task, String newStatus, RepoCallback<Void> cb) {
        Map<String, Object> update = new HashMap<>();
        update.put("status", newStatus);
        update.put("completedAt", newStatus.equals("COMPLETED")
                ? FieldValue.serverTimestamp() : FieldValue.delete());

        db.collection("tasks").document(task.getId()).update(update)
                .addOnSuccessListener(a -> {
                    notifyCreatorIfCompleted(task, newStatus);
                    cb.onSuccess(null);
                })
                .addOnFailureListener(cb::onError);
    }

    public void deleteTask(Task task, RepoCallback<Void> cb) {
        db.collection("tasks").document(task.getId()).delete()
                .addOnSuccessListener(a -> cb.onSuccess(null))
                .addOnFailureListener(cb::onError);
    }

    // Tell whoever created the task that it is done (a separate write, so a problem
    // with the notification can never block completing the task)
    private void notifyCreatorIfCompleted(Task task, String newStatus) {
        String myUid = authRepo.getUid();
        if (!newStatus.equals("COMPLETED") || myUid == null
                || task.getCreatedBy().isEmpty() || task.getCreatedBy().equals(myUid)) {
            return;
        }
        DocumentReference ref = db.collection("notifications").document();
        ref.set(TaskUtils.notificationData(ref.getId(), task.getCreatedBy(),
                task.getWorkspaceId(), task.getId(),
                authRepo.getDisplayName() + " completed: " + task.getTitle()));
    }
}