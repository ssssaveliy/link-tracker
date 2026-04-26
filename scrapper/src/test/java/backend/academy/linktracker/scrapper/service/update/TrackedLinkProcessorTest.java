package backend.academy.linktracker.scrapper.service.update;

import backend.academy.linktracker.scrapper.dto.LinkUpdateRequest;
import backend.academy.linktracker.scrapper.model.OutboxEvent;
import backend.academy.linktracker.scrapper.model.ScrapperLink;
import backend.academy.linktracker.scrapper.model.TrackedResourceUpdate;
import backend.academy.linktracker.scrapper.model.TrackedResourceUpdateType;
import backend.academy.linktracker.scrapper.properties.NotificationProperties;
import backend.academy.linktracker.scrapper.repository.InMemoryScrapperLinkRepository;
import backend.academy.linktracker.scrapper.repository.OutboxRepository;
import backend.academy.linktracker.scrapper.repository.ScrapperLinkRepository;
import backend.academy.linktracker.scrapper.service.LinkParser;
import backend.academy.linktracker.scrapper.service.LinkType;
import backend.academy.linktracker.scrapper.service.LinkUpdateChecker;
import backend.academy.linktracker.scrapper.service.ParsedLink;
import backend.academy.linktracker.scrapper.service.notification.LinkNotificationFormatter;
import backend.academy.linktracker.scrapper.service.notification.NotificationDispatchService;
import backend.academy.linktracker.scrapper.service.notification.NotificationSender;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class TrackedLinkProcessorTest {

    private final LinkParser linkParser = new LinkParser();
    private final LinkNotificationFormatter formatter = new LinkNotificationFormatter();

    @Test
    void process_sendsAggregatedNotificationAndUpdatesWatermarkToLatestSuccessfulEvent() {
        ScrapperLinkRepository repository = new InMemoryScrapperLinkRepository();
        FixedProvider provider = new FixedProvider(
                List.of(
                        new TrackedResourceUpdate(
                                TrackedResourceUpdateType.GITHUB_ISSUE,
                                "Issue 1",
                                "alice",
                                Instant.parse("2025-01-01T10:00:00Z"),
                                "body1"),
                        new TrackedResourceUpdate(
                                TrackedResourceUpdateType.GITHUB_PULL_REQUEST,
                                "PR 2",
                                "bob",
                                Instant.parse("2025-01-01T11:00:00Z"),
                                "body2")),
                Optional.of(Instant.parse("2024-12-31T00:00:00Z")));
        LinkUpdateChecker checker = new LinkUpdateChecker(linkParser, List.of(provider));
        RecordingNotificationSender sender = new RecordingNotificationSender(true);
        NotificationDispatchService dispatchService = dispatchService(sender, repository);
        TrackedLinkProcessor processor =
                new TrackedLinkProcessor(linkParser, checker, formatter, dispatchService, repository);

        ScrapperLink link = new ScrapperLink();
        link.setUrl("https://github.com/test-owner/test-repo");
        link.setLastUpdated(Instant.parse("2025-01-01T09:00:00Z"));
        link.setChatIds(List.of(1L));
        repository.add(1L, link);

        ScrapperLink stored = repository.findByUrl(1L, link.getUrl()).orElseThrow();
        processor.process(stored);

        ScrapperLink after = repository.findByUrl(1L, link.getUrl()).orElseThrow();

        Assertions.assertEquals(1, sender.requests.size());
        Assertions.assertTrue(sender.requests.getFirst().getDescription().contains("Найдено обновлений: 2"));
        Assertions.assertEquals(Instant.parse("2025-01-01T11:00:00Z"), after.getLastUpdated());
    }

    @Test
    void process_doesNotAdvanceWatermarkWhenNotificationFails() {
        ScrapperLinkRepository repository = new InMemoryScrapperLinkRepository();
        FixedProvider provider = new FixedProvider(
                List.of(new TrackedResourceUpdate(
                        TrackedResourceUpdateType.GITHUB_ISSUE,
                        "Issue 1",
                        "alice",
                        Instant.parse("2025-01-01T10:00:00Z"),
                        "body1")),
                Optional.of(Instant.parse("2024-12-31T00:00:00Z")));
        LinkUpdateChecker checker = new LinkUpdateChecker(linkParser, List.of(provider));
        RecordingNotificationSender sender = new RecordingNotificationSender(false);
        NotificationDispatchService dispatchService = dispatchService(sender, repository);
        TrackedLinkProcessor processor =
                new TrackedLinkProcessor(linkParser, checker, formatter, dispatchService, repository);

        ScrapperLink link = new ScrapperLink();
        link.setUrl("https://github.com/test-owner/test-repo");
        link.setLastUpdated(Instant.parse("2025-01-01T09:00:00Z"));
        link.setChatIds(List.of(1L));
        repository.add(1L, link);

        ScrapperLink stored = repository.findByUrl(1L, link.getUrl()).orElseThrow();
        processor.process(stored);

        ScrapperLink after = repository.findByUrl(1L, link.getUrl()).orElseThrow();

        Assertions.assertEquals(1, sender.requests.size());
        Assertions.assertEquals(Instant.parse("2025-01-01T09:00:00Z"), after.getLastUpdated());
    }

    private static NotificationDispatchService dispatchService(
            RecordingNotificationSender sender, ScrapperLinkRepository repository) {
        NotificationProperties properties = new NotificationProperties();
        return new NotificationDispatchService(
                sender, repository, new NoopOutboxRepository(), properties, new ObjectMapper());
    }

    private static final class RecordingNotificationSender implements NotificationSender {

        private final boolean result;
        private final List<LinkUpdateRequest> requests = new ArrayList<>();

        private RecordingNotificationSender(boolean result) {
            this.result = result;
        }

        @Override
        public boolean send(LinkUpdateRequest request, String eventId) {
            requests.add(request);
            return result;
        }
    }

    private static final class NoopOutboxRepository implements OutboxRepository {
        @Override
        public void save(OutboxEvent event) {}

        @Override
        public List<OutboxEvent> findReady(Instant now, int limit) {
            return List.of();
        }

        @Override
        public void markSent(long id, Instant sentAt) {}

        @Override
        public void markFailed(long id, int attemptCount, Instant nextAttemptAt, String lastError) {}
    }

    private record FixedProvider(List<TrackedResourceUpdate> updates, Optional<Instant> baseline)
            implements LinkUpdateProvider {

        @Override
        public LinkType getSupportedType() {
            return LinkType.GITHUB;
        }

        @Override
        public Optional<Instant> fetchLastTrackedUpdate(ParsedLink parsedLink) {
            return baseline;
        }

        @Override
        public List<TrackedResourceUpdate> fetchUpdates(ParsedLink parsedLink, Instant since) {
            return updates;
        }
    }
}
