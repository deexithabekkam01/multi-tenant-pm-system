package com.saas.pm.backend.repository;

import com.saas.pm.backend.model.Project;
import com.saas.pm.backend.model.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TaskRepository extends JpaRepository<Task, UUID> {

    List<Task> findByProjectIdOrderByCreatedAtDesc(UUID projectId);

    Optional<Task> findByProjectIdAndId(UUID projectId, UUID id);

    boolean existsByProjectIdAndId(UUID projectId, UUID id);

    void deleteByProject(Project project);
}
