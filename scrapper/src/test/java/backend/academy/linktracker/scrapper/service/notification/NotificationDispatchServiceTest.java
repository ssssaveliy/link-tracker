package backend.academy.linktracker.scrapper.service.notification;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.dto.LinkUpdateRequest;
import backend.academy.linktracker.scrapper.model.OutboxEvent;
import backend.academy.linktracker.scrapper.model.ScrapperLink;
import backend.academy.linktracker.scrapper.properties.NotificationProperties;
import backend.academy.linktracker.scrapper.repository.InMemoryScrapperLinkRepository;
import backend.academy.linktracker.scrapper.repository.OutboxRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class NotificationDispatchServiceTest {

    @Test
    void directMode_sendsNotificationAndUpdatesWatermarkOnlyAfterSuccessfulSend() {
        InMemoryScrapperLinkRepository linkRepository = repositoryWithLink();
        RecordingSender sender = new RecordingSender(true);
        NotificationDispatchService service = new NotificationDispatchService(
                sender,
                linkRepository,
                new RecordingOutboxRepository(),
                new NotificationProperties(),
                new ObjectMapper());

        LinkUpdateRequest update = update();
        boolean result = service.dispatchAndStoreWatermark(update, "event-1", Instant.parse("2025-01-01T10:00:00Z"));

        assertThat(result).isTrue();
        assertThat(sender.requests).hasSize(1);
        assertThat(linkRepository.findByUrl(1L, update.getUrl()).orElseThrow().getLastUpdated())
                .isEqualTo(Instant.parse("2025-01-01T10:00:00Z"));
    }

    @Test
    void directMode_doesNotAdvanceWatermarkWhenSendFails() {
        InMemoryScrapperLinkRepository linkRepository = repositoryWithLink();
        RecordingSender sender = new RecordingSender(false);
        NotificationDispatchService service = new NotificationDispatchService(
                sender,
                linkRepository,
                new RecordingOutboxRepository(),
                new NotificationProperties(),
                new ObjectMapper());

        boolean result = service.dispatchAndStoreWatermark(update(), "event-1", Instant.parse("2025-01-01T10:00:00Z"));

        assertThat(result).isFalse();
        assertThat(linkRepository.findByUrl(1L, update().getUrl()).orElseThrow().getLastUpdated())
                .isNull();
    }

    @Test
    void outboxMode_updatesWatermarkAndStoresEventWithoutCallingSender() {
        InMemoryScrapperLinkRepository linkRepository = repositoryWithLink();
        RecordingSender sender = new RecordingSender(true);
        RecordingOutboxRepository outboxRepository = new RecordingOutboxRepository();
        NotificationProperties properties = new NotificationProperties();
        properties.getOutbox().setEnabled(true);
        NotificationDispatchService service = new NotificationDispatchService(
                sender, linkRepository, outboxRepository, properties, new ObjectMapper());

        boolean result = service.dispatchAndStoreWatermark(update(), "event-1", Instant.parse("2025-01-01T10:00:00Z"));

        assertThat(result).isTrue();
        assertThat(sender.requests).isEmpty();
        assertThat(outboxRepository.events).hasSize(1);
        assertThat(outboxRepository.events.getFirst().eventId()).isEqualTo("event-1");
    }

    private static InMemoryScrapperLinkRepository repositoryWithLink() {
        InMemoryScrapperLinkRepository repository = new InMemoryScrapperLinkRepository();
        ScrapperLink link = new ScrapperLink();
        link.setUrl("https://github.com/user/repo");
        link.setChatIds(List.of(1L));
        repository.add(1L, link);
        return repository;
    }

    private static LinkUpdateRequest update() {
        return new LinkUpdateRequest(1L, "https://github.com/user/repo", "updated", List.of(1L));
    }

    private static final class RecordingSender implements NotificationSender {
        private final boolean result;
        private final List<LinkUpdateRequest> requests = new ArrayList<>();

        private RecordingSender(boolean result) {
            this.result = result;
        }

        @Override
        public boolean send(LinkUpdateRequest update, String eventId) {
            requests.add(update);
            return result;
        }
    }

    private static final class RecordingOutboxRepository implements OutboxRepository {
        private final List<OutboxEvent> events = new ArrayList<>();

        @Override
        public void save(OutboxEvent event) {
            events.add(event);
        }

        @Override
        public List<OutboxEvent> findReady(Instant now, int limit) {
            return events.stream().limit(limit).toList();
        }

        @Override
        public void markSent(long id, Instant sentAt) {}

        @Override
        public void markFailed(long id, int attemptCount, Instant nextAttemptAt, String lastError) {}
    }
}
