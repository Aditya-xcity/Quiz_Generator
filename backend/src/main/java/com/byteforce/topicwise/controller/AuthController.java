package com.byteforce.topicwise.controller;

import com.byteforce.topicwise.model.AuthRequest;
import com.byteforce.topicwise.model.AuthResponse;
import com.byteforce.topicwise.model.User;
import com.byteforce.topicwise.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    @Autowired
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody AuthRequest request) {
        User user = authService.login(request.getUsername(), request.getPassword());
        if (user != null) {
            return ResponseEntity.ok(new AuthResponse(true, "Login successful", user));
        }
        return ResponseEntity.status(401).body(new AuthResponse(false, "Invalid credentials", null));
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody AuthRequest request) {
        boolean success = authService.register(request.getUsername(), request.getPassword(), request.getRole());
        if (success) {
            User newUser = authService.login(request.getUsername(), request.getPassword());
            return ResponseEntity.ok(new AuthResponse(true, "Registration successful", newUser));
        }
        return ResponseEntity.status(400).body(new AuthResponse(false, "Username already exists", null));
    }
}
