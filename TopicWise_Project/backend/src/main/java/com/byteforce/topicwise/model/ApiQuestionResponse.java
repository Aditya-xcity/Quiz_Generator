package com.byteforce.topicwise.model;

import lombok.Data;
import java.util.List;

@Data
public class ApiQuestionResponse {
    private int response_code;
    private String topic_requested;
    private List<Question> results;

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
