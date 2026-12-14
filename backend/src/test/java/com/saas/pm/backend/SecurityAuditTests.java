package com.saas.pm.backend;

import com.saas.pm.backend.config.JwtUtil;
import com.saas.pm.backend.common.CurrentTenant;
import com.saas.pm.backend.common.TenantContext;
import com.saas.pm.backend.dto.AuthLoginRequest;
import com.saas.pm.backend.dto.AuthRegisterRequest;
import com.saas.pm.backend.dto.AuthResponse;
import com.saas.pm.backend.dto.MemberRequest;
import com.saas.pm.backend.dto.MemberResponse;
import com.saas.pm.backend.dto.OrganizationRequest;
import com.saas.pm.backend.dto.OrganizationResponse;
import com.saas.pm.backend.dto.ProjectRequest;
import com.saas.pm.backend.dto.TaskRequest;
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
import com.saas.pm.backend.service.AuthService;
import com.saas.pm.backend.service.OrganizationService;
import com.saas.pm.backend.service.ProjectService;
import com.saas.pm.backend.service.TaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Comprehensive security audit tests for the Multi-Tenant SaaS PM System.
 *
 * Covers: registration/login, password hashing, organization role assignment
 * (OWNER/ADMIN/MEMBER), task assignee org validation, organization update/remove
 * permissions, cross-organization access isolation, and tenant context cleanup.
 */
@SpringBootTest
@Transactional
class SecurityAuditTests {

    @Autowired private AuthService authService;
    @Autowired private OrganizationService orgService;
    @Autowired private ProjectService projectService;
    @Autowired private TaskService taskService;
    @Autowired private JwtUtil jwtUtil;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private UserRepository userRepository;
    @Autowired private OrganizationRepository orgRepository;
    @Autowired private OrganizationMemberRepository memberRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private TaskRepository taskRepository;

    private UUID ownerUserId;
    private UUID adminUserId;
    private UUID memberUserId;
    private UUID outsiderUserId;
    private UUID orgId;
    private UUID otherOrgId;
    private UUID projectId;
    private UUID taskId;

    @BeforeEach
    void setUp() {
        // Create users directly with hashed passwords
        ownerUserId = createUser("owner@test.com", "Owner User");
        adminUserId = createUser("admin@test.com", "Admin User");
        memberUserId = createUser("member@test.com", "Member User");
        outsiderUserId = createUser("outsider@test.com", "Outsider User");

        // Create two organizations
        orgId = orgService.create(ownerUserId, new OrganizationRequest("Test Org")).id();
        otherOrgId = orgService.create(outsiderUserId, new OrganizationRequest("Other Org")).id();

        // Add admin and member to orgId (owner is already a member from create)
        orgService.addMember(orgId, ownerUserId, new MemberRequest(adminUserId, Role.ADMIN));
        orgService.addMember(orgId, ownerUserId, new MemberRequest(memberUserId, Role.MEMBER));

        // Create project in orgId
        projectId = projectService.create(orgId, ownerUserId,
                new ProjectRequest("Test Project", "TP", "desc",
                        com.saas.pm.backend.model.ProjectStatus.ACTIVE)).id();

        // Create project in otherOrgId (for cross-org tests)
        UUID otherProjectId = projectService.create(otherOrgId, outsiderUserId,
                new ProjectRequest("Other Project", "OP", "desc",
                        com.saas.pm.backend.model.ProjectStatus.ACTIVE)).id();

        // Create tasks
        taskId = taskService.create(projectId, orgId, ownerUserId,
                new com.saas.pm.backend.dto.TaskRequest("Test Task", null,
                        com.saas.pm.backend.model.TaskStatus.TODO,
                        com.saas.pm.backend.model.TaskPriority.MEDIUM, null, null)).id();

        UUID otherTaskId = taskService.create(otherProjectId, otherOrgId, outsiderUserId,
                new com.saas.pm.backend.dto.TaskRequest("Other Task", null,
                        com.saas.pm.backend.model.TaskStatus.TODO,
                        com.saas.pm.backend.model.TaskPriority.MEDIUM, null, null)).id();
    }

