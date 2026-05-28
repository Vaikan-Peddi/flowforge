<p align="center">
  <img src="assets/flowforge-logo.svg" alt="FlowForge logo" width="720">
</p>

# FlowForge

FlowForge is a lightweight Java workflow orchestration engine inspired by Temporal, Camunda, and AWS Step Functions. It is intentionally smaller than those systems, but it demonstrates production-style backend design: Spring Boot, clean service boundaries, PostgreSQL persistence, Flyway migrations, async workers, retries, tenant scoping, audit logs, OpenAPI, Actuator, Docker Compose, and Testcontainers.

## Why This Exists

This project is built as a portfolio-grade backend: the kind of codebase that shows how to model a real domain, preserve transaction boundaries, expose clean APIs, and verify behavior with meaningful tests.

## Features

- Versioned workflow definitions with ordered steps
- Workflow executions with persisted step history
- Simulated step execution for service, notification, manual approval, and script tasks
- Retry policy with `maxAttempts`, `backoffSeconds`, and `nextRetryAt`
- Scheduled worker for pending executions and due retries
- Tenant foundation using `X-Tenant-Id`, defaulting to `default`
- Audit log events for workflow and step lifecycle changes
- Spring Security configuration with optional basic auth for API routes
- PostgreSQL schema managed by Flyway
- OpenAPI UI at `/swagger-ui.html`
- Actuator health and metrics endpoints
- Unit tests plus Testcontainers integration tests

## Architecture

```mermaid
flowchart LR
  Client["API Client"] --> Controllers["REST Controllers"]
  Controllers --> Services["Application Services"]
  Services --> Domain["Domain Entities"]
  Services --> Repositories["Spring Data JPA Repositories"]
  Worker["Scheduled WorkflowWorker"] --> Executor["WorkflowExecutor"]
  Executor --> StepExecutor["StepExecutor"]
  Executor --> Repositories
  Repositories --> Postgres["PostgreSQL"]
  Services --> Audit["AuditService"]
  Audit --> Postgres
```

## Domain Model

```mermaid
erDiagram
  TENANT ||--o{ WORKFLOW_DEFINITION : owns
  TENANT ||--o{ WORKFLOW_EXECUTION : owns
  TENANT ||--o{ APP_USER : contains
  TENANT ||--o{ AUDIT_LOG : records
  WORKFLOW_DEFINITION ||--o{ WORKFLOW_STEP : has
  WORKFLOW_DEFINITION ||--o{ WORKFLOW_EXECUTION : runs
  WORKFLOW_EXECUTION ||--o{ STEP_EXECUTION : tracks
  WORKFLOW_STEP ||--o{ STEP_EXECUTION : executes
```

## Run With Docker Compose

```bash
cp .env.example .env
docker compose up --build
```

The API runs on `http://localhost:8080`.

Useful endpoints:

- `GET /actuator/health`
- `GET /swagger-ui.html`
- `GET /v3/api-docs`

## Local Development

Requirements:

- Java 21
- Maven 3.9+
- Docker Desktop for Testcontainers

Start PostgreSQL only:

```bash
docker compose up postgres
```

Run the app:

```bash
mvn spring-boot:run
```

Run tests:

```bash
mvn test
```

## API Examples

Create a workflow:

```bash
curl -X POST http://localhost:8080/api/workflows \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: default" \
  -d '{
    "name": "order_processing",
    "description": "Demo workflow",
    "steps": [
      {
        "name": "validate_order",
        "type": "SERVICE_TASK",
        "config": {
          "url": "mock://validate"
        },
        "retry": {
          "maxAttempts": 3,
          "backoffSeconds": 5
        }
      },
      {
        "name": "send_confirmation",
        "type": "NOTIFICATION_TASK",
        "config": {
          "channel": "email"
        }
      }
    ]
  }'
```

Run it:

```bash
curl -X POST http://localhost:8080/api/workflows/{workflowId}/run \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: default" \
  -d '{"input": {"orderId": "ORD-123"}}'
```

Fetch execution state:

```bash
curl http://localhost:8080/api/executions/{executionId} \
  -H "X-Tenant-Id: default"
```

Fetch step history:

```bash
curl http://localhost:8080/api/executions/{executionId}/steps \
  -H "X-Tenant-Id: default"
```

## Execution Lifecycle

When a workflow is run, FlowForge creates a `WorkflowExecution` with `PENDING` status and a `StepExecution` row for each definition step. The scheduled worker picks up pending executions, marks them `RUNNING`, executes steps in order, and persists every state transition.

If all steps finish with `SUCCESS` or `SKIPPED`, the workflow is marked `COMPLETED`. If a step fails and has retry attempts left, it is marked `RETRYING`. If attempts are exhausted, the step becomes `FAILED` and the workflow becomes `FAILED`.

## Retry Behavior

Each step has:

- `maxAttempts`, default `1`
- `backoffSeconds`, default `0`
- `nextRetryAt`, set when a failed step is scheduled for retry

The retry worker periodically finds due retry steps and resumes the workflow from the failed step.

## Security

Spring Security is configured. For portfolio/demo ergonomics, API protection defaults to off so the README curl commands work directly. Enable basic auth by setting:

```bash
FLOWFORGE_SECURITY_API_PROTECTION_ENABLED=true
FLOWFORGE_SECURITY_USER=admin
FLOWFORGE_SECURITY_PASSWORD=admin
```

Swagger and Actuator health remain public.

## Known Limitations

- Step execution is simulated; no real HTTP calls are made yet.
- `MANUAL_APPROVAL` steps are marked `SKIPPED` in the initial release.
- `SCRIPT_TASK` is simulated and does not execute arbitrary code.
- Worker coordination is single-instance friendly but not yet using database locks.
- Workflow deletion is implemented as disabling the definition to preserve execution history.

## Future Improvements

- Durable worker leases and pessimistic locking for multi-instance deployments
- Real HTTP service tasks with timeout and response mapping
- RabbitMQ or Kafka based dispatch
- Prometheus and Grafana dashboard
- React or Svelte operations UI
- JWT or OAuth2 security
- Workflow version publishing rules and migration support

## Resume Bullets

- Built a Spring Boot 3 workflow orchestration engine with PostgreSQL, Flyway, JPA, scheduled workers, retries, tenant scoping, audit logs, and OpenAPI documentation.
- Modeled workflow definitions, executions, and step histories with transactional service boundaries and deterministic Testcontainers integration coverage.
- Implemented retry orchestration with persisted attempt counts, backoff scheduling, execution lifecycle tracking, and structured operational logs.
