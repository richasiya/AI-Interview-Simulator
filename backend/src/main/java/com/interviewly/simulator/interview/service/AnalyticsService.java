package com.interviewly.simulator.interview.service;

import com.interviewly.simulator.interview.dto.AnalyticsDashboardResponse;
import com.interviewly.simulator.interview.entity.WorkflowStatus;
import com.interviewly.simulator.interview.repository.AnalyticsRepository;
import com.interviewly.simulator.user.entity.User;
import com.interviewly.simulator.user.repository.UserRepository;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private final AnalyticsRepository analyticsRepository;
    private final UserRepository userRepository;

    public AnalyticsService(
            AnalyticsRepository analyticsRepository,
            UserRepository userRepository
    ) {
        this.analyticsRepository = analyticsRepository;
        this.userRepository = userRepository;
    }

    public AnalyticsDashboardResponse getDashboard(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        Long userId = user.getId();

        return new AnalyticsDashboardResponse(
                analyticsRepository.countByUser_Id(userId),
                analyticsRepository.countEvaluationsByUserAndStatus(
                        userId,
                        WorkflowStatus.COMPLETED
                ),
                analyticsRepository.findAverageScoreByUserAndStatus(
                        userId,
                        WorkflowStatus.COMPLETED
                ),
                analyticsRepository.findTopicPerformanceByUserAndStatus(
                        userId,
                        WorkflowStatus.COMPLETED
                ),
                analyticsRepository.findImprovementTrendByUserAndStatus(
                        userId,
                        WorkflowStatus.COMPLETED
                )
        );
    }
}
