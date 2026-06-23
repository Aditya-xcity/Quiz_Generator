package com.byteforce.topicwise.model;

import lombok.Data;
import java.util.UUID;

@Data
public class GeneratedLink {
    private String id;
    private String topic;
    private String adminUsername;
    private long createdAt;

    public GeneratedLink(String topic, String adminUsername) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.topic = topic;
        this.adminUsername = adminUsername;
        this.createdAt = System.currentTimeMillis();
    }
}
