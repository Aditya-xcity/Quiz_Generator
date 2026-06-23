package com.byteforce.topicwise.model;

import lombok.Data;

@Data
public class AuthResponse {
    private boolean success;
    private String message;
    private User user;
    
    public AuthResponse(boolean success, String message, User user) {
        this.success = success;
        this.message = message;
        this.user = user;
    }
}
