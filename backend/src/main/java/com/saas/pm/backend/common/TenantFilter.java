package com.saas.pm.backend.common;

import com.saas.pm.backend.model.OrganizationMember;
import com.saas.pm.backend.repository.OrganizationMemberRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Resolves the active organization (tenant) for the request from the X-Organization-Id header,
 * validates the caller's membership in that organization, and publishes a CurrentTenant to
 * TenantContext for the duration of the request.
 */
public class TenantFilter extends OncePerRequestFilter {

    private static final String ORG_HEADER = "X-Organization-Id";

    private final OrganizationMemberRepository memberRepository;

    public TenantFilter(OrganizationMemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/auth/") || path.startsWith("/error") || path.startsWith("/h2-console");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws IOException, ServletException {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String orgHeader = request.getHeader(ORG_HEADER);
            if (auth != null && auth.isAuthenticated() && orgHeader != null && !orgHeader.isBlank()) {
                UUID userId = UUID.fromString(auth.getName());
                UUID organizationId;
                try {
                    organizationId = UUID.fromString(orgHeader.trim());
                } catch (IllegalArgumentException e) {
                    response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid X-Organization-Id");
                    return;
                }
                Optional<OrganizationMember> membership =
                        memberRepository.findByOrganizationIdAndUserId(organizationId, userId);
                if (membership.isEmpty()) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN,
                            "You are not a member of organization " + organizationId);
                    return;
                }
                OrganizationMember member = membership.get();
                TenantContext.set(new CurrentTenant(organizationId, userId,
                        String.valueOf(auth.getDetails()), Set.of(member.getRole().name())));
            }
            chain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }
}
