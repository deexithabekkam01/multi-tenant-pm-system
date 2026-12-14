package com.saas.pm.backend.dto;

import com.saas.pm.backend.model.TaskPriority;
import com.saas.pm.backend.model.TaskStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Task representation sent to clients. */
public record TaskResponse(
        UUID id,
        UUID projectId,
        String title,
        String description,
        TaskStatus status,
        TaskPriority priority,
        UUID assigneeId,
        LocalDate dueDate,
        Instant createdAt,
        Instant updatedAt
) {
}
