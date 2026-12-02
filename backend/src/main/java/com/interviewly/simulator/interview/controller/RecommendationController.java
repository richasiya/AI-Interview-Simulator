package com.interviewly.simulator.interview.controller;

import com.interviewly.simulator.interview.dto.RecommendationRequest;
import com.interviewly.simulator.interview.dto.RecommendationResponse;
import com.interviewly.simulator.interview.service.RecommendationService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @PostMapping
    public RecommendationResponse recommend(
            @AuthenticationPrincipal UserDetails currentUser,
            @Valid @RequestBody RecommendationRequest request
    ) {
        return recommendationService.recommend(currentUser.getUsername(), request);
    }
}
