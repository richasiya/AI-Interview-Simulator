package com.interviewly.simulator.auth.dto;

public record CsrfTokenResponse(String token, String headerName) {
}
