package backend.academy.linktracker.scrapper.model;

import java.time.Instant;

public record OutboxEvent(
        long id,
        String eventId,
        String aggregateType,
        long aggregateId,
        String topic,
        String partitionKey,
        String payload,
        String payloadVersion,
        OutboxStatus status,
        int attemptCount,
        Instant nextAttemptAt,
        String lastError,
        Instant createdAt,
        Instant sentAt) {}
