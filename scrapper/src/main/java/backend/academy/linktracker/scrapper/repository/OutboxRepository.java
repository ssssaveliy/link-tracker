package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.model.OutboxEvent;
import java.time.Instant;
import java.util.List;

public interface OutboxRepository {
    void save(OutboxEvent event);

    List<OutboxEvent> findReady(Instant now, int limit);

    void markSent(long id, Instant sentAt);

    void markFailed(long id, int attemptCount, Instant nextAttemptAt, String lastError);
}
