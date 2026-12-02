package com.interviewly.simulator.interview.service;

import com.interviewly.simulator.interview.dto.CreateInterviewSessionRequest;
import com.interviewly.simulator.interview.dto.InterviewSessionResponse;
import com.interviewly.simulator.interview.entity.InterviewSession;
import com.interviewly.simulator.interview.repository.InterviewSessionRepository;
import com.interviewly.simulator.user.entity.User;
import com.interviewly.simulator.user.repository.UserRepository;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InterviewSessionService {

    private final InterviewSessionRepository sessionRepository;
    private final UserRepository userRepository;

    public InterviewSessionService(
            InterviewSessionRepository sessionRepository,
            UserRepository userRepository
    ) {
        this.sessionRepository = sessionRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public InterviewSessionResponse create(String email, CreateInterviewSessionRequest request) {
        User user = findUser(email);
        InterviewSession session = new InterviewSession(
                user,
                request.topic().trim(),
                request.difficulty()
        );

        return toResponse(sessionRepository.save(session));
    }

    @Transactional(readOnly = true)
    public List<InterviewSessionResponse> findForUser(String email) {
        User user = findUser(email);

        return sessionRepository.findAllByUser_IdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private User findUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }

    private InterviewSessionResponse toResponse(InterviewSession session) {
        return new InterviewSessionResponse(
                session.getId(),
                session.getTopic(),
                session.getDifficulty(),
                session.getCreatedAt()
        );
    }
}
