package backend.academy.linktracker.scrapper.service.update;

import backend.academy.linktracker.scrapper.dto.LinkUpdateRequest;
import backend.academy.linktracker.scrapper.model.ScrapperLink;
import backend.academy.linktracker.scrapper.model.TrackedResourceUpdate;
import backend.academy.linktracker.scrapper.repository.ScrapperLinkRepository;
import backend.academy.linktracker.scrapper.service.LinkParser;
import backend.academy.linktracker.scrapper.service.LinkUpdateChecker;
import backend.academy.linktracker.scrapper.service.ParsedLink;
import backend.academy.linktracker.scrapper.service.notification.LinkNotificationFormatter;
import backend.academy.linktracker.scrapper.service.notification.NotificationDispatchService;
import backend.academy.linktracker.scrapper.service.notification.NotificationEventIds;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class TrackedLinkProcessor {

    private static final Logger log = LoggerFactory.getLogger(TrackedLinkProcessor.class);

    private final LinkParser linkParser;
    private final LinkUpdateChecker linkUpdateChecker;
    private final LinkNotificationFormatter linkNotificationFormatter;
    private final NotificationDispatchService notificationDispatchService;
    private final ScrapperLinkRepository scrapperLinkRepository;

    public TrackedLinkProcessor(
            LinkParser linkParser,
            LinkUpdateChecker linkUpdateChecker,
            LinkNotificationFormatter linkNotificationFormatter,
            NotificationDispatchService notificationDispatchService,
            ScrapperLinkRepository scrapperLinkRepository) {
        this.linkParser = linkParser;
        this.linkUpdateChecker = linkUpdateChecker;
        this.linkNotificationFormatter = linkNotificationFormatter;
        this.notificationDispatchService = notificationDispatchService;
        this.scrapperLinkRepository = scrapperLinkRepository;
    }

    public void process(ScrapperLink link) {
        if (link == null || link.getUrl() == null || link.getUrl().isBlank()) {
            return;
        }

        ParsedLink parsedLink = linkParser.parseSupported(link.getUrl());

        Instant boundary = resolveBoundary(link, parsedLink);
        List<TrackedResourceUpdate> updates = linkUpdateChecker.fetchUpdates(parsedLink, boundary);
        if (updates.isEmpty()) {
            return;
        }

        String description = linkNotificationFormatter.format(updates);
        LinkUpdateRequest request = new LinkUpdateRequest(link.getId(), link.getUrl(), description, link.getChatIds());

        Instant newLastUpdated = updates.stream()
                .map(TrackedResourceUpdate::createdAt)
                .max(Comparator.naturalOrder())
                .orElse(boundary);
        String eventId = NotificationEventIds.forUpdate(request, newLastUpdated);

        boolean dispatched = notificationDispatchService.dispatchAndStoreWatermark(request, eventId, newLastUpdated);
        if (!dispatched) {
            log.warn(
                    "event=link_update_dispatch_failed linkId={} url={} eventId={}",
                    link.getId(),
                    link.getUrl(),
                    eventId);
            return;
        }

        log.info(
                "event=link_processed_successfully linkId={} url={} updates={} lastUpdated={}",
                link.getId(),
                link.getUrl(),
                updates.size(),
                newLastUpdated);
    }

    private Instant resolveBoundary(ScrapperLink link, ParsedLink parsedLink) {
        if (link.getLastUpdated() != null) {
            return link.getLastUpdated();
        }

        Instant initialBoundary = linkUpdateChecker.fetchLastUpdated(parsedLink).orElse(Instant.now());
        boolean stored = scrapperLinkRepository.updateLastUpdated(link.getId(), initialBoundary);
        if (!stored) {
            log.warn(
                    "event=link_initial_last_updated_not_saved linkId={} url={} lastUpdated={}",
                    link.getId(),
                    link.getUrl(),
                    initialBoundary);
        }

        return initialBoundary;
    }
}
