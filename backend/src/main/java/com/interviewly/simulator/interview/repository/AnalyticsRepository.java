package com.interviewly.simulator.interview.repository;

import com.interviewly.simulator.interview.dto.ImprovementTrendPointResponse;
import com.interviewly.simulator.interview.dto.TopicPerformanceResponse;
import com.interviewly.simulator.interview.entity.InterviewSubmission;
import com.interviewly.simulator.interview.entity.WorkflowStatus;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface AnalyticsRepository extends Repository<InterviewSubmission, UUID> {

    long countByUser_Id(Long userId);

    @Query("""
            select count(evaluation.id)
            from Evaluation evaluation
            where evaluation.answer.user.id = :userId
              and evaluation.status = :status
            """)
    long countEvaluationsByUserAndStatus(
            @Param("userId") Long userId,
            @Param("status") WorkflowStatus status
    );

    @Query("""
            select avg(evaluation.score)
            from Evaluation evaluation
            where evaluation.answer.user.id = :userId
              and evaluation.status = :status
            """)
    Double findAverageScoreByUserAndStatus(
            @Param("userId") Long userId,
            @Param("status") WorkflowStatus status
    );

    @Query("""
            select new com.interviewly.simulator.interview.dto.TopicPerformanceResponse(
                question.topic, avg(evaluation.score), count(evaluation.id)
            )
            from Evaluation evaluation
            join evaluation.answer answer
            join answer.generatedQuestion question
            where answer.user.id = :userId
              and evaluation.status = :status
            group by question.topic
            order by question.topic
            """)
    List<TopicPerformanceResponse> findTopicPerformanceByUserAndStatus(
            @Param("userId") Long userId,
            @Param("status") WorkflowStatus status
    );

    @Query("""
            select new com.interviewly.simulator.interview.dto.ImprovementTrendPointResponse(
                submission.id, submission.createdAt, avg(evaluation.score)
            )
            from Evaluation evaluation
            join evaluation.answer answer
            join answer.submission submission
            where answer.user.id = :userId
              and evaluation.status = :status
            group by submission.id, submission.createdAt
            order by submission.createdAt
            """)
    List<ImprovementTrendPointResponse> findImprovementTrendByUserAndStatus(
            @Param("userId") Long userId,
            @Param("status") WorkflowStatus status
    );
}
