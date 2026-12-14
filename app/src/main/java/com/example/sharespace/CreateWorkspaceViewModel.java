package com.example.sharespace;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class CreateWorkspaceViewModel extends ViewModel {

    private final AuthRepository authRepo = new AuthRepository();
    private final WorkspaceRepository workspaceRepo = new WorkspaceRepository();

    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> created = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();

    public LiveData<Boolean> isLoading() { return loading; }
    public LiveData<Boolean> isCreated() { return created; }
    public LiveData<String> getError() { return error; }
    public void clearError() { error.setValue(null); }

    public void create(String name, String description, String type) {
        String uid = authRepo.getUid();
        if (uid == null) return;

        loading.setValue(true);
        workspaceRepo.createWorkspace(uid, name, description, type, new RepoCallback<String>() {
            @Override
            public void onSuccess(String workspaceId) {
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