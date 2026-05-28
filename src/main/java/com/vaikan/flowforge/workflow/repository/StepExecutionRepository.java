package com.vaikan.flowforge.workflow.repository;

import com.vaikan.flowforge.workflow.domain.StepExecution;
import com.vaikan.flowforge.workflow.domain.StepStatus;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StepExecutionRepository extends JpaRepository<StepExecution, UUID> {

    List<StepExecution> findByWorkflowExecution_IdOrderByWorkflowStep_PositionAsc(UUID workflowExecutionId);

    List<StepExecution> findByWorkflowExecution_Tenant_IdAndWorkflowExecution_IdOrderByWorkflowStep_PositionAsc(
        UUID tenantId,
        UUID workflowExecutionId
    );

    Optional<StepExecution> findFirstByWorkflowExecution_IdAndStatusOrderByWorkflowStep_PositionAsc(
        UUID workflowExecutionId,
        StepStatus status
    );

    List<StepExecution> findTop25ByStatusAndNextRetryAtLessThanEqualOrderByNextRetryAtAsc(
        StepStatus status,
        OffsetDateTime now
    );
}
