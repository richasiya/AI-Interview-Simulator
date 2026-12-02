package com.interviewly.simulator.interview.controller;

import com.interviewly.simulator.interview.dto.CreateInterviewSessionRequest;
import com.interviewly.simulator.interview.dto.InterviewSessionResponse;
import com.interviewly.simulator.interview.service.InterviewSessionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/interview-sessions")
public class InterviewSessionController {

    private final InterviewSessionService sessionService;

    public InterviewSessionController(InterviewSessionService sessionService) {
        this.sessionService = sessionService;
    }

    @GetMapping
    public List<InterviewSessionResponse> getMySessions(
            @AuthenticationPrincipal UserDetails currentUser
    ) {
        return sessionService.findForUser(currentUser.getUsername());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InterviewSessionResponse createSession(
            @AuthenticationPrincipal UserDetails currentUser,
            @Valid @RequestBody CreateInterviewSessionRequest request
    ) {
        return sessionService.create(currentUser.getUsername(), request);
    }
}
