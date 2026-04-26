package backend.academy.linktracker.scrapper.properties;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Setter
@Getter
@ConfigurationProperties(prefix = "app.notification")
@Validated
public class NotificationProperties {

    @NotNull
    private NotificationTransport transport = NotificationTransport.KAFKA;

    @NotNull
    private NotificationSerializerType serializer = NotificationSerializerType.JSON;

    @Valid
    @NotNull
    private KafkaProperties kafka = new KafkaProperties();

    @Valid
    @NotNull
    private OutboxProperties outbox = new OutboxProperties();

    public NotificationProperties() {}

    @Setter
    @Getter
    public static class KafkaProperties {
        @NotBlank
        private String notificationsTopic = "linktracker.link-updates.v1";

        @NotBlank
        private String dlqTopic = "linktracker.link-updates.v1.dlq";

        @Min(1)
        private int partitions = 3;

        @Min(1)
        private short replicationFactor = 1;

        private String schemaRegistryUrl = "http://localhost:8085";

        public KafkaProperties() {}
    }

    @Setter
    @Getter
    public static class OutboxProperties {
        private boolean enabled = false;

        @Min(1)
        private int batchSize = 50;

        @NotNull
        private Duration pollingInterval = Duration.ofSeconds(5);

        @Min(1)
        private int maxAttempts = 10;

        @NotNull
        private Duration retryDelay = Duration.ofSeconds(30);

        public OutboxProperties() {}
    }
}
