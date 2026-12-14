package com.saas.pm.backend.common;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;

/**
 * Snapshot of the calling user and the organization (tenant) active for the current request.
 * Every data access is scoped by {@link #organizationId()} so tenant data can never leak across orgs.
 */
public record CurrentTenant(
        UUID organizationId,
        UUID userId,
        String userEmail,
        Set<String> roles
) {
    public CurrentTenant {
        roles = roles == null ? Collections.emptySet() : Set.copyOf(roles);
    }
}
