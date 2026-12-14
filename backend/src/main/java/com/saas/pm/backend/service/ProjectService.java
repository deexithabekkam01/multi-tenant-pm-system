package com.saas.pm.backend.service;

import com.saas.pm.backend.dto.ProjectRequest;
import com.saas.pm.backend.dto.ProjectResponse;
import com.saas.pm.backend.common.ResourceNotFoundException;
import com.saas.pm.backend.model.Organization;
import com.saas.pm.backend.model.Project;
import com.saas.pm.backend.model.ProjectStatus;
import com.saas.pm.backend.repository.OrganizationMemberRepository;
import com.saas.pm.backend.repository.OrganizationRepository;
import com.saas.pm.backend.repository.ProjectRepository;
import com.saas.pm.backend.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Project lifecycle, always scoped to a single organization. */
@Service
@Transactional
public class ProjectService {

    private final OrganizationMemberRepository members;
    private final OrganizationRepository organizations;
    private final ProjectRepository projects;
    private final TaskRepository tasks;

    public ProjectService(OrganizationMemberRepository members, OrganizationRepository organizations,
                          ProjectRepository projects, TaskRepository tasks) {
        this.members = members;
        this.organizations = organizations;
        this.projects = projects;
        this.tasks = tasks;
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> list(UUID organizationId) {
        return projects.findByOrganizationIdOrderByCreatedAtDesc(organizationId).stream()
                .map(this::toResponse)
                .toList();
    }

    public ProjectResponse create(UUID organizationId, UUID userId, ProjectRequest request) {
        requireMembership(organizationId, userId);
        Organization organization = organizations.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));

        Project project = new Project();
        project.setName(request.name());
        project.setCode(request.code());
        project.setDescription(request.description());
        project.setStatus(request.status() == null ? ProjectStatus.ACTIVE : request.status());
        project.setOrganization(organization);
        projects.save(project);

        return toResponse(project);
    }

    @Transactional(readOnly = true)
    public ProjectResponse get(UUID organizationId, UUID projectId) {
        Project project = projects.findByOrganizationIdAndId(organizationId, projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        return toResponse(project);
    }

    public ProjectResponse update(UUID organizationId, UUID projectId, ProjectRequest request) {
        Project project = projects.findByOrganizationIdAndId(organizationId, projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        if (request.name() != null) {
            project.setName(request.name());
        }
        if (request.code() != null) {
            project.setCode(request.code());
        }
        if (request.description() != null) {
            project.setDescription(request.description());
        }
        if (request.status() != null) {
            project.setStatus(request.status());
        }
        projects.save(project);
        return toResponse(project);
    }

    public void delete(UUID organizationId, UUID projectId) {
        Project project = projects.findByOrganizationIdAndId(organizationId, projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        tasks.deleteByProject(project);
        projects.delete(project);
    }

    @Transactional(readOnly = true)
    public Project requireProject(UUID organizationId, UUID projectId) {
        return projects.findByOrganizationIdAndId(organizationId, projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
    }

    private void requireMembership(UUID organizationId, UUID userId) {
        if (!members.existsByOrganizationIdAndUserId(organizationId, userId)) {
            throw new ResourceNotFoundException("You are not a member of this organization");
        }
    }

    private ProjectResponse toResponse(Project project) {
        return new ProjectResponse(project.getId(), project.getName(), project.getCode(),
                project.getDescription(), project.getStatus(), project.getOrganization().getId(),
                project.getCreatedAt(), project.getUpdatedAt());
    }
}
