package com.example.sharespace.repository;

public interface DataCallback<T> {
    void onSuccess(T data);
    void onError(Exception e);
}
