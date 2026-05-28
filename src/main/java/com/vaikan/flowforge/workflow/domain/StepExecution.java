package com.vaikan.flowforge.workflow.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "step_execution")
public class StepExecution {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workflow_execution_id", nullable = false)
    private WorkflowExecution workflowExecution;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workflow_step_id", nullable = false)
    private WorkflowStep workflowStep;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StepStatus status = StepStatus.WAITING;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    @Column(name = "input_json", columnDefinition = "text")
    private String inputJson;

    @Column(name = "output_json", columnDefinition = "text")
    private String outputJson;

    @Column(name = "error_message", columnDefinition = "text")
    private String errorMessage;

    @Column(name = "next_retry_at")
    private OffsetDateTime nextRetryAt;

    @Column(name = "started_at")
    private OffsetDateTime startedAt;

    @Column(name = "completed_at")
    private OffsetDateTime completedAt;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected StepExecution() {
    }

    public StepExecution(WorkflowExecution workflowExecution, WorkflowStep workflowStep, String inputJson) {
        this.id = UUID.randomUUID();
        this.workflowExecution = workflowExecution;
        this.workflowStep = workflowStep;
        this.inputJson = inputJson;
    }

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = OffsetDateTime.now();
        }
    }

    public void markRunning() {
        status = StepStatus.RUNNING;
        attemptCount++;
        startedAt = OffsetDateTime.now();
        completedAt = null;
        nextRetryAt = null;
        errorMessage = null;
    }

    public void markSuccess(String outputJson) {
        status = StepStatus.SUCCESS;
        this.outputJson = outputJson;
        completedAt = OffsetDateTime.now();
        errorMessage = null;
        nextRetryAt = null;
    }

    public void markRetrying(String errorMessage, OffsetDateTime nextRetryAt) {
        status = StepStatus.RETRYING;
        this.errorMessage = errorMessage;
        this.nextRetryAt = nextRetryAt;
        completedAt = OffsetDateTime.now();
    }

    public void markFailed(String errorMessage) {
        status = StepStatus.FAILED;
        this.errorMessage = errorMessage;
        completedAt = OffsetDateTime.now();
        nextRetryAt = null;
    }

    public void markSkipped(String outputJson) {
        status = StepStatus.SKIPPED;
        this.outputJson = outputJson;
        completedAt = OffsetDateTime.now();
    }

    public UUID getId() {
        return id;
    }

    public WorkflowExecution getWorkflowExecution() {
        return workflowExecution;
    }

    public WorkflowStep getWorkflowStep() {
        return workflowStep;
    }

    public StepStatus getStatus() {
        return status;
    }

    public int getAttemptCount() {
        return attemptCount;
    }

    public String getInputJson() {
        return inputJson;
    }

    public String getOutputJson() {
        return outputJson;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public OffsetDateTime getNextRetryAt() {
        return nextRetryAt;
    }

    public OffsetDateTime getStartedAt() {
        return startedAt;
    }

    public OffsetDateTime getCompletedAt() {
        return completedAt;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
