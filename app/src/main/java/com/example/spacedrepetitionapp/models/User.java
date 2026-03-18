package com.example.spacedrepetitionapp.models;

import androidx.annotation.NonNull;

public class User {
    private String userId;
    private String username;
    private String password;
    private String email;
    private long lastSyncTime;
    private String token;

    public User() {
    }

    public User(String userId, String username, String password, String email, long lastSyncTime, String token) {
        this.userId = userId;
        this.username = username;
        this.password = password;
        this.email = email;
        this.lastSyncTime = lastSyncTime;
        this.token = token;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public long getLastSyncTime() {
        return lastSyncTime;
    }

    public void setLastSyncTime(long lastSyncTime) {
        this.lastSyncTime = lastSyncTime;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }
    @NonNull
    @Override
    public String toString() {
        return "User{" +
                "userId='" + userId + '\'' +
                ", username='" + username + '\'' +
                ", password='" + password + '\'' +
                ", email='" + email + '\'' +
                ", lastSyncTime=" + lastSyncTime +
                ", token='" + token + '\'' +
                '}';
    }
}
