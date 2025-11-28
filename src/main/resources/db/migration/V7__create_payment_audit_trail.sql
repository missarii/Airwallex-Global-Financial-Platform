-- V7__create_payment_audit_trail.sql
-- Immutable audit trail of every state transition (regulatory evidence).

CREATE TABLE payment_audit_trail (
    audit_id         BIGSERIAL    NOT NULL,
    payment_order_id UUID         NOT NULL,
    from_status      VARCHAR(32),
    to_status        VARCHAR(32)  NOT NULL,
    actor            VARCHAR(128) NOT NULL,
    correlation_id   VARCHAR(64),
    detail           VARCHAR(1024),
    occurred_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_payment_audit_trail PRIMARY KEY (audit_id),
    CONSTRAINT fk_audit_payment FOREIGN KEY (payment_order_id) REFERENCES payment_orders (id)
);

CREATE INDEX idx_audit_payment   ON payment_audit_trail (payment_order_id, occurred_at DESC);
CREATE INDEX idx_audit_to_status ON payment_audit_trail (to_status);
