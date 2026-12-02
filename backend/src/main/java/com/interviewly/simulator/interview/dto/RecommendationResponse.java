package com.interviewly.simulator.interview.dto;

import java.util.List;

public record RecommendationResponse(
        List<TopicRecommendationResponse> recommendations
) {
    public RecommendationResponse {
        recommendations = List.copyOf(recommendations);
    }
}
