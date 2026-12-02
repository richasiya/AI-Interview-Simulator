package com.interviewly.simulator.interview.repository;

import com.interviewly.simulator.interview.entity.InterviewSubmission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface InterviewSubmissionRepository extends JpaRepository<InterviewSubmission, UUID> {

    Optional<InterviewSubmission> findByIdAndUser_Id(UUID id, Long userId);
}
