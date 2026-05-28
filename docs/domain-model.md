# Domain Model

```mermaid
erDiagram
  TENANT ||--o{ APP_USER : has
  TENANT ||--o{ WORKFLOW_DEFINITION : owns
  TENANT ||--o{ WORKFLOW_EXECUTION : owns
  TENANT ||--o{ AUDIT_LOG : records
  WORKFLOW_DEFINITION ||--o{ WORKFLOW_STEP : contains
  WORKFLOW_DEFINITION ||--o{ WORKFLOW_EXECUTION : starts
  WORKFLOW_EXECUTION ||--o{ STEP_EXECUTION : contains
  WORKFLOW_STEP ||--o{ STEP_EXECUTION : references
```

## Tenant

Represents an organization or customer boundary. API calls use `X-Tenant-Id`; missing values resolve to `default`.

## AppUser

Foundation for a future user model. It belongs to a tenant and can later be connected to real authentication.

## WorkflowDefinition

Defines a named workflow for a tenant.

Fields include:

- `id`
- `tenant`
- `name`
- `description`
- `version`
- `enabled`
- `createdAt`
- `updatedAt`
- `steps`

Definitions are versioned by tenant and name. Deleting a definition disables it to preserve execution history.

## WorkflowStep

An ordered step inside a workflow definition.

Fields include:

- `id`
- `workflowDefinition`
- `name`
- `type`
- `position`
- `configJson`
- `maxAttempts`
- `backoffSeconds`

Supported types:

- `SERVICE_TASK`
- `NOTIFICATION_TASK`
- `MANUAL_APPROVAL`
- `SCRIPT_TASK`

## WorkflowExecution

Represents a single run of a workflow definition.

Statuses:

- `PENDING`
- `RUNNING`
- `COMPLETED`
- `FAILED`
- `CANCELLED`

It stores input, output, error message, start time, completion time, and creation time.

## StepExecution

Represents runtime state for one workflow step inside one workflow execution.

Statuses:

- `WAITING`
- `RUNNING`
- `SUCCESS`
- `FAILED`
- `RETRYING`
- `SKIPPED`

It stores attempts, input, output, error details, retry time, and timestamps.

## AuditLog

Stores lifecycle events such as:

- `WORKFLOW_CREATED`
- `WORKFLOW_STARTED`
- `STEP_STARTED`
- `STEP_COMPLETED`
- `STEP_FAILED`
- `WORKFLOW_COMPLETED`
- `WORKFLOW_FAILED`
- `WORKFLOW_CANCELLED`
