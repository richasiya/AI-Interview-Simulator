package com.interviewly.simulator.interview.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record InterviewFeedbackResponse(
        UUID interviewId,
        String status,
        BigDecimal overallAverageScore,
        List<AnswerFeedbackResponse> answers,
        Instant createdAt,
        Instant completedAt
) {
}
