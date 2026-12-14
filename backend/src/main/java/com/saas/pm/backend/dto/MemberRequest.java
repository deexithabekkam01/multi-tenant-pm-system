package com.saas.pm.backend.dto;

import com.saas.pm.backend.model.Role;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** Request to add or update a membership in an organization. */
public record MemberRequest(
        @NotNull UUID userId,
        Role role
) {
}
