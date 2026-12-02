package com.interviewly.simulator.interview.service;

import com.interviewly.simulator.interview.InterviewDifficulty;
import com.interviewly.simulator.interview.ai.InterviewQuestionGenerator;
import com.interviewly.simulator.interview.dto.GeneratedQuestionResponse;
import com.interviewly.simulator.interview.dto.GeneratedQuestionsResponse;
import com.interviewly.simulator.interview.dto.RecommendationRequest;
import com.interviewly.simulator.interview.dto.RecommendationResponse;
import com.interviewly.simulator.interview.dto.RecommendationSource;
import com.interviewly.simulator.interview.dto.TopicPerformanceResponse;
import com.interviewly.simulator.interview.dto.TopicRecommendationResponse;
import com.interviewly.simulator.interview.entity.GeneratedQuestion;
import com.interviewly.simulator.interview.entity.WorkflowStatus;
import com.interviewly.simulator.interview.repository.AnalyticsRepository;
import com.interviewly.simulator.interview.repository.GeneratedQuestionRepository;
import com.interviewly.simulator.user.entity.User;
import com.interviewly.simulator.user.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class RecommendationService {

    private static final int QUESTIONS_PER_SET = 5;

    private final AnalyticsRepository analyticsRepository;
    private final GeneratedQuestionRepository questionRepository;
    private final GeneratedQuestionPersistenceService persistenceService;
    private final InterviewQuestionGenerator questionGenerator;
    private final UserRepository userRepository;
    private final WeakTopicSelector weakTopicSelector;

    public RecommendationService(
            AnalyticsRepository analyticsRepository,
            GeneratedQuestionRepository questionRepository,
            GeneratedQuestionPersistenceService persistenceService,
            InterviewQuestionGenerator questionGenerator,
            UserRepository userRepository,
            WeakTopicSelector weakTopicSelector
    ) {
        this.analyticsRepository = analyticsRepository;
        this.questionRepository = questionRepository;
        this.persistenceService = persistenceService;
        this.questionGenerator = questionGenerator;
        this.userRepository = userRepository;
        this.weakTopicSelector = weakTopicSelector;
    }

    public RecommendationResponse recommend(String email, RecommendationRequest request) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        List<TopicPerformanceResponse> topicPerformance =
                analyticsRepository.findTopicPerformanceByUserAndStatus(
                        user.getId(),
                        WorkflowStatus.COMPLETED
                );

        List<TopicRecommendationResponse> recommendations = new ArrayList<>();
        for (TopicPerformanceResponse weakTopic : weakTopicSelector.select(topicPerformance)) {
            recommendations.add(recommendForTopic(user, email, weakTopic, request.difficulty()));
        }

        return new RecommendationResponse(recommendations);
    }

    private TopicRecommendationResponse recommendForTopic(
            User user,
            String email,
            TopicPerformanceResponse topic,
            InterviewDifficulty difficulty
    ) {
        List<UUID> availableGenerationIds = questionRepository.findAvailableGenerationIds(
                user.getId(),
                topic.topic(),
                difficulty,
                QUESTIONS_PER_SET,
                PageRequest.of(0, 1)
        );

        if (!availableGenerationIds.isEmpty()) {
            UUID generationId = availableGenerationIds.get(0);
            List<GeneratedQuestionResponse> questions = questionRepository
                    .findAllByGenerationIdAndUser_IdOrderById(generationId, user.getId())
                    .stream()
                    .map(this::toResponse)
                    .toList();

            return new TopicRecommendationResponse(
                    topic.topic(),
                    topic.averageScore(),
                    topic.evaluatedAnswers(),
                    RecommendationSource.SAVED,
                    new GeneratedQuestionsResponse(generationId, topic.topic(), difficulty, questions)
            );
        }

        UUID generationId = UUID.randomUUID();
        List<String> questionTexts = questionGenerator.generateQuestions(topic.topic(), difficulty);
        if (questionTexts.size() != QUESTIONS_PER_SET) {
            throw new IllegalStateException("Question generator must return exactly five questions");
        }
        List<GeneratedQuestionResponse> questions = persistenceService.saveBatch(
                email,
                generationId,
                topic.topic(),
                difficulty,
                questionTexts
        );
        return new TopicRecommendationResponse(
                topic.topic(),
                topic.averageScore(),
                topic.evaluatedAnswers(),
                RecommendationSource.GENERATED,
                new GeneratedQuestionsResponse(generationId, topic.topic(), difficulty, questions)
        );
    }

    private GeneratedQuestionResponse toResponse(GeneratedQuestion question) {
        return new GeneratedQuestionResponse(
                question.getId(),
                question.getQuestionText(),
                question.getCreatedAt()
        );
    }
}
