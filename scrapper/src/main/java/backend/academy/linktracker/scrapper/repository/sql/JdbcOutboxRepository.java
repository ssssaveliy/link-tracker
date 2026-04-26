package backend.academy.linktracker.scrapper.repository.sql;

import backend.academy.linktracker.scrapper.model.OutboxEvent;
import backend.academy.linktracker.scrapper.model.OutboxStatus;
import backend.academy.linktracker.scrapper.repository.OutboxRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcOutboxRepository implements OutboxRepository {

    private static final String INSERT_SQL = """
        INSERT INTO notification_outbox (
            event_id, aggregate_type, aggregate_id, topic, partition_key,
            payload, payload_version, status, attempt_count, next_attempt_at, created_at
        ) VALUES (
            :eventId, :aggregateType, :aggregateId, :topic, :partitionKey,
            CAST(:payload AS jsonb), :payloadVersion, :status, :attemptCount, :nextAttemptAt, :createdAt
        )
        ON CONFLICT (event_id) DO NOTHING
        """;

    private static final String FIND_READY_SQL = """
        SELECT id, event_id, aggregate_type, aggregate_id, topic, partition_key, payload::text AS payload,
               payload_version, status, attempt_count, next_attempt_at, last_error, created_at, sent_at
        FROM notification_outbox
        WHERE status IN ('NEW', 'FAILED')
          AND next_attempt_at <= :now
        ORDER BY created_at, id
        LIMIT :limit
        """;

    private static final String MARK_SENT_SQL = """
        UPDATE notification_outbox
        SET status = 'SENT', sent_at = :sentAt, last_error = NULL
        WHERE id = :id
        """;

    private static final String MARK_FAILED_SQL = """
        UPDATE notification_outbox
        SET status = 'FAILED', attempt_count = :attemptCount, next_attempt_at = :nextAttemptAt, last_error = :lastError
        WHERE id = :id
        """;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public JdbcOutboxRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void save(OutboxEvent event) {
        Map<String, Object> params = new HashMap<>();
        params.put("eventId", event.eventId());
        params.put("aggregateType", event.aggregateType());
        params.put("aggregateId", event.aggregateId());
        params.put("topic", event.topic());
        params.put("partitionKey", event.partitionKey());
        params.put("payload", event.payload());
        params.put("payloadVersion", event.payloadVersion());
        params.put("status", event.status().name());
        params.put("attemptCount", event.attemptCount());
        params.put("nextAttemptAt", Timestamp.from(event.nextAttemptAt()));
        params.put("createdAt", Timestamp.from(event.createdAt()));
        jdbcTemplate.update(INSERT_SQL, params);
    }

    @Override
    public List<OutboxEvent> findReady(Instant now, int limit) {
        return jdbcTemplate.query(
                FIND_READY_SQL,
                Map.of("now", Timestamp.from(now), "limit", limit),
                (resultSet, rowNumber) -> mapRow(resultSet));
    }

    @Override
    public void markSent(long id, Instant sentAt) {
        jdbcTemplate.update(MARK_SENT_SQL, Map.of("id", id, "sentAt", Timestamp.from(sentAt)));
    }

    @Override
    public void markFailed(long id, int attemptCount, Instant nextAttemptAt, String lastError) {
        Map<String, Object> params = new HashMap<>();
        params.put("id", id);
        params.put("attemptCount", attemptCount);
        params.put("nextAttemptAt", Timestamp.from(nextAttemptAt));
        params.put("lastError", lastError == null ? null : lastError.substring(0, Math.min(lastError.length(), 2_000)));
        jdbcTemplate.update(MARK_FAILED_SQL, params);
    }

    private static OutboxEvent mapRow(ResultSet resultSet) throws SQLException {
        return new OutboxEvent(
                resultSet.getLong("id"),
                resultSet.getString("event_id"),
                resultSet.getString("aggregate_type"),
                resultSet.getLong("aggregate_id"),
                resultSet.getString("topic"),
                resultSet.getString("partition_key"),
                resultSet.getString("payload"),
                resultSet.getString("payload_version"),
                OutboxStatus.valueOf(resultSet.getString("status")),
                resultSet.getInt("attempt_count"),
                toInstant(resultSet.getTimestamp("next_attempt_at")),
                resultSet.getString("last_error"),
                toInstant(resultSet.getTimestamp("created_at")),
                toInstant(resultSet.getTimestamp("sent_at")));
    }

    private static Instant toInstant(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }
}
