package backend.academy.linktracker.scrapper.service.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.apache.avro.Schema;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

class AvroSchemaTest {

    @Test
    void linkUpdateEventSchema_isValidAndCompatibleWithCurrentDto() throws Exception {
        String schemaText = new String(
                new ClassPathResource("schemas/link-update-event-v1.avsc")
                        .getInputStream()
                        .readAllBytes(),
                StandardCharsets.UTF_8);
        Schema schema = new Schema.Parser().parse(schemaText);

        assertThat(schema.getName()).isEqualTo("LinkUpdateEvent");
        assertThat(schema.getField("id").schema().getType()).isEqualTo(Schema.Type.LONG);
        assertThat(schema.getField("url").schema().getType()).isEqualTo(Schema.Type.STRING);
        assertThat(schema.getField("description")).isNotNull();
        assertThat(schema.getField("tgChatIds").schema().getType()).isEqualTo(Schema.Type.ARRAY);
    }
}
