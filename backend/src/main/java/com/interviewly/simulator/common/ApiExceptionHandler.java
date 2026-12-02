package com.interviewly.simulator.common;

import com.interviewly.simulator.common.dto.ApiError;
import com.interviewly.simulator.interview.ai.GeminiIntegrationException;
import com.interviewly.simulator.interview.exception.EvaluationWorkflowException;
import com.interviewly.simulator.interview.exception.InterviewAnswerSubmissionException;
import com.interviewly.simulator.user.exception.EmailAlreadyRegisteredException;
import com.interviewly.simulator.user.exception.PasswordTooLongException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException exception) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError fieldError : exception.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
        }

        return ResponseEntity.badRequest()
                .body(new ApiError("Request validation failed", fieldErrors));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadableRequest() {
        return ResponseEntity.badRequest()
                .body(new ApiError("Request body is invalid", Map.of()));
    }

    @ExceptionHandler(GeminiIntegrationException.class)
    public ResponseEntity<ApiError> handleGeminiIntegration(GeminiIntegrationException exception) {
        return ResponseEntity.status(exception.getStatus())
                .body(new ApiError(exception.getMessage(), Map.of()));
    }

    @ExceptionHandler(InterviewAnswerSubmissionException.class)
    public ResponseEntity<ApiError> handleInterviewAnswerSubmission(
            InterviewAnswerSubmissionException exception
    ) {
        return ResponseEntity.status(exception.getStatus())
                .body(new ApiError(exception.getMessage(), Map.of()));
    }

    @ExceptionHandler(EvaluationWorkflowException.class)
    public ResponseEntity<ApiError> handleEvaluationWorkflow(
            EvaluationWorkflowException exception
    ) {
        return ResponseEntity.status(exception.getStatus())
                .body(new ApiError(exception.getMessage(), Map.of()));
    }

    @ExceptionHandler(EmailAlreadyRegisteredException.class)
    public ResponseEntity<ApiError> handleDuplicateEmail(EmailAlreadyRegisteredException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError(exception.getMessage(), Map.of()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataConflict(DataIntegrityViolationException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError("The request conflicts with existing data", Map.of()));
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiError> handleBadCredentials() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ApiError("Invalid email or password", Map.of()));
    }

    @ExceptionHandler(PasswordTooLongException.class)
    public ResponseEntity<ApiError> handlePasswordTooLong(PasswordTooLongException exception) {
        return ResponseEntity.badRequest()
                .body(new ApiError(exception.getMessage(), Map.of()));
    }

    @ExceptionHandler(UsernameNotFoundException.class)
    public ResponseEntity<ApiError> handleUserNotFound() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiError("User not found", Map.of()));
    }
}
