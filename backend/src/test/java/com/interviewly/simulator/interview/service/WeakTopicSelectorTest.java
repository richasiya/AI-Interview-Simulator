package com.interviewly.simulator.interview.service;

import com.interviewly.simulator.interview.dto.TopicPerformanceResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WeakTopicSelectorTest {

    private final WeakTopicSelector selector = new WeakTopicSelector();

    @Test
    void selectsTheThreeLowestTopicsOnlyWhenThereIsEnoughEvidence() {
        List<TopicPerformanceResponse> selected = selector.select(List.of(
                new TopicPerformanceResponse("Java", 6.5, 5L),
                new TopicPerformanceResponse("Security", 8.0, 4L),
                new TopicPerformanceResponse("Databases", 4.0, 2L),
                new TopicPerformanceResponse("Algorithms", 5.0, 3L),
                new TopicPerformanceResponse("Testing", 6.0, 1L),
                new TopicPerformanceResponse("Cloud", 7.0, 8L)
        ));

        assertEquals(List.of("Databases", "Algorithms", "Java"),
                selected.stream().map(TopicPerformanceResponse::topic).toList());
    }

    @Test
    void returnsNoTopicsWhenThereIsInsufficientEvidence() {
        assertEquals(List.of(), selector.select(List.of(
                new TopicPerformanceResponse("Java", 3.0, 1L),
                new TopicPerformanceResponse("Cloud", 7.0, 4L)
        )));
    }
}
