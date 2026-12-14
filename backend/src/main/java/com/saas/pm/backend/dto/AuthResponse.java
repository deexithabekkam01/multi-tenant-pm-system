package com.saas.pm.backend.dto;

/** Successful authentication response: JWT plus the current user's profile. */
public record AuthResponse(String token, UserResponse user) {
}
