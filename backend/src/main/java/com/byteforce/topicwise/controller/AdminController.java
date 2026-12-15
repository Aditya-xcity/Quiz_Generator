package com.byteforce.topicwise.controller;

import com.byteforce.topicwise.model.GeneratedLink;
import com.byteforce.topicwise.model.QuizScore;
import com.byteforce.topicwise.service.AdminService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    @Autowired
    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @PostMapping("/link/generate")
    public ResponseEntity<GeneratedLink> generateLink(@RequestParam String topic, @RequestParam String adminUsername) {
        GeneratedLink link = adminService.generateLink(topic, adminUsername);
        return ResponseEntity.ok(link);
    }

    @GetMapping("/links")
    public ResponseEntity<List<GeneratedLink>> getAllLinks() {
        return ResponseEntity.ok(adminService.getAllLinks());
    }

    @PostMapping("/score")
    public ResponseEntity<String> submitScore(@RequestBody QuizScore score) {
        adminService.saveScore(score);
        return ResponseEntity.ok("Score saved successfully");
    }

    @GetMapping("/leaderboard")
    public ResponseEntity<List<QuizScore>> getLeaderboard() {
        return ResponseEntity.ok(adminService.getLeaderboard());
    }
}
