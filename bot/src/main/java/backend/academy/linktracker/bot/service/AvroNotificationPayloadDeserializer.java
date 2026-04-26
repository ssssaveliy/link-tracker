package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.dto.LinkUpdate;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.apache.avro.Schema;
import org.apache.avro.generic.GenericDatumReader;
import org.apache.avro.generic.GenericRecord;
import org.apache.avro.io.BinaryDecoder;
import org.apache.avro.io.DecoderFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.notification", name = "serializer", havingValue = "avro")
public class AvroNotificationPayloadDeserializer implements NotificationPayloadDeserializer {

    private static final String SUBJECT = "linktracker.link-updates.v1-value";
    private static final String SCHEMA_PATH = "schemas/link-update-event-v1.avsc";

    private final BotSchemaRegistryClient schemaRegistryClient;

    public AvroNotificationPayloadDeserializer(BotSchemaRegistryClient schemaRegistryClient) {
        this.schemaRegistryClient = schemaRegistryClient;
    }

    @Override
    public LinkUpdate deserialize(byte[] payload) {
        String schemaText = readSchemaText();
        Schema schema = new Schema.Parser().parse(schemaText);
        schemaRegistryClient.registerIfNeeded(SUBJECT, schemaText);

        try {
            GenericDatumReader<GenericRecord> reader = new GenericDatumReader<>(schema);
            BinaryDecoder decoder = DecoderFactory.get().binaryDecoder(new ByteArrayInputStream(payload), null);
            GenericRecord record = reader.read(null, decoder);
            return new LinkUpdate(
                    (Long) record.get("id"),
                    record.get("url").toString(),
                    record.get("description") == null
                            ? null
                            : record.get("description").toString(),
                    toLongList(record.get("tgChatIds")));
        } catch (IOException | RuntimeException exception) {
            throw new NotificationDeserializationException("Failed to deserialize Avro notification", exception);
        }
    }

    private static List<Long> toLongList(Object value) {
        if (!(value instanceof Iterable<?> iterable)) {
            return List.of();
        }
        List<Long> result = new ArrayList<>();
        for (Object element : iterable) {
            result.add((Long) element);
        }
        return result;
    }

    private static String readSchemaText() {
        try {
            return new String(
                    new ClassPathResource(SCHEMA_PATH).getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new NotificationDeserializationException("Avro schema not found: " + SCHEMA_PATH, exception);
        }
    }
}
