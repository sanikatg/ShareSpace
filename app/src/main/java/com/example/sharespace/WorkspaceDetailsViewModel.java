package com.example.sharespace;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import java.util.List;

public class WorkspaceDetailsViewModel extends ViewModel {

    private final AuthRepository authRepo = new AuthRepository();
    private final MemberRepository memberRepo = new MemberRepository();
    private final TaskRepository taskRepo = new TaskRepository();

    private String workspaceId;

    private final MutableLiveData<List<Member>> members = new MutableLiveData<>();
    private final MutableLiveData<List<Task>> tasks = new MutableLiveData<>();
    private final MutableLiveData<Boolean> admin = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final MutableLiveData<String> message = new MutableLiveData<>();

    private final WorkspaceRepository workspaceRepo = new WorkspaceRepository();
    private final MutableLiveData<Boolean> deleted = new MutableLiveData<>(false);

    public LiveData<List<Member>> getMembers() { return members; }
    public LiveData<List<Task>> getTasks() { return tasks; }
    public LiveData<Boolean> isAdmin() { return admin; }
    public LiveData<Boolean> isLoading() { return loading; }
    public LiveData<String> getError() { return error; }
    public LiveData<String> getMessage() { return message; }
    public void clearError() { error.setValue(null); }
    public void clearMessage() { message.setValue(null); }

    public String getMyUid() { return authRepo.getUid(); }

    public void setWorkspaceId(String id) {
        if (workspaceId == null) workspaceId = id;
    }

    public LiveData<Boolean> isDeleted() { return deleted; }

    public void deleteWorkspace() {
        String uid = authRepo.getUid();
        if (uid == null || workspaceId == null) return;

        loading.setValue(true);
        workspaceRepo.deleteWorkspace(workspaceId, uid, new RepoCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                loading.setValue(false);
                deleted.setValue(true);
            }

            @Override
            public void onError(Exception e) {
                loading.setValue(false);
                error.setValue(ErrorUtils.friendly(e));
            }
        });
    }

    // Loads members and tasks together
    public void load() {
        if (workspaceId == null) return;
        loading.setValue(true);
        int[] pending = {2};

        memberRepo.loadMembers(workspaceId, new RepoCallback<List<Member>>() {
            @Override
            public void onSuccess(List<Member> result) {
                String myUid = authRepo.getUid();
                boolean isAdmin = false;
                for (Member m : result) {
                    if (m.getUserId().equals(myUid) && m.getRole().equals("Admin")) isAdmin = true;
                }
                admin.setValue(isAdmin);   // before members, so the list knows who is viewing
                members.setValue(result);
                finishOne(pending);
            }

            @Override
            public void onError(Exception e) {
                error.setValue(ErrorUtils.friendly(e));
                finishOne(pending);
            }
        });

        taskRepo.loadWorkspaceTasks(workspaceId, new RepoCallback<List<Task>>() {
            @Override
            public void onSuccess(List<Task> result) {
                tasks.setValue(result);
                finishOne(pending);
            }

            @Override
            public void onError(Exception e) {
                error.setValue(ErrorUtils.friendly(e));
                finishOne(pending);
            }
        });
    }

    private void finishOne(int[] pending) {
        if (--pending[0] == 0) loading.setValue(false);
    }

    public void addMember(String email) {
        memberRepo.addMemberByEmail(workspaceId, email, afterChange("Member added"));
    }

    public void removeMember(Member member) {
        memberRepo.removeMember(workspaceId, member.getUserId(), afterChange("Member removed"));
    }

    public void updateStatus(Task task, String newStatus) {
        taskRepo.updateStatus(task, newStatus, afterChange(null));
    }

    public void deleteTask(Task task) {
        taskRepo.deleteTask(task, afterChange("Task deleted"));
    }

    // Shared result handling: show a message, then reload
    private RepoCallback<Void> afterChange(String successMessage) {
        return new RepoCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                if (successMessage != null) message.setValue(successMessage);
                load();
            }

            @Override
            public void onError(Exception e) {
                error.setValue(ErrorUtils.friendly(e));
            }
        };
    }
}