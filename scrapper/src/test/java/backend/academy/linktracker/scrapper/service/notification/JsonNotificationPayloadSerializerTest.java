package backend.academy.linktracker.scrapper.service.notification;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.dto.LinkUpdateRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.Test;

class JsonNotificationPayloadSerializerTest {

    @Test
    void serialize_keepsHttpDtoShape() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        JsonNotificationPayloadSerializer serializer = new JsonNotificationPayloadSerializer(objectMapper);

        byte[] payload =
                serializer.serialize(new LinkUpdateRequest(42L, "https://example.com", "desc", List.of(1L, 2L)));
        JsonNode json = objectMapper.readTree(payload);

        assertThat(json.get("id").asLong()).isEqualTo(42L);
        assertThat(json.get("url").asText()).isEqualTo("https://example.com");
        assertThat(json.get("description").asText()).isEqualTo("desc");
        assertThat(json.get("tgChatIds")).hasSize(2);
    }
}
