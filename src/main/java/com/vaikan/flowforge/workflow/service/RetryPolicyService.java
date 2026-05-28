package com.vaikan.flowforge.workflow.service;

import com.vaikan.flowforge.workflow.domain.StepExecution;
import java.time.OffsetDateTime;
import org.springframework.stereotype.Service;

@Service
public class RetryPolicyService {

    public boolean shouldRetry(StepExecution stepExecution) {
        return stepExecution.getAttemptCount() < stepExecution.getWorkflowStep().getMaxAttempts();
    }

    public OffsetDateTime calculateNextRetryAt(StepExecution stepExecution) {
        int backoffSeconds = stepExecution.getWorkflowStep().getBackoffSeconds();
        return OffsetDateTime.now().plusSeconds(Math.max(0, backoffSeconds));
    }
}
