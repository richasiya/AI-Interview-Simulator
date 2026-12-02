package com.interviewly.simulator.interview.dto;

import java.util.List;

public record AnalyticsDashboardResponse(
        long totalInterviews,
        long completedEvaluations,
        Double averageScore,
        List<TopicPerformanceResponse> topicPerformance,
        List<ImprovementTrendPointResponse> improvementTrend
) {
    public AnalyticsDashboardResponse {
        topicPerformance = List.copyOf(topicPerformance);
        improvementTrend = List.copyOf(improvementTrend);
    }
}
