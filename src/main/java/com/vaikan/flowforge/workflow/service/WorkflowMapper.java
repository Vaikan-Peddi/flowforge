package com.vaikan.flowforge.workflow.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vaikan.flowforge.workflow.domain.StepExecution;
import com.vaikan.flowforge.workflow.domain.WorkflowDefinition;
import com.vaikan.flowforge.workflow.domain.WorkflowExecution;
import com.vaikan.flowforge.workflow.domain.WorkflowStep;
import com.vaikan.flowforge.workflow.dto.ExecutionResponse;
import com.vaikan.flowforge.workflow.dto.StepExecutionResponse;
import com.vaikan.flowforge.workflow.dto.WorkflowResponse;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class WorkflowMapper {

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final ObjectMapper objectMapper;

    public WorkflowMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public WorkflowResponse toWorkflowResponse(WorkflowDefinition definition) {
        return new WorkflowResponse(
            definition.getId(),
            definition.getTenant().getExternalId(),
            definition.getName(),
            definition.getDescription(),
            definition.getVersion(),
            definition.isEnabled(),
            definition.getCreatedAt(),
            definition.getUpdatedAt(),
            definition.getSteps().stream().map(this::toStepResponse).toList()
        );
    }

    public ExecutionResponse toExecutionResponse(WorkflowExecution execution) {
        return new ExecutionResponse(
            execution.getId(),
            execution.getWorkflowDefinition().getId(),
            execution.getWorkflowDefinition().getName(),
            execution.getTenant().getExternalId(),
            execution.getStatus(),
            readJson(execution.getInputJson()),
            readJson(execution.getOutputJson()),
            execution.getErrorMessage(),
            execution.getStartedAt(),
            execution.getCompletedAt(),
            execution.getCreatedAt()
        );
    }

    public StepExecutionResponse toStepExecutionResponse(StepExecution stepExecution) {
        WorkflowStep step = stepExecution.getWorkflowStep();
        return new StepExecutionResponse(
            stepExecution.getId(),
            stepExecution.getWorkflowExecution().getId(),
            step.getId(),
            step.getName(),
            step.getType(),
            step.getPosition(),
            stepExecution.getStatus(),
            stepExecution.getAttemptCount(),
            readJson(stepExecution.getInputJson()),
            readJson(stepExecution.getOutputJson()),
            stepExecution.getErrorMessage(),
            stepExecution.getNextRetryAt(),
            stepExecution.getStartedAt(),
            stepExecution.getCompletedAt(),
            stepExecution.getCreatedAt()
        );
    }

    public String writeJson(Object value) {
        try {
            Object safeValue = value == null ? Map.of() : value;
            return objectMapper.writeValueAsString(safeValue);
        } catch (Exception ex) {
            throw new IllegalArgumentException("Unable to serialize JSON payload", ex);
        }
    }

    public Map<String, Object> readMap(String json) {
        Object value = readJson(json);
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> result = new java.util.LinkedHashMap<>();
            map.forEach((key, entryValue) -> result.put(String.valueOf(key), entryValue));
            return result;
        }
        return Map.of();
    }

    private WorkflowResponse.StepResponse toStepResponse(WorkflowStep step) {
        return new WorkflowResponse.StepResponse(
            step.getId(),
            step.getName(),
            step.getType(),
            step.getPosition(),
            readMap(step.getConfigJson()),
            step.getMaxAttempts(),
            step.getBackoffSeconds()
        );
    }

    private Object readJson(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, MAP_TYPE);
        } catch (Exception ex) {
            return json;
        }
    }
}