    private UUID createUser(String email, String fullName) {
        User user = new User();
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode("password123"));
        user.setFullName(fullName);
        return userRepository.save(user).getId();
    }

    private String tokenFor(UUID userId, String email, Role role) {
        return jwtUtil.generateToken(userId, email, Set.of(role.name()));
    }

    // ================================================================
    // 1. Registration and login
    // ================================================================

    @Test
    void testRegistrationCreatesUserWithHashedPassword() {
        AuthResponse response = authService.register(new AuthRegisterRequest(
                "newuser@test.com", "password123", "New User", "New Org"));

        assertThat(response.token()).isNotNull();
        assertThat(response.user().email()).isEqualTo("newuser@test.com");

        var savedUser = userRepository.findByEmail("newuser@test.com");
        assertThat(savedUser).isPresent();
        assertThat(savedUser.get().getPassword()).startsWith("$2a$");
        assertThat(passwordEncoder.matches("password123", savedUser.get().getPassword())).isTrue();
    }

    @Test
    void testLoginReturnsValidToken() {
        authService.register(new AuthRegisterRequest(
                "loginuser@test.com", "password123", "Login User", "Login Org"));

        AuthResponse response = authService.login(new AuthLoginRequest(
                "loginuser@test.com", "password123"));

        assertThat(response.token()).isNotNull();
        assertThat(response.user().email()).isEqualTo("loginuser@test.com");
    }

    @Test
    void testLoginRejectsWrongPassword() {
        authService.register(new AuthRegisterRequest(
                "wrongpw@test.com", "password123", "Wrong PW", "Wrong Org"));

        assertThatThrownBy(() -> authService.login(new AuthLoginRequest(
                "wrongpw@test.com", "wrongpassword")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid email or password");
    }

    @Test
    void testLoginRejectsUnknownUser() {
        assertThatThrownBy(() -> authService.login(new AuthLoginRequest(
                "nonexistent@test.com", "password123")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid email or password");
    }

    // ================================================================
    // 2. Organization role assignment (addMember)
    // ================================================================

    @Test
    void testOwnerCanAddMember() {
        UUID newUserId = createUser("newmember@test.com", "New Member");
        MemberResponse response = orgService.addMember(orgId, ownerUserId,
                new MemberRequest(newUserId, Role.MEMBER));

        assertThat(response.role()).isEqualTo(Role.MEMBER);
        assertThat(response.userId()).isEqualTo(newUserId);
    }

    @Test
    void testOwnerCanAddAdmin() {
        UUID newUserId = createUser("newadmin@test.com", "New Admin");
        MemberResponse response = orgService.addMember(orgId, ownerUserId,
                new MemberRequest(newUserId, Role.ADMIN));

        assertThat(response.role()).isEqualTo(Role.ADMIN);
    }

    @Test
    void testAdminCanAddMember() {
        UUID newUserId = createUser("adminadded@test.com", "Admin Added");
        MemberResponse response = orgService.addMember(orgId, adminUserId,
                new MemberRequest(newUserId, Role.MEMBER));

        assertThat(response.role()).isEqualTo(Role.MEMBER);
    }

    @Test
    void testAdminCannotAddAdmin() {
        UUID newUserId = createUser("cannotadmin@test.com", "Cannot Admin");
        assertThatThrownBy(() -> orgService.addMember(orgId, adminUserId,
                new MemberRequest(newUserId, Role.ADMIN)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("ADMIN can only assign MEMBER role");
    }

    @Test
    void testAdminCannotAssignOwner() {
        UUID newUserId = createUser("cannotowner@test.com", "Cannot Owner");
        assertThatThrownBy(() -> orgService.addMember(orgId, adminUserId,
                new MemberRequest(newUserId, Role.OWNER)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Cannot assign OWNER role through add-member endpoint");
    }

    @Test
    void testOwnerCannotAssignOwnerThroughAddMember() {
        UUID newUserId = createUser("ownercannotowner@test.com", "Owner Cannot Owner");
        assertThatThrownBy(() -> orgService.addMember(orgId, ownerUserId,
                new MemberRequest(newUserId, Role.OWNER)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Cannot assign OWNER role through add-member endpoint");
    }

    @Test
    void testMemberCannotAddAnyone() {
        UUID newUserId = createUser("membercannotadd@test.com", "Member Cannot Add");
        assertThatThrownBy(() -> orgService.addMember(orgId, memberUserId,
                new MemberRequest(newUserId, Role.MEMBER)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Insufficient role for this action");
    }

    @Test
    void testAddMemberRejectsDuplicateMembership() {
        assertThatThrownBy(() -> orgService.addMember(orgId, ownerUserId,
                new MemberRequest(adminUserId, Role.MEMBER)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("User is already a member of this organization");
    }

    @Test
    void testAddMemberRejectsUnknownUser() {
        assertThatThrownBy(() -> orgService.addMember(orgId, ownerUserId,
                new MemberRequest(UUID.randomUUID(), Role.MEMBER)))
                .isInstanceOf(com.saas.pm.backend.common.ResourceNotFoundException.class);
    }

    // ================================================================
    // 3. Organization update permissions
    // ================================================================

    @Test
    void testOwnerCanUpdateOrganization() {
        OrganizationResponse response = orgService.update(orgId, ownerUserId,
                new OrganizationRequest("Updated Org"));

        assertThat(response.name()).isEqualTo("Updated Org");
    }

    @Test
    void testAdminCanUpdateOrganization() {
        OrganizationResponse response = orgService.update(orgId, adminUserId,
                new OrganizationRequest("Admin Updated"));

        assertThat(response.name()).isEqualTo("Admin Updated");
    }

    @Test
    void testMemberCannotUpdateOrganization() {
        assertThatThrownBy(() -> orgService.update(orgId, memberUserId,
                new OrganizationRequest("Member Updated")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Insufficient role for this action");
    }

    // ================================================================
    // 4. Member removal permissions
    // ================================================================

    @Test
    void testOwnerCanRemoveMember() {
        orgService.removeMember(orgId, ownerUserId, memberUserId);
        assertThat(memberRepository.findByOrganizationIdAndUserId(orgId, memberUserId)).isEmpty();
    }

    @Test
    void testOwnerCanRemoveAdmin() {
        orgService.removeMember(orgId, ownerUserId, adminUserId);
        assertThat(memberRepository.findByOrganizationIdAndUserId(orgId, adminUserId)).isEmpty();
    }

    @Test
    void testOwnerCannotRemoveThemselves() {
        assertThatThrownBy(() -> orgService.removeMember(orgId, ownerUserId, ownerUserId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Cannot remove yourself through this operation");
    }

    @Test
    void testAdminCanRemoveMember() {
        orgService.removeMember(orgId, adminUserId, memberUserId);
        assertThat(memberRepository.findByOrganizationIdAndUserId(orgId, memberUserId)).isEmpty();
    }

    @Test
    void testAdminCannotRemoveAnotherAdmin() {
        UUID anotherAdminId = createUser("anotheradmin@test.com", "Another Admin");
        orgService.addMember(orgId, ownerUserId, new MemberRequest(anotherAdminId, Role.ADMIN));
        assertThatThrownBy(() -> orgService.removeMember(orgId, adminUserId, anotherAdminId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("ADMIN can only remove MEMBER users");
    }

    @Test
    void testAdminCannotRemoveOwner() {
        assertThatThrownBy(() -> orgService.removeMember(orgId, adminUserId, ownerUserId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("ADMIN can only remove MEMBER users");
    }

    @Test
    void testMemberCannotRemoveAnyone() {
        assertThatThrownBy(() -> orgService.removeMember(orgId, memberUserId, adminUserId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Insufficient role for this action");
    }

    // ================================================================
    // 5. Task assignee org membership validation
    // ================================================================

    @Test
    void testTaskCreationWithSameOrgAssigneeSucceeds() {
        var response = taskService.create(projectId, orgId, ownerUserId,
                new TaskRequest("Assigned Task", null,
                        com.saas.pm.backend.model.TaskStatus.TODO,
                        com.saas.pm.backend.model.TaskPriority.HIGH, memberUserId, null));

        assertThat(response.assigneeId()).isEqualTo(memberUserId);
    }

    @Test
    void testTaskCreationWithCrossOrgAssigneeFails() {
        assertThatThrownBy(() -> taskService.create(projectId, orgId, ownerUserId,
                new TaskRequest("Cross Org Task", null,
                        com.saas.pm.backend.model.TaskStatus.TODO,
                        com.saas.pm.backend.model.TaskPriority.HIGH, outsiderUserId, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Assignee is not a member of this organization");
    }

    @Test
    void testTaskUpdateWithSameOrgAssigneeSucceeds() {
        var response = taskService.update(taskId, orgId,
                new TaskRequest(null, null, null, null, adminUserId, null));

        assertThat(response.assigneeId()).isEqualTo(adminUserId);
    }

    @Test
    void testTaskUpdateWithCrossOrgAssigneeFails() {
        assertThatThrownBy(() -> taskService.update(taskId, orgId,
                new TaskRequest(null, null, null, null, outsiderUserId, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Assignee is not a member of this organization");
    }

    // ================================================================
    // 6. Cross-organization access isolation
    // ================================================================

    @Test
    void testCrossOrgProjectAccessFails() {
        assertThatThrownBy(() -> projectService.get(otherOrgId, projectId))
                .isInstanceOf(com.saas.pm.backend.common.ResourceNotFoundException.class);
    }

    @Test
    void testCrossOrgTaskAccessFails() {
        assertThatThrownBy(() -> taskService.get(taskId, otherOrgId))
                .isInstanceOf(com.saas.pm.backend.common.ResourceNotFoundException.class);
    }

    @Test
    void testCrossOrgTaskCreationFails() {
        UUID otherProjectId = projectRepository.findByOrganizationIdOrderByCreatedAtDesc(otherOrgId).stream()
                .findFirst().orElseThrow().getId();
        assertThatThrownBy(() -> taskService.create(otherProjectId, orgId, ownerUserId,
                new com.saas.pm.backend.dto.TaskRequest("Cross Project Task", null,
                        com.saas.pm.backend.model.TaskStatus.TODO,
                        com.saas.pm.backend.model.TaskPriority.MEDIUM, null, null)))
                .isInstanceOf(com.saas.pm.backend.common.ResourceNotFoundException.class);
    }

    // ================================================================
    // 9. Tenant context cleanup
    // ================================================================

    @Test
    void testTenantContextClearedAfterManualClear() {
        TenantContext.set(new CurrentTenant(orgId, ownerUserId, "owner@test.com",
                Set.of(Role.OWNER.name())));
        assertThat(TenantContext.hasOrganization()).isTrue();
        TenantContext.clear();
        assertThat(TenantContext.hasOrganization()).isFalse();
    }
}
