-- V3__create_ledger_entries_table.sql
-- Immutable double-entry ledger — BIAN Account Ledger BOM.

CREATE TABLE ledger_entries (
    entry_id         UUID          NOT NULL,
    payment_order_id UUID          NOT NULL,
    wallet_id        VARCHAR(128)  NOT NULL,
    entry_type       VARCHAR(8)    NOT NULL,
    amount           NUMERIC(21,6) NOT NULL,
    currency         VARCHAR(3)    NOT NULL,
    balance_before   NUMERIC(21,6) NOT NULL,
    balance_after    NUMERIC(21,6) NOT NULL,
    description      VARCHAR(512),
    posted_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    value_date       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT pk_ledger_entries PRIMARY KEY (entry_id),
    CONSTRAINT ck_ledger_entry_type CHECK (entry_type IN ('DEBIT', 'CREDIT')),
    CONSTRAINT ck_ledger_amount_positive CHECK (amount > 0),
    CONSTRAINT fk_ledger_payment FOREIGN KEY (payment_order_id) REFERENCES payment_orders (id)
);
