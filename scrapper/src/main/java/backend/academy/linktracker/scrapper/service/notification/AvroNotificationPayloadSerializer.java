package backend.academy.linktracker.scrapper.service.notification;

import backend.academy.linktracker.scrapper.dto.LinkUpdateRequest;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.apache.avro.Schema;
import org.apache.avro.generic.GenericData;
import org.apache.avro.generic.GenericDatumWriter;
import org.apache.avro.generic.GenericRecord;
import org.apache.avro.io.BinaryEncoder;
import org.apache.avro.io.EncoderFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.notification", name = "serializer", havingValue = "avro")
public class AvroNotificationPayloadSerializer implements NotificationPayloadSerializer {

    private static final String SUBJECT = "linktracker.link-updates.v1-value";
    private static final String SCHEMA_PATH = "schemas/link-update-event-v1.avsc";

    private final SchemaRegistryClient schemaRegistryClient;

    public AvroNotificationPayloadSerializer(SchemaRegistryClient schemaRegistryClient) {
        this.schemaRegistryClient = schemaRegistryClient;
    }

    @Override
    public byte[] serialize(LinkUpdateRequest update) {
        String schemaText = readSchemaText();
        Schema schema = new Schema.Parser().parse(schemaText);
        schemaRegistryClient.registerIfNeeded(SUBJECT, schemaText);

        GenericRecord record = new GenericData.Record(schema);
        record.put("id", update.getId());
        record.put("url", update.getUrl());
        record.put("description", update.getDescription());
        record.put("tgChatIds", update.getTgChatIds());

        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            GenericDatumWriter<GenericRecord> writer = new GenericDatumWriter<>(schema);
            BinaryEncoder encoder = EncoderFactory.get().binaryEncoder(output, null);
            writer.write(record, encoder);
            encoder.flush();
            return output.toByteArray();
        } catch (IOException exception) {
            throw new NotificationSerializationException("Failed to serialize notification as Avro", exception);
        }
    }

    @Override
    public String contentType() {
        return "application/avro";
    }

    private static String readSchemaText() {
        try {
            return new String(
                    new ClassPathResource(SCHEMA_PATH).getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new NotificationSerializationException("Avro schema not found: " + SCHEMA_PATH, exception);
        }
    }
}
