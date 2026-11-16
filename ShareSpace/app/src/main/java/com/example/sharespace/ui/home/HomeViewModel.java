package com.example.sharespace.ui.home;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.sharespace.model.Membership;
import com.example.sharespace.model.User;
import com.example.sharespace.model.Workspace;
import com.example.sharespace.repository.AuthRepository;
import com.example.sharespace.repository.DataCallback;
import com.example.sharespace.repository.PreferenceManager;
import com.example.sharespace.repository.WorkspaceRepository;

import java.util.ArrayList;
import java.util.List;

public class HomeViewModel extends AndroidViewModel {

    private final WorkspaceRepository workspaceRepository;
    private final AuthRepository authRepository;
    private final PreferenceManager preferenceManager;

    private final MutableLiveData<List<Workspace>> workspaces = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Workspace> activeWorkspace = new MutableLiveData<>();
    private final MutableLiveData<List<Membership>> activeMembers = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> userRole = new MutableLiveData<>(Membership.ROLE_MEMBER);
    private final MutableLiveData<String> statusMessage = new MutableLiveData<>();

    public HomeViewModel(@NonNull Application application) {
        super(application);
        this.workspaceRepository = WorkspaceRepository.getInstance(application);
        this.authRepository = AuthRepository.getInstance(application);
        this.preferenceManager = PreferenceManager.getInstance(application);

        loadWorkspaces();
    }

    public LiveData<List<Workspace>> getWorkspaces() {
        return workspaces;
    }

    public LiveData<Workspace> getActiveWorkspace() {
        return activeWorkspace;
    }

    public LiveData<List<Membership>> getActiveMembers() {
        return activeMembers;
    }

    public LiveData<String> getUserRole() {
        return userRole;
    }

    public LiveData<String> getStatusMessage() {
        return statusMessage;
    }

    public void loadWorkspaces() {
        User currentUser = authRepository.getCurrentUser();
        String userId = currentUser != null ? currentUser.getUserId() : "usr_demo";

        workspaceRepository.getWorkspaces(userId, new DataCallback<List<Workspace>>() {
            @Override
            public void onSuccess(List<Workspace> list) {
                if (list == null) list = new ArrayList<>();
                workspaces.postValue(list);

                if (!list.isEmpty()) {
                    String savedId = preferenceManager.getActiveWorkspaceId();
                    Workspace selected = null;
                    if (savedId != null) {
                        for (Workspace w : list) {
                            if (savedId.equals(w.getWorkspaceId())) {
                                selected = w;
                                break;
                            }
                        }
                    }
                    if (selected == null) {
                        selected = list.get(0);
                    }
                    setActiveWorkspaceInternal(selected);
                } else {
                    activeWorkspace.postValue(null);
                    activeMembers.postValue(new ArrayList<>());
                    userRole.postValue(Membership.ROLE_MEMBER);
                }
            }

            @Override
            public void onError(Exception e) {
                statusMessage.postValue("Failed to load workspaces: " + e.getMessage());
            }
        });
    }

    public void setActiveWorkspace(Workspace workspace) {
        if (workspace == null) return;
        setActiveWorkspaceInternal(workspace);
    }

    private void setActiveWorkspaceInternal(Workspace workspace) {
        activeWorkspace.postValue(workspace);
        preferenceManager.setActiveWorkspaceId(workspace.getWorkspaceId());
        loadMembersForWorkspace(workspace.getWorkspaceId());
    }

    private void loadMembersForWorkspace(String workspaceId) {
        User currentUser = authRepository.getCurrentUser();
        String currentUserId = currentUser != null ? currentUser.getUserId() : "usr_demo";

        workspaceRepository.getMembershipsForWorkspace(workspaceId, new DataCallback<List<Membership>>() {
            @Override
            public void onSuccess(List<Membership> memberships) {
                if (memberships == null) memberships = new ArrayList<>();
                activeMembers.postValue(memberships);

                String role = Membership.ROLE_MEMBER;
                for (Membership m : memberships) {
                    if (currentUserId.equals(m.getUserId())) {
                        role = m.getRole();
                        break;
                    }
                }
                userRole.postValue(role);
            }

            @Override
            public void onError(Exception e) {
                activeMembers.postValue(new ArrayList<>());
                userRole.postValue(Membership.ROLE_MEMBER);
            }
        });
    }

    public void createWorkspace(String name, String description, String type) {
        if (name == null || name.trim().isEmpty()) {
            statusMessage.postValue("Workspace name is required");
            return;
        }

        User currentUser = authRepository.getCurrentUser();
        String userId = currentUser != null ? currentUser.getUserId() : "usr_demo";

        String wsId = "ws_" + System.currentTimeMillis();
        long now = System.currentTimeMillis();
        Workspace newWs = new Workspace(wsId, name.trim(), description != null ? description.trim() : "", userId, now, type != null ? type : "General");

        workspaceRepository.createWorkspace(newWs, new DataCallback<Workspace>() {
            @Override
            public void onSuccess(Workspace created) {
                statusMessage.postValue("Workspace '" + created.getWorkspaceName() + "' created successfully");
                loadWorkspaces();
            }

            @Override
            public void onError(Exception e) {
                statusMessage.postValue("Error creating workspace: " + e.getMessage());
            }
        });
    }

    public void joinWorkspaceByCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            statusMessage.postValue("Workspace ID or code is required");
            return;
        }

        final String cleanCode = code.trim();
        User currentUser = authRepository.getCurrentUser();
        final String userId = currentUser != null ? currentUser.getUserId() : "usr_demo";

        workspaceRepository.getWorkspaceById(cleanCode, new DataCallback<Workspace>() {
            @Override
            public void onSuccess(Workspace workspace) {
                if (workspace == null) {
                    statusMessage.postValue("Workspace not found with code: " + cleanCode);
                    return;
                }

                Membership newMem = new Membership(
                        "mem_" + System.currentTimeMillis(),
                        workspace.getWorkspaceId(),
                        userId,
                        Membership.ROLE_MEMBER,
                        System.currentTimeMillis()
                );

                workspaceRepository.addMembership(newMem, new DataCallback<Membership>() {
                    @Override
                    public void onSuccess(Membership membership) {
                        statusMessage.postValue("Joined workspace '" + workspace.getWorkspaceName() + "'");
                        loadWorkspaces();
                    }

                    @Override
                    public void onError(Exception e) {
                        statusMessage.postValue("Error joining workspace: " + e.getMessage());
                    }
                });
            }

            @Override
            public void onError(Exception e) {
                statusMessage.postValue("Error finding workspace: " + e.getMessage());
            }
        });
    }
}
