package com.byteforce.topicwise.model;

import lombok.Data;

@Data
public class User {
    private String username;
    private String password;
    private String role; // "ADMIN" or "STUDENT"
    
    public User() {}
    
    public User(String username, String password, String role) {
        this.username = username;
        this.password = password;
        this.role = role;
    }
}
