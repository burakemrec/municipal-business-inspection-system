package com.municipality.inspection.user.dto;

import com.municipality.inspection.user.entity.Role;

import java.time.Instant;

public record UserResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        Role role,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
