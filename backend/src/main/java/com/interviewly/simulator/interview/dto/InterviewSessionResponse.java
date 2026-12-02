package com.interviewly.simulator.interview.dto;

import com.interviewly.simulator.interview.InterviewDifficulty;

import java.time.Instant;

public record InterviewSessionResponse(
        Long id,
        String topic,
        InterviewDifficulty difficulty,
        Instant createdAt
) {
}
