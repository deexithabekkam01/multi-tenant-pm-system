package com.saas.pm.backend.dto;

import com.saas.pm.backend.model.TaskPriority;
import com.saas.pm.backend.model.TaskStatus;
import java.time.LocalDate;
import java.util.UUID;

/** Request to create or update a task. */
public record TaskRequest(
        String title,
        String description,
        TaskStatus status,
        TaskPriority priority,
        UUID assigneeId,
        LocalDate dueDate
) {
}
