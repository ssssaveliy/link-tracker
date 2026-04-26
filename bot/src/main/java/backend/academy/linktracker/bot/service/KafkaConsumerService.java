package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.dto.LinkUpdate;
import java.nio.charset.StandardCharsets;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class KafkaConsumerService {

    private static final String EVENT_ID_HEADER = "event-id";

    private final NotificationPayloadDeserializer payloadDeserializer;
    private final NotificationHandlerService notificationHandlerService;
    private final DlqPublisher dlqPublisher;

    public KafkaConsumerService(
            NotificationPayloadDeserializer payloadDeserializer,
            NotificationHandlerService notificationHandlerService,
            DlqPublisher dlqPublisher) {
        this.payloadDeserializer = payloadDeserializer;
        this.notificationHandlerService = notificationHandlerService;
        this.dlqPublisher = dlqPublisher;
    }

    @KafkaListener(
            topics = "${app.notification.kafka.notifications-topic:linktracker.link-updates.v1}",
            groupId = "${app.notification.kafka.consumer-group-id:linktracker-bot}",
            containerFactory = "notificationKafkaListenerContainerFactory")
    public void listen(ConsumerRecord<String, byte[]> record) {
        LinkUpdate update;
        try {
            update = payloadDeserializer.deserialize(record.value());
        } catch (NotificationDeserializationException exception) {
            dlqPublisher.publish(record.key(), record.value(), record.headers(), "deserialization", exception);
            return;
        }

        try {
            notificationHandlerService.handle(update, header(record, EVENT_ID_HEADER));
        } catch (NotificationValidationException exception) {
            dlqPublisher.publish(record.key(), record.value(), record.headers(), "validation", exception);
        }
    }

    private static String header(ConsumerRecord<String, byte[]> record, String headerName) {
        Header header = record.headers().lastHeader(headerName);
        return header == null ? null : new String(header.value(), StandardCharsets.UTF_8);
    }
}
