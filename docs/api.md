# API

All API routes accept `X-Tenant-Id`. If omitted, FlowForge uses `default`.

## Workflow Definitions

### Create Workflow

`POST /api/workflows`

```json
{
  "name": "order_processing",
  "description": "Validate order, charge payment, and send confirmation",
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
    }
  ]
}
```

Response:

```json
{
  "id": "4f447333-6e3d-44a7-87e2-3a5c6fdb9ff8",
  "tenantId": "default",
  "name": "order_processing",
  "version": 1,
  "enabled": true,
  "steps": []
}
```

### List Workflows

`GET /api/workflows`

### Get Workflow

`GET /api/workflows/{id}`

### Update Workflow

`PUT /api/workflows/{id}`

Uses the same request body as create. Steps are replaced in order.

### Delete Workflow

`DELETE /api/workflows/{id}`

Deletion disables the definition so execution history remains intact.

## Executions

### Run Workflow

`POST /api/workflows/{id}/run`

```json
{
  "input": {
    "orderId": "ORD-123"
  }
}
```

Response:

```json
{
  "id": "1e9d0354-9c4f-4887-9dfa-77d47f6bcce3",
  "workflowDefinitionId": "4f447333-6e3d-44a7-87e2-3a5c6fdb9ff8",
  "workflowName": "order_processing",
  "tenantId": "default",
  "status": "PENDING",
  "input": {
    "orderId": "ORD-123"
  }
}
```

### List Executions

`GET /api/executions`

### Get Execution

`GET /api/executions/{executionId}`

### Get Step History

`GET /api/executions/{executionId}/steps`

Response:

```json
[
  {
    "id": "7ad4da6d-f6a2-40af-89e4-8d981c833fd8",
    "workflowExecutionId": "1e9d0354-9c4f-4887-9dfa-77d47f6bcce3",
    "stepName": "validate_order",
    "stepType": "SERVICE_TASK",
    "position": 1,
    "status": "SUCCESS",
    "attemptCount": 1
  }
]
```

### Cancel Execution

`POST /api/executions/{executionId}/cancel`

### Retry Execution

`POST /api/executions/{executionId}/retry`

Only failed executions can be manually retried. FlowForge marks the failed step `RETRYING` immediately and the retry worker resumes it.

## Health And Docs

`GET /actuator/health`

`GET /swagger-ui.html`
