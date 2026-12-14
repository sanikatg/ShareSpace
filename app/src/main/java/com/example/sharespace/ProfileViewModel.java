package com.example.sharespace;

import androidx.lifecycle.ViewModel;

public class ProfileViewModel extends ViewModel {

    private final AuthRepository authRepo = new AuthRepository();

    public String getName() {
        String name = authRepo.getFullName();
        return name.isEmpty() ? "User" : name;
    }

    public String getEmail() {
        return authRepo.getEmail();
    }

    public void logout() {
        authRepo.logout();
    }
}