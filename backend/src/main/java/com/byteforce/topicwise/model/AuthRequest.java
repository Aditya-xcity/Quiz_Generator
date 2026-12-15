package com.byteforce.topicwise.model;

import lombok.Data;

@Data
public class AuthRequest {
    private String username;
    private String password;
    private String role; // Optional for register
}
