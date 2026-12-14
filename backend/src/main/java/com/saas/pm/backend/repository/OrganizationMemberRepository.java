package com.saas.pm.backend.repository;

import com.saas.pm.backend.model.OrganizationMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrganizationMemberRepository extends JpaRepository<OrganizationMember, UUID> {

    Optional<OrganizationMember> findByOrganizationIdAndUserId(UUID organizationId, UUID userId);

    boolean existsByOrganizationIdAndUserId(UUID organizationId, UUID userId);

    List<OrganizationMember> findByOrganizationIdOrderByCreatedAtDesc(UUID organizationId);

    List<OrganizationMember> findByUserIdOrderByCreatedAtDesc(UUID userId);

    void deleteByOrganizationId(UUID organizationId);
}
