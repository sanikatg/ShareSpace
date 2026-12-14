package com.example.sharespace;

// Repositories use this to hand a result (or an error) back to a ViewModel
public interface RepoCallback<T> {
    void onSuccess(T result);
    void onError(Exception e);
}