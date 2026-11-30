package com.college.chat.dto;

import com.college.chat.model.User;

public class AuthResponse {
    private String token;
    private User user;
    private boolean activeSessionWarning;
    private String message;

    public AuthResponse() {}

    public AuthResponse(String token, User user, boolean activeSessionWarning, String message) {
        this.token = token;
        this.user = user;
        this.activeSessionWarning = activeSessionWarning;
        this.message = message;
    }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public boolean isActiveSessionWarning() { return activeSessionWarning; }
    public void setActiveSessionWarning(boolean activeSessionWarning) { this.activeSessionWarning = activeSessionWarning; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
