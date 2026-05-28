# Workflow Execution

## Lifecycle

```mermaid
stateDiagram-v2
  [*] --> PENDING
  PENDING --> RUNNING
  RUNNING --> COMPLETED
  RUNNING --> FAILED
  PENDING --> CANCELLED
  RUNNING --> CANCELLED
  FAILED --> RUNNING: manual retry
```

## Starting A Workflow

`POST /api/workflows/{id}/run` creates:

- One `WorkflowExecution` with status `PENDING`
- One `StepExecution` per workflow step with status `WAITING`

The API returns immediately with the queued execution.

## Worker Processing

The scheduled worker polls for pending executions and passes them to `WorkflowExecutor`.

The executor:

1. Marks the workflow `RUNNING`.
2. Loads step executions in workflow step order.
3. Runs each waiting or due retry step.
4. Stops if a step enters `RETRYING` or `FAILED`.
5. Marks the workflow `COMPLETED` when every step is `SUCCESS` or `SKIPPED`.

## Step Simulation

`SERVICE_TASK` sleeps briefly and succeeds unless the config contains:

```json
{"fail": true}
```

`NOTIFICATION_TASK` logs a notification and succeeds.

`MANUAL_APPROVAL` is marked `SKIPPED` in this release. A future version can pause the workflow and expose an approval API.

`SCRIPT_TASK` simulates success. It does not execute arbitrary scripts for security.

## Retry Flow

```mermaid
stateDiagram-v2
  WAITING --> RUNNING
  RETRYING --> RUNNING
  RUNNING --> SUCCESS
  RUNNING --> RETRYING: failure and attempts remain
  RUNNING --> FAILED: attempts exhausted
```

When a step fails:

- `attempt_count` has already been incremented.
- If `attempt_count < maxAttempts`, the step is marked `RETRYING`.
- `nextRetryAt` is set to `now + backoffSeconds`.
- The retry worker resumes the workflow when the retry is due.

## Cancellation

Pending or running executions can be cancelled with:

```http
POST /api/executions/{executionId}/cancel
```

The workflow is marked `CANCELLED`, and waiting, retrying, or running steps are marked `SKIPPED`.
