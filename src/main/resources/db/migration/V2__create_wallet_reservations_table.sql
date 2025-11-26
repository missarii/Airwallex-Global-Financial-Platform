-- V2__create_wallet_reservations_table.sql
-- Fund reservations (authorisation holds) — BIAN Balance Hold BOM.

CREATE TABLE wallet_reservations (
    id               UUID          NOT NULL,
    wallet_id        VARCHAR(128)  NOT NULL,
    payment_order_id UUID          NOT NULL,
    amount           NUMERIC(21,6) NOT NULL,
    currency         VARCHAR(3)    NOT NULL,
    status           VARCHAR(16)   NOT NULL DEFAULT 'ACTIVE',
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    released_at      TIMESTAMPTZ,
    expires_at       TIMESTAMPTZ   NOT NULL,
    CONSTRAINT pk_wallet_reservations PRIMARY KEY (id),
    CONSTRAINT fk_wallet_reservations_payment
        FOREIGN KEY (payment_order_id) REFERENCES payment_orders (id) ON DELETE CASCADE
);

ALTER TABLE wallet_reservations
    ADD CONSTRAINT ck_wallet_reservations_amount_non_negative CHECK (amount >= 0);

CREATE INDEX idx_wr_payment_active ON wallet_reservations (payment_order_id, status);
CREATE INDEX idx_wr_expires_at     ON wallet_reservations (expires_at);
CREATE INDEX idx_wr_wallet_id      ON wallet_reservations (wallet_id);
