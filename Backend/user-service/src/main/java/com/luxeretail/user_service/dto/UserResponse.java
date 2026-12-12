package com.luxeretail.user_service.dto;

import com.luxeretail.user_service.model.UserRole;

import java.time.Instant;

public record UserResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String phone,
        UserRole role,
        Instant createdAt,
        Instant updatedAt) {
}
