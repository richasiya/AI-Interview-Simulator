package com.interviewly.simulator.interview.dto;

import java.time.Instant;
import java.util.UUID;

public record InterviewAnswerSubmissionResponse(
        UUID submissionId,
        UUID generationId,
        int savedAnswerCount,
        Instant submittedAt
) {
}
