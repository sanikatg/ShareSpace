package com.example.sharespace;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import java.util.ArrayList;
import java.util.List;

public class MyWorkViewModel extends ViewModel {

    // My tasks, already split into the three sections of the screen
    public static class Groups {
        public final List<Task> todo = new ArrayList<>();
        public final List<Task> inProgress = new ArrayList<>();
        public final List<Task> done = new ArrayList<>();
    }

    private final AuthRepository authRepo = new AuthRepository();
    private final TaskRepository taskRepo = new TaskRepository();

    private final MutableLiveData<Groups> groups = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();

    public LiveData<Groups> getGroups() { return groups; }
    public LiveData<Boolean> isLoading() { return loading; }
    public LiveData<String> getError() { return error; }
    public void clearError() { error.setValue(null); }

    public void load() {
        String uid = authRepo.getUid();
        if (uid == null) return;

        loading.setValue(true);
        taskRepo.loadMyTasks(uid, new RepoCallback<List<Task>>() {
            @Override
            public void onSuccess(List<Task> result) {
                Groups g = new Groups();
                for (Task t : result) {
                    if (t.getStatus().equals("Completed")) g.done.add(t);
                    else if (t.getStatus().equals("In Progress")) g.inProgress.add(t);
                    else g.todo.add(t);
                }
                groups.setValue(g);
                loading.setValue(false);
            }

            @Override
            public void onError(Exception e) {
                error.setValue(ErrorUtils.friendly(e));
                loading.setValue(false);
            }
        });
    }

    public void updateStatus(Task task, String newStatus) {
        taskRepo.updateStatus(task, newStatus, new RepoCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                load(); // refresh so the task moves to its new section
            }

            @Override
            public void onError(Exception e) {
                error.setValue(ErrorUtils.friendly(e));
            }
        });
    }
}