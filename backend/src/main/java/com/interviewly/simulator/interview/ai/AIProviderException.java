package com.interviewly.simulator.interview.ai;

import org.springframework.http.HttpStatus;

public class AIProviderException extends RuntimeException {

    private final HttpStatus status;
    private final boolean retryable;
    private final String rawResponse;

    public AIProviderException(
            HttpStatus status,
            String message,
            boolean retryable,
            String rawResponse
    ) {
        super(message);
        this.status = status;
        this.retryable = retryable;
        this.rawResponse = rawResponse;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public boolean isRetryable() {
        return retryable;
    }

    public String getRawResponse() {
        return rawResponse;
    }
}
