package com.vaikan.flowforge.audit;

public enum AuditEventType {
    WORKFLOW_CREATED,
    WORKFLOW_STARTED,
    STEP_STARTED,
    STEP_COMPLETED,
    STEP_FAILED,
    WORKFLOW_COMPLETED,
    WORKFLOW_FAILED,
    WORKFLOW_CANCELLED
}
