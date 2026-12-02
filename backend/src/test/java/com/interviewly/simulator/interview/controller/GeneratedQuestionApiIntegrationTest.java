package com.interviewly.simulator.interview.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewly.simulator.interview.InterviewDifficulty;
import com.interviewly.simulator.interview.ai.GeminiIntegrationException;
import com.interviewly.simulator.interview.ai.GeminiQuestionGenerator;
import com.interviewly.simulator.interview.repository.GeneratedQuestionRepository;
import com.interviewly.simulator.user.entity.User;
import com.interviewly.simulator.user.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
class GeneratedQuestionApiIntegrationTest {

    private static final String USER_EMAIL = "candidate@example.com";
    private static final List<String> QUESTIONS = List.of(
            "How does a Java HashMap resolve collisions?",
            "When would you use an interface instead of an abstract class?",
            "How does garbage collection affect application performance?",
            "What is the difference between checked and unchecked exceptions?",
            "How would you make a Java service thread-safe?"
    );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GeneratedQuestionRepository questionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private GeminiQuestionGenerator questionGenerator;

    @BeforeEach
    void clearData() {
        questionRepository.deleteAll();
        userRepository.deleteAll();
        userRepository.save(new User("Candidate", USER_EMAIL, "encoded-password"));
    }

    @Test
    void generatesAndPersistsFiveQuestions() throws Exception {
        when(questionGenerator.generateQuestions("Java", InterviewDifficulty.MEDIUM))
                .thenReturn(QUESTIONS);
        CsrfCredentials csrf = getCsrfCredentials();

        MvcResult result = mockMvc.perform(post("/generateQuestions")
                        .with(user(USER_EMAIL).roles("STUDENT"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "topic": "Java",
                                  "difficulty": "MEDIUM"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.generationId").isNotEmpty())
                .andExpect(jsonPath("$.topic").value("Java"))
                .andExpect(jsonPath("$.difficulty").value("MEDIUM"))
                .andExpect(jsonPath("$.questions.length()").value(5))
                .andExpect(jsonPath("$.questions[0].question").value(QUESTIONS.get(0)))
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals(5, response.get("questions").size());
        assertEquals(5, questionRepository.count());
        assertNotNull(response.get("questions").get(0).get("id"));
    }

    @Test
    void invalidRequestIsRejectedWithoutCallingGemini() throws Exception {
        CsrfCredentials csrf = getCsrfCredentials();

        mockMvc.perform(post("/generateQuestions")
                        .with(user(USER_EMAIL).roles("STUDENT"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "topic": " ",
                                  "difficulty": "MEDIUM"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request validation failed"));

        assertEquals(0, questionRepository.count());
        verifyNoInteractions(questionGenerator);
    }

    @Test
    void providerUnavailableIsReturnedAsServiceUnavailableWithoutSaving() throws Exception {
        when(questionGenerator.generateQuestions("Java", InterviewDifficulty.MEDIUM))
                .thenThrow(new GeminiIntegrationException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "AI question generation is temporarily unavailable"
                ));
        CsrfCredentials csrf = getCsrfCredentials();

        mockMvc.perform(post("/generateQuestions")
                        .with(user(USER_EMAIL).roles("STUDENT"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "topic": "Java",
                                  "difficulty": "MEDIUM"
                                }
                                """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message")
                        .value("AI question generation is temporarily unavailable"));

        assertEquals(0, questionRepository.count());
    }

    @Test
    void generationRequiresAuthentication() throws Exception {
        CsrfCredentials csrf = getCsrfCredentials();
        mockMvc.perform(post("/generateQuestions")
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "topic": "Java",
                                  "difficulty": "MEDIUM"
                                }
                                """))
                .andExpect(status().isUnauthorized());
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
