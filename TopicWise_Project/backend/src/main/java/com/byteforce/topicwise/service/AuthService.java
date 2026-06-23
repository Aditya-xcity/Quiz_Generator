package com.byteforce.topicwise.service;

import com.byteforce.topicwise.model.User;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class AuthService {
    
    // In-memory mock database for users
    private final Map<String, User> userDatabase = new HashMap<>();

    public AuthService() {
        // Pre-populate some users
        userDatabase.put("admin", new User("admin", "admin123", "ADMIN"));
        userDatabase.put("student", new User("student", "pass", "STUDENT"));
    }

    public User login(String username, String password) {
        User user = userDatabase.get(username);
        if (user != null && user.getPassword().equals(password)) {
            return user;
        }
        return null;
    }

    public boolean register(String username, String password, String role) {
        if (userDatabase.containsKey(username)) {
            return false;
        }
        String assignedRole = (role != null && role.equalsIgnoreCase("ADMIN")) ? "ADMIN" : "STUDENT";
        userDatabase.put(username, new User(username, password, assignedRole));
        return true;
    }
}
