package com.vaikan.flowforge.workflow.dto;

import java.util.Map;

public record RunWorkflowRequest(
    Map<String, Object> input
) {
}
