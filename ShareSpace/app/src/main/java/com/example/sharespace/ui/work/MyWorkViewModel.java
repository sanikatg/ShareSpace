package com.example.sharespace.ui.work;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.sharespace.model.Membership;
import com.example.sharespace.model.Task;
import com.example.sharespace.model.User;
import com.example.sharespace.model.Workspace;
import com.example.sharespace.repository.AuthRepository;
import com.example.sharespace.repository.DataCallback;
import com.example.sharespace.repository.PreferenceManager;
import com.example.sharespace.repository.TaskRepository;
import com.example.sharespace.repository.WorkspaceRepository;

import java.util.ArrayList;
import java.util.List;

public class MyWorkViewModel extends AndroidViewModel {

    public static final String FILTER_ALL = "All Tasks";
    public static final String FILTER_PENDING = "Pending";
    public static final String FILTER_IN_PROGRESS = "In Progress";
    public static final String FILTER_COMPLETED = "Completed";

    private final TaskRepository taskRepository;
    private final AuthRepository authRepository;
    private final WorkspaceRepository workspaceRepository;
    private final PreferenceManager preferenceManager;

    private final MutableLiveData<List<Task>> allTasksLiveData = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<Task>> filteredTasksLiveData = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Workspace> activeWorkspaceLiveData = new MutableLiveData<>();
    private final MutableLiveData<String> userRoleLiveData = new MutableLiveData<>(Membership.ROLE_MEMBER);
    private final MutableLiveData<String> currentFilterLiveData = new MutableLiveData<>(FILTER_ALL);
    private final MutableLiveData<String> statusMessageLiveData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoadingLiveData = new MutableLiveData<>(false);

    public MyWorkViewModel(@NonNull Application application) {
        super(application);
        this.taskRepository = TaskRepository.getInstance(application);
        this.authRepository = AuthRepository.getInstance(application);
        this.workspaceRepository = WorkspaceRepository.getInstance(application);
        this.preferenceManager = PreferenceManager.getInstance(application);

        loadData();
    }

    public LiveData<List<Task>> getFilteredTasksLiveData() {
        return filteredTasksLiveData;
    }

    public LiveData<Workspace> getActiveWorkspaceLiveData() {
        return activeWorkspaceLiveData;
    }

    public LiveData<String> getUserRoleLiveData() {
        return userRoleLiveData;
    }

    public LiveData<String> getCurrentFilterLiveData() {
        return currentFilterLiveData;
    }

    public LiveData<String> getStatusMessageLiveData() {
        return statusMessageLiveData;
    }

    public LiveData<Boolean> getIsLoadingLiveData() {
        return isLoadingLiveData;
    }

    public void loadData() {
        isLoadingLiveData.setValue(true);
        User currentUser = authRepository.getCurrentUser();
        String userId = currentUser != null ? currentUser.getUserId() : "usr_demo";

        workspaceRepository.getWorkspaces(userId, new DataCallback<List<Workspace>>() {
            @Override
            public void onSuccess(List<Workspace> workspaces) {
                if (workspaces != null && !workspaces.isEmpty()) {
                    String savedWsId = preferenceManager.getActiveWorkspaceId();
                    Workspace targetWs = null;
                    if (savedWsId != null) {
                        for (Workspace w : workspaces) {
                            if (savedWsId.equals(w.getWorkspaceId())) {
                                targetWs = w;
                                break;
                            }
                        }
                    }
                    if (targetWs == null) {
                        targetWs = workspaces.get(0);
                    }
                    activeWorkspaceLiveData.postValue(targetWs);
                    loadWorkspaceDetailsAndTasks(targetWs.getWorkspaceId(), userId);
                } else {
                    activeWorkspaceLiveData.postValue(null);
                    isLoadingLiveData.postValue(false);
                    allTasksLiveData.postValue(new ArrayList<>());
                    applyFilter(currentFilterLiveData.getValue());
                }
            }

            @Override
            public void onError(Exception e) {
                isLoadingLiveData.postValue(false);
                statusMessageLiveData.postValue("Failed to load workspace data");
            }
        });
    }

    private void loadWorkspaceDetailsAndTasks(String workspaceId, String userId) {
        workspaceRepository.getMembershipsForWorkspace(workspaceId, new DataCallback<List<Membership>>() {
            @Override
            public void onSuccess(List<Membership> memberships) {
                String role = Membership.ROLE_MEMBER;
                if (memberships != null) {
                    for (Membership m : memberships) {
                        if (userId.equals(m.getUserId())) {
                            role = m.getRole();
                            break;
                        }
                    }
                }
                userRoleLiveData.postValue(role);
            }

            @Override
            public void onError(Exception e) {
                userRoleLiveData.postValue(Membership.ROLE_MEMBER);
            }
        });

        taskRepository.getTasksForWorkspace(workspaceId, new DataCallback<List<Task>>() {
            @Override
            public void onSuccess(List<Task> tasks) {
                isLoadingLiveData.postValue(false);
                List<Task> list = tasks != null ? tasks : new ArrayList<>();
                allTasksLiveData.postValue(list);
                applyFilter(currentFilterLiveData.getValue(), list);
            }

            @Override
            public void onError(Exception e) {
                isLoadingLiveData.postValue(false);
                statusMessageLiveData.postValue("Failed to load tasks");
            }
        });
    }

    public void setFilter(String filter) {
        currentFilterLiveData.setValue(filter);
        applyFilter(filter);
    }

    private void applyFilter(String filter) {
        applyFilter(filter, allTasksLiveData.getValue());
    }

    private void applyFilter(String filter, List<Task> sourceList) {
        if (sourceList == null) sourceList = new ArrayList<>();
        if (filter == null) filter = FILTER_ALL;

        List<Task> result = new ArrayList<>();
        for (Task t : sourceList) {
            if (FILTER_ALL.equals(filter)) {
                result.add(t);
            } else if (FILTER_PENDING.equals(filter) && Task.STATUS_PENDING.equalsIgnoreCase(t.getStatus())) {
                result.add(t);
            } else if (FILTER_IN_PROGRESS.equals(filter) && Task.STATUS_IN_PROGRESS.equalsIgnoreCase(t.getStatus())) {
                result.add(t);
            } else if (FILTER_COMPLETED.equals(filter) && Task.STATUS_COMPLETED.equalsIgnoreCase(t.getStatus())) {
                result.add(t);
            }
        }
        filteredTasksLiveData.postValue(result);
    }

    public void updateTaskStatus(Task task, String newStatus) {
        if (task == null || newStatus == null) return;

        task.setStatus(newStatus);
        if (Task.STATUS_COMPLETED.equalsIgnoreCase(newStatus)) {
            task.setCompletedAt(System.currentTimeMillis());
        } else {
            task.setCompletedAt(0);
        }

        taskRepository.updateTask(task, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                statusMessageLiveData.postValue("Task status updated to " + newStatus);
                loadData();
            }

            @Override
            public void onError(Exception e) {
                statusMessageLiveData.postValue("Failed to update status: " + e.getMessage());
            }
        });
    }

    public void refresh() {
        loadData();
    }
}
