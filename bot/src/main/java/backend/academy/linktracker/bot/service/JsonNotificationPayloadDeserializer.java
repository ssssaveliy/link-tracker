package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.dto.LinkUpdate;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.notification", name = "serializer", havingValue = "json", matchIfMissing = true)
public class JsonNotificationPayloadDeserializer implements NotificationPayloadDeserializer {

    private final ObjectMapper objectMapper;

    public JsonNotificationPayloadDeserializer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public LinkUpdate deserialize(byte[] payload) {
        try {
            return objectMapper.readValue(payload, LinkUpdate.class);
        } catch (IOException exception) {
            throw new NotificationDeserializationException("Failed to deserialize JSON notification", exception);
        }
    }
}
