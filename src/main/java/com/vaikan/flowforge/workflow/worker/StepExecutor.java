package com.vaikan.flowforge.workflow.worker;

import com.vaikan.flowforge.workflow.domain.StepType;
import com.vaikan.flowforge.workflow.domain.WorkflowStep;
import com.vaikan.flowforge.workflow.service.WorkflowMapper;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class StepExecutor {

    private static final Logger log = LoggerFactory.getLogger(StepExecutor.class);

    private final WorkflowMapper workflowMapper;

    public StepExecutor(WorkflowMapper workflowMapper) {
        this.workflowMapper = workflowMapper;
    }

    public StepExecutionResult execute(WorkflowStep step, String inputJson, int attemptCount) {
        Map<String, Object> config = workflowMapper.readMap(step.getConfigJson());
        if (step.getType() == StepType.SERVICE_TASK) {
            return executeServiceTask(step, config, attemptCount);
        }
        if (step.getType() == StepType.NOTIFICATION_TASK) {
            log.info("notification_task step={} channel={} input={}", step.getName(), config.get("channel"), inputJson);
            return StepExecutionResult.success(Map.of("notification", "sent", "step", step.getName()));
        }
        if (step.getType() == StepType.MANUAL_APPROVAL) {
            return StepExecutionResult.skipped(Map.of("manualApproval", "skipped_for_initial_release", "step", step.getName()));
        }
        if (step.getType() == StepType.SCRIPT_TASK) {
            return StepExecutionResult.success(Map.of("script", "simulated", "step", step.getName()));
        }
        throw new IllegalArgumentException("Unsupported step type: " + step.getType());
    }

    private StepExecutionResult executeServiceTask(WorkflowStep step, Map<String, Object> config, int attemptCount) {
        try {
            Thread.sleep(100);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Step execution interrupted", ex);
        }

        if (Boolean.TRUE.equals(config.get("fail"))) {
            throw new SimulatedStepFailureException("Simulated service failure for step " + step.getName());
        }

        Object url = config.getOrDefault("url", "mock://service");
        return StepExecutionResult.success(Map.of(
            "service", "simulated",
            "step", step.getName(),
            "attempt", attemptCount,
            "url", url == null ? "mock://service" : url
        ));
    }

    public record StepExecutionResult(boolean skipped, Object output) {

        public static StepExecutionResult success(Object output) {
            return new StepExecutionResult(false, output);
        }

        public static StepExecutionResult skipped(Object output) {
            return new StepExecutionResult(true, output);
        }
    }

    public static class SimulatedStepFailureException extends RuntimeException {

        public SimulatedStepFailureException(String message) {
            super(message);
        }
    }
}
