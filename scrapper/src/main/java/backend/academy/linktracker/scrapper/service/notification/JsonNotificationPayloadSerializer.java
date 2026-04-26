package backend.academy.linktracker.scrapper.service.notification;

import backend.academy.linktracker.scrapper.dto.LinkUpdateRequest;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.notification", name = "serializer", havingValue = "json", matchIfMissing = true)
public class JsonNotificationPayloadSerializer implements NotificationPayloadSerializer {

    private final ObjectMapper objectMapper;

    public JsonNotificationPayloadSerializer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public byte[] serialize(LinkUpdateRequest update) {
        try {
            return objectMapper.writeValueAsBytes(update);
        } catch (JsonProcessingException exception) {
            throw new NotificationSerializationException("Failed to serialize notification as JSON", exception);
        }
    }

    @Override
    public String contentType() {
        return "application/json";
    }
}
