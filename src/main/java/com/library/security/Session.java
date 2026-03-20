package com.library.security;

public class Session {
    private final String username;
    private final AuthService.Role role;

    public Session(String username, AuthService.Role role) {
        this.username = username;
        this.role = role;
    }

    public String getUsername() {
        return username;
    }

    public AuthService.Role getRole() {
        return role;
    }
}