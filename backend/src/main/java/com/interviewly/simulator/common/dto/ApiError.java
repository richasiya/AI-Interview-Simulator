package com.interviewly.simulator.common.dto;

import java.util.Map;

public record ApiError(String message, Map<String, String> fieldErrors) {
}
