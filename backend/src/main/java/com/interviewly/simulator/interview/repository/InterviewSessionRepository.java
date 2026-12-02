package com.interviewly.simulator.interview.repository;

import com.interviewly.simulator.interview.entity.InterviewSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InterviewSessionRepository extends JpaRepository<InterviewSession, Long> {

    List<InterviewSession> findAllByUser_IdOrderByCreatedAtDesc(Long userId);
}
