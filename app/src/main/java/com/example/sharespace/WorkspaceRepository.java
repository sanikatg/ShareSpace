package com.example.sharespace;

import com.google.firebase.firestore.AggregateSource;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.WriteBatch;
import java.util.HashMap;
import java.util.Map;

public class WorkspaceRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    // Every workspace the user belongs to, with member and task counts, sorted by name
    public void loadMyWorkspaces(String uid, RepoCallback<List<Workspace>> cb) {
        db.collection("memberships").whereEqualTo("userId", uid).get()
                .addOnSuccessListener(snap -> {
                    List<DocumentSnapshot> docs = snap.getDocuments();
                    List<Workspace> result = new ArrayList<>();
                    if (docs.isEmpty()) {
                        cb.onSuccess(result);
                        return;
                    }

                    int[] remaining = {docs.size()};
                    boolean[] failed = {false};

                    // Called once per workspace, when its details are ready
                    Consumer<Workspace> onOne = workspace -> {
                        if (failed[0]) return;
                        if (workspace != null) result.add(workspace);
                        if (--remaining[0] == 0) {
                            result.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
                            cb.onSuccess(result);
                        }
                    };
                    // If any part fails, the whole load fails once (no half-empty screen)
                    Consumer<Exception> onFail = e -> {
                        if (failed[0]) return;
                        failed[0] = true;
                        cb.onError(e);
                    };

                    for (DocumentSnapshot m : docs) {
                        String workspaceId = m.getString("workspaceId");
                        if (workspaceId == null) {
                            onOne.accept(null);
                            continue;
                        }
                        loadOne(workspaceId, onOne, onFail);
                    }
                })
                .addOnFailureListener(cb::onError);
    }

    // Creates the workspace and makes the creator its Admin, in a single batch
    public void createWorkspace(String uid, String name, String description, String type,
                                RepoCallback<String> cb) {
        DocumentReference wsRef = db.collection("workspaces").document();
        String workspaceId = wsRef.getId();

        Map<String, Object> workspace = new HashMap<>();
        workspace.put("workspaceId", workspaceId);
        workspace.put("workspaceName", name);
        workspace.put("description", description);
        workspace.put("workspaceType", type);
        workspace.put("createdBy", uid);
        workspace.put("createdAt", FieldValue.serverTimestamp());

        String membershipId = workspaceId + "_" + uid;
        Map<String, Object> membership = new HashMap<>();
        membership.put("membershipId", membershipId);
        membership.put("workspaceId", workspaceId);
        membership.put("userId", uid);
        membership.put("role", "ADMIN");
        membership.put("joinedAt", FieldValue.serverTimestamp());

        WriteBatch batch = db.batch();
        batch.set(wsRef, workspace);
        batch.set(db.collection("memberships").document(membershipId), membership);

        batch.commit()
                .addOnSuccessListener(a -> cb.onSuccess(workspaceId))
                .addOnFailureListener(cb::onError);
    }

    // Deletes a workspace and everything inside it. Admin only (enforced by the rules).
    public void deleteWorkspace(String workspaceId, String myUid, RepoCallback<Void> cb) {
        Consumer<Exception> fail = cb::onError;

        // 1. All tasks
        db.collection("tasks").whereEqualTo("workspaceId", workspaceId).get()
                .addOnSuccessListener(taskSnap -> deleteInBatches(refsOf(taskSnap.getDocuments()), () ->

                        // 2. Every membership except mine
                        db.collection("memberships").whereEqualTo("workspaceId", workspaceId).get()
                                .addOnSuccessListener(memSnap -> {
                                    List<DocumentReference> others = new ArrayList<>();
                                    for (DocumentSnapshot m : memSnap.getDocuments()) {
                                        if (!myUid.equals(m.getString("userId"))) {
                                            others.add(m.getReference());
                                        }
                                    }
                                    deleteInBatches(others, () ->

                                            // 3. The workspace itself, then 4. my own membership last
                                            db.collection("workspaces").document(workspaceId).delete()
                                                    .addOnSuccessListener(a -> db.collection("memberships")
                                                            .document(workspaceId + "_" + myUid).delete()
                                                            .addOnSuccessListener(b -> cb.onSuccess(null))
                                                            .addOnFailureListener(cb::onError))
                                                    .addOnFailureListener(cb::onError), fail);
                                })
                                .addOnFailureListener(cb::onError), fail))
                .addOnFailureListener(cb::onError);
    }

    private List<DocumentReference> refsOf(List<DocumentSnapshot> docs) {
        List<DocumentReference> refs = new ArrayList<>();
        for (DocumentSnapshot d : docs) refs.add(d.getReference());
        return refs;
    }

    // Deletes in chunks of 400 (a batch can hold at most 500 writes)
    private void deleteInBatches(List<DocumentReference> refs, Runnable onDone,
                                 Consumer<Exception> onFail) {
        if (refs.isEmpty()) {
            onDone.run();
            return;
        }
        int end = Math.min(400, refs.size());
        WriteBatch batch = db.batch();
        for (DocumentReference r : refs.subList(0, end)) batch.delete(r);
        batch.commit()
                .addOnSuccessListener(a -> deleteInBatches(
                        new ArrayList<>(refs.subList(end, refs.size())), onDone, onFail))
                .addOnFailureListener(onFail::accept);
    }

    private void loadOne(String workspaceId, Consumer<Workspace> onDone, Consumer<Exception> onFail) {
        db.collection("workspaces").document(workspaceId).get()
                .addOnSuccessListener(doc -> {
                    String name = doc.exists() ? doc.getString("workspaceName") : null;
                    if (name == null) {
                        onDone.accept(null);
                        return;
                    }
                    db.collection("memberships").whereEqualTo("workspaceId", workspaceId)
                            .count().get(AggregateSource.SERVER)
                            .addOnSuccessListener(members ->
                                    db.collection("tasks").whereEqualTo("workspaceId", workspaceId)
                                            .count().get(AggregateSource.SERVER)
                                            .addOnSuccessListener(tasks -> onDone.accept(
                                                    new Workspace(workspaceId, name,
                                                            (int) members.getCount(),
                                                            (int) tasks.getCount())))
                                            .addOnFailureListener(onFail::accept))
                            .addOnFailureListener(onFail::accept);
                })
                .addOnFailureListener(onFail::accept);
    }
}