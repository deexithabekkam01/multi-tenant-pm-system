package com.saas.pm.backend.controller;

import com.saas.pm.backend.dto.MemberRequest;
import com.saas.pm.backend.dto.MemberResponse;
import com.saas.pm.backend.dto.OrganizationRequest;
import com.saas.pm.backend.dto.OrganizationResponse;
import com.saas.pm.backend.service.OrganizationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/organizations")
public class OrganizationController {

    private final OrganizationService organizationService;

    public OrganizationController(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    @PostMapping
    public ResponseEntity<OrganizationResponse> create(@AuthenticationPrincipal String userId,
                                                       @Valid @RequestBody OrganizationRequest request) {
        return ResponseEntity.ok(organizationService.create(UUID.fromString(userId), request));
    }

    @GetMapping
    public ResponseEntity<List<OrganizationResponse>> listMy(@AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(organizationService.listMy(UUID.fromString(userId)));
    }

    @GetMapping("/{organizationId}")
    public ResponseEntity<OrganizationResponse> get(@PathVariable UUID organizationId,
                                                    @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(organizationService.get(organizationId, UUID.fromString(userId)));
    }

    @PutMapping("/{organizationId}")
    public ResponseEntity<OrganizationResponse> update(@PathVariable UUID organizationId,
                                                       @AuthenticationPrincipal String userId,
                                                       @Valid @RequestBody OrganizationRequest request) {
        return ResponseEntity.ok(organizationService.update(organizationId, UUID.fromString(userId), request));
    }

    @DeleteMapping("/{organizationId}")
    public ResponseEntity<Void> delete(@PathVariable UUID organizationId,
                                       @AuthenticationPrincipal String userId) {
        organizationService.delete(organizationId, UUID.fromString(userId));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{organizationId}/members")
    public ResponseEntity<List<MemberResponse>> listMembers(@PathVariable UUID organizationId,
                                                            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(organizationService.listMembers(organizationId, UUID.fromString(userId)));
    }

    @PostMapping("/{organizationId}/members")
    public ResponseEntity<MemberResponse> addMember(@PathVariable UUID organizationId,
                                                    @AuthenticationPrincipal String userId,
                                                    @Valid @RequestBody MemberRequest request) {
        return ResponseEntity.ok(organizationService.addMember(organizationId, UUID.fromString(userId), request));
    }

    @DeleteMapping("/{organizationId}/members/{userId}")
    public ResponseEntity<Void> removeMember(@PathVariable UUID organizationId,
                                             @AuthenticationPrincipal String principalUserId,
                                             @PathVariable(name = "userId") UUID targetUserId) {
        organizationService.removeMember(organizationId, UUID.fromString(principalUserId), targetUserId);
        return ResponseEntity.noContent().build();
    }
}
