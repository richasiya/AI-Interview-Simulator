package com.interviewly.simulator.interview.controller;

import com.interviewly.simulator.interview.dto.AnswerFeedbackResponse;
import com.interviewly.simulator.interview.dto.InterviewFeedbackResponse;
import com.interviewly.simulator.interview.service.EvaluationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api")
public class EvaluationController {

    private final EvaluationService evaluationService;

    public EvaluationController(EvaluationService evaluationService) {
        this.evaluationService = evaluationService;
    }

    @PostMapping("/answers/{answerId}/evaluate")
    public AnswerFeedbackResponse evaluateAnswer(
            @AuthenticationPrincipal UserDetails currentUser,
            @PathVariable("answerId") Long answerId
    ) {
        return evaluationService.evaluateAnswer(currentUser.getUsername(), answerId);
    }

    @PostMapping("/interviews/{interviewId}/submit")
    public InterviewFeedbackResponse submitInterview(
            @AuthenticationPrincipal UserDetails currentUser,
            @PathVariable("interviewId") UUID interviewId
    ) {
        return evaluationService.submitInterview(currentUser.getUsername(), interviewId);
    }

    @GetMapping("/answers/{answerId}/feedback")
    public AnswerFeedbackResponse getAnswerFeedback(
            @AuthenticationPrincipal UserDetails currentUser,
            @PathVariable("answerId") Long answerId
    ) {
        return evaluationService.getAnswerFeedback(currentUser.getUsername(), answerId);
    }

    @GetMapping("/interviews/{interviewId}/feedback")
    public InterviewFeedbackResponse getInterviewFeedback(
            @AuthenticationPrincipal UserDetails currentUser,
            @PathVariable("interviewId") UUID interviewId
    ) {
        return evaluationService.getInterviewFeedback(currentUser.getUsername(), interviewId);
    }
}
