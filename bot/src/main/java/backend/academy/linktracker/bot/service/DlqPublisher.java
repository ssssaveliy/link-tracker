package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.properties.BotNotificationProperties;
import java.nio.charset.StandardCharsets;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class DlqPublisher {

    private static final Logger log = LoggerFactory.getLogger(DlqPublisher.class);

    private final KafkaTemplate<String, byte[]> kafkaTemplate;
    private final BotNotificationProperties properties;

    public DlqPublisher(KafkaTemplate<String, byte[]> kafkaTemplate, BotNotificationProperties properties) {
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
    }

    public void publish(
            String key, byte[] payload, Iterable<Header> originalHeaders, String reason, Exception exception) {
        RecordHeaders headers = new RecordHeaders();
        if (originalHeaders != null) {
            for (Header header : originalHeaders) {
                headers.add(header);
            }
        }
        addHeader(headers, "dlq-reason", reason);
        addHeader(headers, "dlq-error-class", exception.getClass().getName());
        addHeader(headers, "dlq-error-message", exception.getMessage());

        ProducerRecord<String, byte[]> record = new ProducerRecord<>(
                properties.getKafka().getDlqTopic(), null, System.currentTimeMillis(), key, payload, headers);
        kafkaTemplate.send(record);
        log.warn("event=notification_sent_to_dlq key={} reason={} error={}", key, reason, exception.getMessage());
    }

    private static void addHeader(RecordHeaders headers, String name, String value) {
        if (value != null) {
            headers.add(new RecordHeader(name, value.getBytes(StandardCharsets.UTF_8)));
        }
    }
}
