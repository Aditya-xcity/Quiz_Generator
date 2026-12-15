package com.byteforce.topicwise.model;

import lombok.Data;
import java.util.List;

@Data
public class ApiQuestionResponse {
    private int response_code;
    private String topic_requested;
    private List<Question> results;
    private String source;   // "gemini" (AI generated) or "offline" (built-in question bank)
    private String notice;   // user-friendly explanation when offline questions are served

    @Data
    public static class Question {
        private String category;
        private String type;         // "multiple"
        private String difficulty;   // "Beginner", "Intermediate", "Expert"
        private String question;
        private String correct_answer;
        private List<String> incorrect_answers;
        private String explanation;  // Added for user post-quiz review
    }
}
