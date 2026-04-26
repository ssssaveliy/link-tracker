package backend.academy.linktracker.scrapper.service.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.model.OutboxEvent;
import backend.academy.linktracker.scrapper.model.OutboxStatus;
import backend.academy.linktracker.scrapper.properties.NotificationProperties;
import backend.academy.linktracker.scrapper.repository.OutboxRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class OutboxProcessorTest {

    @Test
    void processReadyEvents_marksSentOnlyAfterSuccessfulPublish() {
        RecordingOutboxRepository repository = new RecordingOutboxRepository(List.of(event(1, 0)));
        KafkaNotificationSender sender = mock(KafkaNotificationSender.class);
        when(sender.send(anyString(), anyString(), any(byte[].class), anyString(), anyString()))
                .thenReturn(true);
        OutboxProcessor processor = new OutboxProcessor(
                repository,
                sender,
                new JsonNotificationPayloadSerializer(new ObjectMapper()),
                new NotificationProperties(),
                new ObjectMapper());

        processor.processReadyEvents();

        assertThat(repository.sentIds).containsExactly(1L);
        assertThat(repository.failedIds).isEmpty();
    }

    @Test
    void processReadyEvents_incrementsAttemptCountWhenPublishFails() {
        RecordingOutboxRepository repository = new RecordingOutboxRepository(List.of(event(1, 2)));
        KafkaNotificationSender sender = mock(KafkaNotificationSender.class);
        when(sender.send(anyString(), anyString(), any(byte[].class), anyString(), anyString()))
                .thenReturn(false);
        OutboxProcessor processor = new OutboxProcessor(
                repository,
                sender,
                new JsonNotificationPayloadSerializer(new ObjectMapper()),
                new NotificationProperties(),
                new ObjectMapper());

        processor.processReadyEvents();

        assertThat(repository.sentIds).isEmpty();
        assertThat(repository.failedIds).containsExactly(1L);
        assertThat(repository.lastAttemptCount).isEqualTo(3);
    }

    @Test
    void processReadyEvents_respectsBatchSize() {
        RecordingOutboxRepository repository =
                new RecordingOutboxRepository(List.of(event(1, 0), event(2, 0), event(3, 0)));
        KafkaNotificationSender sender = mock(KafkaNotificationSender.class);
        when(sender.send(anyString(), anyString(), any(byte[].class), anyString(), anyString()))
                .thenReturn(true);
        NotificationProperties properties = new NotificationProperties();
        properties.getOutbox().setBatchSize(2);
        OutboxProcessor processor = new OutboxProcessor(
                repository,
                sender,
                new JsonNotificationPayloadSerializer(new ObjectMapper()),
                properties,
                new ObjectMapper());

        processor.processReadyEvents();

        assertThat(repository.sentIds).containsExactly(1L, 2L);
    }

    private static OutboxEvent event(long id, int attempts) {
        return new OutboxEvent(
                id,
                "event-" + id,
                "LINK",
                42L,
                "linktracker.link-updates.v1",
                "42",
                "{\"id\":42,\"url\":\"https://example.com\",\"description\":\"desc\",\"tgChatIds\":[1]}",
                "v1",
                OutboxStatus.NEW,
                attempts,
                Instant.now(),
                null,
                Instant.now(),
                null);
    }

    private static final class RecordingOutboxRepository implements OutboxRepository {
        private final List<OutboxEvent> events;
        private final List<Long> sentIds = new ArrayList<>();
        private final List<Long> failedIds = new ArrayList<>();
        private int lastAttemptCount;

        private RecordingOutboxRepository(List<OutboxEvent> events) {
            this.events = events;
        }

        @Override
        public void save(OutboxEvent event) {}

        @Override
        public List<OutboxEvent> findReady(Instant now, int limit) {
            return events.stream().limit(limit).toList();
        }

        @Override
        public void markSent(long id, Instant sentAt) {
            sentIds.add(id);
        }

        @Override
        public void markFailed(long id, int attemptCount, Instant nextAttemptAt, String lastError) {
            failedIds.add(id);
            lastAttemptCount = attemptCount;
        }
    }
}
