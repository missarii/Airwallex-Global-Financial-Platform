-- V6__create_outbox_dead_letters.sql
-- Rows are quarantined here after exceeding the outbox retry threshold.

CREATE TABLE outbox_dead_letters (
    id             UUID         NOT NULL,
    original_id    UUID         NOT NULL,
    event_type     VARCHAR(64)  NOT NULL,
    kafka_topic    VARCHAR(255) NOT NULL,
    payload        TEXT         NOT NULL,
    attempt_count  INTEGER      NOT NULL,
    last_error     VARCHAR(2048),
    quarantined_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    replayed_at    TIMESTAMPTZ,
    CONSTRAINT pk_outbox_dead_letters PRIMARY KEY (id)
);

CREATE INDEX idx_dlq_event_type ON outbox_dead_letters (event_type);
CREATE INDEX idx_dlq_replayed   ON outbox_dead_letters (replayed_at);
