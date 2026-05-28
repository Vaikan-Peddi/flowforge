package com.vaikan.flowforge.workflow.dto;

import com.vaikan.flowforge.workflow.domain.WorkflowStatus;
import java.time.OffsetDateTime;
import java.util.UUID;

public record ExecutionResponse(
    UUID id,
    UUID workflowDefinitionId,
    String workflowName,
    String tenantId,
    WorkflowStatus status,
    Object input,
    Object output,
    String errorMessage,
    OffsetDateTime startedAt,
    OffsetDateTime completedAt,
    OffsetDateTime createdAt
) {
}
