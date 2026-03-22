package backend.academy.linktracker.scrapper.service;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.dto.LinkUpdateRequest;
import backend.academy.linktracker.scrapper.model.ScrapperLink;
import backend.academy.linktracker.scrapper.properties.StorageProperties;
import backend.academy.linktracker.scrapper.repository.InMemoryScrapperLinkRepository;
import backend.academy.linktracker.scrapper.repository.ScrapperLinkRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ScrapperTaskTest {

    @Test
    void scheduler_sendsUpdatesOnlyToSubscribedChats_andUpdatesLastUpdatedAfterSuccess() {
        ScrapperLinkRepository repository = new InMemoryScrapperLinkRepository();

        String url1 = "https://github.com/user/repo";
        String url2 = "https://stackoverflow.com/questions/1";

        Instant baseline = Instant.parse("2020-01-01T00:00:00Z");

        addSubscription(repository, 1, url1, baseline);
        addSubscription(repository, 2, url1, baseline);
        addSubscription(repository, 2, url2, baseline);

        Map<String, Instant> remote = Map.of(
            url1, Instant.parse("2020-01-02T00:00:00Z"),
            url2, Instant.parse("2020-01-03T00:00:00Z")
        );

        LinkUpdateChecker checker = new LinkUpdateChecker(null, null, null) {
            @Override
            public Optional<Instant> fetchLastUpdated(String url) {
                return Optional.ofNullable(remote.get(url));
            }
        };

        FakeBotClient botClient = new FakeBotClient(true);

        ScrapperTask task = new ScrapperTask(repository, checker, botClient, storageProperties());

        task.checkLinks();

        assertThat(botClient.sent).hasSize(2);

        Map<String, LinkUpdateRequest> byUrl = new HashMap<>();
        for (LinkUpdateRequest req : botClient.sent) {
            byUrl.put(req.getUrl(), req);
        }

        assertThat(byUrl).containsKeys(url1, url2);

        assertThat(byUrl.get(url1).getTgChatIds())
            .containsExactlyInAnyOrder(1L, 2L);

        assertThat(byUrl.get(url2).getTgChatIds())
            .containsExactly(2L);

        Map<String, Instant> after = lastUpdatedByUrl(repository);
        assertThat(after.get(url1)).isEqualTo(remote.get(url1));
        assertThat(after.get(url2)).isEqualTo(remote.get(url2));
    }

    @Test
    void scheduler_doesNotUpdateLastUpdated_whenBotNotificationFails() {
        ScrapperLinkRepository repository = new InMemoryScrapperLinkRepository();

        String url = "https://github.com/user/repo";
        Instant baseline = Instant.parse("2020-01-01T00:00:00Z");

        addSubscription(repository, 1, url, baseline);
        Instant remoteUpdated = Instant.parse("2020-01-02T00:00:00Z");

        LinkUpdateChecker checker = new LinkUpdateChecker(null, null, null) {
            @Override
            public Optional<Instant> fetchLastUpdated(String u) {
                return Optional.of(remoteUpdated);
            }
        };

        FakeBotClient botClient = new FakeBotClient(false);

        ScrapperTask task = new ScrapperTask(repository, checker, botClient, storageProperties());

        task.checkLinks();

        assertThat(botClient.sent).hasSize(1);

        Map<String, Instant> after = lastUpdatedByUrl(repository);
        assertThat(after.get(url)).isEqualTo(baseline);
    }


    private StorageProperties storageProperties() {
        StorageProperties storageProperties = new StorageProperties();
        storageProperties.setPageSize(100);
        return storageProperties;
    }

    private void addSubscription(ScrapperLinkRepository repository, long chatId, String url, Instant lastUpdated) {
        ScrapperLink link = new ScrapperLink();
        link.setUrl(url);
        link.setTags(List.of());
        link.setFilters(List.of());
        link.setLastUpdated(lastUpdated);
        link.setChatIds(List.of(chatId));

        repository.add(chatId, link);
    }

    private Map<String, Instant> lastUpdatedByUrl(ScrapperLinkRepository repository) {
        Map<String, Instant> result = new HashMap<>();
        for (ScrapperLink link : repository.findAllGlobal()) {
            result.put(link.getUrl(), link.getLastUpdated());
        }
        return result;
    }

    private static class FakeBotClient implements BotClient {

        private final boolean succeed;
        private final List<LinkUpdateRequest> sent = new ArrayList<>();

        private FakeBotClient(boolean succeed) {
            this.succeed = succeed;
        }

        @Override
        public boolean sendUpdate(LinkUpdateRequest request) {
            sent.add(request);
            return succeed;
        }
    }
}
