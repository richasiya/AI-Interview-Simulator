package com.interviewly.simulator.interview.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewly.simulator.interview.repository.InterviewSessionRepository;
import com.interviewly.simulator.user.entity.User;
import com.interviewly.simulator.user.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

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
class InterviewSessionApiIntegrationTest {

    private static final String OWNER_EMAIL = "owner@example.com";
    private static final String OTHER_EMAIL = "other@example.com";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private InterviewSessionRepository sessionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void clearData() {
        sessionRepository.deleteAll();
        userRepository.deleteAll();
        userRepository.save(new User("Session Owner", OWNER_EMAIL, "encoded-password"));
        userRepository.save(new User("Other User", OTHER_EMAIL, "encoded-password"));
    }

    @Test
    void createsAndListsOnlyTheCurrentUsersSessions() throws Exception {
        CsrfCredentials csrf = getCsrfCredentials();

        mockMvc.perform(post("/api/interview-sessions")
                        .with(user(OWNER_EMAIL).roles("STUDENT"))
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
                .andExpect(jsonPath("$.topic").value("Java"))
                .andExpect(jsonPath("$.difficulty").value("MEDIUM"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());

        mockMvc.perform(post("/api/interview-sessions")
                        .with(user(OTHER_EMAIL).roles("STUDENT"))
                        .cookie(csrf.cookie())
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "topic": "Databases",
                                  "difficulty": "EASY"
                                }
                                """))
                .andExpect(status().isCreated());

        MvcResult ownerResult = mockMvc.perform(get("/api/interview-sessions")
                        .with(user(OWNER_EMAIL).roles("STUDENT")))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode ownerSessions = objectMapper.readTree(
                ownerResult.getResponse().getContentAsString()
        );
        assertEquals(1, ownerSessions.size());
        assertEquals("Java", ownerSessions.get(0).get("topic").asText());

        MvcResult otherResult = mockMvc.perform(get("/api/interview-sessions")
                        .with(user(OTHER_EMAIL).roles("STUDENT")))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode otherSessions = objectMapper.readTree(
                otherResult.getResponse().getContentAsString()
        );
        assertEquals(1, otherSessions.size());
        assertEquals("Databases", otherSessions.get(0).get("topic").asText());
    }

    @Test
    void listingSessionsRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/interview-sessions"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminRoleCannotUseStudentInterviewSessionApi() throws Exception {
        mockMvc.perform(get("/api/interview-sessions")
                        .with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isForbidden());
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
