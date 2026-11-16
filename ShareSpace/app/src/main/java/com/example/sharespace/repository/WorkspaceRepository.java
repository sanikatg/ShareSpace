package com.example.sharespace.repository;

import android.content.Context;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.sharespace.model.Membership;
import com.example.sharespace.model.Workspace;
import com.google.firebase.FirebaseApp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class WorkspaceRepository {
    private static WorkspaceRepository instance;

    private final Context context;
    private FirebaseFirestore firestore;
    private final MutableLiveData<List<Workspace>> workspacesLiveData = new MutableLiveData<>(new ArrayList<>());
    private final List<Workspace> mockWorkspaces = new ArrayList<>();
    private final List<Membership> mockMemberships = new ArrayList<>();

    private WorkspaceRepository(Context context) {
        this.context = context.getApplicationContext();
        initFirebase();
        initMockData();
    }

    public static synchronized WorkspaceRepository getInstance(Context context) {
        if (instance == null) {
            instance = new WorkspaceRepository(context);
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
        Workspace w1 = new Workspace("ws_default", "General Workspace", "Default workspace for collaboration and team management.", "usr_demo", now - 86400000L * 7, "General");
        Workspace w2 = new Workspace("ws_engineering", "Engineering Team", "Tech specs, code reviews, and sprint tasks.", "usr_demo", now - 86400000L * 3, "Engineering");
        Workspace w3 = new Workspace("ws_design", "Design & UX", "UI designs, wireframes, and design system updates.", "usr_demo", now - 86400000L * 1, "Design");

        mockWorkspaces.add(w1);
        mockWorkspaces.add(w2);
        mockWorkspaces.add(w3);

        mockMemberships.add(new Membership("mem_1", "ws_default", "usr_demo", Membership.ROLE_ADMIN, now - 86400000L * 7));
        mockMemberships.add(new Membership("mem_4", "ws_default", "usr_alice", Membership.ROLE_MEMBER, now - 86400000L * 6));
        mockMemberships.add(new Membership("mem_5", "ws_default", "usr_bob", Membership.ROLE_MEMBER, now - 86400000L * 5));

        mockMemberships.add(new Membership("mem_2", "ws_engineering", "usr_demo", Membership.ROLE_ADMIN, now - 86400000L * 3));
        mockMemberships.add(new Membership("mem_6", "ws_engineering", "usr_charlie", Membership.ROLE_MEMBER, now - 86400000L * 2));

        mockMemberships.add(new Membership("mem_3", "ws_design", "usr_demo", Membership.ROLE_MEMBER, now - 86400000L * 1));
        mockMemberships.add(new Membership("mem_7", "ws_design", "usr_alice", Membership.ROLE_ADMIN, now - 86400000L * 4));

        workspacesLiveData.postValue(new ArrayList<>(mockWorkspaces));
    }

    public LiveData<List<Workspace>> getWorkspacesLiveData(String userId) {
        refreshWorkspaces(userId);
        return workspacesLiveData;
    }

    public void refreshWorkspaces(String userId) {
        getWorkspaces(userId, new DataCallback<List<Workspace>>() {
            @Override
            public void onSuccess(List<Workspace> data) {
                workspacesLiveData.postValue(data);
            }

            @Override
            public void onError(Exception e) {
                workspacesLiveData.postValue(new ArrayList<>(mockWorkspaces));
            }
        });
    }

    public void getWorkspaces(String userId, DataCallback<List<Workspace>> callback) {
        if (isFirebaseAvailable()) {
            firestore.collection("memberships")
                    .whereEqualTo("userId", userId)
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        List<String> workspaceIds = new ArrayList<>();
                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            Membership membership = doc.toObject(Membership.class);
                            if (membership.getWorkspaceId() != null) {
                                workspaceIds.add(membership.getWorkspaceId());
                            }
                        }

                        if (workspaceIds.isEmpty()) {
                            // Fallback to mock workspaces if firestore returns empty
                            if (callback != null) callback.onSuccess(new ArrayList<>(mockWorkspaces));
                            return;
                        }

                        firestore.collection("workspaces")
                                .whereIn("workspaceId", workspaceIds)
                                .get()
                                .addOnSuccessListener(wsSnapshots -> {
                                    List<Workspace> list = new ArrayList<>();
                                    for (QueryDocumentSnapshot doc : wsSnapshots) {
                                        list.add(doc.toObject(Workspace.class));
                                    }
                                    workspacesLiveData.postValue(list);
                                    if (callback != null) callback.onSuccess(list);
                                })
                                .addOnFailureListener(e -> {
                                    if (callback != null) callback.onSuccess(new ArrayList<>(mockWorkspaces));
                                });
                    })
                    .addOnFailureListener(e -> {
                        if (callback != null) callback.onSuccess(new ArrayList<>(mockWorkspaces));
                    });
        } else {
            if (callback != null) {
                callback.onSuccess(new ArrayList<>(mockWorkspaces));
            }
        }
    }

    public void getWorkspaceById(String workspaceId, DataCallback<Workspace> callback) {
        if (isFirebaseAvailable()) {
            firestore.collection("workspaces").document(workspaceId)
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            Workspace workspace = documentSnapshot.toObject(Workspace.class);
                            if (callback != null) callback.onSuccess(workspace);
                        } else {
                            Workspace local = findMockWorkspaceById(workspaceId);
                            if (callback != null) callback.onSuccess(local);
                        }
                    })
                    .addOnFailureListener(e -> {
                        Workspace local = findMockWorkspaceById(workspaceId);
                        if (callback != null) callback.onSuccess(local);
                    });
        } else {
            Workspace local = findMockWorkspaceById(workspaceId);
            if (callback != null) callback.onSuccess(local);
        }
    }

    private Workspace findMockWorkspaceById(String workspaceId) {
        for (Workspace w : mockWorkspaces) {
            if (w.getWorkspaceId() != null && w.getWorkspaceId().equals(workspaceId)) {
                return w;
            }
        }
        return null;
    }

    public void createWorkspace(Workspace workspace, DataCallback<Workspace> callback) {
        if (workspace.getWorkspaceId() == null || workspace.getWorkspaceId().isEmpty()) {
            workspace.setWorkspaceId("ws_" + System.currentTimeMillis());
        }
        if (workspace.getCreatedAt() == 0) {
            workspace.setCreatedAt(System.currentTimeMillis());
        }

        mockWorkspaces.add(0, workspace);
        Membership adminMembership = new Membership(
                "mem_" + System.currentTimeMillis(),
                workspace.getWorkspaceId(),
                workspace.getCreatedBy() != null ? workspace.getCreatedBy() : "usr_demo",
                Membership.ROLE_ADMIN,
                System.currentTimeMillis()
        );
        mockMemberships.add(adminMembership);
        workspacesLiveData.postValue(new ArrayList<>(mockWorkspaces));

        if (isFirebaseAvailable()) {
            firestore.collection("workspaces").document(workspace.getWorkspaceId())
                    .set(workspace)
                    .addOnSuccessListener(aVoid -> {
                        firestore.collection("memberships").document(adminMembership.getMembershipId())
                                .set(adminMembership);
                        if (callback != null) callback.onSuccess(workspace);
                    })
                    .addOnFailureListener(e -> {
                        if (callback != null) callback.onSuccess(workspace);
                    });
        } else {
            if (callback != null) callback.onSuccess(workspace);
        }
    }

    public void updateWorkspace(Workspace workspace, DataCallback<Void> callback) {
        for (int i = 0; i < mockWorkspaces.size(); i++) {
            if (mockWorkspaces.get(i).getWorkspaceId().equals(workspace.getWorkspaceId())) {
                mockWorkspaces.set(i, workspace);
                break;
            }
        }
        workspacesLiveData.postValue(new ArrayList<>(mockWorkspaces));

        if (isFirebaseAvailable()) {
            firestore.collection("workspaces").document(workspace.getWorkspaceId())
                    .set(workspace)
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

    public void deleteWorkspace(String workspaceId, DataCallback<Void> callback) {
        mockWorkspaces.removeIf(w -> w.getWorkspaceId() != null && w.getWorkspaceId().equals(workspaceId));
        mockMemberships.removeIf(m -> m.getWorkspaceId() != null && m.getWorkspaceId().equals(workspaceId));
        workspacesLiveData.postValue(new ArrayList<>(mockWorkspaces));

        if (isFirebaseAvailable()) {
            firestore.collection("workspaces").document(workspaceId)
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

    public void addMembership(Membership membership, DataCallback<Membership> callback) {
        if (membership.getMembershipId() == null || membership.getMembershipId().isEmpty()) {
            membership.setMembershipId("mem_" + System.currentTimeMillis());
        }
        if (membership.getJoinedAt() == 0) {
            membership.setJoinedAt(System.currentTimeMillis());
        }

        mockMemberships.add(membership);

        if (isFirebaseAvailable()) {
            firestore.collection("memberships").document(membership.getMembershipId())
                    .set(membership)
                    .addOnSuccessListener(aVoid -> {
                        if (callback != null) callback.onSuccess(membership);
                    })
                    .addOnFailureListener(e -> {
                        if (callback != null) callback.onSuccess(membership);
                    });
        } else {
            if (callback != null) callback.onSuccess(membership);
        }
    }

    public void getMembershipsForWorkspace(String workspaceId, DataCallback<List<Membership>> callback) {
        if (isFirebaseAvailable()) {
            firestore.collection("memberships")
                    .whereEqualTo("workspaceId", workspaceId)
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        List<Membership> list = new ArrayList<>();
                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            list.add(doc.toObject(Membership.class));
                        }
                        if (list.isEmpty()) {
                            list = filterMockMembershipsByWorkspace(workspaceId);
                        }
                        if (callback != null) callback.onSuccess(list);
                    })
                    .addOnFailureListener(e -> {
                        if (callback != null) callback.onSuccess(filterMockMembershipsByWorkspace(workspaceId));
                    });
        } else {
            if (callback != null) callback.onSuccess(filterMockMembershipsByWorkspace(workspaceId));
        }
    }

    public void getMembershipsForUser(String userId, DataCallback<List<Membership>> callback) {
        if (isFirebaseAvailable()) {
            firestore.collection("memberships")
                    .whereEqualTo("userId", userId)
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        List<Membership> list = new ArrayList<>();
                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            list.add(doc.toObject(Membership.class));
                        }
                        if (list.isEmpty()) {
                            list = filterMockMembershipsByUser(userId);
                        }
                        if (callback != null) callback.onSuccess(list);
                    })
                    .addOnFailureListener(e -> {
                        if (callback != null) callback.onSuccess(filterMockMembershipsByUser(userId));
                    });
        } else {
            if (callback != null) callback.onSuccess(filterMockMembershipsByUser(userId));
        }
    }

    public void removeMembership(String membershipId, DataCallback<Void> callback) {
        mockMemberships.removeIf(m -> m.getMembershipId() != null && m.getMembershipId().equals(membershipId));

        if (isFirebaseAvailable()) {
            firestore.collection("memberships").document(membershipId)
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

    private List<Membership> filterMockMembershipsByWorkspace(String workspaceId) {
        List<Membership> result = new ArrayList<>();
        for (Membership m : mockMemberships) {
            if (m.getWorkspaceId() != null && m.getWorkspaceId().equals(workspaceId)) {
                result.add(m);
            }
        }
        return result;
    }

    private List<Membership> filterMockMembershipsByUser(String userId) {
        List<Membership> result = new ArrayList<>();
        for (Membership m : mockMemberships) {
            if (m.getUserId() != null && m.getUserId().equals(userId)) {
                result.add(m);
            }
        }
        return result;
    }
}
