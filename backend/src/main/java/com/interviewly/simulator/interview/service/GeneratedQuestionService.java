package com.interviewly.simulator.interview.service;

import com.interviewly.simulator.interview.ai.GeminiQuestionGenerator;
import com.interviewly.simulator.interview.dto.GenerateQuestionsRequest;
import com.interviewly.simulator.interview.dto.GeneratedQuestionsResponse;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class GeneratedQuestionService {

    private final GeminiQuestionGenerator questionGenerator;
    private final GeneratedQuestionPersistenceService persistenceService;

    public GeneratedQuestionService(
            GeminiQuestionGenerator questionGenerator,
            GeneratedQuestionPersistenceService persistenceService
    ) {
        this.questionGenerator = questionGenerator;
        this.persistenceService = persistenceService;
    }

    public GeneratedQuestionsResponse generate(String email, GenerateQuestionsRequest request) {
        String topic = request.topic().strip();
        List<String> questions = questionGenerator.generateQuestions(topic, request.difficulty());
        UUID generationId = UUID.randomUUID();

        return new GeneratedQuestionsResponse(
                generationId,
                topic,
                request.difficulty(),
                persistenceService.saveBatch(
                        email,
                        generationId,
                        topic,
                        request.difficulty(),
                        questions
                )
        );
    }
}
