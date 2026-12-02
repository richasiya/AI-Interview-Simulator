package com.interviewly.simulator.interview.dto;

import java.time.Instant;

public record AnswerFeedbackResponse(
        Long answerId,
        Long questionId,
        String question,
        String answerText,
        Instant submittedAt,
        EvaluationFeedbackResponse evaluation
) {
}
