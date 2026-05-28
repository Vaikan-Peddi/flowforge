package com.vaikan.flowforge.workflow.controller;

import com.vaikan.flowforge.workflow.dto.ExecutionResponse;
import com.vaikan.flowforge.workflow.dto.StepExecutionResponse;
import com.vaikan.flowforge.workflow.service.WorkflowExecutionService;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/executions")
public class ExecutionController {

    private static final String TENANT_HEADER = "X-Tenant-Id";

    private final WorkflowExecutionService workflowExecutionService;

    public ExecutionController(WorkflowExecutionService workflowExecutionService) {
        this.workflowExecutionService = workflowExecutionService;
    }

    @GetMapping
    public List<ExecutionResponse> listExecutions(
        @RequestHeader(value = TENANT_HEADER, required = false) String tenantId
    ) {
        return workflowExecutionService.listExecutions(tenantId);
    }

    @GetMapping("/{executionId}")
    public ExecutionResponse getExecution(
        @RequestHeader(value = TENANT_HEADER, required = false) String tenantId,
        @PathVariable UUID executionId
    ) {
        return workflowExecutionService.getExecution(tenantId, executionId);
    }

    @GetMapping("/{executionId}/steps")
    public List<StepExecutionResponse> getSteps(
        @RequestHeader(value = TENANT_HEADER, required = false) String tenantId,
        @PathVariable UUID executionId
    ) {
        return workflowExecutionService.getStepExecutions(tenantId, executionId);
    }

    @PostMapping("/{executionId}/cancel")
    public ExecutionResponse cancelExecution(
        @RequestHeader(value = TENANT_HEADER, required = false) String tenantId,
        @PathVariable UUID executionId
    ) {
        return workflowExecutionService.cancelExecution(tenantId, executionId);
    }

    @PostMapping("/{executionId}/retry")
    public ExecutionResponse retryExecution(
        @RequestHeader(value = TENANT_HEADER, required = false) String tenantId,
        @PathVariable UUID executionId
    ) {
        return workflowExecutionService.retryExecution(tenantId, executionId);
    }
}
