package com.interviewly.simulator.interview.dto;

import com.interviewly.simulator.interview.InterviewDifficulty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateInterviewSessionRequest(
        @NotBlank @Size(max = 200) String topic,
        @NotNull InterviewDifficulty difficulty
) {
}
