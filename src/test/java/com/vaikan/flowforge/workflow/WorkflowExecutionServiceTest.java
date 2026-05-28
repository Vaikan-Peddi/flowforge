package com.vaikan.flowforge.workflow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vaikan.flowforge.audit.AuditService;
import com.vaikan.flowforge.tenant.Tenant;
import com.vaikan.flowforge.tenant.TenantService;
import com.vaikan.flowforge.workflow.domain.StepType;
import com.vaikan.flowforge.workflow.domain.WorkflowDefinition;
import com.vaikan.flowforge.workflow.domain.WorkflowExecution;
import com.vaikan.flowforge.workflow.domain.WorkflowStatus;
import com.vaikan.flowforge.workflow.domain.WorkflowStep;
import com.vaikan.flowforge.workflow.dto.ExecutionResponse;
import com.vaikan.flowforge.workflow.dto.RunWorkflowRequest;
import com.vaikan.flowforge.workflow.repository.StepExecutionRepository;
import com.vaikan.flowforge.workflow.repository.WorkflowExecutionRepository;
import com.vaikan.flowforge.workflow.service.WorkflowDefinitionService;
import com.vaikan.flowforge.workflow.service.WorkflowExecutionService;
import com.vaikan.flowforge.workflow.service.WorkflowMapper;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WorkflowExecutionServiceTest {

    private final WorkflowDefinitionService definitionService = mock(WorkflowDefinitionService.class);
    private final WorkflowExecutionRepository executionRepository = mock(WorkflowExecutionRepository.class);
    private final StepExecutionRepository stepExecutionRepository = mock(StepExecutionRepository.class);
    private final TenantService tenantService = mock(TenantService.class);
    private final AuditService auditService = mock(AuditService.class);
    private final WorkflowExecutionService service = new WorkflowExecutionService(
        definitionService,
        executionRepository,
        stepExecutionRepository,
        tenantService,
        new WorkflowMapper(new ObjectMapper()),
        auditService
    );

    @Test
    void runWorkflowCreatesPendingExecutionAndStepExecutions() {
        Tenant tenant = new Tenant("default", "Default Tenant");
        WorkflowDefinition definition = new WorkflowDefinition(tenant, "order_processing", "Demo", 1);
        definition.addStep(new WorkflowStep("validate_order", StepType.SERVICE_TASK, 1, "{\"url\":\"mock://validate\"}", 3, 0));

        when(tenantService.resolveTenant("default")).thenReturn(tenant);
        when(definitionService.findDefinitionForTenant(tenant, definition.getId())).thenReturn(definition);
        when(executionRepository.save(any(WorkflowExecution.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ExecutionResponse response = service.runWorkflow(
            "default",
            definition.getId(),
            new RunWorkflowRequest(Map.of("orderId", "ORD-123"))
        );

        assertThat(response.status()).isEqualTo(WorkflowStatus.PENDING);
        assertThat(response.workflowDefinitionId()).isEqualTo(definition.getId());
        verify(stepExecutionRepository).saveAll(any(List.class));
        verify(auditService).record(any(), any(), any(), any(), any());
    }
}
