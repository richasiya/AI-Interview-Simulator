package com.interviewly.simulator.interview.dto;

import com.interviewly.simulator.interview.InterviewDifficulty;

import java.util.List;
import java.util.UUID;

public record GeneratedQuestionsResponse(
        UUID generationId,
        String topic,
        InterviewDifficulty difficulty,
        List<GeneratedQuestionResponse> questions
) {
}
