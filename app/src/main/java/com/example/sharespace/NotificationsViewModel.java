package com.example.sharespace;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import java.util.List;

public class NotificationsViewModel extends ViewModel {

    private final AuthRepository authRepo = new AuthRepository();
    private final NotificationRepository repo = new NotificationRepository();

    private final MutableLiveData<List<AppNotification>> items = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();

    public LiveData<List<AppNotification>> getItems() { return items; }
    public LiveData<Boolean> isLoading() { return loading; }
    public LiveData<String> getError() { return error; }
    public void clearError() { error.setValue(null); }

    // Creates any missing deadline reminders first, then loads the list
    public void load() {
        String uid = authRepo.getUid();
        if (uid == null) return;

        loading.setValue(true);
        repo.generateReminders(uid, new RepoCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                loadList(uid);
            }

            @Override
            public void onError(Exception e) {
                loadList(uid); // reminders are a bonus, so always show the list
            }
        });
    }

    private void loadList(String uid) {
        repo.loadMyNotifications(uid, new RepoCallback<List<AppNotification>>() {
            @Override
            public void onSuccess(List<AppNotification> result) {
                items.setValue(result);
                loading.setValue(false);
            }

            @Override
            public void onError(Exception e) {
                loading.setValue(false);
                error.setValue(ErrorUtils.friendly(e));
            }
        });
    }

    public void markRead(String id) {
        repo.markRead(id, errorOnly());
    }

    public void markAllRead(List<String> ids) {
        repo.markAllRead(ids, errorOnly());
    }

    private RepoCallback<Void> errorOnly() {
        return new RepoCallback<Void>() {
            @Override
            public void onSuccess(Void result) { }

            @Override
            public void onError(Exception e) {
                error.setValue(ErrorUtils.friendly(e));
            }
        };
    }
}