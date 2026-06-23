package com.byteforce.topicwise.service;

import com.byteforce.topicwise.model.GeneratedLink;
import com.byteforce.topicwise.model.QuizScore;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AdminService {
    
    private final Map<String, GeneratedLink> cachedLinks = new HashMap<>();
    private final List<QuizScore> scores = new ArrayList<>();

    public GeneratedLink generateLink(String topic, String adminUsername) {
        GeneratedLink link = new GeneratedLink(topic, adminUsername);
        cachedLinks.put(link.getId(), link);
        return link;
    }

    public GeneratedLink getLink(String id) {
        return cachedLinks.get(id);
    }

    public List<GeneratedLink> getAllLinks() {
        return new ArrayList<>(cachedLinks.values());
    }

    public void saveScore(QuizScore score) {
        scores.add(score);
    }

    public List<QuizScore> getLeaderboard() {
        return scores.stream()
                .sorted((s1, s2) -> Integer.compare(s2.getScore(), s1.getScore()))
                .collect(Collectors.toList());
    }
}
