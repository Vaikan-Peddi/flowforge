CREATE TABLE workflow_definition (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenant(id),
    name VARCHAR(150) NOT NULL,
    description TEXT,
    version INTEGER NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uk_workflow_definition_tenant_name_version UNIQUE (tenant_id, name, version)
);

CREATE TABLE workflow_step (
    id UUID PRIMARY KEY,
    workflow_definition_id UUID NOT NULL REFERENCES workflow_definition(id) ON DELETE CASCADE,
    name VARCHAR(150) NOT NULL,
    type VARCHAR(40) NOT NULL,
    position INTEGER NOT NULL,
    config_json TEXT NOT NULL,
    max_attempts INTEGER NOT NULL,
    backoff_seconds INTEGER NOT NULL,
    CONSTRAINT uk_workflow_step_definition_position UNIQUE (workflow_definition_id, position),
    CONSTRAINT uk_workflow_step_definition_name UNIQUE (workflow_definition_id, name)
);

CREATE TABLE workflow_execution (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenant(id),
    workflow_definition_id UUID NOT NULL REFERENCES workflow_definition(id),
    status VARCHAR(40) NOT NULL,
    input_json TEXT NOT NULL,
    output_json TEXT,
    error_message TEXT,
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE step_execution (
    id UUID PRIMARY KEY,
    workflow_execution_id UUID NOT NULL REFERENCES workflow_execution(id) ON DELETE CASCADE,
    workflow_step_id UUID NOT NULL REFERENCES workflow_step(id),
    status VARCHAR(40) NOT NULL,
    attempt_count INTEGER NOT NULL DEFAULT 0,
    input_json TEXT,
    output_json TEXT,
    error_message TEXT,
    next_retry_at TIMESTAMPTZ,
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uk_step_execution_execution_step UNIQUE (workflow_execution_id, workflow_step_id)
);

CREATE INDEX idx_workflow_definition_tenant_id ON workflow_definition(tenant_id);
CREATE INDEX idx_workflow_execution_tenant_id ON workflow_execution(tenant_id);
CREATE INDEX idx_workflow_execution_status ON workflow_execution(status);
CREATE INDEX idx_step_execution_status ON step_execution(status);
CREATE INDEX idx_step_execution_next_retry_at ON step_execution(next_retry_at);
CREATE INDEX idx_step_execution_workflow_execution_id ON step_execution(workflow_execution_id);
