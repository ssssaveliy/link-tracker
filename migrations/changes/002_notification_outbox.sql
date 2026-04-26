--liquibase formatted sql

--changeset linktracker:002-notification-outbox
CREATE TABLE IF NOT EXISTS notification_outbox
(
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event_id TEXT NOT NULL UNIQUE,
    aggregate_type TEXT NOT NULL,
    aggregate_id BIGINT NOT NULL,
    topic TEXT NOT NULL,
    partition_key TEXT NOT NULL,
    payload JSONB NOT NULL,
    payload_version TEXT NOT NULL,
    status TEXT NOT NULL,
    attempt_count INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_error TEXT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    sent_at TIMESTAMPTZ NULL,
    CONSTRAINT ck_notification_outbox_status CHECK (status IN ('NEW', 'SENT', 'FAILED'))
);

CREATE INDEX IF NOT EXISTS idx_notification_outbox_ready
    ON notification_outbox (status, next_attempt_at, created_at, id)
    WHERE status IN ('NEW', 'FAILED');

CREATE INDEX IF NOT EXISTS idx_notification_outbox_aggregate
    ON notification_outbox (aggregate_type, aggregate_id);
