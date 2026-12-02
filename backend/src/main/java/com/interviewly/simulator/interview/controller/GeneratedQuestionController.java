package com.interviewly.simulator.interview.controller;

import com.interviewly.simulator.interview.dto.GenerateQuestionsRequest;
import com.interviewly.simulator.interview.dto.GeneratedQuestionsResponse;
import com.interviewly.simulator.interview.service.GeneratedQuestionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GeneratedQuestionController {

    private final GeneratedQuestionService generatedQuestionService;

    public GeneratedQuestionController(GeneratedQuestionService generatedQuestionService) {
        this.generatedQuestionService = generatedQuestionService;
    }

    @PostMapping("/generateQuestions")
    @ResponseStatus(HttpStatus.CREATED)
    public GeneratedQuestionsResponse generateQuestions(
            @AuthenticationPrincipal UserDetails currentUser,
            @Valid @RequestBody GenerateQuestionsRequest request
    ) {
        return generatedQuestionService.generate(currentUser.getUsername(), request);
    }
}
