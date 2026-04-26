package backend.academy.linktracker.scrapper.service.notification;

import backend.academy.linktracker.scrapper.dto.LinkUpdateRequest;
import backend.academy.linktracker.scrapper.model.OutboxEvent;
import backend.academy.linktracker.scrapper.properties.NotificationProperties;
import backend.academy.linktracker.scrapper.properties.NotificationTransport;
import backend.academy.linktracker.scrapper.repository.OutboxRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(prefix = "app.notification.outbox", name = "enabled", havingValue = "true")
public class OutboxProcessor {

    private static final Logger log = LoggerFactory.getLogger(OutboxProcessor.class);

    private final OutboxRepository outboxRepository;
    private final KafkaNotificationSender kafkaNotificationSender;
    private final NotificationPayloadSerializer payloadSerializer;
    private final NotificationProperties notificationProperties;
    private final ObjectMapper objectMapper;

    public OutboxProcessor(
            OutboxRepository outboxRepository,
            KafkaNotificationSender kafkaNotificationSender,
            NotificationPayloadSerializer payloadSerializer,
            NotificationProperties notificationProperties,
            ObjectMapper objectMapper) {
        this.outboxRepository = outboxRepository;
        this.kafkaNotificationSender = kafkaNotificationSender;
        this.payloadSerializer = payloadSerializer;
        this.notificationProperties = notificationProperties;
        this.objectMapper = objectMapper;
    }

    @Scheduled(fixedDelayString = "${app.notification.outbox.polling-interval-ms:5000}")
    public void processReadyEvents() {
        if (notificationProperties.getTransport() != NotificationTransport.KAFKA) {
            return;
        }

        List<OutboxEvent> events = outboxRepository.findReady(
                Instant.now(), notificationProperties.getOutbox().getBatchSize());
        for (OutboxEvent event : events) {
            process(event);
        }
    }

    private void process(OutboxEvent event) {
        try {
            LinkUpdateRequest update = objectMapper.readValue(event.payload(), LinkUpdateRequest.class);
            byte[] payload = payloadSerializer.serialize(update);
            boolean sent = kafkaNotificationSender.send(
                    event.topic(), event.partitionKey(), payload, event.eventId(), payloadSerializer.contentType());
            if (sent) {
                outboxRepository.markSent(event.id(), Instant.now());
                return;
            }
            markFailed(event, "Kafka publish returned false");
        } catch (JsonProcessingException exception) {
            markFailed(event, "Outbox payload cannot be deserialized: " + exception.getMessage());
        } catch (Exception exception) {
            markFailed(event, exception.getMessage());
        }
    }

    private void markFailed(OutboxEvent event, String error) {
        int attemptCount = event.attemptCount() + 1;
        Instant nextAttemptAt =
                Instant.now().plus(notificationProperties.getOutbox().getRetryDelay());
        outboxRepository.markFailed(event.id(), attemptCount, nextAttemptAt, error);
        log.warn(
                "event=notification_outbox_send_failed outboxId={} eventId={} attempts={} error={}",
                event.id(),
                event.eventId(),
                attemptCount,
                error);
    }
}
