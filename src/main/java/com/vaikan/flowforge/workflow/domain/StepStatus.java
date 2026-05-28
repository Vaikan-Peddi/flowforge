package com.vaikan.flowforge.workflow.domain;

public enum StepStatus {
    WAITING,
    RUNNING,
    SUCCESS,
    FAILED,
    RETRYING,
    SKIPPED
}
