package com.interviewly.simulator.interview.controller;

import com.interviewly.simulator.interview.dto.InterviewAnswerSubmissionResponse;
import com.interviewly.simulator.interview.dto.SubmitInterviewRequest;
import com.interviewly.simulator.interview.service.InterviewAnswerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/interview-answers")
public class InterviewAnswerController {

    private final InterviewAnswerService answerService;

    public InterviewAnswerController(InterviewAnswerService answerService) {
        this.answerService = answerService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InterviewAnswerSubmissionResponse submit(
            @AuthenticationPrincipal UserDetails currentUser,
            @Valid @RequestBody SubmitInterviewRequest request
    ) {
        return answerService.submit(currentUser.getUsername(), request);
    }
}
