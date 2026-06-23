package com.byteforce.topicwise.service;

import com.byteforce.topicwise.model.ApiQuestionResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ExternalQuizFetcherService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${gemini.api.key:YOUR_API_KEY_HERE}")
    private String geminiApiKey;

    @Autowired
    public ExternalQuizFetcherService(RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    public List<ApiQuestionResponse.Question> fetchDynamicQuestions(String topic, int amount) {
        if (geminiApiKey == null || geminiApiKey.equals("YOUR_API_KEY_HERE") || geminiApiKey.trim().isEmpty()) {
            System.out.println("Gemini API Key is not set or is generic. Falling back to offline DB for topic: " + topic);
            
            // INJECTED DEBUGGING: If the properties file isn't loaded by Spring, tell the user directly on the frontend.
            ApiQuestionResponse.Question authError = new ApiQuestionResponse.Question();
            authError.setCategory("DEBUG_ERROR");
            authError.setType("multiple");
            authError.setDifficulty("Expert");
            authError.setQuestion("CRITICAL SYSTEM ERROR: API Key Missing! Java Runtime thinks the API Key is: " + geminiApiKey);
            authError.setCorrect_answer("Restart Your Server");
            authError.setIncorrect_answers(java.util.Arrays.asList("Error", "Error", "Error"));
            authError.setExplanation("The API key was completely missing inside the Java Runtime! Please strictly click 'Rebuild Project' and fully Restart the server.");
            
            return java.util.Collections.singletonList(authError);
        }

        System.out.println("Attempting to generate highly specific questions from Google Gemini AI for topic: " + topic);
        int maxRetries = 3;
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                String url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" + geminiApiKey;

                String prompt = "Generate exactly " + amount + " high-level multiple choice questions on the extremely specific topic '" + topic + "'. Provide the answer strictly as a JSON array of objects. Each object must have the following keys: 'difficulty' (string), 'category' (string), 'question' (string), 'correct_answer' (string), 'incorrect_answers' (an array of exactly 3 strings), and 'explanation' (a detailed 2-3 sentence string). Do not include markdown formatting like ```json or any other text before or after the JSON array.";


                // Constructing request body for Gemini API natively
                Map<String, Object> textPart = new HashMap<>();
                textPart.put("text", prompt);
                
                Map<String, Object> partsMap = new HashMap<>();
                partsMap.put("parts", new Object[]{textPart});
                
                Map<String, Object> requestBody = new HashMap<>();
                requestBody.put("contents", new Object[]{partsMap});

                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

                String responseString = restTemplate.postForObject(url, entity, String.class);
                if (responseString != null) {
                    return parseGeminiResponse(responseString);
                }
            } catch (Exception e) {
                System.err.println("Gemini API attempt " + attempt + " failed: " + e.getMessage());
                if (attempt == maxRetries) {
                    e.printStackTrace();

                    // INJECTED DEBUGGING: If the AI crashes permanently, we send the exact crash log directly to the user's frontend UI
                    ApiQuestionResponse.Question errorQuestion = new ApiQuestionResponse.Question();
                    errorQuestion.setCategory("DEBUG_ERROR");
                    errorQuestion.setType("multiple");
                    errorQuestion.setDifficulty("Expert");
                    errorQuestion.setQuestion("CRITICAL SYSTEM ERROR: API Servers Overloaded! " + e.getMessage());
                    errorQuestion.setCorrect_answer("Wait a moment and try again.");
                    errorQuestion.setIncorrect_answers(java.util.Arrays.asList("Error", "Error", "Error"));
                    errorQuestion.setExplanation("Google's Free AI servers are completely slammed right now. We tried 3 times and failed! Try clicking 'Next Question' or searching again in a few seconds.");

                    return java.util.Collections.singletonList(errorQuestion);
                }
                
                try {
                    Thread.sleep(1500); // Wait 1.5 seconds before retrying to allow Google's servers to recover
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                }
            }
        }
        return null;
    }

    private List<ApiQuestionResponse.Question> parseGeminiResponse(String responseBody) throws JsonProcessingException {
        JsonNode rootNode = objectMapper.readTree(responseBody);
        JsonNode candidates = rootNode.path("candidates");
        if (candidates.isArray() && candidates.size() > 0) {
            JsonNode textNode = candidates.get(0).path("content").path("parts").get(0).path("text");
            String jsonArrayString = textNode.asText().trim();
            
            // Bulletproof cleanup: Extract only the valid JSON structural array
            int startIndex = jsonArrayString.indexOf("[");
            int endIndex = jsonArrayString.lastIndexOf("]");
            if (startIndex != -1 && endIndex != -1 && endIndex > startIndex) {
                jsonArrayString = jsonArrayString.substring(startIndex, endIndex + 1);
            }
            
            return objectMapper.readValue(jsonArrayString, new TypeReference<List<ApiQuestionResponse.Question>>() {});
        }
        return null;
    }
}
