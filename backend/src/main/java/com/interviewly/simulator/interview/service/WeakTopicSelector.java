package com.interviewly.simulator.interview.service;

import com.interviewly.simulator.interview.dto.TopicPerformanceResponse;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@Component
public class WeakTopicSelector {

    private static final double WEAK_SCORE_THRESHOLD = 7.0;
    private static final long MIN_EVALUATED_ANSWERS = 2;
    private static final int MAX_TOPICS = 3;

    public List<TopicPerformanceResponse> select(List<TopicPerformanceResponse> topics) {
        return topics.stream()
                .filter(topic -> topic.averageScore() != null
                        && topic.averageScore() < WEAK_SCORE_THRESHOLD
                        && topic.evaluatedAnswers() != null
                        && topic.evaluatedAnswers() >= MIN_EVALUATED_ANSWERS)
                .sorted(Comparator
                        .comparing(TopicPerformanceResponse::averageScore)
                        .thenComparing(
                                Comparator.comparing(TopicPerformanceResponse::evaluatedAnswers)
                                        .reversed()
                        )
                        .thenComparing(
                                TopicPerformanceResponse::topic,
                                String.CASE_INSENSITIVE_ORDER
                        ))
                .limit(MAX_TOPICS)
                .toList();
    }
}
