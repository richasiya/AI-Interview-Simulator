package com.interviewly.simulator.interview.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewly.simulator.interview.InterviewDifficulty;
import com.interviewly.simulator.interview.ai.GeminiQuestionGenerator;
import com.interviewly.simulator.interview.entity.Evaluation;
import com.interviewly.simulator.interview.entity.GeneratedQuestion;
import com.interviewly.simulator.interview.entity.InterviewAnswer;
import com.interviewly.simulator.interview.entity.InterviewSubmission;
import com.interviewly.simulator.interview.repository.EvaluationRepository;
import com.interviewly.simulator.interview.repository.GeneratedQuestionRepository;
import com.interviewly.simulator.interview.repository.InterviewAnswerRepository;
import com.interviewly.simulator.interview.repository.InterviewSubmissionRepository;
import com.interviewly.simulator.user.entity.User;
import com.interviewly.simulator.user.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RecommendationApiIntegrationTest {

    private static final String OWNER_EMAIL = "recommendation-owner@example.com";
    private static final String OTHER_EMAIL = "other-recommendation-owner@example.com";
    private static final List<String> GENERATED_QUESTIONS = List.of(
            "How would you model concurrent updates in this topic?",
            "Which trade-offs would affect this design?",
            "How would you investigate a production issue here?",
            "How would you test this behavior?",
            "How would you improve this implementation?"
    );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EvaluationRepository evaluationRepository;

    @Autowired
    private GeneratedQuestionRepository questionRepository;

    @Autowired
    private InterviewAnswerRepository answerRepository;

    @Autowired
    private InterviewSubmissionRepository submissionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private GeminiQuestionGenerator questionGenerator;

    private User owner;

    @BeforeEach
    void clearData() {
        reset(questionGenerator);
        evaluationRepository.deleteAll();
        answerRepository.deleteAll();
        submissionRepository.deleteAll();
        questionRepository.deleteAll();
        userRepository.deleteAll();
        owner = userRepository.save(
                new User("Recommendation Owner", OWNER_EMAIL, "encoded-password")
        );
    }

    @AfterEach
    void cleanUpData() {
        evaluationRepository.deleteAll();
        answerRepository.deleteAll();
        submissionRepository.deleteAll();
        questionRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void reusesACompleteUnansweredQuestionBatchForAWeakTopic() throws Exception {
        createEvaluatedBatch(owner, "Java", new BigDecimal("4.5"));
        UUID savedGenerationId = createQuestionBatch(owner, "Java", "Saved");
        CsrfCredentials csrf = getCsrfCredentials();

        mockMvc.perform(post("/api/recommendations")
                        .with(user(OWNER_EMAIL).roles("STUDENT"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"difficulty\":\"MEDIUM\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendations.length()").value(1))
                .andExpect(jsonPath("$.recommendations[0].topic").value("Java"))
                .andExpect(jsonPath("$.recommendations[0].averageScore").value(4.5))
                .andExpect(jsonPath("$.recommendations[0].evaluatedAnswers").value(5))
                .andExpect(jsonPath("$.recommendations[0].source").value("SAVED"))
                .andExpect(jsonPath("$.recommendations[0].questionSet.generationId")
                        .value(savedGenerationId.toString()))
                .andExpect(jsonPath("$.recommendations[0].questionSet.questions.length()")
                        .value(5));

        verifyNoInteractions(questionGenerator);
    }

    @Test
    void generatesQuestionsWhenNoCompleteSavedBatchBelongsToTheCurrentUser() throws Exception {
        createEvaluatedBatch(owner, "Java", new BigDecimal("4.5"));
        User otherUser = userRepository.save(
                new User("Other Owner", OTHER_EMAIL, "encoded-password")
        );
        createQuestionBatch(otherUser, "Java", "Other user's");
        when(questionGenerator.generateQuestions("Java", InterviewDifficulty.MEDIUM))
                .thenReturn(GENERATED_QUESTIONS);
        CsrfCredentials csrf = getCsrfCredentials();

        MvcResult result = mockMvc.perform(post("/api/recommendations")
                        .with(user(OWNER_EMAIL).roles("STUDENT"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"difficulty\":\"MEDIUM\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendations[0].source").value("GENERATED"))
                .andExpect(jsonPath("$.recommendations[0].questionSet.questions.length()")
                        .value(5))
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        UUID generationId = UUID.fromString(
                response.at("/recommendations/0/questionSet/generationId").asText()
        );
        List<GeneratedQuestion> savedQuestions =
                questionRepository.findAllByGenerationIdAndUser_Id(generationId, owner.getId());

        assertEquals(5, savedQuestions.size());
        assertEquals(15, questionRepository.count());
    }

    @Test
    void returnsNoRecommendationsWhenNoTopicMeetsTheWeaknessRule() throws Exception {
        createEvaluatedBatch(owner, "Java", new BigDecimal("8.0"));
        CsrfCredentials csrf = getCsrfCredentials();

        mockMvc.perform(post("/api/recommendations")
                        .with(user(OWNER_EMAIL).roles("STUDENT"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"difficulty\":\"MEDIUM\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendations.length()").value(0));

        verifyNoInteractions(questionGenerator);
    }

    @Test
    void requiresAnAuthenticatedStudent() throws Exception {
        CsrfCredentials csrf = getCsrfCredentials();

        mockMvc.perform(post("/api/recommendations")
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"difficulty\":\"MEDIUM\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/recommendations")
                        .with(user("admin@example.com").roles("ADMIN"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"difficulty\":\"MEDIUM\"}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(questionGenerator);
    }

    private UUID createEvaluatedBatch(User user, String topic, BigDecimal score) {
        UUID generationId = createQuestionBatch(user, topic, "Answered");
        List<GeneratedQuestion> questions =
                questionRepository.findAllByGenerationIdAndUser_Id(generationId, user.getId());
        InterviewSubmission submission = submissionRepository.save(
                new InterviewSubmission(UUID.randomUUID(), user, generationId)
        );
        List<InterviewAnswer> answers = answerRepository.saveAll(
                questions.stream()
                        .map(question -> new InterviewAnswer(
                                submission,
                                user,
                                question,
                                "A reasoned answer."
                        ))
                        .toList()
        );
        evaluationRepository.saveAll(answers.stream().map(answer -> {
            Evaluation evaluation = new Evaluation(answer, "test-model");
            evaluation.complete(
                    score,
                    List.of(),
                    List.of(),
                    List.of(),
                    "test-model",
                    objectMapper.createObjectNode()
            );
            return evaluation;
        }).toList());
        return generationId;
    }

    private UUID createQuestionBatch(User user, String topic, String prefix) {
        UUID generationId = UUID.randomUUID();
        questionRepository.saveAll(List.of(
                question(generationId, user, topic, prefix, 1),
                question(generationId, user, topic, prefix, 2),
                question(generationId, user, topic, prefix, 3),
                question(generationId, user, topic, prefix, 4),
                question(generationId, user, topic, prefix, 5)
        ));
        return generationId;
    }

    private GeneratedQuestion question(
            UUID generationId,
            User user,
            String topic,
            String prefix,
            int index
    ) {
        return new GeneratedQuestion(
                generationId,
                user,
                topic,
                InterviewDifficulty.MEDIUM,
                prefix + " question " + index + "?"
        );
    }

    private CsrfCredentials getCsrfCredentials() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        Cookie cookie = result.getResponse().getCookie("XSRF-TOKEN");
        assertNotNull(cookie);

        return new CsrfCredentials(
                response.get("token").asText(),
                response.get("headerName").asText(),
                cookie
        );
    }

    private record CsrfCredentials(String token, String headerName, Cookie cookie) {
    }
}
