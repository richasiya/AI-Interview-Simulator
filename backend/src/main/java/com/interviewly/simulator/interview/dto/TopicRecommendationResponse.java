package com.interviewly.simulator.interview.dto;

public record TopicRecommendationResponse(
        String topic,
        Double averageScore,
        Long evaluatedAnswers,
        RecommendationSource source,
        GeneratedQuestionsResponse questionSet
) {
}
