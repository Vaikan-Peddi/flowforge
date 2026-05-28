package com.vaikan.flowforge.workflow.dto;

import com.vaikan.flowforge.workflow.domain.StepStatus;
import com.vaikan.flowforge.workflow.domain.StepType;
import java.time.OffsetDateTime;
import java.util.UUID;

public record StepExecutionResponse(
    UUID id,
    UUID workflowExecutionId,
    UUID workflowStepId,
    String stepName,
    StepType stepType,
    int position,
    StepStatus status,
    int attemptCount,
    Object input,
    Object output,
    String errorMessage,
    OffsetDateTime nextRetryAt,
    OffsetDateTime startedAt,
    OffsetDateTime completedAt,
    OffsetDateTime createdAt
) {
}
