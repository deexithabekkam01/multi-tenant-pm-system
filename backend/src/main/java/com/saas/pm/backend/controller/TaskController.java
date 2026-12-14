package com.saas.pm.backend.controller;

import com.saas.pm.backend.common.TenantContext;
import com.saas.pm.backend.dto.TaskRequest;
import com.saas.pm.backend.dto.TaskResponse;
import com.saas.pm.backend.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    public ResponseEntity<List<TaskResponse>> list(@RequestParam UUID projectId) {
        UUID organizationId = requireOrganization();
        return ResponseEntity.ok(taskService.list(projectId, organizationId));
    }

    @PostMapping
    public ResponseEntity<TaskResponse> create(@RequestParam UUID projectId,
                                               @AuthenticationPrincipal String userId,
                                               @Valid @RequestBody TaskRequest request) {
        UUID organizationId = requireOrganization();
        return ResponseEntity.ok(taskService.create(projectId, organizationId, UUID.fromString(userId), request));
    }

    @GetMapping("/{taskId}")
    public ResponseEntity<TaskResponse> get(@PathVariable UUID taskId) {
        UUID organizationId = requireOrganization();
        return ResponseEntity.ok(taskService.get(taskId, organizationId));
    }

    @PutMapping("/{taskId}")
    public ResponseEntity<TaskResponse> update(@PathVariable UUID taskId,
                                               @Valid @RequestBody TaskRequest request) {
        UUID organizationId = requireOrganization();
        return ResponseEntity.ok(taskService.update(taskId, organizationId, request));
    }

    @DeleteMapping("/{taskId}")
    public ResponseEntity<Void> delete(@PathVariable UUID taskId) {
        UUID organizationId = requireOrganization();
        taskService.delete(taskId, organizationId);
        return ResponseEntity.noContent().build();
    }

    private UUID requireOrganization() {
        UUID organizationId = TenantContext.organizationId();
        if (organizationId == null) {
            throw new IllegalArgumentException("X-Organization-Id header is required");
        }
        return organizationId;
    }
}
