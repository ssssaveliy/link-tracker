package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.dto.LinkUpdateRequest;
import backend.academy.linktracker.scrapper.model.ScrapperLink;
import backend.academy.linktracker.scrapper.properties.StorageProperties;
import backend.academy.linktracker.scrapper.repository.ScrapperLinkRepository;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ScrapperTask {

    private static final Logger log = LoggerFactory.getLogger(ScrapperTask.class);

    private static final String DEFAULT_DESCRIPTION = "Resource updated";

    private final ScrapperLinkRepository scrapperLinkRepository;
    private final LinkUpdateChecker linkUpdateChecker;
    private final BotClient botClient;
    private final StorageProperties storageProperties;

    public ScrapperTask(
        ScrapperLinkRepository scrapperLinkRepository,
        LinkUpdateChecker linkUpdateChecker,
        BotClient botClient,
        StorageProperties storageProperties
    ) {
        this.scrapperLinkRepository = scrapperLinkRepository;
        this.linkUpdateChecker = linkUpdateChecker;
        this.botClient = botClient;
        this.storageProperties = storageProperties;
    }

    @Scheduled(fixedRateString = "${scrapper.interval-ms}")
    public void checkLinks() {
        int pageSize = storageProperties.getPageSize();
        int offset = 0;
        Set<Long> processedLinkIds = new HashSet<>();

        while (true) {
            List<ScrapperLink> links = scrapperLinkRepository.findAllGlobal(pageSize, offset);
            if (links.isEmpty()) {
                return;
            }

            log.info("event=scheduler_tick pageSize={} offset={} totalLinksOnPage={}", pageSize, offset, links.size());

            for (ScrapperLink link : links) {
                if (link == null || link.getId() <= 0 || link.getUrl() == null || link.getUrl().isBlank()) {
                    continue;
                }

                if (!processedLinkIds.add(link.getId())) {
                    continue;
                }

                try {
                    checkSingleLink(link);
                } catch (Exception exception) {
                    log.warn(
                        "event=scheduler_link_check_failed linkId={} url={} message={}",
                        link.getId(),
                        link.getUrl(),
                        exception.getMessage(),
                        exception
                    );
                }
            }

            if (links.size() < pageSize) {
                return;
            }

            offset += pageSize;
        }
    }

    private void checkSingleLink(ScrapperLink link) {
        Optional<Instant> remoteUpdatedOpt = linkUpdateChecker.fetchLastUpdated(link.getUrl());
        if (remoteUpdatedOpt.isEmpty()) {
            return;
        }

        Instant remoteUpdated = remoteUpdatedOpt.get();
        Instant storedUpdated = link.getLastUpdated();

        if (storedUpdated == null) {
            boolean updated = scrapperLinkRepository.updateLastUpdated(link.getId(), remoteUpdated);
            log.info(
                "event=scheduler_baseline_set linkId={} url={} baseline={} updated={}",
                link.getId(),
                link.getUrl(),
                remoteUpdated,
                updated
            );
            return;
        }

        if (!remoteUpdated.isAfter(storedUpdated)) {
            return;
        }

        List<Long> chatIds = link.getChatIds();
        if (chatIds == null || chatIds.isEmpty()) {
            return;
        }

        LinkUpdateRequest request = new LinkUpdateRequest(
            link.getId(),
            link.getUrl(),
            DEFAULT_DESCRIPTION,
            chatIds
        );

        boolean sent = botClient.sendUpdate(request);
        if (!sent) {
            log.warn(
                "event=bot_update_not_sent linkId={} url={} tgChatIdsCount={}",
                link.getId(),
                link.getUrl(),
                chatIds.size()
            );
            return;
        }

        boolean updated = scrapperLinkRepository.updateLastUpdated(link.getId(), remoteUpdated);
        if (!updated) {
            log.warn(
                "event=last_updated_update_failed linkId={} url={} remoteUpdated={}",
                link.getId(),
                link.getUrl(),
                remoteUpdated
            );
            return;
        }

        log.info(
            "event=link_updated_notified linkId={} url={} tgChatIdsCount={} remoteUpdated={}",
            link.getId(),
            link.getUrl(),
            chatIds.size(),
            remoteUpdated
        );
    }
}
