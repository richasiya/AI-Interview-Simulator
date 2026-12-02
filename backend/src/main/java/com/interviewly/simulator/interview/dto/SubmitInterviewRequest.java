package com.interviewly.simulator.interview.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record SubmitInterviewRequest(
        @NotNull UUID generationId,
        @NotNull @Size(min = 5, max = 5) List<@NotNull @Valid AnswerItem> answers
) {

    public record AnswerItem(
            @NotNull Long questionId,
            @NotBlank @Size(max = 10000) String answerText
    ) {
    }
}
