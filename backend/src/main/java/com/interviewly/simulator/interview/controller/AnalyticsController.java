package com.interviewly.simulator.interview.controller;

import com.interviewly.simulator.interview.dto.AnalyticsDashboardResponse;
import com.interviewly.simulator.interview.service.AnalyticsService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/dashboard")
    public AnalyticsDashboardResponse getDashboard(
            @AuthenticationPrincipal UserDetails currentUser
    ) {
        return analyticsService.getDashboard(currentUser.getUsername());
    }
}
