package com.interviewly.simulator.interview.repository;

import com.interviewly.simulator.interview.entity.InterviewAnswer;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InterviewAnswerRepository extends JpaRepository<InterviewAnswer, Long> {

    @EntityGraph(attributePaths = "generatedQuestion")
    Optional<InterviewAnswer> findByIdAndUser_Id(Long id, Long userId);

    @EntityGraph(attributePaths = "generatedQuestion")
    List<InterviewAnswer> findAllBySubmissionIdAndUser_IdOrderById(UUID submissionId, Long userId);
}
