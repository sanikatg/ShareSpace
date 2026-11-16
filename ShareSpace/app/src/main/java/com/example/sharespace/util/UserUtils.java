package com.example.sharespace.util;

import android.content.Context;

import com.example.sharespace.model.User;
import com.example.sharespace.repository.AuthRepository;

public class UserUtils {

    public static String getUserDisplayName(Context context, String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            return "Unassigned";
        }
        AuthRepository authRepo = AuthRepository.getInstance(context);
        User currentUser = authRepo.getCurrentUser();
        if (currentUser != null && currentUser.getUserId() != null && currentUser.getUserId().equals(userId)) {
            return currentUser.getName() + " (You)";
        }
        switch (userId) {
            case "usr_demo":
                return "Demo User";
            case "usr_alice":
                return "Alice Johnson";
            case "usr_bob":
                return "Bob Smith";
            case "usr_charlie":
                return "Charlie Davis";
            default:
                return "User (" + userId + ")";
        }
    }

    public static String getUserEmail(Context context, String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            return "";
        }
        AuthRepository authRepo = AuthRepository.getInstance(context);
        User currentUser = authRepo.getCurrentUser();
        if (currentUser != null && currentUser.getUserId() != null && currentUser.getUserId().equals(userId)) {
            return currentUser.getEmail() != null ? currentUser.getEmail() : "you@sharespace.com";
        }
        switch (userId) {
            case "usr_demo":
                return "demo@sharespace.com";
            case "usr_alice":
                return "alice@sharespace.com";
            case "usr_bob":
                return "bob@sharespace.com";
            case "usr_charlie":
                return "charlie@sharespace.com";
            default:
                return userId + "@sharespace.com";
        }
    }

    public static String getUserInitials(String displayName) {
        if (displayName == null || displayName.trim().isEmpty()) return "U";
        String clean = displayName.replace("(You)", "").trim();
        String[] parts = clean.split("\\s+");
        if (parts.length >= 2 && !parts[0].isEmpty() && !parts[1].isEmpty()) {
            return (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase();
        } else if (parts.length >= 1 && parts[0].length() >= 2) {
            return parts[0].substring(0, 2).toUpperCase();
        } else if (parts.length >= 1 && !parts[0].isEmpty()) {
            return parts[0].substring(0, 1).toUpperCase();
        } else {
            return "U";
        }
    }
}
