package backend.academy.linktracker.scrapper.service.notification;

import backend.academy.linktracker.scrapper.dto.LinkUpdateRequest;
import backend.academy.linktracker.scrapper.properties.NotificationProperties;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(prefix = "app.notification", name = "transport", havingValue = "kafka", matchIfMissing = true)
public class KafkaNotificationSender implements NotificationSender {

    public static final String EVENT_ID_HEADER = "event-id";
    public static final String EVENT_VERSION_HEADER = "event-version";
    public static final String CONTENT_TYPE_HEADER = "content-type";

    private static final Logger log = LoggerFactory.getLogger(KafkaNotificationSender.class);
    private static final String EVENT_VERSION = "v1";

    private final KafkaTemplate<String, byte[]> kafkaTemplate;
    private final NotificationPayloadSerializer payloadSerializer;
    private final NotificationProperties notificationProperties;

    public KafkaNotificationSender(
            KafkaTemplate<String, byte[]> kafkaTemplate,
            NotificationPayloadSerializer payloadSerializer,
            NotificationProperties notificationProperties) {
        this.kafkaTemplate = kafkaTemplate;
        this.payloadSerializer = payloadSerializer;
        this.notificationProperties = notificationProperties;
    }

    @Override
    public boolean send(LinkUpdateRequest update, String eventId) {
        try {
            String topic = notificationProperties.getKafka().getNotificationsTopic();
            String key = Long.toString(update.getId());
            byte[] payload = payloadSerializer.serialize(update);
            return send(topic, key, payload, eventId, payloadSerializer.contentType());
        } catch (RuntimeException exception) {
            log.warn(
                    "event=notification_payload_serialization_failed linkId={} eventId={}",
                    update.getId(),
                    eventId,
                    exception);
            return false;
        }
    }

    public boolean send(String topic, String key, byte[] payload, String eventId, String contentType) {
        ProducerRecord<String, byte[]> record = new ProducerRecord<>(topic, key, payload);
        addHeader(record, EVENT_ID_HEADER, eventId);
        addHeader(record, EVENT_VERSION_HEADER, EVENT_VERSION);
        addHeader(record, CONTENT_TYPE_HEADER, contentType);

        try {
            kafkaTemplate.send(record).get(10, TimeUnit.SECONDS);
            log.info("event=notification_published topic={} key={} eventId={}", topic, key, eventId);
            return true;
        } catch (Exception exception) {
            log.warn("event=notification_publish_failed topic={} key={} eventId={}", topic, key, eventId, exception);
            return false;
        }
    }

    private static void addHeader(ProducerRecord<String, byte[]> record, String name, String value) {
        if (value != null) {
            record.headers().add(new RecordHeader(name, value.getBytes(StandardCharsets.UTF_8)));
        }
    }
}
