package com.interviewly.simulator.interview.exception;

import org.springframework.http.HttpStatus;

public class InterviewAnswerSubmissionException extends RuntimeException {

    private final HttpStatus status;

    public InterviewAnswerSubmissionException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
