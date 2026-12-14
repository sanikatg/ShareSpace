package com.example.sharespace;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class AuthRepository {

    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public boolean isLoggedIn() {
        return auth.getCurrentUser() != null;
    }

    public String getUid() {
        FirebaseUser user = auth.getCurrentUser();
        return user == null ? null : user.getUid();
    }

    public String getEmail() {
        FirebaseUser user = auth.getCurrentUser();
        return user == null || user.getEmail() == null ? "" : user.getEmail();
    }

    // Full name, or an empty string if none is saved
    public String getFullName() {
        FirebaseUser user = auth.getCurrentUser();
        return user == null || user.getDisplayName() == null ? "" : user.getDisplayName();
    }

    public String getFirstName() {
        String name = getFullName();
        return name.isEmpty() ? "there" : name.split(" ")[0];
    }

    public String getDisplayName() {
        String name = getFullName();
        return name.isEmpty() ? "Someone" : name;
    }

    public void login(String email, String password, RepoCallback<Void> cb) {
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> cb.onSuccess(null))
                .addOnFailureListener(cb::onError);
    }

    // Creates the account, saves the name on it, then saves a profile in the USERS collection
    public void register(String name, String email, String password, RepoCallback<Void> cb) {
        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    FirebaseUser user = result.getUser();
                    UserProfileChangeRequest request = new UserProfileChangeRequest.Builder()
                            .setDisplayName(name).build();
                    user.updateProfile(request).addOnCompleteListener(task ->
                            saveProfile(user, name, email, cb));
                })
                .addOnFailureListener(cb::onError);
    }

    private void saveProfile(FirebaseUser user, String name, String email, RepoCallback<Void> cb) {
        Map<String, Object> data = new HashMap<>();
        data.put("userId", user.getUid());
        data.put("name", name);
        data.put("email", email.toLowerCase()); // Add Member searches by lowercase email
        data.put("profileImage", "");
        data.put("createdAt", FieldValue.serverTimestamp());

        db.collection("users").document(user.getUid()).set(data)
                .addOnCompleteListener(task -> cb.onSuccess(null));
    }

    public void sendPasswordReset(String email, RepoCallback<Void> cb) {
        auth.sendPasswordResetEmail(email)
                .addOnSuccessListener(a -> cb.onSuccess(null))
                .addOnFailureListener(cb::onError);
    }

    public void logout() {
        auth.signOut();
    }
}