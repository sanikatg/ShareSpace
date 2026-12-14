package com.example.sharespace;

// An error whose message is already written for the user
public class UserMessageException extends Exception {
    public UserMessageException(String message) {
        super(message);
    }
}