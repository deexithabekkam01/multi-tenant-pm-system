package com.saas.pm.backend.controller;

import com.saas.pm.backend.common.TenantContext;
import com.saas.pm.backend.dto.ProjectRequest;
import com.saas.pm.backend.dto.ProjectResponse;
import com.saas.pm.backend.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public ResponseEntity<List<ProjectResponse>> list(@AuthenticationPrincipal String userId) {
        UUID organizationId = requireOrganization();
        return ResponseEntity.ok(projectService.list(organizationId));
    }

    @PostMapping
    public ResponseEntity<ProjectResponse> create(@AuthenticationPrincipal String userId,
                                                  @Valid @RequestBody ProjectRequest request) {
        UUID organizationId = requireOrganization();
        return ResponseEntity.ok(projectService.create(organizationId, UUID.fromString(userId), request));
    }

    @GetMapping("/{projectId}")
    public ResponseEntity<ProjectResponse> get(@PathVariable UUID projectId) {
        UUID organizationId = requireOrganization();
        return ResponseEntity.ok(projectService.get(organizationId, projectId));
    }

    @PutMapping("/{projectId}")
    public ResponseEntity<ProjectResponse> update(@PathVariable UUID projectId,
                                                  @Valid @RequestBody ProjectRequest request) {
        UUID organizationId = requireOrganization();
        return ResponseEntity.ok(projectService.update(organizationId, projectId, request));
    }

    @DeleteMapping("/{projectId}")
    public ResponseEntity<Void> delete(@PathVariable UUID projectId) {
        UUID organizationId = requireOrganization();
        projectService.delete(organizationId, projectId);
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
