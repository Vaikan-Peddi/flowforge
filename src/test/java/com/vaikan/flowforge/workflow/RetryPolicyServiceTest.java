package com.vaikan.flowforge.workflow;

import static org.assertj.core.api.Assertions.assertThat;

import com.vaikan.flowforge.tenant.Tenant;
import com.vaikan.flowforge.workflow.domain.StepExecution;
import com.vaikan.flowforge.workflow.domain.StepType;
import com.vaikan.flowforge.workflow.domain.WorkflowDefinition;
import com.vaikan.flowforge.workflow.domain.WorkflowExecution;
import com.vaikan.flowforge.workflow.domain.WorkflowStep;
import com.vaikan.flowforge.workflow.service.RetryPolicyService;
import org.junit.jupiter.api.Test;

class RetryPolicyServiceTest {

    private final RetryPolicyService service = new RetryPolicyService();

    @Test
    void retriesUntilAttemptCountReachesMaximum() {
        Tenant tenant = new Tenant("default", "Default Tenant");
        WorkflowDefinition definition = new WorkflowDefinition(tenant, "demo", "Demo", 1);
        WorkflowStep step = new WorkflowStep("fail_once", StepType.SERVICE_TASK, 1, "{\"fail\":true}", 2, 5);
        definition.addStep(step);
        WorkflowExecution execution = new WorkflowExecution(tenant, definition, "{}");
        StepExecution stepExecution = new StepExecution(execution, step, "{}");

        stepExecution.markRunning();
        assertThat(service.shouldRetry(stepExecution)).isTrue();

        stepExecution.markRetrying("failed", service.calculateNextRetryAt(stepExecution));
        stepExecution.markRunning();
        assertThat(service.shouldRetry(stepExecution)).isFalse();
    }
}
