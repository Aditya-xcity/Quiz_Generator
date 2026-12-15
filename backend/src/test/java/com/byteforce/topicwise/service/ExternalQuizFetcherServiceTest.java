package com.byteforce.topicwise.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Simulated Gemini responses; no network access and no real API key is used. */
class ExternalQuizFetcherServiceTest {

    private static final String FAKE_KEY = "TEST_ONLY_FAKE_KEY";

    private MockRestServiceServer server;
    private ExternalQuizFetcherService fetcher;
    private QuestionBankService bank;

    @BeforeEach
    void setUp() {
        RestTemplate restTemplate = new RestTemplate();
        server = MockRestServiceServer.createServer(restTemplate);
        fetcher = new ExternalQuizFetcherService(restTemplate, new ObjectMapper());
        ReflectionTestUtils.setField(fetcher, "geminiApiKey", FAKE_KEY);
        bank = new QuestionBankService(fetcher);
    }

    private String messageFor(String key, HttpStatus status) {
        ReflectionTestUtils.setField(fetcher, "geminiApiKey", key);
        server.expect(ExpectedCount.manyTimes(), requestTo(org.hamcrest.Matchers.containsString("generativelanguage")))
                .andRespond(withStatus(status));
        GeminiUnavailableException ex = assertThrows(GeminiUnavailableException.class,
                () -> fetcher.fetchDynamicQuestions("java", 3));
        assertFalse(ex.getMessage().contains(FAKE_KEY), "message must never contain the key");
        return ex.getMessage();
    }

    @Test
    void missingKeyThrowsFriendlyMessageWithoutCallingApi() {
        ReflectionTestUtils.setField(fetcher, "geminiApiKey", "");
        GeminiUnavailableException ex = assertThrows(GeminiUnavailableException.class,
                () -> fetcher.fetchDynamicQuestions("java", 3));
        assertTrue(ex.getMessage().contains("not configured"));
        server.verify(); // no requests expected
    }

    @Test
    void placeholderKeyIsTreatedAsMissing() {
        ReflectionTestUtils.setField(fetcher, "geminiApiKey", "YOUR_GEMINI_API_KEY");
        assertThrows(GeminiUnavailableException.class, () -> fetcher.fetchDynamicQuestions("java", 3));
    }

    @Test
    void http403IsReportedAsInvalidKeyAndNotRetried() {
        server.expect(ExpectedCount.once(), requestTo(org.hamcrest.Matchers.containsString("generativelanguage")))
                .andExpect(header("x-goog-api-key", FAKE_KEY))
                .andRespond(withStatus(HttpStatus.FORBIDDEN));
        GeminiUnavailableException ex = assertThrows(GeminiUnavailableException.class,
                () -> fetcher.fetchDynamicQuestions("java", 3));
        assertTrue(ex.getMessage().contains("invalid, revoked"));
        assertFalse(ex.getMessage().contains("Overloaded"));
        assertFalse(ex.getMessage().contains(FAKE_KEY));
        server.verify();
    }

    @Test
    void http401IsReportedAsInvalidKey() {
        server.expect(ExpectedCount.once(), requestTo(org.hamcrest.Matchers.containsString("generativelanguage")))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));
        assertTrue(assertThrows(GeminiUnavailableException.class,
                () -> fetcher.fetchDynamicQuestions("java", 3)).getMessage().contains("invalid, revoked"));
    }

    @Test
    void http429IsReportedAsRateLimit() {
        assertTrue(messageFor(FAKE_KEY, HttpStatus.TOO_MANY_REQUESTS).contains("rate limit"));
    }

    @Test
    void http500And503AreReportedAsUnavailable() {
        assertTrue(messageFor(FAKE_KEY, HttpStatus.INTERNAL_SERVER_ERROR).contains("temporarily unavailable"));
        server.reset();
        assertTrue(messageFor(FAKE_KEY, HttpStatus.SERVICE_UNAVAILABLE).contains("temporarily unavailable"));
    }

    @Test
    void emptyResponseFallsBackWithNotice() {
        server.expect(ExpectedCount.once(), requestTo(org.hamcrest.Matchers.containsString("generativelanguage")))
                .andRespond(withSuccess("{\"candidates\":[]}", MediaType.APPLICATION_JSON));
        assertTrue(assertThrows(GeminiUnavailableException.class,
                () -> fetcher.fetchDynamicQuestions("java", 3)).getMessage().contains("empty or unreadable"));
    }

    @Test
    void malformedResponseFallsBackWithNotice() {
        server.expect(ExpectedCount.once(), requestTo(org.hamcrest.Matchers.containsString("generativelanguage")))
                .andRespond(withSuccess("not json at all", MediaType.APPLICATION_JSON));
        assertThrows(GeminiUnavailableException.class, () -> fetcher.fetchDynamicQuestions("java", 3));
    }

    @Test
    void validResponseIsParsedAndMarkedAsGemini() {
        String text = "[{\\\"difficulty\\\":\\\"Beginner\\\",\\\"category\\\":\\\"Java\\\",\\\"question\\\":\\\"Q?\\\","
                + "\\\"correct_answer\\\":\\\"A\\\",\\\"incorrect_answers\\\":[\\\"B\\\",\\\"C\\\",\\\"D\\\"],\\\"explanation\\\":\\\"E\\\"}]";
        String body = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"" + text + "\"}]}}]}";
        server.expect(ExpectedCount.once(), requestTo(org.hamcrest.Matchers.containsString("generativelanguage")))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
        QuizResult result = bank.getQuizForTopic("java", 1);
        assertEquals("gemini", result.source());
        assertEquals(1, result.questions().size());
        assertNull(result.notice());
    }

    @Test
    void missingKeyFallsBackToOfflineBankAndSaysSo() {
        ReflectionTestUtils.setField(fetcher, "geminiApiKey", "");
        QuizResult result = bank.getQuizForTopic("java", 5);
        assertEquals("offline", result.source());
        assertFalse(result.questions().isEmpty());
        assertNotNull(result.notice());
        assertTrue(result.questions().stream().noneMatch(q -> "DEBUG_ERROR".equals(q.getCategory())));
    }
}
