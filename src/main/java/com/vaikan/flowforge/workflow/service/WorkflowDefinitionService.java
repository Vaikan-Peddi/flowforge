package com.vaikan.flowforge.workflow.service;

import com.vaikan.flowforge.audit.AuditEventType;
import com.vaikan.flowforge.audit.AuditService;
import com.vaikan.flowforge.common.ResourceNotFoundException;
import com.vaikan.flowforge.tenant.Tenant;
import com.vaikan.flowforge.tenant.TenantService;
import com.vaikan.flowforge.workflow.domain.WorkflowDefinition;
import com.vaikan.flowforge.workflow.domain.WorkflowStep;
import com.vaikan.flowforge.workflow.dto.CreateWorkflowRequest;
import com.vaikan.flowforge.workflow.dto.WorkflowResponse;
import com.vaikan.flowforge.workflow.repository.WorkflowDefinitionRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkflowDefinitionService {

    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final TenantService tenantService;
    private final AuditService auditService;
    private final WorkflowMapper workflowMapper;

    public WorkflowDefinitionService(
        WorkflowDefinitionRepository workflowDefinitionRepository,
        TenantService tenantService,
        AuditService auditService,
        WorkflowMapper workflowMapper
    ) {
        this.workflowDefinitionRepository = workflowDefinitionRepository;
        this.tenantService = tenantService;
        this.auditService = auditService;
        this.workflowMapper = workflowMapper;
    }

    @Transactional
    public WorkflowResponse createWorkflow(String tenantHeader, CreateWorkflowRequest request) {
        Tenant tenant = tenantService.resolveTenant(tenantHeader);
        int nextVersion = workflowDefinitionRepository
            .findTopByTenant_IdAndNameOrderByVersionDesc(tenant.getId(), request.name())
            .map(existing -> existing.getVersion() + 1)
            .orElse(1);

        WorkflowDefinition definition = new WorkflowDefinition(tenant, request.name(), request.description(), nextVersion);
        definition.update(request.name(), request.description(), request.enabled() == null || request.enabled());
        definition.replaceSteps(toSteps(request));

        WorkflowDefinition saved = workflowDefinitionRepository.save(definition);
        auditService.record(tenant, AuditEventType.WORKFLOW_CREATED, "workflow_definition", saved.getId(),
            "Workflow definition created: " + saved.getName());
        return workflowMapper.toWorkflowResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<WorkflowResponse> listWorkflows(String tenantHeader) {
        Tenant tenant = tenantService.resolveTenant(tenantHeader);
        return workflowDefinitionRepository.findAllByTenant_IdOrderByCreatedAtDesc(tenant.getId()).stream()
            .map(workflowMapper::toWorkflowResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public WorkflowResponse getWorkflow(String tenantHeader, UUID workflowId) {
        Tenant tenant = tenantService.resolveTenant(tenantHeader);
        WorkflowDefinition definition = findDefinition(tenant, workflowId);
        return workflowMapper.toWorkflowResponse(definition);
    }

    @Transactional
    public WorkflowResponse updateWorkflow(String tenantHeader, UUID workflowId, CreateWorkflowRequest request) {
        Tenant tenant = tenantService.resolveTenant(tenantHeader);
        WorkflowDefinition definition = findDefinition(tenant, workflowId);
        definition.update(request.name(), request.description(), request.enabled() == null || request.enabled());
        definition.replaceSteps(toSteps(request));
        return workflowMapper.toWorkflowResponse(definition);
    }

    @Transactional
    public void deleteWorkflow(String tenantHeader, UUID workflowId) {
        Tenant tenant = tenantService.resolveTenant(tenantHeader);
        WorkflowDefinition definition = findDefinition(tenant, workflowId);
        definition.update(definition.getName(), definition.getDescription(), false);
    }

    @Transactional(readOnly = true)
    public WorkflowDefinition findDefinitionForTenant(Tenant tenant, UUID workflowId) {
        return findDefinition(tenant, workflowId);
    }

    private WorkflowDefinition findDefinition(Tenant tenant, UUID workflowId) {
        return workflowDefinitionRepository.findByTenant_IdAndId(tenant.getId(), workflowId)
            .orElseThrow(() -> new ResourceNotFoundException("Workflow definition not found: " + workflowId));
    }

    private List<WorkflowStep> toSteps(CreateWorkflowRequest request) {
        validateUniqueStepNames(request.steps());
        for (int i = 0; i < request.steps().size(); i++) {
            CreateWorkflowRequest.StepRequest step = request.steps().get(i);
            int maxAttempts = step.retry() == null || step.retry().maxAttempts() == null ? 1 : step.retry().maxAttempts();
            int backoffSeconds = step.retry() == null || step.retry().backoffSeconds() == null ? 0 : step.retry().backoffSeconds();
            if (maxAttempts < 1) {
                throw new IllegalArgumentException("maxAttempts must be at least 1");
            }
        }

        return java.util.stream.IntStream.range(0, request.steps().size())
            .mapToObj(index -> {
                CreateWorkflowRequest.StepRequest step = request.steps().get(index);
                int maxAttempts = step.retry() == null || step.retry().maxAttempts() == null ? 1 : step.retry().maxAttempts();
                int backoffSeconds = step.retry() == null || step.retry().backoffSeconds() == null ? 0 : step.retry().backoffSeconds();
                return new WorkflowStep(
                    step.name(),
                    step.type(),
                    index + 1,
                    workflowMapper.writeJson(step.config() == null ? Map.of() : step.config()),
                    maxAttempts,
                    backoffSeconds
                );
            })
            .toList();
    }

    private void validateUniqueStepNames(List<CreateWorkflowRequest.StepRequest> steps) {
        Set<String> names = new HashSet<>();
        for (CreateWorkflowRequest.StepRequest step : steps) {
            if (!names.add(step.name())) {
                throw new IllegalArgumentException("Duplicate workflow step name: " + step.name());
            }
        }
    }
}
