package com.vaikan.flowforge.workflow.repository;

import com.vaikan.flowforge.workflow.domain.WorkflowExecution;
import com.vaikan.flowforge.workflow.domain.WorkflowStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkflowExecutionRepository extends JpaRepository<WorkflowExecution, UUID> {

    Optional<WorkflowExecution> findByTenant_IdAndId(UUID tenantId, UUID id);

    List<WorkflowExecution> findAllByTenant_IdOrderByCreatedAtDesc(UUID tenantId);

    List<WorkflowExecution> findTop10ByStatusOrderByCreatedAtAsc(WorkflowStatus status);
}
