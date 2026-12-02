package com.interviewly.simulator.interview.dto;

import com.interviewly.simulator.interview.InterviewDifficulty;
import jakarta.validation.constraints.NotNull;

public record RecommendationRequest(
        @NotNull InterviewDifficulty difficulty
) {
}
