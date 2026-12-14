package com.saas.pm.backend.dto;

import com.saas.pm.backend.model.ProjectStatus;
import java.time.Instant;
import java.util.UUID;

/** Project representation sent to clients. */
public record ProjectResponse(
        UUID id,
        String name,
        String code,
        String description,
        ProjectStatus status,
        UUID organizationId,
        Instant createdAt,
        Instant updatedAt
) {
}
