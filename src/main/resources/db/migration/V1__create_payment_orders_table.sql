-- V1__create_payment_orders_table.sql
-- Core Payment Order aggregate — BIAN Payment Order Service Domain.

CREATE TABLE payment_orders (
    id                UUID         NOT NULL,
    version           INTEGER      NOT NULL DEFAULT 0,
    idempotency_key   VARCHAR(255) NOT NULL,
    client_reference  VARCHAR(255) NOT NULL,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_payment_orders PRIMARY KEY (id),
    CONSTRAINT uq_payment_orders_idempotency_key UNIQUE (idempotency_key)
);

-- Lifecycle state machine
ALTER TABLE payment_orders ADD COLUMN status       VARCHAR(32) NOT NULL DEFAULT 'INITIATED';
ALTER TABLE payment_orders ADD COLUMN payment_type VARCHAR(32) NOT NULL DEFAULT 'INTERNAL_WALLET';
ALTER TABLE payment_orders ADD COLUMN request_hash VARCHAR(64);
ALTER TABLE payment_orders ADD COLUMN customer_id  VARCHAR(128) NOT NULL DEFAULT 'UNKNOWN';
ALTER TABLE payment_orders ADD COLUMN saga_id      UUID;
