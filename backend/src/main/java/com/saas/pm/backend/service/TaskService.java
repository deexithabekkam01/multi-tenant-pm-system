package com.saas.pm.backend.service;

import com.saas.pm.backend.dto.TaskRequest;
import com.saas.pm.backend.dto.TaskResponse;
import com.saas.pm.backend.common.ResourceNotFoundException;
import com.saas.pm.backend.model.Project;
import com.saas.pm.backend.model.Task;
import com.saas.pm.backend.model.TaskPriority;
import com.saas.pm.backend.model.TaskStatus;
import com.saas.pm.backend.model.User;
import com.saas.pm.backend.repository.OrganizationMemberRepository;
import com.saas.pm.backend.repository.ProjectRepository;
import com.saas.pm.backend.repository.TaskRepository;
import com.saas.pm.backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Task lifecycle, scoped to the project's organization. */
@Service
@Transactional
public class TaskService {

    private final ProjectRepository projects;
    private final TaskRepository tasks;
    private final UserRepository users;
    private final OrganizationMemberRepository members;

    public TaskService(ProjectRepository projects, TaskRepository tasks, UserRepository users,
                       OrganizationMemberRepository members) {
        this.projects = projects;
        this.tasks = tasks;
        this.users = users;
        this.members = members;
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> list(UUID projectId, UUID organizationId) {
        Project project = requireProjectInOrganization(projectId, organizationId);
        return tasks.findByProjectIdOrderByCreatedAtDesc(project.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TaskResponse get(UUID taskId, UUID organizationId) {
        Task task = tasks.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));
        if (!task.getProject().getOrganization().getId().equals(organizationId)) {
            throw new ResourceNotFoundException("Task not found in this organization");
        }
        return toResponse(task);
    }

    public TaskResponse create(UUID projectId, UUID organizationId, UUID userId, TaskRequest request) {
        Project project = requireProjectInOrganization(projectId, organizationId);

        User assignee = null;
        if (request.assigneeId() != null) {
            assignee = users.findById(request.assigneeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Assignee user not found"));
            // An assignee must be a member of the organization that owns the project.
            if (!members.existsByOrganizationIdAndUserId(organizationId, assignee.getId())) {
                throw new IllegalArgumentException("Assignee is not a member of this organization");
            }
        }

        Task task = new Task();
        task.setTitle(request.title() == null ? "" : request.title());
        task.setDescription(request.description());
        task.setStatus(request.status() == null ? TaskStatus.TODO : request.status());
        task.setPriority(request.priority() == null ? TaskPriority.MEDIUM : request.priority());
        task.setProject(project);
        task.setAssignee(assignee);
        task.setDueDate(request.dueDate());
        tasks.save(task);

        return toResponse(task);
    }

    public TaskResponse update(UUID taskId, UUID organizationId, TaskRequest request) {
        Task task = tasks.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));
        if (!task.getProject().getOrganization().getId().equals(organizationId)) {
            throw new ResourceNotFoundException("Task not found in this organization");
        }
        if (request.title() != null) {
            task.setTitle(request.title());
        }
        if (request.description() != null) {
            task.setDescription(request.description());
        }
        if (request.status() != null) {
            task.setStatus(request.status());
        }
        if (request.priority() != null) {
            task.setPriority(request.priority());
        }
        if (request.assigneeId() != null) {
            User assignee = users.findById(request.assigneeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Assignee user not found"));
            // An assignee must be a member of the organization that owns the project.
            if (!members.existsByOrganizationIdAndUserId(organizationId, assignee.getId())) {
                throw new IllegalArgumentException("Assignee is not a member of this organization");
            }
            task.setAssignee(assignee);
        }
        if (request.dueDate() != null) {
            task.setDueDate(request.dueDate());
        }
        tasks.save(task);
        return toResponse(task);
    }

    public void delete(UUID taskId, UUID organizationId) {
        Task task = tasks.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));
        if (!task.getProject().getOrganization().getId().equals(organizationId)) {
            throw new ResourceNotFoundException("Task not found in this organization");
        }
        tasks.delete(task);
    }

    private Project requireProjectInOrganization(UUID projectId, UUID organizationId) {
        return projects.findByOrganizationIdAndId(organizationId, projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found in this organization"));
    }

    private TaskResponse toResponse(Task task) {
        return new TaskResponse(task.getId(), task.getProject().getId(), task.getTitle(),
                task.getDescription(), task.getStatus(), task.getPriority(),
                task.getAssignee() == null ? null : task.getAssignee().getId(),
                task.getDueDate(), task.getCreatedAt(), task.getUpdatedAt());
    }
}
