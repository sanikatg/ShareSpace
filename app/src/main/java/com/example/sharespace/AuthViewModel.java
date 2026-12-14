package com.example.sharespace;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class AuthViewModel extends ViewModel {

    private final AuthRepository repo = new AuthRepository();

    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> authenticated = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final MutableLiveData<String> message = new MutableLiveData<>();

    public LiveData<Boolean> isLoading() { return loading; }
    public LiveData<Boolean> isAuthenticated() { return authenticated; }
    public LiveData<String> getError() { return error; }
    public LiveData<String> getMessage() { return message; }
    public void clearError() { error.setValue(null); }
    public void clearMessage() { message.setValue(null); }

    public void login(String email, String password) {
        loading.setValue(true);
        repo.login(email, password, result());
    }

    public void register(String name, String email, String password) {
        loading.setValue(true);
        repo.register(name, email, password, result());
    }

    public void resetPassword(String email) {
        repo.sendPasswordReset(email, new RepoCallback<Void>() {
            @Override
            public void onSuccess(Void r) {
                message.setValue("Password reset email sent");
            }

            @Override
            public void onError(Exception e) {
                error.setValue(ErrorUtils.friendly(e));
            }
        });
    }

    // Shared by login and register: success means the user is now signed in
    private RepoCallback<Void> result() {
        return new RepoCallback<Void>() {
            @Override
            public void onSuccess(Void r) {
                loading.setValue(false);
                authenticated.setValue(true);
            }

            @Override
            public void onError(Exception e) {
                loading.setValue(false);
                error.setValue(ErrorUtils.friendly(e));
            }
        };
    }
}
