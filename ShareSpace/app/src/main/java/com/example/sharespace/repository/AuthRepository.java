package com.example.sharespace.repository;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.sharespace.model.User;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class AuthRepository {
    private static AuthRepository instance;

    private final Context context;
    private final PreferenceManager preferenceManager;
    private final MutableLiveData<User> currentUserLiveData = new MutableLiveData<>();
    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore firestore;
    private User fallbackUser;

    private AuthRepository(Context context) {
        this.context = context.getApplicationContext();
        this.preferenceManager = PreferenceManager.getInstance(this.context);
        initFirebase();
        loadSessionState();
    }

    public static synchronized AuthRepository getInstance(Context context) {
        if (instance == null) {
            instance = new AuthRepository(context);
        }
        return instance;
    }

    private void initFirebase() {
        try {
            if (!FirebaseApp.getApps(context).isEmpty()) {
                firebaseAuth = FirebaseAuth.getInstance();
                firestore = FirebaseFirestore.getInstance();
            }
        } catch (Exception e) {
            firebaseAuth = null;
            firestore = null;
        }
    }

    private boolean isFirebaseAvailable() {
        return firebaseAuth != null && firestore != null;
    }

    private void loadSessionState() {
        if (isFirebaseAvailable()) {
            FirebaseUser firebaseUser = firebaseAuth.getCurrentUser();
            if (firebaseUser != null) {
                fetchFirestoreUser(firebaseUser.getUid(), new DataCallback<User>() {
                    @Override
                    public void onSuccess(User user) {
                        if (user != null) {
                            fallbackUser = user;
                            preferenceManager.setUserCredentials(user.getUserId(), user.getEmail(), user.getName(), "firebase_token");
                            currentUserLiveData.postValue(user);
                        } else {
                            createFallbackFromFirebaseUser(firebaseUser);
                        }
                    }

                    @Override
                    public void onError(Exception e) {
                        createFallbackFromFirebaseUser(firebaseUser);
                    }
                });
                return;
            }
        }

        // Fallback / SharedPreference session restoration
        if (preferenceManager.isLoggedIn()) {
            String userId = preferenceManager.getUserId();
            String email = preferenceManager.getUserEmail();
            String name = preferenceManager.getUserName();
            if (name == null || name.isEmpty()) {
                name = "ShareSpace User";
            }
            fallbackUser = new User(userId, name, email, "", System.currentTimeMillis());
            currentUserLiveData.postValue(fallbackUser);
        } else {
            currentUserLiveData.postValue(null);
        }
    }

    private void createFallbackFromFirebaseUser(FirebaseUser firebaseUser) {
        String name = firebaseUser.getDisplayName();
        if (name == null || name.isEmpty()) {
            name = firebaseUser.getEmail() != null ? firebaseUser.getEmail().split("@")[0] : "ShareSpace User";
        }
        User user = new User(firebaseUser.getUid(), name, firebaseUser.getEmail(), "", System.currentTimeMillis());
        fallbackUser = user;
        preferenceManager.setUserCredentials(user.getUserId(), user.getEmail(), user.getName(), "firebase_token");
        currentUserLiveData.postValue(user);
    }

    public LiveData<User> getCurrentUserLiveData() {
        return currentUserLiveData;
    }

    public User getCurrentUser() {
        User user = currentUserLiveData.getValue();
        if (user != null) {
            return user;
        }
        return fallbackUser;
    }

    public boolean isLoggedIn() {
        if (isFirebaseAvailable() && firebaseAuth.getCurrentUser() != null) {
            return true;
        }
        return preferenceManager.isLoggedIn() || fallbackUser != null;
    }

    public void signUp(String email, String password, String name, DataCallback<User> callback) {
        if (isFirebaseAvailable()) {
            firebaseAuth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful() && task.getResult() != null && task.getResult().getUser() != null) {
                            FirebaseUser firebaseUser = task.getResult().getUser();
                            User user = new User(firebaseUser.getUid(), name, email, "", System.currentTimeMillis());

                            firestore.collection("users").document(user.getUserId())
                                    .set(user)
                                    .addOnSuccessListener(aVoid -> {
                                        fallbackUser = user;
                                        preferenceManager.setUserCredentials(user.getUserId(), user.getEmail(), user.getName(), "token");
                                        currentUserLiveData.postValue(user);
                                        if (callback != null) callback.onSuccess(user);
                                    })
                                    .addOnFailureListener(e -> {
                                        // Still set local session if firestore fails
                                        fallbackUser = user;
                                        preferenceManager.setUserCredentials(user.getUserId(), user.getEmail(), user.getName(), "token");
                                        currentUserLiveData.postValue(user);
                                        if (callback != null) callback.onSuccess(user);
                                    });
                        } else {
                            // Fallback to local session on auth failure/offline
                            createLocalUserSession(email, name, callback);
                        }
                    });
        } else {
            createLocalUserSession(email, name, callback);
        }
    }

    public void signIn(String email, String password, DataCallback<User> callback) {
        if (isFirebaseAvailable()) {
            firebaseAuth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful() && task.getResult() != null && task.getResult().getUser() != null) {
                            String userId = task.getResult().getUser().getUid();
                            fetchFirestoreUser(userId, new DataCallback<User>() {
                                @Override
                                public void onSuccess(User user) {
                                    if (user == null) {
                                        String fallbackName = email.contains("@") ? email.split("@")[0] : "User";
                                        user = new User(userId, fallbackName, email, "", System.currentTimeMillis());
                                    }
                                    fallbackUser = user;
                                    preferenceManager.setUserCredentials(user.getUserId(), user.getEmail(), user.getName(), "token");
                                    currentUserLiveData.postValue(user);
                                    if (callback != null) callback.onSuccess(user);
                                }

                                @Override
                                public void onError(Exception e) {
                                    String fallbackName = email.contains("@") ? email.split("@")[0] : "User";
                                    User user = new User(userId, fallbackName, email, "", System.currentTimeMillis());
                                    fallbackUser = user;
                                    preferenceManager.setUserCredentials(user.getUserId(), user.getEmail(), user.getName(), "token");
                                    currentUserLiveData.postValue(user);
                                    if (callback != null) callback.onSuccess(user);
                                }
                            });
                        } else {
                            createLocalUserSession(email, null, callback);
                        }
                    });
        } else {
            createLocalUserSession(email, null, callback);
        }
    }

    private void createLocalUserSession(String email, String name, DataCallback<User> callback) {
        String userId = "usr_" + System.currentTimeMillis();
        if (name == null || name.isEmpty()) {
            name = email != null && email.contains("@") ? email.split("@")[0] : "ShareSpace User";
        }
        User user = new User(userId, name, email, "", System.currentTimeMillis());
        fallbackUser = user;
        preferenceManager.setUserCredentials(user.getUserId(), user.getEmail(), user.getName(), "local_token");
        currentUserLiveData.postValue(user);
        if (callback != null) {
            callback.onSuccess(user);
        }
    }

    public void signOut() {
        if (isFirebaseAvailable()) {
            try {
                firebaseAuth.signOut();
            } catch (Exception ignored) {}
        }
        fallbackUser = null;
        preferenceManager.clearUserCredentials();
        currentUserLiveData.postValue(null);
    }

    public void fetchFirestoreUser(String userId, DataCallback<User> callback) {
        if (isFirebaseAvailable()) {
            firestore.collection("users").document(userId)
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            User user = documentSnapshot.toObject(User.class);
                            if (callback != null) callback.onSuccess(user);
                        } else {
                            if (callback != null) callback.onSuccess(null);
                        }
                    })
                    .addOnFailureListener(e -> {
                        if (callback != null) callback.onError(e);
                    });
        } else {
            if (fallbackUser != null && fallbackUser.getUserId().equals(userId)) {
                if (callback != null) callback.onSuccess(fallbackUser);
            } else {
                if (callback != null) callback.onSuccess(null);
            }
        }
    }
}
