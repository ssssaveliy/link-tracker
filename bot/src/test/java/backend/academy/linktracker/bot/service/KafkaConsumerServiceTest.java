package backend.academy.linktracker.bot.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import backend.academy.linktracker.bot.dto.LinkUpdate;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.junit.jupiter.api.Test;

class KafkaConsumerServiceTest {

    @Test
    void listen_validPayloadDelegatesToHandlerWithEventIdHeader() {
        NotificationPayloadDeserializer deserializer =
                payload -> new LinkUpdate(1L, "https://example.com", "desc", List.of(1L));
        NotificationHandlerService handlerService = mock(NotificationHandlerService.class);
        DlqPublisher dlqPublisher = mock(DlqPublisher.class);
        KafkaConsumerService consumerService = new KafkaConsumerService(deserializer, handlerService, dlqPublisher);
        ConsumerRecord<String, byte[]> record = record("key", "payload".getBytes(StandardCharsets.UTF_8));
        record.headers().add(new RecordHeader("event-id", "event-1".getBytes(StandardCharsets.UTF_8)));

        consumerService.listen(record);

        verify(handlerService).handle(any(LinkUpdate.class), eq("event-1"));
        verifyNoInteractions(dlqPublisher);
    }

    @Test
    void listen_deserializationErrorGoesToDlqWithoutHandlerCall() {
        NotificationPayloadDeserializer deserializer = payload -> {
            throw new NotificationDeserializationException("bad", new RuntimeException("bad"));
        };
        NotificationHandlerService handlerService = mock(NotificationHandlerService.class);
        DlqPublisher dlqPublisher = mock(DlqPublisher.class);
        KafkaConsumerService consumerService = new KafkaConsumerService(deserializer, handlerService, dlqPublisher);
        ConsumerRecord<String, byte[]> record = record("key", "bad".getBytes(StandardCharsets.UTF_8));

        consumerService.listen(record);

        verify(dlqPublisher)
                .publish(
                        eq("key"),
                        eq(record.value()),
                        eq(record.headers()),
                        eq("deserialization"),
                        any(Exception.class));
        verifyNoInteractions(handlerService);
    }

    @Test
    void listen_validationErrorGoesToDlqWithoutRetry() {
        NotificationPayloadDeserializer deserializer =
                payload -> new LinkUpdate(0L, "https://example.com", "desc", List.of(1L));
        NotificationHandlerService handlerService = mock(NotificationHandlerService.class);
        doThrow(new NotificationValidationException("invalid"))
                .when(handlerService)
                .handle(any(LinkUpdate.class), eq(null));
        DlqPublisher dlqPublisher = mock(DlqPublisher.class);
        KafkaConsumerService consumerService = new KafkaConsumerService(deserializer, handlerService, dlqPublisher);
        ConsumerRecord<String, byte[]> record = record("key", "payload".getBytes(StandardCharsets.UTF_8));

        consumerService.listen(record);

        verify(dlqPublisher)
                .publish(eq("key"), eq(record.value()), eq(record.headers()), eq("validation"), any(Exception.class));
    }

    private static ConsumerRecord<String, byte[]> record(String key, byte[] value) {
        return new ConsumerRecord<>("linktracker.link-updates.v1", 0, 0L, key, value);
    }
}
