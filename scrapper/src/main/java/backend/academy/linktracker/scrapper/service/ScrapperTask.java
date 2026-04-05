package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.model.ScrapperLink;
import backend.academy.linktracker.scrapper.properties.StorageProperties;
import backend.academy.linktracker.scrapper.repository.ScrapperLinkRepository;
import backend.academy.linktracker.scrapper.service.update.TrackedLinkProcessor;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ScrapperTask {

    private static final Logger log = LoggerFactory.getLogger(ScrapperTask.class);

    private final ScrapperLinkRepository scrapperLinkRepository;
    private final TrackedLinkProcessor trackedLinkProcessor;
    private final StorageProperties storageProperties;
    private final ExecutorService scrapperTaskExecutor;

    public ScrapperTask(
            ScrapperLinkRepository scrapperLinkRepository,
            TrackedLinkProcessor trackedLinkProcessor,
            StorageProperties storageProperties,
            ExecutorService scrapperTaskExecutor) {
        this.scrapperLinkRepository = scrapperLinkRepository;
        this.trackedLinkProcessor = trackedLinkProcessor;
        this.storageProperties = storageProperties;
        this.scrapperTaskExecutor = scrapperTaskExecutor;
    }

    @Scheduled(fixedRateString = "${scrapper.interval-ms}")
    public void checkLinks() {
        int pageSize = storageProperties.getPageSize();
        int offset = 0;
        Set<Long> processedLinkIds = new HashSet<>();

        log.info("event=scheduler_tick pageSize={}", pageSize);

        while (true) {
            List<ScrapperLink> links = scrapperLinkRepository.findAllGlobal(pageSize, offset);
            if (links.isEmpty()) {
                break;
            }

            processPage(links, processedLinkIds);
            offset += pageSize;
        }
    }

    private void processPage(List<ScrapperLink> links, Set<Long> processedLinkIds) {
        List<CompletableFuture<Void>> futures = new ArrayList<>();

        for (ScrapperLink link : links) {
            if (link == null || link.getId() <= 0 || !processedLinkIds.add(link.getId())) {
                continue;
            }

            futures.add(CompletableFuture.runAsync(() -> processSafely(link), scrapperTaskExecutor));
        }

        for (CompletableFuture<Void> future : futures) {
            future.join();
        }
    }

    private void processSafely(ScrapperLink link) {
        try {
            trackedLinkProcessor.process(link);
        } catch (Exception exception) {
            log.warn("event=scheduler_link_check_failed linkId={} url={}", link.getId(), link.getUrl(), exception);
        }
    }
}
