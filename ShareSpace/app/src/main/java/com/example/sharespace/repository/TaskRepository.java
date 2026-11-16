package com.example.sharespace.repository;

import android.content.Context;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.sharespace.model.Task;
import com.google.firebase.FirebaseApp;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class TaskRepository {
    private static TaskRepository instance;

    private final Context context;
    private FirebaseFirestore firestore;
    private final MutableLiveData<List<Task>> tasksLiveData = new MutableLiveData<>(new ArrayList<>());
    private final List<Task> mockTasks = new ArrayList<>();

    private TaskRepository(Context context) {
        this.context = context.getApplicationContext();
        initFirebase();
        initMockData();
    }

    public static synchronized TaskRepository getInstance(Context context) {
        if (instance == null) {
            instance = new TaskRepository(context);
        }
        return instance;
    }

    private void initFirebase() {
        try {
            if (!FirebaseApp.getApps(context).isEmpty()) {
                firestore = FirebaseFirestore.getInstance();
            }
        } catch (Exception e) {
            firestore = null;
        }
    }

    private boolean isFirebaseAvailable() {
        return firestore != null;
    }

    private void initMockData() {
        long now = System.currentTimeMillis();
        long day = 86400000L;

        Task t1 = new Task("task_1", "ws_default", "Design App Mockups",
                "Create initial wireframes and design tokens for ShareSpace app screens.",
                "usr_demo", "usr_demo", now, now + day * 3, Task.PRIORITY_HIGH, Task.STATUS_IN_PROGRESS, now - day, 0);

        Task t2 = new Task("task_2", "ws_engineering", "Setup Firebase & Firestore",
                "Integrate Auth, Firestore SDK, and repository layer with fallback support.",
                "usr_demo", "usr_demo", now - day * 2, now + day, Task.PRIORITY_HIGH, Task.STATUS_COMPLETED, now - day * 2, now - day);

        Task t3 = new Task("task_3", "ws_engineering", "Implement Navigation System",
                "Set up bottom bar and drawer navigation for seamless screen switching.",
                "usr_demo", "usr_demo", now, now + day * 5, Task.PRIORITY_MEDIUM, Task.STATUS_PENDING, now, 0);

        Task t4 = new Task("task_4", "ws_design", "Create Brand Guidelines",
                "Define typography, dynamic color palette, and component spacing.",
                "usr_demo", "usr_demo", now - day, now + day * 2, Task.PRIORITY_LOW, Task.STATUS_IN_PROGRESS, now - day, 0);

        mockTasks.add(t1);
        mockTasks.add(t2);
        mockTasks.add(t3);
        mockTasks.add(t4);

        tasksLiveData.postValue(new ArrayList<>(mockTasks));
    }

    public LiveData<List<Task>> getTasksLiveData(String workspaceId) {
        getTasksForWorkspace(workspaceId, new DataCallback<List<Task>>() {
            @Override
            public void onSuccess(List<Task> data) {
                tasksLiveData.postValue(data);
            }

            @Override
            public void onError(Exception e) {
                tasksLiveData.postValue(filterMockTasksByWorkspace(workspaceId));
            }
        });
        return tasksLiveData;
    }

    public void getTasksForWorkspace(String workspaceId, DataCallback<List<Task>> callback) {
        if (isFirebaseAvailable()) {
            firestore.collection("tasks")
                    .whereEqualTo("workspaceId", workspaceId)
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        List<Task> list = new ArrayList<>();
                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            list.add(doc.toObject(Task.class));
                        }
                        if (list.isEmpty()) {
                            list = filterMockTasksByWorkspace(workspaceId);
                        }
                        tasksLiveData.postValue(list);
                        if (callback != null) callback.onSuccess(list);
                    })
                    .addOnFailureListener(e -> {
                        List<Task> fallbackList = filterMockTasksByWorkspace(workspaceId);
                        tasksLiveData.postValue(fallbackList);
                        if (callback != null) callback.onSuccess(fallbackList);
                    });
        } else {
            List<Task> list = filterMockTasksByWorkspace(workspaceId);
            tasksLiveData.postValue(list);
            if (callback != null) callback.onSuccess(list);
        }
    }

    public void getTasksForUser(String userId, DataCallback<List<Task>> callback) {
        if (isFirebaseAvailable()) {
            firestore.collection("tasks")
                    .whereEqualTo("assignedTo", userId)
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        List<Task> list = new ArrayList<>();
                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            list.add(doc.toObject(Task.class));
                        }
                        if (list.isEmpty()) {
                            list = filterMockTasksByUser(userId);
                        }
                        if (callback != null) callback.onSuccess(list);
                    })
                    .addOnFailureListener(e -> {
                        if (callback != null) callback.onSuccess(filterMockTasksByUser(userId));
                    });
        } else {
            if (callback != null) callback.onSuccess(filterMockTasksByUser(userId));
        }
    }

    public void getTasksForWorkspaceAndUser(String workspaceId, String userId, DataCallback<List<Task>> callback) {
        if (isFirebaseAvailable()) {
            firestore.collection("tasks")
                    .whereEqualTo("workspaceId", workspaceId)
                    .whereEqualTo("assignedTo", userId)
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        List<Task> list = new ArrayList<>();
                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            list.add(doc.toObject(Task.class));
                        }
                        if (list.isEmpty()) {
                            list = filterMockTasksByWorkspaceAndUser(workspaceId, userId);
                        }
                        if (callback != null) callback.onSuccess(list);
                    })
                    .addOnFailureListener(e -> {
                        if (callback != null) callback.onSuccess(filterMockTasksByWorkspaceAndUser(workspaceId, userId));
                    });
        } else {
            if (callback != null) callback.onSuccess(filterMockTasksByWorkspaceAndUser(workspaceId, userId));
        }
    }

    public void getTaskById(String taskId, DataCallback<Task> callback) {
        if (isFirebaseAvailable()) {
            firestore.collection("tasks").document(taskId)
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            Task task = documentSnapshot.toObject(Task.class);
                            if (callback != null) callback.onSuccess(task);
                        } else {
                            Task local = findMockTaskById(taskId);
                            if (callback != null) callback.onSuccess(local);
                        }
                    })
                    .addOnFailureListener(e -> {
                        Task local = findMockTaskById(taskId);
                        if (callback != null) callback.onSuccess(local);
                    });
        } else {
            Task local = findMockTaskById(taskId);
            if (callback != null) callback.onSuccess(local);
        }
    }

    public void createTask(Task task, DataCallback<Task> callback) {
        if (task.getTaskId() == null || task.getTaskId().isEmpty()) {
            task.setTaskId("task_" + System.currentTimeMillis());
        }
        if (task.getCreatedAt() == 0) {
            task.setCreatedAt(System.currentTimeMillis());
        }

        mockTasks.add(0, task);
        tasksLiveData.postValue(filterMockTasksByWorkspace(task.getWorkspaceId()));

        if (isFirebaseAvailable()) {
            firestore.collection("tasks").document(task.getTaskId())
                    .set(task)
                    .addOnSuccessListener(aVoid -> {
                        if (callback != null) callback.onSuccess(task);
                    })
                    .addOnFailureListener(e -> {
                        if (callback != null) callback.onSuccess(task);
                    });
        } else {
            if (callback != null) callback.onSuccess(task);
        }
    }

    public void updateTask(Task task, DataCallback<Void> callback) {
        for (int i = 0; i < mockTasks.size(); i++) {
            if (mockTasks.get(i).getTaskId() != null && mockTasks.get(i).getTaskId().equals(task.getTaskId())) {
                mockTasks.set(i, task);
                break;
            }
        }
        tasksLiveData.postValue(filterMockTasksByWorkspace(task.getWorkspaceId()));

        if (isFirebaseAvailable()) {
            firestore.collection("tasks").document(task.getTaskId())
                    .set(task)
                    .addOnSuccessListener(aVoid -> {
                        if (callback != null) callback.onSuccess(null);
                    })
                    .addOnFailureListener(e -> {
                        if (callback != null) callback.onSuccess(null);
                    });
        } else {
            if (callback != null) callback.onSuccess(null);
        }
    }

    public void deleteTask(String taskId, DataCallback<Void> callback) {
        String targetWorkspaceId = null;
        for (Task t : mockTasks) {
            if (t.getTaskId() != null && t.getTaskId().equals(taskId)) {
                targetWorkspaceId = t.getWorkspaceId();
                break;
            }
        }
        mockTasks.removeIf(t -> t.getTaskId() != null && t.getTaskId().equals(taskId));
        if (targetWorkspaceId != null) {
            tasksLiveData.postValue(filterMockTasksByWorkspace(targetWorkspaceId));
        }

        if (isFirebaseAvailable()) {
            firestore.collection("tasks").document(taskId)
                    .delete()
                    .addOnSuccessListener(aVoid -> {
                        if (callback != null) callback.onSuccess(null);
                    })
                    .addOnFailureListener(e -> {
                        if (callback != null) callback.onSuccess(null);
                    });
        } else {
            if (callback != null) callback.onSuccess(null);
        }
    }

    private List<Task> filterMockTasksByWorkspace(String workspaceId) {
        if (workspaceId == null || workspaceId.isEmpty()) {
            return new ArrayList<>(mockTasks);
        }
        List<Task> list = new ArrayList<>();
        for (Task t : mockTasks) {
            if (workspaceId.equals(t.getWorkspaceId())) {
                list.add(t);
            }
        }
        return list;
    }

    private List<Task> filterMockTasksByUser(String userId) {
        if (userId == null || userId.isEmpty()) {
            return new ArrayList<>(mockTasks);
        }
        List<Task> list = new ArrayList<>();
        for (Task t : mockTasks) {
            if (userId.equals(t.getAssignedTo())) {
                list.add(t);
            }
        }
        return list;
    }

    private List<Task> filterMockTasksByWorkspaceAndUser(String workspaceId, String userId) {
        List<Task> list = new ArrayList<>();
        for (Task t : mockTasks) {
            boolean matchesWs = workspaceId == null || workspaceId.isEmpty() || workspaceId.equals(t.getWorkspaceId());
            boolean matchesUser = userId == null || userId.isEmpty() || userId.equals(t.getAssignedTo());
            if (matchesWs && matchesUser) {
                list.add(t);
            }
        }
        return list;
    }

    private Task findMockTaskById(String taskId) {
        for (Task t : mockTasks) {
            if (t.getTaskId() != null && t.getTaskId().equals(taskId)) {
                return t;
            }
        }
        return null;
    }
}
