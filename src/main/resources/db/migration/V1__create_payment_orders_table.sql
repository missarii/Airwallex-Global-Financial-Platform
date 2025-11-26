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

-- Source / payer party
ALTER TABLE payment_orders ADD COLUMN source_party_id     VARCHAR(128);
ALTER TABLE payment_orders ADD COLUMN source_display_name VARCHAR(255);
ALTER TABLE payment_orders ADD COLUMN source_wallet_id    VARCHAR(128);
ALTER TABLE payment_orders ADD COLUMN source_country_code VARCHAR(3);

-- Destination / beneficiary party
ALTER TABLE payment_orders ADD COLUMN dest_party_id      VARCHAR(128);
ALTER TABLE payment_orders ADD COLUMN dest_display_name  VARCHAR(255);
ALTER TABLE payment_orders ADD COLUMN dest_wallet_id     VARCHAR(128);
ALTER TABLE payment_orders ADD COLUMN dest_account_token VARCHAR(512);
ALTER TABLE payment_orders ADD COLUMN dest_bank_code     VARCHAR(32);
ALTER TABLE payment_orders ADD COLUMN dest_country_code  VARCHAR(3);

-- Amounts (NUMERIC(21,6) preserves minor-unit precision across currencies)
ALTER TABLE payment_orders ADD COLUMN source_amount   NUMERIC(21,6) NOT NULL DEFAULT 0;
ALTER TABLE payment_orders ADD COLUMN source_currency VARCHAR(3)    NOT NULL DEFAULT 'USD';
ALTER TABLE payment_orders ADD COLUMN dest_amount     NUMERIC(21,6);
ALTER TABLE payment_orders ADD COLUMN dest_currency   VARCHAR(3);
ALTER TABLE payment_orders ADD COLUMN total_fee       NUMERIC(21,6);
ALTER TABLE payment_orders ADD COLUMN fee_currency    VARCHAR(3);

-- FX rate lock
ALTER TABLE payment_orders ADD COLUMN fx_required       BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE payment_orders ADD COLUMN fx_quote_id       UUID;
ALTER TABLE payment_orders ADD COLUMN fx_client_rate    NUMERIC(21,10);
ALTER TABLE payment_orders ADD COLUMN fx_interbank_rate NUMERIC(21,10);
ALTER TABLE payment_orders ADD COLUMN fx_margin_percent NUMERIC(9,6);
ALTER TABLE payment_orders ADD COLUMN fx_locked_at      TIMESTAMPTZ;
ALTER TABLE payment_orders ADD COLUMN fx_expires_at     TIMESTAMPTZ;

-- Execution rail
ALTER TABLE payment_orders ADD COLUMN selected_rail  VARCHAR(64);
ALTER TABLE payment_orders ADD COLUMN rail_reference VARCHAR(128);

-- Purpose / metadata
ALTER TABLE payment_orders ADD COLUMN purpose_code VARCHAR(32);
ALTER TABLE payment_orders ADD COLUMN description  VARCHAR(512);

-- Risk & compliance
ALTER TABLE payment_orders ADD COLUMN risk_score        NUMERIC(9,4);
ALTER TABLE payment_orders ADD COLUMN sanctions_cleared BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE payment_orders ADD COLUMN aml_cleared       BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE payment_orders ADD COLUMN failure_reason    VARCHAR(1024);

-- Settlement timestamps
ALTER TABLE payment_orders ADD COLUMN executed_at TIMESTAMPTZ;
ALTER TABLE payment_orders ADD COLUMN settled_at  TIMESTAMPTZ;

CREATE INDEX idx_po_customer_id ON payment_orders (customer_id);
CREATE INDEX idx_po_status      ON payment_orders (status);
CREATE INDEX idx_po_saga_id     ON payment_orders (saga_id);
CREATE INDEX idx_po_created_at  ON payment_orders (created_at DESC);
