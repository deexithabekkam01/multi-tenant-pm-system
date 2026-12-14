package com.saas.pm.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Request to authenticate an existing user. */
public record AuthLoginRequest(
        @Email @NotBlank String email,
        @NotBlank String password
) {
}
