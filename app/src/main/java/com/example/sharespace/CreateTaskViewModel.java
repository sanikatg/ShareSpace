package com.example.sharespace;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import java.util.List;

public class CreateTaskViewModel extends ViewModel {

    private final MemberRepository memberRepo = new MemberRepository();
    private final TaskRepository taskRepo = new TaskRepository();

    private String workspaceId;

    private final MutableLiveData<List<Member>> members = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> created = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();

    public LiveData<List<Member>> getMembers() { return members; }
    public LiveData<Boolean> isLoading() { return loading; }
    public LiveData<Boolean> isCreated() { return created; }
    public LiveData<String> getError() { return error; }
    public void clearError() { error.setValue(null); }

    public void setWorkspaceId(String id) {
        if (workspaceId == null) workspaceId = id;
    }

    // Fills the "Assign to" list
    public void loadMembers() {
        memberRepo.loadMembers(workspaceId, new RepoCallback<List<Member>>() {
            @Override
            public void onSuccess(List<Member> result) {
                members.setValue(result);
            }

            @Override
            public void onError(Exception e) {
                error.setValue(ErrorUtils.friendly(e));
            }
        });
    }

    public void createTask(String title, String description, String assigneeId,
                           String assigneeName, String priority,
                           long startMillis, long deadlineMillis) {
        loading.setValue(true);
        taskRepo.createTask(workspaceId, title, description, assigneeId, assigneeName,
                priority, startMillis, deadlineMillis, new RepoCallback<Void>() {
                    @Override
                    public void onSuccess(Void result) {
                        loading.setValue(false);
                        created.setValue(true);
                    }

                    @Override
                    public void onError(Exception e) {
                        loading.setValue(false);
                        error.setValue(ErrorUtils.friendly(e));
                    }
                });
    }
}