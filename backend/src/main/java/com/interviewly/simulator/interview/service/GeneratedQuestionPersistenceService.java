package com.interviewly.simulator.interview.service;

import com.interviewly.simulator.interview.InterviewDifficulty;
import com.interviewly.simulator.interview.dto.GeneratedQuestionResponse;
import com.interviewly.simulator.interview.entity.GeneratedQuestion;
import com.interviewly.simulator.interview.repository.GeneratedQuestionRepository;
import com.interviewly.simulator.user.entity.User;
import com.interviewly.simulator.user.repository.UserRepository;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class GeneratedQuestionPersistenceService {

    private final GeneratedQuestionRepository questionRepository;
    private final UserRepository userRepository;

    public GeneratedQuestionPersistenceService(
            GeneratedQuestionRepository questionRepository,
            UserRepository userRepository
    ) {
        this.questionRepository = questionRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public List<GeneratedQuestionResponse> saveBatch(
            String email,
            UUID generationId,
            String topic,
            InterviewDifficulty difficulty,
            List<String> questionTexts
    ) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        List<GeneratedQuestion> questions = questionTexts.stream()
                .map(question -> new GeneratedQuestion(
                        generationId,
                        user,
                        topic,
                        difficulty,
                        question
                ))
                .toList();

        return questionRepository.saveAll(questions).stream()
                .map(question -> new GeneratedQuestionResponse(
                        question.getId(),
                        question.getQuestionText(),
                        question.getCreatedAt()
                ))
                .toList();
    }
}
