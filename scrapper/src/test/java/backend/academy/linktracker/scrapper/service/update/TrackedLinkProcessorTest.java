package backend.academy.linktracker.scrapper.service.update;

import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.dto.LinkUpdateRequest;
import backend.academy.linktracker.scrapper.model.ScrapperLink;
import backend.academy.linktracker.scrapper.model.TrackedResourceUpdate;
import backend.academy.linktracker.scrapper.model.TrackedResourceUpdateType;
import backend.academy.linktracker.scrapper.repository.InMemoryScrapperLinkRepository;
import backend.academy.linktracker.scrapper.repository.ScrapperLinkRepository;
import backend.academy.linktracker.scrapper.service.LinkParser;
import backend.academy.linktracker.scrapper.service.LinkType;
import backend.academy.linktracker.scrapper.service.LinkUpdateChecker;
import backend.academy.linktracker.scrapper.service.ParsedLink;
import backend.academy.linktracker.scrapper.service.notification.LinkNotificationFormatter;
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
        RecordingBotClient botClient = new RecordingBotClient(true);
        TrackedLinkProcessor processor =
                new TrackedLinkProcessor(linkParser, checker, formatter, botClient, repository);

        ScrapperLink link = new ScrapperLink();
        link.setUrl("https://github.com/test-owner/test-repo");
        link.setLastUpdated(Instant.parse("2025-01-01T09:00:00Z"));
        link.setChatIds(List.of(1L));
        repository.add(1L, link);

        ScrapperLink stored = repository.findByUrl(1L, link.getUrl()).orElseThrow();
        processor.process(stored);

        ScrapperLink after = repository.findByUrl(1L, link.getUrl()).orElseThrow();

        Assertions.assertEquals(1, botClient.requests.size());
        Assertions.assertTrue(botClient.requests.getFirst().getDescription().contains("Найдено обновлений: 2"));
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
        RecordingBotClient botClient = new RecordingBotClient(false);
        TrackedLinkProcessor processor =
                new TrackedLinkProcessor(linkParser, checker, formatter, botClient, repository);

        ScrapperLink link = new ScrapperLink();
        link.setUrl("https://github.com/test-owner/test-repo");
        link.setLastUpdated(Instant.parse("2025-01-01T09:00:00Z"));
        link.setChatIds(List.of(1L));
        repository.add(1L, link);

        ScrapperLink stored = repository.findByUrl(1L, link.getUrl()).orElseThrow();
        processor.process(stored);

        ScrapperLink after = repository.findByUrl(1L, link.getUrl()).orElseThrow();

        Assertions.assertEquals(1, botClient.requests.size());
        Assertions.assertEquals(Instant.parse("2025-01-01T09:00:00Z"), after.getLastUpdated());
    }

    private static final class RecordingBotClient implements BotClient {

        private final boolean result;
        private final List<LinkUpdateRequest> requests = new ArrayList<>();

        private RecordingBotClient(boolean result) {
            this.result = result;
        }

        @Override
        public boolean sendUpdate(LinkUpdateRequest request) {
            requests.add(request);
            return result;
        }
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
