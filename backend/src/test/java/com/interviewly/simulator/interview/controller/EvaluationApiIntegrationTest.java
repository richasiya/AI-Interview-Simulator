package com.interviewly.simulator.interview.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewly.simulator.interview.InterviewDifficulty;
import com.interviewly.simulator.interview.ai.AIProviderException;
import com.interviewly.simulator.interview.ai.AIProviderResponse;
import com.interviewly.simulator.interview.ai.BaseAIProvider;
import com.interviewly.simulator.interview.entity.Evaluation;
import com.interviewly.simulator.interview.entity.GeneratedQuestion;
import com.interviewly.simulator.interview.entity.InterviewAnswer;
import com.interviewly.simulator.interview.entity.InterviewSubmission;
import com.interviewly.simulator.interview.entity.WorkflowStatus;
import com.interviewly.simulator.interview.repository.EvaluationRepository;
import com.interviewly.simulator.interview.repository.GeneratedQuestionRepository;
import com.interviewly.simulator.interview.repository.InterviewAnswerRepository;
import com.interviewly.simulator.interview.repository.InterviewSessionRepository;
import com.interviewly.simulator.interview.repository.InterviewSubmissionRepository;
import com.interviewly.simulator.user.entity.User;
import com.interviewly.simulator.user.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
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
class EvaluationApiIntegrationTest {

