package backend.academy.linktracker.scrapper.service.notification;

import backend.academy.linktracker.scrapper.dto.LinkUpdateRequest;
import backend.academy.linktracker.scrapper.model.OutboxEvent;
import backend.academy.linktracker.scrapper.model.OutboxStatus;
import backend.academy.linktracker.scrapper.properties.NotificationProperties;
import backend.academy.linktracker.scrapper.properties.NotificationTransport;
import backend.academy.linktracker.scrapper.repository.OutboxRepository;
import backend.academy.linktracker.scrapper.repository.ScrapperLinkRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationDispatchService {

    private static final Logger log = LoggerFactory.getLogger(NotificationDispatchService.class);
    private static final String AGGREGATE_TYPE_LINK = "LINK";
    private static final String PAYLOAD_VERSION = "v1";

    private final NotificationSender notificationSender;
    private final ScrapperLinkRepository scrapperLinkRepository;
    private final OutboxRepository outboxRepository;
    private final NotificationProperties notificationProperties;
    private final ObjectMapper objectMapper;

    public NotificationDispatchService(
            NotificationSender notificationSender,
            ScrapperLinkRepository scrapperLinkRepository,
            OutboxRepository outboxRepository,
            NotificationProperties notificationProperties,
            ObjectMapper objectMapper) {
        this.notificationSender = notificationSender;
        this.scrapperLinkRepository = scrapperLinkRepository;
        this.outboxRepository = outboxRepository;
        this.notificationProperties = notificationProperties;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public boolean dispatchAndStoreWatermark(LinkUpdateRequest update, String eventId, Instant newLastUpdated) {
        if (isOutboxMode()) {
            boolean updated = scrapperLinkRepository.updateLastUpdated(update.getId(), newLastUpdated);
            if (!updated) {
                return false;
            }
            outboxRepository.save(new OutboxEvent(
                    0,
                    eventId,
                    AGGREGATE_TYPE_LINK,
                    update.getId(),
                    notificationProperties.getKafka().getNotificationsTopic(),
                    Long.toString(update.getId()),
                    toJson(update),
                    PAYLOAD_VERSION,
                    OutboxStatus.NEW,
                    0,
                    Instant.now(),
                    null,
                    Instant.now(),
                    null));
            log.info("event=notification_outbox_enqueued eventId={} linkId={}", eventId, update.getId());
            return true;
        }

        boolean sent = notificationSender.send(update, eventId);
        if (!sent) {
            return false;
        }
        return scrapperLinkRepository.updateLastUpdated(update.getId(), newLastUpdated);
    }

    private boolean isOutboxMode() {
        return notificationProperties.getTransport() == NotificationTransport.KAFKA
                && notificationProperties.getOutbox().isEnabled();
    }

    private String toJson(LinkUpdateRequest update) {
        try {
            return objectMapper.writeValueAsString(update);
        } catch (JsonProcessingException exception) {
            throw new NotificationSerializationException("Failed to serialize notification for outbox", exception);
        }
    }
}
