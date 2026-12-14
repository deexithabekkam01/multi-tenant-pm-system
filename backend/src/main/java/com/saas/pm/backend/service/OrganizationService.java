package com.saas.pm.backend.service;

import com.saas.pm.backend.dto.MemberRequest;
import com.saas.pm.backend.dto.MemberResponse;
import com.saas.pm.backend.dto.OrganizationRequest;
import com.saas.pm.backend.dto.OrganizationResponse;
import com.saas.pm.backend.common.ResourceNotFoundException;
import com.saas.pm.backend.model.Organization;
import com.saas.pm.backend.model.OrganizationMember;
import com.saas.pm.backend.model.Project;
import com.saas.pm.backend.model.Role;
import com.saas.pm.backend.model.Task;
import com.saas.pm.backend.model.User;
import com.saas.pm.backend.repository.OrganizationMemberRepository;
import com.saas.pm.backend.repository.OrganizationRepository;
import com.saas.pm.backend.repository.ProjectRepository;
import com.saas.pm.backend.repository.TaskRepository;
import com.saas.pm.backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Organization (tenant) lifecycle and membership management. */
@Service
@Transactional
public class OrganizationService {

    private final UserRepository users;
    private final OrganizationRepository organizations;
    private final OrganizationMemberRepository members;
    private final ProjectRepository projects;
    private final TaskRepository tasks;

    public OrganizationService(UserRepository users, OrganizationRepository organizations,
                               OrganizationMemberRepository members, ProjectRepository projects,
                               TaskRepository tasks) {
        this.users = users;
        this.organizations = organizations;
        this.members = members;
        this.projects = projects;
        this.tasks = tasks;
    }

    public OrganizationResponse create(UUID userId, OrganizationRequest request) {
        User user = users.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        String slug = slugify(request.name());
        if (organizations.existsBySlug(slug)) {
            throw new IllegalArgumentException("Organization name is already in use");
        }

        Organization organization = new Organization();
        organization.setName(request.name());
        organization.setSlug(slug);
        organizations.save(organization);

        OrganizationMember membership = new OrganizationMember();
        membership.setOrganization(organization);
        membership.setUser(user);
        membership.setRole(Role.OWNER);
        members.save(membership);

        return toResponse(organization);
    }

    @Transactional(readOnly = true)
    public List<OrganizationResponse> listMy(UUID userId) {
        return members.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(membership -> toResponse(membership.getOrganization()))
                .toList();
    }

    @Transactional(readOnly = true)
    public OrganizationResponse get(UUID organizationId, UUID userId) {
        requireMembership(organizationId, userId);
        Organization organization = organizations.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
        return toResponse(organization);
    }

    public OrganizationResponse update(UUID organizationId, UUID userId, OrganizationRequest request) {
        requireAdminOrOwnerMember(organizationId, userId);
        Organization organization = organizations.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
        String slug = slugify(request.name());
        if (!organization.getSlug().equals(slug) && organizations.existsBySlug(slug)) {
            throw new IllegalArgumentException("Organization name is already in use");
        }
        organization.setName(request.name());
        organization.setSlug(slug);
        organizations.save(organization);
        return toResponse(organization);
    }

    public void delete(UUID organizationId, UUID userId) {
        requireOwner(organizationId, userId);
        List<Project> organizationProjects = projects.findByOrganizationIdOrderByCreatedAtDesc(organizationId);
        for (Project project : organizationProjects) {
            tasks.deleteByProject(project);
        }
        projects.deleteByOrganizationId(organizationId);
        members.deleteByOrganizationId(organizationId);
        organizations.deleteById(organizationId);
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> listMembers(UUID organizationId, UUID userId) {
        requireMembership(organizationId, userId);
        return members.findByOrganizationIdOrderByCreatedAtDesc(organizationId).stream()
                .map(membership -> new MemberResponse(
                        membership.getId(),
                        membership.getUser().getId(),
                        membership.getUser().getEmail(),
                        membership.getRole(),
                        membership.getCreatedAt()))
                .toList();
    }

    public MemberResponse addMember(UUID organizationId, UUID actorId, MemberRequest request) {
        OrganizationMember actor = requireAdminOrOwnerMember(organizationId, actorId);
        User user = users.findById(request.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Organization organization = organizations.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
        if (members.existsByOrganizationIdAndUserId(organizationId, request.userId())) {
            throw new IllegalArgumentException("User is already a member of this organization");
        }
        Role requestedRole = request.role() == null ? Role.MEMBER : request.role();
        // Nobody can assign OWNER through the ordinary add-member endpoint.
        if (requestedRole == Role.OWNER) {
            throw new IllegalArgumentException("Cannot assign OWNER role through add-member endpoint");
        }
        // OWNER can add MEMBER or ADMIN. ADMIN can add MEMBER only.
        if (actor.getRole() == Role.ADMIN && requestedRole != Role.MEMBER) {
            throw new IllegalArgumentException("ADMIN can only assign MEMBER role");
        }
        OrganizationMember membership = new OrganizationMember();
        membership.setOrganization(organization);
        membership.setUser(user);
        membership.setRole(requestedRole);
        members.save(membership);
        return new MemberResponse(membership.getId(), user.getId(), user.getEmail(), requestedRole,
                membership.getCreatedAt());
    }

    public void removeMember(UUID organizationId, UUID actorId, UUID targetUserId) {
        OrganizationMember actor = requireAdminOrOwnerMember(organizationId, actorId);
        OrganizationMember target = members.findByOrganizationIdAndUserId(organizationId, targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Membership not found"));

        // OWNER cannot remove themselves through this operation.
        if (actorId.equals(targetUserId)) {
            throw new IllegalArgumentException("Cannot remove yourself through this operation");
        }

        // ADMIN can remove MEMBER users only; cannot remove OWNER or another ADMIN.
        if (actor.getRole() == Role.ADMIN && target.getRole() != Role.MEMBER) {
            throw new IllegalArgumentException("ADMIN can only remove MEMBER users");
        }

        // OWNER can remove ADMIN and MEMBER (self-removal already checked above).
        members.delete(target);
    }

    private void requireMembership(UUID organizationId, UUID userId) {
        if (!members.existsByOrganizationIdAndUserId(organizationId, userId)) {
            throw new ResourceNotFoundException("You are not a member of this organization");
        }
    }

    private void requireOwner(UUID organizationId, UUID userId) {
        OrganizationMember membership = members.findByOrganizationIdAndUserId(organizationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("You are not a member of this organization"));
        if (membership.getRole() != Role.OWNER) {
            throw new IllegalArgumentException("Only the organization owner can perform this action");
        }
    }

    private OrganizationMember requireAdminOrOwnerMember(UUID organizationId, UUID userId) {
        OrganizationMember membership = members.findByOrganizationIdAndUserId(organizationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("You are not a member of this organization"));
        if (membership.getRole() != Role.OWNER && membership.getRole() != Role.ADMIN) {
            throw new IllegalArgumentException("Insufficient role for this action");
        }
        return membership;
    }

    private static OrganizationResponse toResponse(Organization organization) {
        return new OrganizationResponse(organization.getId(), organization.getName(),
                organization.getSlug(), organization.getCreatedAt());
    }

    private static String slugify(String name) {
        return name.toLowerCase().trim()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^[-]+|[-]+$", "");
    }
}
