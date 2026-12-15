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
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ExternalQuizFetcherService {

    private static final String GEMINI_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent";

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    // Resolved from the GEMINI_API_KEY environment variable or backend/config/secrets.properties.
    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    @Autowired
    public ExternalQuizFetcherService(RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    /**
     * Generates questions with Gemini.
     *
     * @throws GeminiUnavailableException with a user-safe message when generation is not possible
     *         (missing/invalid key, rate limit, server or network failure, unusable response).
     */
    public List<ApiQuestionResponse.Question> fetchDynamicQuestions(String topic, int amount) {
        if (geminiApiKey == null || geminiApiKey.isBlank() || geminiApiKey.equals("YOUR_GEMINI_API_KEY")) {
            throw new GeminiUnavailableException("AI question generation is not configured (no Gemini API key). Showing offline questions instead.");
        }

        String prompt = "Generate exactly " + amount + " high-level multiple choice questions on the extremely specific topic '" + topic + "'. Provide the answer strictly as a JSON array of objects. Each object must have the following keys: 'difficulty' (string), 'category' (string), 'question' (string), 'correct_answer' (string), 'incorrect_answers' (an array of exactly 3 strings), and 'explanation' (a detailed 2-3 sentence string). Do not include markdown formatting like ```json or any other text before or after the JSON array.";

        // Constructing request body for Gemini API natively
        Map<String, Object> textPart = new HashMap<>();
        textPart.put("text", prompt);
        Map<String, Object> partsMap = new HashMap<>();
        partsMap.put("parts", new Object[]{textPart});
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("contents", new Object[]{partsMap});

        // The key travels in a header (not the URL) so it cannot leak through URLs in exceptions or logs.
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-goog-api-key", geminiApiKey);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        int maxRetries = 3;
        GeminiUnavailableException last = null;
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                String responseString = restTemplate.postForObject(GEMINI_URL, entity, String.class);
                List<ApiQuestionResponse.Question> parsed =
                        responseString == null ? null : parseGeminiResponse(responseString);
                if (parsed == null || parsed.isEmpty()) {
                    throw new GeminiUnavailableException("The AI service returned an empty or unreadable response. Showing offline questions instead.");
                }
                return parsed;
            } catch (GeminiUnavailableException e) {
                throw e; // not retryable
            } catch (HttpStatusCodeException e) {
                int status = e.getStatusCode().value();
                System.err.println("Gemini API request failed with HTTP " + status + " (attempt " + attempt + ")");
                if (status == 401 || status == 403) {
                    throw new GeminiUnavailableException("The Gemini API key is invalid, revoked or not permitted (HTTP " + status + "). Update your key and restart the backend. Showing offline questions instead.");
                } else if (status == 429) {
                    last = new GeminiUnavailableException("The Gemini API rate limit was reached (HTTP 429). Try again in a minute. Showing offline questions instead.");
                } else if (status >= 500) {
                    last = new GeminiUnavailableException("The Gemini service is temporarily unavailable (HTTP " + status + "). Showing offline questions instead.");
                } else {
                    throw new GeminiUnavailableException("The Gemini API rejected the request (HTTP " + status + "). If you just set a key, check that it is valid. Showing offline questions instead.");
                }
            } catch (ResourceAccessException e) {
                System.err.println("Gemini API network failure (attempt " + attempt + ")");
                last = new GeminiUnavailableException("Could not reach the Gemini service. Check your internet connection. Showing offline questions instead.");
            } catch (JsonProcessingException e) {
                throw new GeminiUnavailableException("The AI service returned an empty or unreadable response. Showing offline questions instead.");
            } catch (RestClientException e) {
                System.err.println("Gemini API call failed: " + e.getClass().getSimpleName());
                last = new GeminiUnavailableException("The AI service could not be used right now. Showing offline questions instead.");
            }

            if (attempt < maxRetries) {
                try {
                    Thread.sleep(1500); // brief pause before retrying transient failures (429/5xx/network)
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        throw last != null ? last : new GeminiUnavailableException("The AI service could not be used right now. Showing offline questions instead.");
    }

    private List<ApiQuestionResponse.Question> parseGeminiResponse(String responseBody) throws JsonProcessingException {
        JsonNode rootNode = objectMapper.readTree(responseBody);
        JsonNode candidates = rootNode.path("candidates");
        if (candidates.isArray() && candidates.size() > 0) {
            JsonNode textNode = candidates.get(0).path("content").path("parts").path(0).path("text");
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
