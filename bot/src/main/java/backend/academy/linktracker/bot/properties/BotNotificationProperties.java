package backend.academy.linktracker.bot.properties;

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
public class BotNotificationProperties {

    @NotNull
    private NotificationSerializerType serializer = NotificationSerializerType.JSON;

    @Valid
    @NotNull
    private KafkaProperties kafka = new KafkaProperties();

    @Valid
    @NotNull
    private RetryProperties retry = new RetryProperties();

    public BotNotificationProperties() {}

    @Setter
    @Getter
    public static class KafkaProperties {
        @NotBlank
        private String notificationsTopic = "linktracker.link-updates.v1";

        @NotBlank
        private String dlqTopic = "linktracker.link-updates.v1.dlq";

        @NotBlank
        private String consumerGroupId = "linktracker-bot";

        @Min(1)
        private int partitions = 3;

        @Min(1)
        private short replicationFactor = 1;

        private String schemaRegistryUrl = "http://localhost:8085";

        public KafkaProperties() {}
    }

    @Setter
    @Getter
    public static class RetryProperties {
        @Min(0)
        private int attempts = 3;

        @NotNull
        private Duration backoff = Duration.ofSeconds(1);

        public RetryProperties() {}
    }
}
