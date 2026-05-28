# Architecture

FlowForge follows a layered backend architecture with clear ownership boundaries.

## Layers

```mermaid
flowchart TD
  Controller["Controllers"] --> Service["Application Services"]
  Service --> Domain["Domain Model"]
  Service --> Repository["Repositories"]
  Worker["Scheduled Worker"] --> Executor["Workflow Executor"]
  Executor --> Domain
  Executor --> Repository
  Repository --> DB["PostgreSQL"]
```

## Controllers

Controllers live under `workflow/controller`. They accept HTTP requests, validate DTOs, read the `X-Tenant-Id` header, and delegate to services. They do not contain orchestration rules or persistence logic.

## Services

Services coordinate use cases:

- `WorkflowDefinitionService` creates, updates, lists, fetches, and disables workflow definitions.
- `WorkflowExecutionService` starts executions, lists history, fetches steps, cancels executions, and manually retries failed executions.
- `WorkflowExecutor` runs the orchestration loop and applies retry decisions.
- `RetryPolicyService` owns retry calculations.

## Domain Model

The domain model contains the state transitions that belong to entities, such as marking a workflow running, completed, failed, or cancelled. This keeps services readable while avoiding anemic state mutation scattered across controllers.

## Repositories

Repositories are Spring Data JPA interfaces. They contain query definitions only, not business decisions.

## Worker Model

`WorkflowWorker` uses Spring scheduling:

- One polling method finds `PENDING` workflow executions.
- One polling method finds `RETRYING` step executions where `nextRetryAt <= now`.

The executor processes steps sequentially inside transactions. This first version targets simple local operation and portfolio clarity. A production multi-node worker would add row locking, leases, or queue-based dispatch.

## Transaction Boundaries

Definition creation, execution creation, cancellation, manual retry, pending execution processing, and retry processing are transactional service methods. Audit writes use a new transaction so lifecycle events are persisted independently.

## Retry System

Retry state is persisted on `step_execution`:

- `attempt_count`
- `status`
- `error_message`
- `next_retry_at`

The executor increments attempts when a step starts. If execution fails and attempts remain, the step is marked `RETRYING`. Otherwise it is marked `FAILED` and the parent workflow is marked `FAILED`.

## Multi-Tenancy

Every workflow definition and execution belongs to a `Tenant`. The API resolves tenants from `X-Tenant-Id`, defaulting to `default`. Unknown tenant IDs are created automatically for development convenience.

This is intentionally simple, but it establishes the SaaS data boundary that a stronger auth model can build on later.
