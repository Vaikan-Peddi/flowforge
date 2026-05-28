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
import java.util.UUID;

@Entity
@Table(name = "workflow_step")
public class WorkflowStep {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workflow_definition_id", nullable = false)
    private WorkflowDefinition workflowDefinition;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StepType type;

    @Column(nullable = false)
    private int position;

    @Column(name = "config_json", nullable = false, columnDefinition = "text")
    private String configJson;

    @Column(name = "max_attempts", nullable = false)
    private int maxAttempts;

    @Column(name = "backoff_seconds", nullable = false)
    private int backoffSeconds;

    protected WorkflowStep() {
    }

    public WorkflowStep(String name, StepType type, int position, String configJson, int maxAttempts, int backoffSeconds) {
        this.id = UUID.randomUUID();
        this.name = name;
        this.type = type;
        this.position = position;
        this.configJson = configJson;
        this.maxAttempts = maxAttempts;
        this.backoffSeconds = backoffSeconds;
    }

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }

    void attachTo(WorkflowDefinition workflowDefinition) {
        this.workflowDefinition = workflowDefinition;
    }

    public UUID getId() {
        return id;
    }

    public WorkflowDefinition getWorkflowDefinition() {
        return workflowDefinition;
    }

    public String getName() {
        return name;
    }

    public StepType getType() {
        return type;
    }

    public int getPosition() {
        return position;
    }

    public String getConfigJson() {
        return configJson;
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public int getBackoffSeconds() {
        return backoffSeconds;
    }
}
