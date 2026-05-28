package com.vaikan.flowforge.workflow.dto;

import com.vaikan.flowforge.workflow.domain.StepType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

public record CreateWorkflowRequest(
    @NotBlank @Size(max = 150) String name,
    @Size(max = 2000) String description,
    Boolean enabled,
    @NotEmpty @Valid List<StepRequest> steps
) {

    public record StepRequest(
        @NotBlank @Size(max = 150) String name,
        @NotNull StepType type,
        Map<String, Object> config,
        @Valid RetryRequest retry
    ) {
    }

    public record RetryRequest(
        @Min(1) @Max(20) Integer maxAttempts,
        @Min(0) @Max(86_400) Integer backoffSeconds
    ) {
    }
}
