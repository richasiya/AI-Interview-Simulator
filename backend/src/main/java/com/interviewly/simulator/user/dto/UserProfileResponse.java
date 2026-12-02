package com.interviewly.simulator.user.dto;

import com.interviewly.simulator.user.entity.UserRole;

import java.time.Instant;

public record UserProfileResponse(
        Long id,
        String name,
        String email,
        UserRole role,
        Instant createdAt
) {
}
