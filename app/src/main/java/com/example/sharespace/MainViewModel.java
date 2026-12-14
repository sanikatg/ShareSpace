package com.example.sharespace;

import androidx.lifecycle.ViewModel;

public class MainViewModel extends ViewModel {

    private final AuthRepository authRepo = new AuthRepository();
    private final NotificationRepository notificationRepo = new NotificationRepository();

    // Creates any deadline or overdue reminders; runs quietly in the background
    public void checkReminders() {
        String uid = authRepo.getUid();
        if (uid == null) return;
        notificationRepo.generateReminders(uid, new RepoCallback<Void>() {
            @Override
            public void onSuccess(Void result) { }

            @Override
            public void onError(Exception e) { }
        });
    }
}