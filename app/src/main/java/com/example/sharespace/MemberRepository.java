package com.example.sharespace;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MemberRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    // Members of a workspace with their names: Admins first, then alphabetical
    public void loadMembers(String workspaceId, RepoCallback<List<Member>> cb) {
        db.collection("memberships").whereEqualTo("workspaceId", workspaceId).get()
                .addOnSuccessListener(snap -> {
                    List<DocumentSnapshot> docs = snap.getDocuments();
                    List<Member> result = new ArrayList<>();
                    if (docs.isEmpty()) {
                        cb.onSuccess(result);
                        return;
                    }

                    int[] remaining = {docs.size()};
                    for (DocumentSnapshot m : docs) {
                        String userId = m.getString("userId");
                        String role = m.getString("role");
                        if (userId == null) {
                            if (--remaining[0] == 0) finish(result, cb);
                            continue;
                        }
                        db.collection("users").document(userId).get().addOnCompleteListener(task -> {
                            String name = "Unknown";
                            if (task.isSuccessful() && task.getResult().exists()
                                    && task.getResult().getString("name") != null) {
                                name = task.getResult().getString("name");
                            }
                            result.add(new Member(userId, name,
                                    "ADMIN".equals(role) ? "Admin" : "Member"));
                            if (--remaining[0] == 0) finish(result, cb);
                        });
                    }
                })
                .addOnFailureListener(cb::onError);
    }

    private void finish(List<Member> result, RepoCallback<List<Member>> cb) {
        result.sort((a, b) -> {
            if (a.getRole().equals(b.getRole())) return a.getName().compareToIgnoreCase(b.getName());
            return a.getRole().equals("Admin") ? -1 : 1;
        });
        cb.onSuccess(result);
    }

    // Adds an existing ShareSpace user, found by the email they registered with
    public void addMemberByEmail(String workspaceId, String email, RepoCallback<Void> cb) {
        db.collection("users").whereEqualTo("email", email).limit(1).get()
                .addOnSuccessListener(snap -> {
                    if (snap.isEmpty()) {
                        cb.onError(new UserMessageException(
                                "No ShareSpace account with that email. Ask them to register first."));
                        return;
                    }
                    String userId = snap.getDocuments().get(0).getId(); // user document id = uid
                    String membershipId = workspaceId + "_" + userId;

                    db.collection("memberships").document(membershipId).get()
                            .addOnSuccessListener(existing -> {
                                if (existing.exists()) {
                                    cb.onError(new UserMessageException(
                                            "Already a member of this workspace"));
                                    return;
                                }
                                Map<String, Object> membership = new HashMap<>();
                                membership.put("membershipId", membershipId);
                                membership.put("workspaceId", workspaceId);
                                membership.put("userId", userId);
                                membership.put("role", "MEMBER");
                                membership.put("joinedAt", FieldValue.serverTimestamp());

                                db.collection("memberships").document(membershipId).set(membership)
                                        .addOnSuccessListener(a -> cb.onSuccess(null))
                                        .addOnFailureListener(cb::onError);
                            })
                            .addOnFailureListener(cb::onError);
                })
                .addOnFailureListener(cb::onError);
    }

    public void removeMember(String workspaceId, String userId, RepoCallback<Void> cb) {
        db.collection("memberships").document(workspaceId + "_" + userId).delete()
                .addOnSuccessListener(a -> cb.onSuccess(null))
                .addOnFailureListener(cb::onError);
    }
}