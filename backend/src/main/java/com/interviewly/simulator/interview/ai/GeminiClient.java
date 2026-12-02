package com.interviewly.simulator.interview.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewly.simulator.config.GeminiProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Map;

@Component
public class GeminiClient implements BaseAIProvider {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);

    private final RestClient restClient;
    private final GeminiProperties properties;
    private final ObjectMapper objectMapper;

    public GeminiClient(
            RestClient geminiRestClient,
            GeminiProperties properties,
            ObjectMapper objectMapper
    ) {
        this.restClient = geminiRestClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public AIProviderResponse generate(String prompt) {
        if (properties.apiKey() == null || properties.apiKey().isBlank()) {
            throw new AIProviderException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI evaluation is not configured",
                    false,
                    null
            );
        }

        String responseBody;
        try {
            responseBody = restClient.post()
                    .uri("/models/{model}:generateContent", properties.model())
                    .header("x-goog-api-key", properties.apiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(createRequest(prompt))
                    .retrieve()
                    .body(String.class);
        } catch (RestClientResponseException exception) {
            int upstreamStatus = exception.getStatusCode().value();
            log.warn("Gemini evaluation returned HTTP status {}", upstreamStatus);
            boolean retryable = upstreamStatus == 429
                    || exception.getStatusCode().is5xxServerError();
            HttpStatus status = retryable ? HttpStatus.SERVICE_UNAVAILABLE : HttpStatus.BAD_GATEWAY;
            throw new AIProviderException(
                    status,
                    "AI evaluation could not be completed",
                    retryable,
                    null
            );
        } catch (ResourceAccessException exception) {
            log.warn("Gemini evaluation request timed out or failed to connect");
            throw new AIProviderException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI evaluation is temporarily unavailable",
                    true,
                    null
            );
        } catch (RestClientException exception) {
            log.warn("Gemini evaluation integration failed ({})", exception.getClass().getSimpleName());
            throw new AIProviderException(
                    HttpStatus.BAD_GATEWAY,
                    "AI evaluation could not be completed",
                    false,
                    null
            );
        }

        if (responseBody == null || responseBody.isBlank()) {
            throw new AIProviderException(
                    HttpStatus.BAD_GATEWAY,
                    "AI provider returned an empty response",
                    true,
                    responseBody
            );
        }

        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode textNode = root.path("candidates")
                    .path(0)
                    .path("content")
                    .path("parts")
                    .path(0)
                    .path("text");
            if (!textNode.isTextual() || textNode.textValue().isBlank()) {
                throw invalidResponse(responseBody);
            }
            return new AIProviderResponse(textNode.textValue(), properties.model());
        } catch (JsonProcessingException exception) {
            throw invalidResponse(responseBody);
        }
    }

    private GeminiRequest createRequest(String prompt) {
        Map<String, Object> outputSchema = Map.of(
                "type", "OBJECT",
                "properties", Map.of(
                        "score", Map.of("type", "NUMBER"),
                        "strengths", Map.of(
                                "type", "ARRAY",
                                "items", Map.of("type", "STRING")
                        ),
                        "weaknesses", Map.of(
                                "type", "ARRAY",
                                "items", Map.of("type", "STRING")
                        ),
                        "suggestions", Map.of(
                                "type", "ARRAY",
                                "items", Map.of("type", "STRING")
                        )
                ),
                "required", List.of("score", "strengths", "weaknesses", "suggestions")
        );
        GenerationConfig generationConfig = new GenerationConfig(
                "application/json",
                outputSchema,
                0.1,
                1000
        );
        return new GeminiRequest(
                List.of(new Content(List.of(new Part(prompt)))),
                generationConfig
        );
    }

    private AIProviderException invalidResponse(String responseBody) {
        log.warn("Gemini returned a response without usable text");
        return new AIProviderException(
                HttpStatus.BAD_GATEWAY,
                "AI provider returned an invalid response",
                true,
                responseBody
        );
    }

    private record GeminiRequest(List<Content> contents, GenerationConfig generationConfig) {
    }

    private record Content(List<Part> parts) {
    }

    private record Part(String text) {
    }

    private record GenerationConfig(
            String responseMimeType,
            Map<String, Object> responseSchema,
            double temperature,
            int maxOutputTokens
    ) {
    }
}
