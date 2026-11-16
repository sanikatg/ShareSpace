package com.example.sharespace;

public class Member {
    private final String name;
    private final String role; // Admin or Member

    public Member(String name, String role) {
        this.name = name;
        this.role = role;
    }

    public String getName() { return name; }
    public String getRole() { return role; }
}