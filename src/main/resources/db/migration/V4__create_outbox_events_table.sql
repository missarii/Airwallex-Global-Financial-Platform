-- V4__create_outbox_events_table.sql
-- Transactional Outbox — at-least-once event delivery to Kafka.

CREATE TABLE outbox_events (
    id             UUID         NOT NULL,
    aggregate_id   UUID         NOT NULL,
    aggregate_type VARCHAR(64)  NOT NULL,
    event_type     VARCHAR(64)  NOT NULL,
    payload        TEXT         NOT NULL,
    kafka_topic    VARCHAR(255) NOT NULL,
    processed      BOOLEAN      NOT NULL DEFAULT false,
    processed_at   TIMESTAMPTZ,
    attempt_count  INTEGER      NOT NULL DEFAULT 0,
    last_error     VARCHAR(2048),
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_outbox_events PRIMARY KEY (id)
);

CREATE INDEX idx_outbox_processed    ON outbox_events (processed);
CREATE INDEX idx_outbox_event_type   ON outbox_events (event_type);
CREATE INDEX idx_outbox_aggregate_id ON outbox_events (aggregate_id);
CREATE INDEX idx_outbox_created_at   ON outbox_events (created_at);

-- Partial index: only unprocessed rows are ever polled by the relay
CREATE INDEX idx_outbox_pending ON outbox_events (created_at)
    WHERE processed = false;
