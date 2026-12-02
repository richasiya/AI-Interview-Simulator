package com.interviewly.simulator.interview.dto;

import java.time.Instant;

public record GeneratedQuestionResponse(
        Long id,
        String question,
        Instant createdAt
) {
}
