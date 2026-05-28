package com.vaikan.flowforge.workflow.domain;

import com.vaikan.flowforge.tenant.Tenant;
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
@Table(name = "workflow_execution")
public class WorkflowExecution {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workflow_definition_id", nullable = false)
    private WorkflowDefinition workflowDefinition;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WorkflowStatus status = WorkflowStatus.PENDING;

    @Column(name = "input_json", nullable = false, columnDefinition = "text")
    private String inputJson;

    @Column(name = "output_json", columnDefinition = "text")
    private String outputJson;

    @Column(name = "error_message", columnDefinition = "text")
    private String errorMessage;

    @Column(name = "started_at")
    private OffsetDateTime startedAt;

    @Column(name = "completed_at")
    private OffsetDateTime completedAt;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected WorkflowExecution() {
    }

    public WorkflowExecution(Tenant tenant, WorkflowDefinition workflowDefinition, String inputJson) {
        this.id = UUID.randomUUID();
        this.tenant = tenant;
        this.workflowDefinition = workflowDefinition;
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
        status = WorkflowStatus.RUNNING;
        startedAt = OffsetDateTime.now();
        completedAt = null;
        errorMessage = null;
    }

    public void markCompleted(String outputJson) {
        status = WorkflowStatus.COMPLETED;
        this.outputJson = outputJson;
        completedAt = OffsetDateTime.now();
        errorMessage = null;
    }

    public void markFailed(String errorMessage) {
        status = WorkflowStatus.FAILED;
        this.errorMessage = errorMessage;
        completedAt = OffsetDateTime.now();
    }

    public void markCancelled() {
        status = WorkflowStatus.CANCELLED;
        completedAt = OffsetDateTime.now();
    }

    public UUID getId() {
        return id;
    }

    public Tenant getTenant() {
        return tenant;
    }

    public WorkflowDefinition getWorkflowDefinition() {
        return workflowDefinition;
    }

    public WorkflowStatus getStatus() {
        return status;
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
