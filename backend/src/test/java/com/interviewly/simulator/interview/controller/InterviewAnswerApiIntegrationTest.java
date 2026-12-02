package com.interviewly.simulator.interview.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewly.simulator.interview.InterviewDifficulty;
import com.interviewly.simulator.interview.entity.GeneratedQuestion;
import com.interviewly.simulator.interview.entity.InterviewAnswer;
import com.interviewly.simulator.interview.repository.EvaluationRepository;
import com.interviewly.simulator.interview.repository.InterviewSubmissionRepository;
import com.interviewly.simulator.interview.repository.GeneratedQuestionRepository;
import com.interviewly.simulator.interview.repository.InterviewAnswerRepository;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InterviewAnswerApiIntegrationTest {

    private static final String OWNER_EMAIL = "answer-owner@example.com";
    private static final String OTHER_EMAIL = "other-answer-owner@example.com";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GeneratedQuestionRepository questionRepository;

    @Autowired
    private InterviewAnswerRepository answerRepository;

    @Autowired
    private EvaluationRepository evaluationRepository;

    @Autowired
    private InterviewSubmissionRepository submissionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private UUID generationId;
    private List<GeneratedQuestion> generatedQuestions;

    @BeforeEach
    void prepareData() {
        evaluationRepository.deleteAll();
        answerRepository.deleteAll();
        submissionRepository.deleteAll();
        questionRepository.deleteAll();
        userRepository.deleteAll();

        User owner = userRepository.save(
                new User("Answer Owner", OWNER_EMAIL, "encoded-password")
        );
        User otherUser = userRepository.save(
                new User("Other Owner", OTHER_EMAIL, "encoded-password")
        );
        generationId = UUID.randomUUID();
        generatedQuestions = questionRepository.saveAll(List.of(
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
                ),
                new GeneratedQuestion(
                        UUID.randomUUID(),
                        otherUser,
                        "Java",
                        InterviewDifficulty.EASY,
                        "Another user's question?"
                )
        ));
        generatedQuestions = generatedQuestions.subList(0, 5);
    }

    @AfterEach
    void cleanUpData() {
        evaluationRepository.deleteAll();
        answerRepository.deleteAll();
        submissionRepository.deleteAll();
        questionRepository.deleteAll();
    }

    @Test
    void submitsAndPersistsAllFiveAnswersForTheCurrentStudent() throws Exception {
        CsrfCredentials csrf = getCsrfCredentials();

        MvcResult result = mockMvc.perform(post("/api/interview-answers")
                        .with(user(OWNER_EMAIL).roles("STUDENT"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestBody()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.generationId").value(generationId.toString()))
                .andExpect(jsonPath("$.savedAnswerCount").value(5))
                .andExpect(jsonPath("$.submissionId").isNotEmpty())
                .andExpect(jsonPath("$.submittedAt").isNotEmpty())
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertNotNull(response.get("submissionId"));
        assertEquals(5, answerRepository.count());

        List<InterviewAnswer> savedAnswers = answerRepository.findAll();
        assertEquals(1, savedAnswers.stream()
                .map(InterviewAnswer::getSubmissionId)
                .distinct()
                .count());
    }

    @Test
    void rejectsDuplicateQuestionIdsWithoutSavingPartialAnswers() throws Exception {
        CsrfCredentials csrf = getCsrfCredentials();
        List<Long> duplicateIds = List.of(
                generatedQuestions.get(0).getId(),
                generatedQuestions.get(0).getId(),
                generatedQuestions.get(2).getId(),
                generatedQuestions.get(3).getId(),
                generatedQuestions.get(4).getId()
        );

        mockMvc.perform(post("/api/interview-answers")
                        .with(user(OWNER_EMAIL).roles("STUDENT"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody(duplicateIds)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Submit one answer for each of the five questions in this interview"));

        assertEquals(0, answerRepository.count());
    }

    @Test
    void rejectsQuestionSetsOwnedByAnotherStudent() throws Exception {
        CsrfCredentials csrf = getCsrfCredentials();

        mockMvc.perform(post("/api/interview-answers")
                        .with(user(OTHER_EMAIL).roles("STUDENT"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestBody()))
                .andExpect(status().isNotFound());

        assertEquals(0, answerRepository.count());
    }

    private String validRequestBody() throws Exception {
        return requestBody(generatedQuestions.stream()
                .map(GeneratedQuestion::getId)
                .toList());
    }

    private String requestBody(List<Long> questionIds) throws Exception {
        List<Map<String, Object>> answers = IntStream.range(0, questionIds.size())
                .mapToObj(index -> Map.<String, Object>of(
                        "questionId", questionIds.get(index),
                        "answerText", "My considered answer to question " + (index + 1)
                ))
                .toList();
        return objectMapper.writeValueAsString(Map.of(
                "generationId", generationId,
                "answers", answers
        ));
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
