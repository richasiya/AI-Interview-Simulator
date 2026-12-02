package com.interviewly.simulator.interview.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewly.simulator.config.GeminiProperties;
import com.interviewly.simulator.interview.InterviewDifficulty;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GeminiQuestionGeneratorTest {

    private static final String BASE_URL =
            "https://generativelanguage.googleapis.com/v1beta";
    private static final String MODEL = "gemini-2.5-flash";

    @Test
    void sendsPromptToGeminiAndParsesFiveQuestions() throws Exception {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ObjectMapper objectMapper = new ObjectMapper();
        GeminiQuestionGenerator generator = new GeminiQuestionGenerator(
                builder.build(),
                properties("test-api-key"),
                objectMapper
        );
        List<Map<String, String>> generated = List.of(
                Map.of("question", "Question one?"),
                Map.of("question", "Question two?"),
                Map.of("question", "Question three?"),
                Map.of("question", "Question four?"),
                Map.of("question", "Question five?")
        );
        String generatedText = objectMapper.writeValueAsString(generated);
        String response = objectMapper.writeValueAsString(Map.of(
                "candidates", List.of(Map.of(
                        "content", Map.of(
                                "parts", List.of(Map.of("text", generatedText))
                        )
                ))
        ));

        server.expect(requestTo(BASE_URL + "/models/" + MODEL + ":generateContent"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "test-api-key"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Java")))
                .andRespond(withSuccess(response, MediaType.APPLICATION_JSON));

        assertEquals(
                List.of(
                        "Question one?",
                        "Question two?",
                        "Question three?",
                        "Question four?",
                        "Question five?"
                ),
                generator.generateQuestions("Java", InterviewDifficulty.MEDIUM)
        );
        server.verify();
    }

    @Test
    void rejectsResponsesThatDoNotContainExactlyFiveQuestions() throws Exception {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ObjectMapper objectMapper = new ObjectMapper();
        GeminiQuestionGenerator generator = new GeminiQuestionGenerator(
                builder.build(),
                properties("test-api-key"),
                objectMapper
        );
        String response = objectMapper.writeValueAsString(Map.of(
                "candidates", List.of(Map.of(
                        "content", Map.of(
                                "parts", List.of(Map.of(
                                        "text", "[{\"question\":\"Only one?\"}]"
                                ))
                        )
                ))
        ));
        server.expect(requestTo(BASE_URL + "/models/" + MODEL + ":generateContent"))
                .andRespond(withSuccess(response, MediaType.APPLICATION_JSON));

        GeminiIntegrationException exception = assertThrows(
                GeminiIntegrationException.class,
                () -> generator.generateQuestions("Java", InterviewDifficulty.MEDIUM)
        );

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatus());
        server.verify();
    }

    private GeminiProperties properties(String apiKey) {
        return new GeminiProperties(
                apiKey,
                MODEL,
                BASE_URL,
                Duration.ofSeconds(5),
                Duration.ofSeconds(30)
        );
    }
}
