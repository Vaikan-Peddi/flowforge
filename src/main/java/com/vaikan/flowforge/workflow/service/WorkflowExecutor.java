package com.vaikan.flowforge.workflow.service;

import com.vaikan.flowforge.audit.AuditEventType;
import com.vaikan.flowforge.audit.AuditService;
import com.vaikan.flowforge.workflow.domain.StepExecution;
import com.vaikan.flowforge.workflow.domain.StepStatus;
import com.vaikan.flowforge.workflow.domain.WorkflowExecution;
import com.vaikan.flowforge.workflow.domain.WorkflowStatus;
import com.vaikan.flowforge.workflow.repository.StepExecutionRepository;
import com.vaikan.flowforge.workflow.repository.WorkflowExecutionRepository;
import com.vaikan.flowforge.workflow.worker.StepExecutor;
import com.vaikan.flowforge.workflow.worker.StepExecutor.StepExecutionResult;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkflowExecutor {

    private static final Logger log = LoggerFactory.getLogger(WorkflowExecutor.class);

    private final WorkflowExecutionRepository workflowExecutionRepository;
    private final StepExecutionRepository stepExecutionRepository;
    private final StepExecutor stepExecutor;
    private final RetryPolicyService retryPolicyService;
    private final WorkflowMapper workflowMapper;
    private final AuditService auditService;

    public WorkflowExecutor(
        WorkflowExecutionRepository workflowExecutionRepository,
        StepExecutionRepository stepExecutionRepository,
        StepExecutor stepExecutor,
        RetryPolicyService retryPolicyService,
        WorkflowMapper workflowMapper,
        AuditService auditService
    ) {
        this.workflowExecutionRepository = workflowExecutionRepository;
        this.stepExecutionRepository = stepExecutionRepository;
        this.stepExecutor = stepExecutor;
        this.retryPolicyService = retryPolicyService;
        this.workflowMapper = workflowMapper;
        this.auditService = auditService;
    }

    @Transactional
    public int processPendingExecutions() {
        List<WorkflowExecution> pending = workflowExecutionRepository
            .findTop10ByStatusOrderByCreatedAtAsc(WorkflowStatus.PENDING);
        pending.forEach(this::processExecution);
        return pending.size();
    }

    @Transactional
    public int processDueRetries() {
        List<StepExecution> dueSteps = stepExecutionRepository
            .findTop25ByStatusAndNextRetryAtLessThanEqualOrderByNextRetryAtAsc(StepStatus.RETRYING, OffsetDateTime.now());
        Set<UUID> executionIds = new LinkedHashSet<>();
        for (StepExecution stepExecution : dueSteps) {
            executionIds.add(stepExecution.getWorkflowExecution().getId());
        }
        for (UUID executionId : executionIds) {
            workflowExecutionRepository.findById(executionId).ifPresent(this::processExecution);
        }
        return dueSteps.size();
    }

    @Transactional
    public void processExecution(UUID executionId) {
        workflowExecutionRepository.findById(executionId).ifPresent(this::processExecution);
    }

    private void processExecution(WorkflowExecution execution) {
        if (execution.getStatus() == WorkflowStatus.CANCELLED || execution.getStatus() == WorkflowStatus.COMPLETED) {
            return;
        }
        if (execution.getStatus() == WorkflowStatus.PENDING || execution.getStatus() == WorkflowStatus.FAILED) {
            execution.markRunning();
        }

        log.info("workflow_execution_started execution_id={} workflow_id={} status={}",
            execution.getId(), execution.getWorkflowDefinition().getId(), execution.getStatus());

        List<StepExecution> steps = stepExecutionRepository
            .findByWorkflowExecution_IdOrderByWorkflowStep_PositionAsc(execution.getId());

        for (StepExecution stepExecution : steps) {
            if (execution.getStatus() == WorkflowStatus.CANCELLED) {
                return;
            }
            if (stepExecution.getStatus() == StepStatus.SUCCESS || stepExecution.getStatus() == StepStatus.SKIPPED) {
                continue;
            }
            if (stepExecution.getStatus() == StepStatus.RETRYING
                && stepExecution.getNextRetryAt() != null
                && stepExecution.getNextRetryAt().isAfter(OffsetDateTime.now())) {
                return;
            }
            executeStep(execution, stepExecution);
            if (stepExecution.getStatus() == StepStatus.RETRYING || stepExecution.getStatus() == StepStatus.FAILED) {
                return;
            }
        }

        execution.markCompleted(workflowMapper.writeJson(Map.of("status", "completed")));
        auditService.record(execution.getTenant(), AuditEventType.WORKFLOW_COMPLETED, "workflow_execution", execution.getId(),
            "Workflow execution completed");
        log.info("workflow_execution_completed execution_id={}", execution.getId());
    }

    private void executeStep(WorkflowExecution execution, StepExecution stepExecution) {
        stepExecution.markRunning();
        auditService.record(execution.getTenant(), AuditEventType.STEP_STARTED, "step_execution", stepExecution.getId(),
            "Step started: " + stepExecution.getWorkflowStep().getName());
        log.info("step_started execution_id={} step_id={} step_name={} attempt={}",
            execution.getId(),
            stepExecution.getWorkflowStep().getId(),
            stepExecution.getWorkflowStep().getName(),
            stepExecution.getAttemptCount());

        try {
            StepExecutionResult result = stepExecutor.execute(
                stepExecution.getWorkflowStep(),
                stepExecution.getInputJson(),
                stepExecution.getAttemptCount()
            );
            if (result.skipped()) {
                stepExecution.markSkipped(workflowMapper.writeJson(result.output()));
            } else {
                stepExecution.markSuccess(workflowMapper.writeJson(result.output()));
            }
            auditService.record(execution.getTenant(), AuditEventType.STEP_COMPLETED, "step_execution", stepExecution.getId(),
                "Step completed: " + stepExecution.getWorkflowStep().getName());
            log.info("step_completed execution_id={} step_id={} status={}",
                execution.getId(), stepExecution.getWorkflowStep().getId(), stepExecution.getStatus());
        } catch (RuntimeException ex) {
            handleStepFailure(execution, stepExecution, ex);
        }
    }

    private void handleStepFailure(WorkflowExecution execution, StepExecution stepExecution, RuntimeException ex) {
        if (retryPolicyService.shouldRetry(stepExecution)) {
            OffsetDateTime nextRetryAt = retryPolicyService.calculateNextRetryAt(stepExecution);
            stepExecution.markRetrying(ex.getMessage(), nextRetryAt);
            auditService.record(execution.getTenant(), AuditEventType.STEP_FAILED, "step_execution", stepExecution.getId(),
                "Step failed and will retry: " + ex.getMessage());
            log.warn("step_retry_scheduled execution_id={} step_id={} attempt={} next_retry_at={} error={}",
                execution.getId(),
                stepExecution.getWorkflowStep().getId(),
                stepExecution.getAttemptCount(),
                nextRetryAt,
                ex.getMessage());
            return;
        }

        stepExecution.markFailed(ex.getMessage());
        execution.markFailed(ex.getMessage());
        auditService.record(execution.getTenant(), AuditEventType.STEP_FAILED, "step_execution", stepExecution.getId(),
            "Step failed permanently: " + ex.getMessage());
        auditService.record(execution.getTenant(), AuditEventType.WORKFLOW_FAILED, "workflow_execution", execution.getId(),
            "Workflow execution failed: " + ex.getMessage());
        log.error("workflow_execution_failed execution_id={} step_id={} error={}",
            execution.getId(), stepExecution.getWorkflowStep().getId(), ex.getMessage());
    }
}
