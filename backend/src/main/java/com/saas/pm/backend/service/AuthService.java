package com.saas.pm.backend.service;

import com.saas.pm.backend.dto.AuthLoginRequest;
import com.saas.pm.backend.dto.AuthRegisterRequest;
import com.saas.pm.backend.dto.AuthResponse;
import com.saas.pm.backend.dto.UserResponse;
import com.saas.pm.backend.common.ResourceNotFoundException;
import com.saas.pm.backend.config.JwtUtil;
import com.saas.pm.backend.model.Organization;
import com.saas.pm.backend.model.OrganizationMember;
import com.saas.pm.backend.model.Role;
import com.saas.pm.backend.model.User;
import com.saas.pm.backend.repository.OrganizationMemberRepository;
import com.saas.pm.backend.repository.OrganizationRepository;
import com.saas.pm.backend.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

/** Authentication and registration. */
@Service
@Transactional
public class AuthService {

    private final UserRepository users;
    private final OrganizationRepository organizations;
    private final OrganizationMemberRepository members;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(UserRepository users, OrganizationRepository organizations,
                       OrganizationMemberRepository members, PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil) {
        this.users = users;
        this.organizations = organizations;
        this.members = members;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public AuthResponse register(AuthRegisterRequest request) {
        if (users.existsByEmail(request.email())) {
            throw new IllegalArgumentException("Email is already registered");
        }
        String slug = slugify(request.organizationName());
        if (organizations.existsBySlug(slug)) {
            throw new IllegalArgumentException("Organization name is already in use");
        }

        User user = new User();
        user.setEmail(request.email());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName());
        users.save(user);

        Organization organization = new Organization();
        organization.setName(request.organizationName());
        organization.setSlug(slug);
        organizations.save(organization);

        OrganizationMember membership = new OrganizationMember();
        membership.setOrganization(organization);
        membership.setUser(user);
        membership.setRole(Role.OWNER);
        members.save(membership);

        String token = jwtUtil.generateToken(user.getId(), user.getEmail(),
                Set.of(Role.OWNER.name()));
        return new AuthResponse(token,
                new UserResponse(user.getId(), user.getEmail(), user.getFullName()));
    }

    public AuthResponse login(AuthLoginRequest request) {
        User user = users.findByEmail(request.email())
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new IllegalArgumentException("Invalid email or password");
        }

        OrganizationMember membership = members.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("User has no organization"));

        String token = jwtUtil.generateToken(user.getId(), user.getEmail(),
                Set.of(membership.getRole().name()));
        return new AuthResponse(token,
                new UserResponse(user.getId(), user.getEmail(), user.getFullName()));
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrent(UUID userId) {
        User user = users.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName());
    }

    private static String slugify(String name) {
        return name.toLowerCase().trim()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^[-]+|[-]+$", "");
    }
}
