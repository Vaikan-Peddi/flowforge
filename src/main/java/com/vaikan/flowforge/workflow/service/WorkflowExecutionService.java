package com.vaikan.flowforge.workflow.service;

import com.vaikan.flowforge.audit.AuditEventType;
import com.vaikan.flowforge.audit.AuditService;
import com.vaikan.flowforge.common.ResourceNotFoundException;
import com.vaikan.flowforge.common.WorkflowConflictException;
import com.vaikan.flowforge.tenant.Tenant;
import com.vaikan.flowforge.tenant.TenantService;
import com.vaikan.flowforge.workflow.domain.StepExecution;
import com.vaikan.flowforge.workflow.domain.StepStatus;
import com.vaikan.flowforge.workflow.domain.WorkflowDefinition;
import com.vaikan.flowforge.workflow.domain.WorkflowExecution;
import com.vaikan.flowforge.workflow.domain.WorkflowStatus;
import com.vaikan.flowforge.workflow.dto.ExecutionResponse;
import com.vaikan.flowforge.workflow.dto.RunWorkflowRequest;
import com.vaikan.flowforge.workflow.dto.StepExecutionResponse;
import com.vaikan.flowforge.workflow.repository.StepExecutionRepository;
import com.vaikan.flowforge.workflow.repository.WorkflowExecutionRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkflowExecutionService {

    private final WorkflowDefinitionService workflowDefinitionService;
    private final WorkflowExecutionRepository workflowExecutionRepository;
    private final StepExecutionRepository stepExecutionRepository;
    private final TenantService tenantService;
    private final WorkflowMapper workflowMapper;
    private final AuditService auditService;

    public WorkflowExecutionService(
        WorkflowDefinitionService workflowDefinitionService,
        WorkflowExecutionRepository workflowExecutionRepository,
        StepExecutionRepository stepExecutionRepository,
        TenantService tenantService,
        WorkflowMapper workflowMapper,
        AuditService auditService
    ) {
        this.workflowDefinitionService = workflowDefinitionService;
        this.workflowExecutionRepository = workflowExecutionRepository;
        this.stepExecutionRepository = stepExecutionRepository;
        this.tenantService = tenantService;
        this.workflowMapper = workflowMapper;
        this.auditService = auditService;
    }

    @Transactional
    public ExecutionResponse runWorkflow(String tenantHeader, UUID workflowId, RunWorkflowRequest request) {
        Tenant tenant = tenantService.resolveTenant(tenantHeader);
        WorkflowDefinition definition = workflowDefinitionService.findDefinitionForTenant(tenant, workflowId);
        if (!definition.isEnabled()) {
            throw new WorkflowConflictException("Workflow definition is disabled: " + workflowId);
        }

        String inputJson = workflowMapper.writeJson(request == null || request.input() == null ? Map.of() : request.input());
        WorkflowExecution execution = workflowExecutionRepository.save(new WorkflowExecution(tenant, definition, inputJson));
        List<StepExecution> steps = definition.getSteps().stream()
            .map(step -> new StepExecution(execution, step, inputJson))
            .toList();
        stepExecutionRepository.saveAll(steps);

        auditService.record(tenant, AuditEventType.WORKFLOW_STARTED, "workflow_execution", execution.getId(),
            "Workflow execution queued for " + definition.getName());
        return workflowMapper.toExecutionResponse(execution);
    }

    @Transactional(readOnly = true)
    public List<ExecutionResponse> listExecutions(String tenantHeader) {
        Tenant tenant = tenantService.resolveTenant(tenantHeader);
        return workflowExecutionRepository.findAllByTenant_IdOrderByCreatedAtDesc(tenant.getId()).stream()
            .map(workflowMapper::toExecutionResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public ExecutionResponse getExecution(String tenantHeader, UUID executionId) {
        Tenant tenant = tenantService.resolveTenant(tenantHeader);
        return workflowMapper.toExecutionResponse(findExecution(tenant, executionId));
    }

    @Transactional(readOnly = true)
    public List<StepExecutionResponse> getStepExecutions(String tenantHeader, UUID executionId) {
        Tenant tenant = tenantService.resolveTenant(tenantHeader);
        if (workflowExecutionRepository.findByTenant_IdAndId(tenant.getId(), executionId).isEmpty()) {
            throw new ResourceNotFoundException("Workflow execution not found: " + executionId);
        }
        return stepExecutionRepository
            .findByWorkflowExecution_Tenant_IdAndWorkflowExecution_IdOrderByWorkflowStep_PositionAsc(tenant.getId(), executionId)
            .stream()
            .map(workflowMapper::toStepExecutionResponse)
            .toList();
    }

    @Transactional
    public ExecutionResponse cancelExecution(String tenantHeader, UUID executionId) {
        Tenant tenant = tenantService.resolveTenant(tenantHeader);
        WorkflowExecution execution = findExecution(tenant, executionId);
        if (execution.getStatus() == WorkflowStatus.COMPLETED || execution.getStatus() == WorkflowStatus.FAILED) {
            throw new WorkflowConflictException("Only pending or running executions can be cancelled");
        }
        execution.markCancelled();
        stepExecutionRepository.findByWorkflowExecution_IdOrderByWorkflowStep_PositionAsc(executionId).stream()
            .filter(step -> step.getStatus() == StepStatus.WAITING
                || step.getStatus() == StepStatus.RETRYING
                || step.getStatus() == StepStatus.RUNNING)
            .forEach(step -> step.markSkipped("{\"cancelled\":true}"));
        auditService.record(tenant, AuditEventType.WORKFLOW_CANCELLED, "workflow_execution", execution.getId(),
            "Workflow execution cancelled");
        return workflowMapper.toExecutionResponse(execution);
    }

    @Transactional
    public ExecutionResponse retryExecution(String tenantHeader, UUID executionId) {
        Tenant tenant = tenantService.resolveTenant(tenantHeader);
        WorkflowExecution execution = findExecution(tenant, executionId);
        if (execution.getStatus() != WorkflowStatus.FAILED) {
            throw new WorkflowConflictException("Only failed executions can be retried manually");
        }
        StepExecution failedStep = stepExecutionRepository
            .findFirstByWorkflowExecution_IdAndStatusOrderByWorkflowStep_PositionAsc(executionId, StepStatus.FAILED)
            .orElseThrow(() -> new WorkflowConflictException("No failed step is available for retry"));
        failedStep.markRetrying("Manual retry requested", OffsetDateTime.now());
        execution.markRunning();
        return workflowMapper.toExecutionResponse(execution);
    }

    private WorkflowExecution findExecution(Tenant tenant, UUID executionId) {
        return workflowExecutionRepository.findByTenant_IdAndId(tenant.getId(), executionId)
            .orElseThrow(() -> new ResourceNotFoundException("Workflow execution not found: " + executionId));
    }
}
