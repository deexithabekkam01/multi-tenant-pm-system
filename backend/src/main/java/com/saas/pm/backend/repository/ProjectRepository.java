package com.saas.pm.backend.repository;

import com.saas.pm.backend.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProjectRepository extends JpaRepository<Project, UUID> {

    List<Project> findByOrganizationIdOrderByCreatedAtDesc(UUID organizationId);

    Optional<Project> findByOrganizationIdAndId(UUID organizationId, UUID id);

    boolean existsByOrganizationIdAndId(UUID organizationId, UUID id);

    void deleteByOrganizationId(UUID organizationId);

    @Query("SELECT p FROM Project p WHERE p.organization.id = :orgId AND p.code = :code AND p.id <> :id")
    boolean existsByOrganizationIdAndCodeAndIdNot(@Param("orgId") UUID orgId,
                                                  @Param("code") String code,
                                                  @Param("id") UUID id);
}
