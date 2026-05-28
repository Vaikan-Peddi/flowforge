package com.vaikan.flowforge.workflow;

import static org.assertj.core.api.Assertions.assertThat;

import com.vaikan.flowforge.workflow.domain.StepStatus;
import com.vaikan.flowforge.workflow.domain.StepType;
import com.vaikan.flowforge.workflow.domain.WorkflowStatus;
import com.vaikan.flowforge.workflow.dto.CreateWorkflowRequest;
import com.vaikan.flowforge.workflow.dto.ExecutionResponse;
import com.vaikan.flowforge.workflow.dto.RunWorkflowRequest;
import com.vaikan.flowforge.workflow.dto.StepExecutionResponse;
import com.vaikan.flowforge.workflow.dto.WorkflowResponse;
import com.vaikan.flowforge.workflow.service.WorkflowDefinitionService;
import com.vaikan.flowforge.workflow.service.WorkflowExecutionService;
import com.vaikan.flowforge.workflow.service.WorkflowExecutor;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@SpringBootTest(properties = {
    "flowforge.worker.enabled=false",
    "flowforge.security.api-protection-enabled=false"
})
class WorkflowExecutorIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
        .withDatabaseName("flowforge")
        .withUsername("flowforge")
        .withPassword("flowforge");

    @DynamicPropertySource
    static void postgresProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    WorkflowDefinitionService definitionService;

    @Autowired
    WorkflowExecutionService executionService;

    @Autowired
    WorkflowExecutor workflowExecutor;

    @Test
    void runsWorkflowSuccessfully() {
        WorkflowResponse workflow = definitionService.createWorkflow("default", successWorkflow("successful_order"));
        ExecutionResponse queued = executionService.runWorkflow(
            "default",
            workflow.id(),
            new RunWorkflowRequest(Map.of("orderId", "ORD-123"))
        );

        assertThat(queued.status()).isEqualTo(WorkflowStatus.PENDING);

        workflowExecutor.processPendingExecutions();

        ExecutionResponse completed = executionService.getExecution("default", queued.id());
        List<StepExecutionResponse> steps = executionService.getStepExecutions("default", queued.id());

        assertThat(completed.status()).isEqualTo(WorkflowStatus.COMPLETED);
        assertThat(steps).extracting(StepExecutionResponse::status)
            .containsExactly(StepStatus.SUCCESS, StepStatus.SUCCESS);
    }

    @Test
    void retriesFailingStepAndEventuallyFails() {
        WorkflowResponse workflow = definitionService.createWorkflow("default", failingWorkflow("failing_order"));
        ExecutionResponse queued = executionService.runWorkflow(
            "default",
            workflow.id(),
            new RunWorkflowRequest(Map.of("orderId", "ORD-FAIL"))
        );

        workflowExecutor.processPendingExecutions();

        ExecutionResponse running = executionService.getExecution("default", queued.id());
        List<StepExecutionResponse> afterFirstAttempt = executionService.getStepExecutions("default", queued.id());
        assertThat(running.status()).isEqualTo(WorkflowStatus.RUNNING);
        assertThat(afterFirstAttempt.getFirst().status()).isEqualTo(StepStatus.RETRYING);
        assertThat(afterFirstAttempt.getFirst().attemptCount()).isEqualTo(1);

        workflowExecutor.processDueRetries();

        ExecutionResponse failed = executionService.getExecution("default", queued.id());
        List<StepExecutionResponse> afterRetry = executionService.getStepExecutions("default", queued.id());

        assertThat(failed.status()).isEqualTo(WorkflowStatus.FAILED);
        assertThat(afterRetry.getFirst().status()).isEqualTo(StepStatus.FAILED);
        assertThat(afterRetry.getFirst().attemptCount()).isEqualTo(2);
    }

    private CreateWorkflowRequest successWorkflow(String name) {
        return new CreateWorkflowRequest(
            name,
            "Successful integration workflow",
            true,
            List.of(
                new CreateWorkflowRequest.StepRequest(
                    "validate_order",
                    StepType.SERVICE_TASK,
                    Map.of("url", "mock://validate"),
                    new CreateWorkflowRequest.RetryRequest(3, 0)
                ),
                new CreateWorkflowRequest.StepRequest(
                    "send_confirmation",
                    StepType.NOTIFICATION_TASK,
                    Map.of("channel", "email"),
                    null
                )
            )
        );
    }

    private CreateWorkflowRequest failingWorkflow(String name) {
        return new CreateWorkflowRequest(
            name,
            "Failing integration workflow",
            true,
            List.of(new CreateWorkflowRequest.StepRequest(
                "charge_payment",
                StepType.SERVICE_TASK,
                Map.of("url", "mock://payment", "fail", true),
                new CreateWorkflowRequest.RetryRequest(2, 0)
            ))
        );
    }
}
