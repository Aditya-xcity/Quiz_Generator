package com.byteforce.topicwise.service;

/**
 * Thrown when AI question generation is not possible. The message is safe to show to end users:
 * it never contains credentials, URLs or stack traces.
 */
public class GeminiUnavailableException extends RuntimeException {
    public GeminiUnavailableException(String userMessage) {
        super(userMessage);
    }
}
