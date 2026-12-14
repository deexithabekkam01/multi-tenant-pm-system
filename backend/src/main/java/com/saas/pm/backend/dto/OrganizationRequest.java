package com.saas.pm.backend.dto;

import jakarta.validation.constraints.NotBlank;

/** Request to create or rename an organization. */
public record OrganizationRequest(
        @NotBlank String name
) {
}
