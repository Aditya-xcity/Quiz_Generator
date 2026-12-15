package com.byteforce.topicwise.model;

import lombok.Data;

@Data
public class QuizScore {
    private String username;
    private String topic;
    private int score;
    private int total;
    private String linkId;
    private long timestamp;

    public QuizScore(String username, String topic, int score, int total, String linkId) {
        this.username = username;
        this.topic = topic;
        this.score = score;
        this.total = total;
        this.linkId = linkId;
        this.timestamp = System.currentTimeMillis();
    }
}
