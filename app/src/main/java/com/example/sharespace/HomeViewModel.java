package com.example.sharespace;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import java.util.ArrayList;
import java.util.List;

public class HomeViewModel extends ViewModel {

    private final AuthRepository authRepo = new AuthRepository();
    private final WorkspaceRepository workspaceRepo = new WorkspaceRepository();
    private final TaskRepository taskRepo = new TaskRepository();

    // No initial value: the screen only reacts once data has really arrived,
    // so "no workspaces" never flashes while loading
    private final MutableLiveData<List<Workspace>> workspaces = new MutableLiveData<>();
    private final MutableLiveData<List<Task>> todayTasks = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();

    public LiveData<List<Workspace>> getWorkspaces() { return workspaces; }
    public LiveData<List<Task>> getTodayTasks() { return todayTasks; }
    public LiveData<Boolean> isLoading() { return loading; }
    public LiveData<String> getError() { return error; }

    public String getFirstName() { return authRepo.getFirstName(); }

    public void clearError() { error.setValue(null); }

    public void load() {
        String uid = authRepo.getUid();
        if (uid == null) return;

        loading.setValue(true);
        int[] pending = {2}; // two loads in flight: workspaces and tasks

        workspaceRepo.loadMyWorkspaces(uid, new RepoCallback<List<Workspace>>() {
            @Override
            public void onSuccess(List<Workspace> result) {
                workspaces.setValue(result);
                finishOne(pending);
            }

            @Override
            public void onError(Exception e) {
                error.setValue(ErrorUtils.friendly(e));
                finishOne(pending);
            }
        });

        taskRepo.loadMyTasks(uid, new RepoCallback<List<Task>>() {
            @Override
            public void onSuccess(List<Task> result) {
                // Home only shows open tasks due today or already overdue
                long endOfToday = TaskUtils.endOfToday();
                List<Task> today = new ArrayList<>();
                for (Task t : result) {
                    if (!t.isCompleted() && t.getDeadlineMillis() <= endOfToday) today.add(t);
                }
                todayTasks.setValue(today);
                finishOne(pending);
            }

            @Override
            public void onError(Exception e) {
                error.setValue(ErrorUtils.friendly(e));
                finishOne(pending);
            }
        });
    }
    public void updateStatus(Task task, String newStatus) {
        taskRepo.updateStatus(task, newStatus, new RepoCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                load();
            }

            @Override
            public void onError(Exception e) {
                error.setValue(ErrorUtils.friendly(e));
            }
        });
    }

    private void finishOne(int[] pending) {
        if (--pending[0] == 0) loading.setValue(false);
    }
}