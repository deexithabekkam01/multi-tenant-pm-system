package com.saas.pm.backend.dto;

import com.saas.pm.backend.model.Role;
import java.time.Instant;
import java.util.UUID;

/** Organization membership with the referenced user's profile. */
public record MemberResponse(
        UUID id,
        UUID userId,
        String userEmail,
        Role role,
        Instant createdAt
) {
}
