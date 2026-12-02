package com.interviewly.simulator.interview.dto;

public record TopicPerformanceResponse(
        String topic,
        Double averageScore,
        Long evaluatedAnswers
) {
}
