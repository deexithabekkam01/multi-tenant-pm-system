package com.saas.pm.backend.dto;

import java.time.Instant;
import java.util.UUID;

/** Organization (tenant) representation sent to clients. */
public record OrganizationResponse(
        UUID id,
        String name,
        String slug,
        Instant createdAt
) {
}
