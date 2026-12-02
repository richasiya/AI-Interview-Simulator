package com.interviewly.simulator.interview.dto;

import java.time.Instant;
import java.util.UUID;

public record ImprovementTrendPointResponse(
        UUID interviewId,
        Instant interviewDate,
        Double averageScore
) {
}
