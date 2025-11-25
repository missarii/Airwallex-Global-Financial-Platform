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
