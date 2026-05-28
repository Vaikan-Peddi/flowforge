package com.vaikan.flowforge.workflow.worker;

import com.vaikan.flowforge.workflow.service.WorkflowExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "flowforge.worker.enabled", havingValue = "true", matchIfMissing = true)
public class WorkflowWorker {

    private static final Logger log = LoggerFactory.getLogger(WorkflowWorker.class);

    private final WorkflowExecutor workflowExecutor;

    public WorkflowWorker(WorkflowExecutor workflowExecutor) {
        this.workflowExecutor = workflowExecutor;
    }

    @Scheduled(fixedDelayString = "${flowforge.worker.execution-poll-ms:1000}")
    public void pollPendingExecutions() {
        int processed = workflowExecutor.processPendingExecutions();
        if (processed > 0) {
            log.info("workflow_worker_pending_processed count={}", processed);
        }
    }

    @Scheduled(fixedDelayString = "${flowforge.worker.retry-poll-ms:1000}")
    public void pollRetries() {
        int processed = workflowExecutor.processDueRetries();
        if (processed > 0) {
            log.info("workflow_worker_retries_processed count={}", processed);
        }
    }
}
