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
import com.vaikan.flowforge.workflow.dto.CreateWorkflowRequest;
import com.vaikan.flowforge.workflow.dto.WorkflowResponse;
import com.vaikan.flowforge.workflow.repository.WorkflowDefinitionRepository;
import com.vaikan.flowforge.workflow.service.WorkflowDefinitionService;
import com.vaikan.flowforge.workflow.service.WorkflowMapper;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class WorkflowDefinitionServiceTest {

    private final WorkflowDefinitionRepository repository = mock(WorkflowDefinitionRepository.class);
    private final TenantService tenantService = mock(TenantService.class);
    private final AuditService auditService = mock(AuditService.class);
    private final WorkflowDefinitionService service = new WorkflowDefinitionService(
        repository,
        tenantService,
        auditService,
        new WorkflowMapper(new ObjectMapper())
    );

    @Test
    void createWorkflowAssignsVersionAndStepDefaults() {
        Tenant tenant = new Tenant("default", "Default Tenant");
        when(tenantService.resolveTenant("default")).thenReturn(tenant);
        when(repository.findTopByTenant_IdAndNameOrderByVersionDesc(tenant.getId(), "order_processing"))
            .thenReturn(Optional.empty());
        when(repository.save(any(WorkflowDefinition.class))).thenAnswer(invocation -> invocation.getArgument(0));

        WorkflowResponse response = service.createWorkflow("default", new CreateWorkflowRequest(
            "order_processing",
            "Demo workflow",
            true,
            List.of(new CreateWorkflowRequest.StepRequest(
                "validate_order",
                StepType.SERVICE_TASK,
                Map.of("url", "mock://validate"),
                null
            ))
        ));

        assertThat(response.name()).isEqualTo("order_processing");
        assertThat(response.version()).isEqualTo(1);
        assertThat(response.steps()).hasSize(1);
        assertThat(response.steps().getFirst().maxAttempts()).isEqualTo(1);
        assertThat(response.steps().getFirst().position()).isEqualTo(1);
        verify(auditService).record(any(), any(), any(), any(), any());
    }
}
