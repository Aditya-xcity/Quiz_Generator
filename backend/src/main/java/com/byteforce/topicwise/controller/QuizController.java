package com.byteforce.topicwise.controller;

import com.byteforce.topicwise.model.ApiQuestionResponse;
import com.byteforce.topicwise.service.QuestionBankService;
import com.byteforce.topicwise.service.QuizResult;
import com.byteforce.topicwise.service.AdminService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/quiz")
public class QuizController {

    private final QuestionBankService questionBankService;
    private final AdminService adminService;

    @Autowired
    public QuizController(QuestionBankService questionBankService, AdminService adminService) {
        this.questionBankService = questionBankService;
        this.adminService = adminService;
    }

    @GetMapping("/generate")
    public ResponseEntity<ApiQuestionResponse> generateQuiz(
            @RequestParam(defaultValue = "15") int amount,
            @RequestParam(required = true) String topic) {

        ApiQuestionResponse response = new ApiQuestionResponse();
        response.setResponse_code(0);
        response.setTopic_requested(topic);
        
        QuizResult result = questionBankService.getQuizForTopic(topic, amount);

        response.setResults(result.questions());
        response.setSource(result.source());
        response.setNotice(result.notice());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/link/{linkId}")
    public ResponseEntity<ApiQuestionResponse> getQuizByLink(@PathVariable String linkId) {
        var link = adminService.getLink(linkId);
        if (link == null) {
            return ResponseEntity.notFound().build();
        }
        ApiQuestionResponse response = new ApiQuestionResponse();
        response.setResponse_code(0);
        response.setTopic_requested(link.getTopic());
        
        // Fetch questions for this link topic
        QuizResult result = questionBankService.getQuizForTopic(link.getTopic(), 15);
        response.setResults(result.questions());
        response.setSource(result.source());
        response.setNotice(result.notice());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/ping")
    public String ping() {
        return "TopicWise Advanced Multidisciplinary Service DB Mode Active!";
    }
}
