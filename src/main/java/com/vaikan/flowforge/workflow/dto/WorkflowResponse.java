package com.vaikan.flowforge.workflow.dto;

import com.vaikan.flowforge.workflow.domain.StepType;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record WorkflowResponse(
    UUID id,
    String tenantId,
    String name,
    String description,
    int version,
    boolean enabled,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt,
    List<StepResponse> steps
) {

    public record StepResponse(
        UUID id,
        String name,
        StepType type,
        int position,
        Map<String, Object> config,
        int maxAttempts,
        int backoffSeconds
    ) {
    }
}
