-- V5__add_rail_attempt_tracking.sql
-- Tracks how often a payment was submitted to a rail and the last poll time.

ALTER TABLE payment_orders ADD COLUMN rail_attempt_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE payment_orders ADD COLUMN last_rail_poll_at  TIMESTAMPTZ;
ALTER TABLE payment_orders ADD COLUMN recalled_at        TIMESTAMPTZ;

CREATE INDEX idx_po_rail_status_poll
    ON payment_orders (status, last_rail_poll_at)
    WHERE status IN ('SENT', 'SETTLING');
