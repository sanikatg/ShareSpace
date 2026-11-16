package com.example.sharespace.repository;

import android.content.Context;
import android.content.SharedPreferences;

public class PreferenceManager {
    private static final String PREF_NAME = "ShareSpacePrefs";
    private static final String KEY_ACTIVE_WORKSPACE_ID = "active_workspace_id";
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USER_EMAIL = "user_email";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_AUTH_TOKEN = "auth_token";

    private static PreferenceManager instance;
    private final SharedPreferences prefs;

    private PreferenceManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static synchronized PreferenceManager getInstance(Context context) {
        if (instance == null) {
            instance = new PreferenceManager(context);
        }
        return instance;
    }

    public void setActiveWorkspaceId(String workspaceId) {
        prefs.edit().putString(KEY_ACTIVE_WORKSPACE_ID, workspaceId).apply();
    }

    public String getActiveWorkspaceId() {
        return prefs.getString(KEY_ACTIVE_WORKSPACE_ID, null);
    }

    public void setThemeMode(String themeMode) {
        prefs.edit().putString(KEY_THEME_MODE, themeMode).apply();
    }

    public String getThemeMode() {
        return prefs.getString(KEY_THEME_MODE, "SYSTEM");
    }

    public void setUserCredentials(String userId, String email, String name, String token) {
        prefs.edit()
                .putString(KEY_USER_ID, userId)
                .putString(KEY_USER_EMAIL, email)
                .putString(KEY_USER_NAME, name)
                .putString(KEY_AUTH_TOKEN, token)
                .apply();
    }

    public String getUserId() {
        return prefs.getString(KEY_USER_ID, null);
    }

    public String getUserEmail() {
        return prefs.getString(KEY_USER_EMAIL, null);
    }

    public String getUserName() {
        return prefs.getString(KEY_USER_NAME, null);
    }

    public String getAuthToken() {
        return prefs.getString(KEY_AUTH_TOKEN, null);
    }

    public boolean isLoggedIn() {
        String userId = getUserId();
        return userId != null && !userId.trim().isEmpty();
    }

    public void clearUserCredentials() {
        prefs.edit()
                .remove(KEY_USER_ID)
                .remove(KEY_USER_EMAIL)
                .remove(KEY_USER_NAME)
                .remove(KEY_AUTH_TOKEN)
                .remove(KEY_ACTIVE_WORKSPACE_ID)
                .apply();
    }
}
