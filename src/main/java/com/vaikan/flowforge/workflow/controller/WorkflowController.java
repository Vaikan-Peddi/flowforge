package com.vaikan.flowforge.workflow.controller;

import com.vaikan.flowforge.common.ApiResponse;
import com.vaikan.flowforge.workflow.dto.CreateWorkflowRequest;
import com.vaikan.flowforge.workflow.dto.ExecutionResponse;
import com.vaikan.flowforge.workflow.dto.RunWorkflowRequest;
import com.vaikan.flowforge.workflow.dto.WorkflowResponse;
import com.vaikan.flowforge.workflow.service.WorkflowDefinitionService;
import com.vaikan.flowforge.workflow.service.WorkflowExecutionService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workflows")
public class WorkflowController {

    private static final String TENANT_HEADER = "X-Tenant-Id";

    private final WorkflowDefinitionService workflowDefinitionService;
    private final WorkflowExecutionService workflowExecutionService;

    public WorkflowController(
        WorkflowDefinitionService workflowDefinitionService,
        WorkflowExecutionService workflowExecutionService
    ) {
        this.workflowDefinitionService = workflowDefinitionService;
        this.workflowExecutionService = workflowExecutionService;
    }

    @PostMapping
    public ResponseEntity<WorkflowResponse> createWorkflow(
        @RequestHeader(value = TENANT_HEADER, required = false) String tenantId,
        @Valid @RequestBody CreateWorkflowRequest request
    ) {
        WorkflowResponse response = workflowDefinitionService.createWorkflow(tenantId, request);
        return ResponseEntity.created(URI.create("/api/workflows/" + response.id())).body(response);
    }

    @GetMapping
    public List<WorkflowResponse> listWorkflows(
        @RequestHeader(value = TENANT_HEADER, required = false) String tenantId
    ) {
        return workflowDefinitionService.listWorkflows(tenantId);
    }

    @GetMapping("/{id}")
    public WorkflowResponse getWorkflow(
        @RequestHeader(value = TENANT_HEADER, required = false) String tenantId,
        @PathVariable UUID id
    ) {
        return workflowDefinitionService.getWorkflow(tenantId, id);
    }

    @PutMapping("/{id}")
    public WorkflowResponse updateWorkflow(
        @RequestHeader(value = TENANT_HEADER, required = false) String tenantId,
        @PathVariable UUID id,
        @Valid @RequestBody CreateWorkflowRequest request
    ) {
        return workflowDefinitionService.updateWorkflow(tenantId, id, request);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteWorkflow(
        @RequestHeader(value = TENANT_HEADER, required = false) String tenantId,
        @PathVariable UUID id
    ) {
        workflowDefinitionService.deleteWorkflow(tenantId, id);
        return ApiResponse.message("Workflow disabled");
    }

    @PostMapping("/{id}/run")
    public ResponseEntity<ExecutionResponse> runWorkflow(
        @RequestHeader(value = TENANT_HEADER, required = false) String tenantId,
        @PathVariable UUID id,
        @RequestBody(required = false) RunWorkflowRequest request
    ) {
        ExecutionResponse response = workflowExecutionService.runWorkflow(tenantId, id, request);
        return ResponseEntity.accepted().body(response);
    }
}
