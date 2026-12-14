package com.saas.pm.backend.dto;

import java.util.UUID;

/** Public user profile (never includes the password hash). */
public record UserResponse(
        UUID id,
        String email,
        String fullName
) {
}
