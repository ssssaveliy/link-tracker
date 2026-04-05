package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.model.ScrapperLink;
import backend.academy.linktracker.scrapper.properties.StorageProperties;
import backend.academy.linktracker.scrapper.repository.ScrapperLinkRepository;
import backend.academy.linktracker.scrapper.service.update.TrackedLinkProcessor;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class ScrapperTaskTest {

    private final ExecutorService executorService = Executors.newFixedThreadPool(2);

    @AfterEach
    void tearDown() {
        executorService.shutdownNow();
    }

    @Test
    void scheduler_processesAllPagesUsingConfiguredBatchSize() {
        TrackedLinkProcessor processor = Mockito.mock(TrackedLinkProcessor.class);
        PagingRepository repository = new PagingRepository(List.of(
                link(1, "https://github.com/test/repo1"),
                link(2, "https://github.com/test/repo2"),
                link(3, "https://github.com/test/repo3"),
                link(4, "https://github.com/test/repo4"),
                link(5, "https://github.com/test/repo5")));

        StorageProperties properties = new StorageProperties();
        properties.setPageSize(2);

        ScrapperTask task = new ScrapperTask(repository, processor, properties, executorService);
        task.checkLinks();

        Mockito.verify(processor, Mockito.times(5)).process(Mockito.any(ScrapperLink.class));
    }

    @Test
    void scheduler_continuesProcessingOtherLinksWhenSingleLinkFails() {
        TrackedLinkProcessor processor = Mockito.mock(TrackedLinkProcessor.class);
        ScrapperLink broken = link(1, "https://github.com/test/broken");
        ScrapperLink healthy = link(2, "https://github.com/test/healthy");

        Mockito.doThrow(new IllegalStateException("boom")).when(processor).process(Mockito.eq(broken));

        PagingRepository repository = new PagingRepository(List.of(broken, healthy));

        StorageProperties properties = new StorageProperties();
        properties.setPageSize(2);

        ScrapperTask task = new ScrapperTask(repository, processor, properties, executorService);
        Assertions.assertDoesNotThrow(task::checkLinks);

        Mockito.verify(processor).process(Mockito.eq(broken));
        Mockito.verify(processor).process(Mockito.eq(healthy));
    }

    private static ScrapperLink link(long id, String url) {
        ScrapperLink link = new ScrapperLink();
        link.setId(id);
        link.setUrl(url);
        link.setLastUpdated(Instant.parse("2025-01-01T00:00:00Z"));
        link.setChatIds(List.of(1L));
        return link;
    }

    private record PagingRepository(List<ScrapperLink> links) implements ScrapperLinkRepository {

        private PagingRepository(List<ScrapperLink> links) {
            this.links = new ArrayList<>(links);
        }

        @Override
        public void add(long chatId, ScrapperLink link) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean remove(long chatId, String url) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean exists(long chatId, String url) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<ScrapperLink> findAll(long chatId, int limit, int offset) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<ScrapperLink> findAllGlobal(int limit, int offset) {
            int from = Math.min(offset, links.size());
            int to = Math.min(offset + limit, links.size());
            return new ArrayList<>(links.subList(from, to));
        }

        @Override
        public Optional<ScrapperLink> findByUrl(long chatId, String url) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void deleteAllForChat(long chatId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean updateLastUpdated(long linkId, Instant lastUpdated) {
            throw new UnsupportedOperationException();
        }
    }
}