    private static final String OWNER_EMAIL = "evaluation-owner@example.com";
    private static final String OTHER_EMAIL = "other-evaluation-owner@example.com";
    private static final String VALID_OUTPUT = """
            {
              "score": 8.5,
              "strengths": ["Clear reasoning"],
              "weaknesses": ["Could discuss edge cases"],
              "suggestions": ["Compare an alternative approach"]
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GeneratedQuestionRepository questionRepository;

    @Autowired
    private InterviewAnswerRepository answerRepository;

    @Autowired
    private InterviewSubmissionRepository submissionRepository;

    @Autowired
    private EvaluationRepository evaluationRepository;

    @Autowired
    private InterviewSessionRepository sessionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private BaseAIProvider aiProvider;

    private UUID interviewId;
    private List<InterviewAnswer> answers;

    @BeforeEach
    void prepareData() {
        reset(aiProvider);
        evaluationRepository.deleteAll();
        answerRepository.deleteAll();
        submissionRepository.deleteAll();
        questionRepository.deleteAll();
        sessionRepository.deleteAll();
        userRepository.deleteAll();

        User owner = userRepository.save(
                new User("Evaluation Owner", OWNER_EMAIL, "encoded-password")
        );
        userRepository.save(new User("Other Owner", OTHER_EMAIL, "encoded-password"));

        UUID generationId = UUID.randomUUID();
        interviewId = UUID.randomUUID();
        List<GeneratedQuestion> questions = questionRepository.saveAll(List.of(
                new GeneratedQuestion(
                        generationId, owner, "Java", InterviewDifficulty.MEDIUM, "Question one?"
                ),
                new GeneratedQuestion(
                        generationId, owner, "Java", InterviewDifficulty.MEDIUM, "Question two?"
                ),
                new GeneratedQuestion(
                        generationId, owner, "Java", InterviewDifficulty.MEDIUM, "Question three?"
                ),
                new GeneratedQuestion(
                        generationId, owner, "Java", InterviewDifficulty.MEDIUM, "Question four?"
                ),
                new GeneratedQuestion(
                        generationId, owner, "Java", InterviewDifficulty.MEDIUM, "Question five?"
                )
        ));
        InterviewSubmission submission = submissionRepository.save(
                new InterviewSubmission(interviewId, owner, generationId)
        );
        answers = answerRepository.saveAll(
                questions.stream()
                        .map(question -> new InterviewAnswer(
                                submission,
                                owner,
                                question,
                                "A reasoned answer for " + question.getQuestionText()
                        ))
                        .toList()
        );
    }

    @AfterEach
    void cleanUpData() {
        evaluationRepository.deleteAll();
        answerRepository.deleteAll();
        submissionRepository.deleteAll();
        questionRepository.deleteAll();
        sessionRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void submitsInterviewPersistsEvaluationsAndReturnsFeedbackIdempotently() throws Exception {
        when(aiProvider.generate(anyString()))
                .thenReturn(new AIProviderResponse(VALID_OUTPUT, "gemini-test-model"));
        CsrfCredentials csrf = getCsrfCredentials();

        mockMvc.perform(post("/api/interviews/{interviewId}/submit", interviewId)
                        .with(user(OWNER_EMAIL).roles("STUDENT"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.interviewId").value(interviewId.toString()))
                .andExpect(jsonPath("$.status").value("completed"))
                .andExpect(jsonPath("$.overallAverageScore").value(8.5))
                .andExpect(jsonPath("$.answers.length()").value(5))
                .andExpect(jsonPath("$.answers[0].evaluation.score").value(8.5))
                .andExpect(jsonPath("$.answers[0].evaluation.strengths[0]")
                        .value("Clear reasoning"));

        assertEquals(5, evaluationRepository.count());
        verify(aiProvider, times(5)).generate(anyString());

        mockMvc.perform(get("/api/interviews/{interviewId}/feedback", interviewId)
                        .with(user(OWNER_EMAIL).roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answers.length()").value(5))
                .andExpect(jsonPath("$.overallAverageScore").value(8.5));

        mockMvc.perform(post("/api/interviews/{interviewId}/submit", interviewId)
                        .with(user(OWNER_EMAIL).roles("STUDENT"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("completed"));

        verify(aiProvider, times(5)).generate(anyString());
    }

    @Test
    void returnsAnalyticsForTheAuthenticatedStudent() throws Exception {
        when(aiProvider.generate(anyString()))
                .thenReturn(new AIProviderResponse(VALID_OUTPUT, "gemini-test-model"));
        CsrfCredentials csrf = getCsrfCredentials();

        mockMvc.perform(post("/api/interviews/{interviewId}/submit", interviewId)
                        .with(user(OWNER_EMAIL).roles("STUDENT"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/analytics/dashboard")
                        .with(user(OWNER_EMAIL).roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalInterviews").value(1))
                .andExpect(jsonPath("$.completedEvaluations").value(5))
                .andExpect(jsonPath("$.averageScore").value(8.5))
                .andExpect(jsonPath("$.topicPerformance.length()").value(1))
                .andExpect(jsonPath("$.topicPerformance[0].topic").value("Java"))
                .andExpect(jsonPath("$.topicPerformance[0].evaluatedAnswers").value(5))
                .andExpect(jsonPath("$.improvementTrend.length()").value(1))
                .andExpect(jsonPath("$.improvementTrend[0].averageScore").value(8.5));

        mockMvc.perform(get("/api/analytics/dashboard")
                        .with(user(OTHER_EMAIL).roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalInterviews").value(0))
                .andExpect(jsonPath("$.completedEvaluations").value(0))
                .andExpect(jsonPath("$.averageScore").doesNotExist())
                .andExpect(jsonPath("$.topicPerformance.length()").value(0))
                .andExpect(jsonPath("$.improvementTrend.length()").value(0));
    }

    @Test
    void evaluatesSingleAnswerOnlyOnceAndReturnsItsFeedback() throws Exception {
        when(aiProvider.generate(anyString()))
                .thenReturn(new AIProviderResponse(VALID_OUTPUT, "gemini-test-model"));
        CsrfCredentials csrf = getCsrfCredentials();
        Long answerId = answers.get(0).getId();

        mockMvc.perform(post("/api/answers/{answerId}/evaluate", answerId)
                        .with(user(OWNER_EMAIL).roles("STUDENT"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answerId").value(answerId))
                .andExpect(jsonPath("$.evaluation.status").value("completed"));

        mockMvc.perform(post("/api/answers/{answerId}/evaluate", answerId)
                        .with(user(OWNER_EMAIL).roles("STUDENT"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.evaluation.score").value(8.5));

        mockMvc.perform(get("/api/answers/{answerId}/feedback", answerId)
                        .with(user(OWNER_EMAIL).roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.question").value("Question one?"))
                .andExpect(jsonPath("$.evaluation.suggestions[0]")
                        .value("Compare an alternative approach"));

        assertEquals(1, evaluationRepository.count());
        verify(aiProvider, times(1)).generate(anyString());
    }

    @Test
    void retriesInvalidJsonOnceThenPersistsFailedStatus() throws Exception {
        when(aiProvider.generate(anyString()))
                .thenReturn(new AIProviderResponse("{not-json", "gemini-test-model"))
                .thenReturn(new AIProviderResponse("{still-not-json", "gemini-test-model"));
        CsrfCredentials csrf = getCsrfCredentials();
        Long answerId = answers.get(0).getId();

        mockMvc.perform(post("/api/answers/{answerId}/evaluate", answerId)
                        .with(user(OWNER_EMAIL).roles("STUDENT"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token()))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value("AI provider returned invalid evaluation JSON"));

        Evaluation failedEvaluation = evaluationRepository.findByAnswer_Id(answerId).orElseThrow();
        assertEquals(WorkflowStatus.FAILED, failedEvaluation.getStatus());
        assertEquals(2, aiProviderCalls());

        mockMvc.perform(post("/api/answers/{answerId}/evaluate", answerId)
                        .with(user(OWNER_EMAIL).roles("STUDENT"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.evaluation.status").value("failed"));

        assertEquals(2, aiProviderCalls());
    }

    @Test
    void retriesOneTransientProviderFailure() throws Exception {
        when(aiProvider.generate(anyString()))
                .thenThrow(new AIProviderException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "AI evaluation is temporarily unavailable",
                        true,
                        null
                ))
                .thenReturn(new AIProviderResponse(VALID_OUTPUT, "gemini-test-model"));
        CsrfCredentials csrf = getCsrfCredentials();

        mockMvc.perform(post(
                                "/api/answers/{answerId}/evaluate",
                                answers.get(0).getId()
                        )
                        .with(user(OWNER_EMAIL).roles("STUDENT"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.evaluation.status").value("completed"));

        assertEquals(1, evaluationRepository.count());
        verify(aiProvider, times(2)).generate(anyString());
    }

    @Test
    void rejectsEmptyAnswerWithoutCallingProvider() throws Exception {
        Long answerId = answers.get(0).getId();
        jdbcTemplate.update(
                "UPDATE interview_answers SET answer_text = '' WHERE id = ?",
                answerId
        );
        CsrfCredentials csrf = getCsrfCredentials();

        mockMvc.perform(post("/api/answers/{answerId}/evaluate", answerId)
                        .with(user(OWNER_EMAIL).roles("STUDENT"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("An empty answer cannot be evaluated"));

        assertEquals(0, evaluationRepository.count());
        verifyNoInteractions(aiProvider);
    }

    @Test
    void marksInterviewFailedAfterRetriesAndDoesNotReevaluateFailedAnswers() throws Exception {
        when(aiProvider.generate(anyString()))
                .thenReturn(new AIProviderResponse("{invalid", "gemini-test-model"));
        CsrfCredentials csrf = getCsrfCredentials();

        mockMvc.perform(post("/api/interviews/{interviewId}/submit", interviewId)
                        .with(user(OWNER_EMAIL).roles("STUDENT"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("failed"))
                .andExpect(jsonPath("$.answers[0].evaluation.status").value("failed"));

        assertEquals(5, evaluationRepository.count());
        verify(aiProvider, times(10)).generate(anyString());

        mockMvc.perform(post("/api/interviews/{interviewId}/submit", interviewId)
                        .with(user(OWNER_EMAIL).roles("STUDENT"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("failed"));

        verify(aiProvider, times(10)).generate(anyString());
    }

    @Test
    void doesNotAllowAnotherStudentToReadOrEvaluateAnAnswer() throws Exception {
        Long answerId = answers.get(0).getId();
        CsrfCredentials csrf = getCsrfCredentials();

        mockMvc.perform(post("/api/answers/{answerId}/evaluate", answerId)
                        .with(user(OTHER_EMAIL).roles("STUDENT"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token()))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/answers/{answerId}/feedback", answerId)
                        .with(user(OTHER_EMAIL).roles("STUDENT")))
                .andExpect(status().isNotFound());

        assertEquals(0, evaluationRepository.count());
    }

    private int aiProviderCalls() {
        return org.mockito.Mockito.mockingDetails(aiProvider)
                .getInvocations()
                .size();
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
