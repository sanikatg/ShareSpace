package com.example.sharespace.repository;

import android.content.Context;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.sharespace.model.NotificationItem;
import com.google.firebase.FirebaseApp;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class NotificationRepository {
    private static NotificationRepository instance;

    private final Context context;
    private FirebaseFirestore firestore;
    private final MutableLiveData<List<NotificationItem>> notificationsLiveData = new MutableLiveData<>(new ArrayList<>());
    private final List<NotificationItem> mockNotifications = new ArrayList<>();

    private NotificationRepository(Context context) {
        this.context = context.getApplicationContext();
        initFirebase();
        initMockData();
    }

    public static synchronized NotificationRepository getInstance(Context context) {
        if (instance == null) {
            instance = new NotificationRepository(context);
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
        long hour = 3600000L;

        NotificationItem n1 = new NotificationItem("notif_1", "usr_demo", "ws_default", "task_1",
                "You were assigned to task 'Design App Mockups'", false, now - hour * 2);
        NotificationItem n2 = new NotificationItem("notif_2", "usr_demo", "ws_engineering", "task_2",
                "Task 'Setup Firebase & Firestore' was marked completed.", true, now - hour * 12);
        NotificationItem n3 = new NotificationItem("notif_3", "usr_demo", "ws_default", "",
                "Welcome to ShareSpace! Collaborative workspace active.", true, now - hour * 48);

        mockNotifications.add(n1);
        mockNotifications.add(n2);
        mockNotifications.add(n3);

        notificationsLiveData.postValue(new ArrayList<>(mockNotifications));
    }

    public LiveData<List<NotificationItem>> getNotificationsLiveData(String userId) {
        getNotificationsForUser(userId, new DataCallback<List<NotificationItem>>() {
            @Override
            public void onSuccess(List<NotificationItem> data) {
                notificationsLiveData.postValue(data);
            }

            @Override
            public void onError(Exception e) {
                notificationsLiveData.postValue(filterMockNotificationsByUser(userId));
            }
        });
        return notificationsLiveData;
    }

    public void getNotificationsForUser(String userId, DataCallback<List<NotificationItem>> callback) {
        if (isFirebaseAvailable()) {
            firestore.collection("notifications")
                    .whereEqualTo("userId", userId)
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        List<NotificationItem> list = new ArrayList<>();
                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            list.add(doc.toObject(NotificationItem.class));
                        }
                        if (list.isEmpty()) {
                            list = filterMockNotificationsByUser(userId);
                        }
                        notificationsLiveData.postValue(list);
                        if (callback != null) callback.onSuccess(list);
                    })
                    .addOnFailureListener(e -> {
                        List<NotificationItem> list = filterMockNotificationsByUser(userId);
                        notificationsLiveData.postValue(list);
                        if (callback != null) callback.onSuccess(list);
                    });
        } else {
            List<NotificationItem> list = filterMockNotificationsByUser(userId);
            notificationsLiveData.postValue(list);
            if (callback != null) callback.onSuccess(list);
        }
    }

    public void createNotification(NotificationItem notification, DataCallback<NotificationItem> callback) {
        if (notification.getNotificationId() == null || notification.getNotificationId().isEmpty()) {
            notification.setNotificationId("notif_" + System.currentTimeMillis());
        }
        if (notification.getCreatedAt() == 0) {
            notification.setCreatedAt(System.currentTimeMillis());
        }

        mockNotifications.add(0, notification);
        notificationsLiveData.postValue(filterMockNotificationsByUser(notification.getUserId()));

        if (isFirebaseAvailable()) {
            firestore.collection("notifications").document(notification.getNotificationId())
                    .set(notification)
                    .addOnSuccessListener(aVoid -> {
                        if (callback != null) callback.onSuccess(notification);
                    })
                    .addOnFailureListener(e -> {
                        if (callback != null) callback.onSuccess(notification);
                    });
        } else {
            if (callback != null) callback.onSuccess(notification);
        }
    }

    public void markAsRead(String notificationId, DataCallback<Void> callback) {
        String userId = null;
        for (NotificationItem item : mockNotifications) {
            if (item.getNotificationId() != null && item.getNotificationId().equals(notificationId)) {
                item.setRead(true);
                userId = item.getUserId();
                break;
            }
        }
        if (userId != null) {
            notificationsLiveData.postValue(filterMockNotificationsByUser(userId));
        }

        if (isFirebaseAvailable()) {
            firestore.collection("notifications").document(notificationId)
                    .update("isRead", true)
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

    public void deleteNotification(String notificationId, DataCallback<Void> callback) {
        String userId = null;
        for (NotificationItem item : mockNotifications) {
            if (item.getNotificationId() != null && item.getNotificationId().equals(notificationId)) {
                userId = item.getUserId();
                break;
            }
        }
        mockNotifications.removeIf(n -> n.getNotificationId() != null && n.getNotificationId().equals(notificationId));
        if (userId != null) {
            notificationsLiveData.postValue(filterMockNotificationsByUser(userId));
        }

        if (isFirebaseAvailable()) {
            firestore.collection("notifications").document(notificationId)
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

    private List<NotificationItem> filterMockNotificationsByUser(String userId) {
        if (userId == null || userId.isEmpty()) {
            return new ArrayList<>(mockNotifications);
        }
        List<NotificationItem> list = new ArrayList<>();
        for (NotificationItem n : mockNotifications) {
            if (userId.equals(n.getUserId())) {
                list.add(n);
            }
        }
        return list;
    }
}
