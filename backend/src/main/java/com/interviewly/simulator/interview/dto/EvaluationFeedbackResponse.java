package com.interviewly.simulator.interview.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record EvaluationFeedbackResponse(
        Long evaluationId,
        BigDecimal score,
        List<String> strengths,
        List<String> weaknesses,
        List<String> suggestions,
        String modelName,
        String status,
        Instant createdAt
) {
}
