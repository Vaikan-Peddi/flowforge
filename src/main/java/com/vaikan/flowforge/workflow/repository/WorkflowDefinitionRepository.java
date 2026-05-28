package com.vaikan.flowforge.workflow.repository;

import com.vaikan.flowforge.workflow.domain.WorkflowDefinition;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkflowDefinitionRepository extends JpaRepository<WorkflowDefinition, UUID> {

    @EntityGraph(attributePaths = "steps")
    Optional<WorkflowDefinition> findByTenant_IdAndId(UUID tenantId, UUID id);

    @EntityGraph(attributePaths = "steps")
    List<WorkflowDefinition> findAllByTenant_IdOrderByCreatedAtDesc(UUID tenantId);

    Optional<WorkflowDefinition> findTopByTenant_IdAndNameOrderByVersionDesc(UUID tenantId, String name);

    boolean existsByTenant_IdAndId(UUID tenantId, UUID id);
}
