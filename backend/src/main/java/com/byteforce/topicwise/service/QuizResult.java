package com.byteforce.topicwise.service;

import com.byteforce.topicwise.model.ApiQuestionResponse;
import java.util.List;

/** Questions plus where they came from: "gemini" (AI generated) or "offline" (built-in question bank). */
public record QuizResult(List<ApiQuestionResponse.Question> questions, String source, String notice) {
}
