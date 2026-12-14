package com.saas.pm.backend.dto;

import com.saas.pm.backend.model.ProjectStatus;
import jakarta.validation.constraints.NotBlank;

/** Request to create or update a project. */
public record ProjectRequest(
        @NotBlank String name,
        String code,
        String description,
        ProjectStatus status
) {
}
