package backend.academy.linktracker.scrapper.service.notification;

import backend.academy.linktracker.scrapper.properties.NotificationProperties;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@ConditionalOnProperty(prefix = "app.notification", name = "serializer", havingValue = "avro")
public class SchemaRegistryClient {

    private static final Logger log = LoggerFactory.getLogger(SchemaRegistryClient.class);

    private final NotificationProperties notificationProperties;
    private final RestClient restClient;
    private final AtomicBoolean registered = new AtomicBoolean(false);

    public SchemaRegistryClient(NotificationProperties notificationProperties) {
        this.notificationProperties = notificationProperties;
        this.restClient = RestClient.builder()
                .baseUrl(notificationProperties.getKafka().getSchemaRegistryUrl())
                .build();
    }

    public void registerIfNeeded(String subject, String schema) {
        if (registered.get()) {
            return;
        }
        restClient
                .post()
                .uri("/subjects/{subject}/versions", subject)
                .body(Map.of("schema", schema))
                .retrieve()
                .toBodilessEntity();
        registered.set(true);
        log.info("event=avro_schema_registered subject={}", subject);
    }
}
