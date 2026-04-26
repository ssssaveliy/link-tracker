package backend.academy.linktracker.scrapper.configuration;

import backend.academy.linktracker.scrapper.properties.NotificationProperties;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class NotificationKafkaConfiguration {

    @Bean
    public NewTopic notificationTopic(NotificationProperties notificationProperties) {
        return TopicBuilder.name(notificationProperties.getKafka().getNotificationsTopic())
                .partitions(notificationProperties.getKafka().getPartitions())
                .replicas(notificationProperties.getKafka().getReplicationFactor())
                .build();
    }

    @Bean
    public NewTopic notificationDlqTopic(NotificationProperties notificationProperties) {
        return TopicBuilder.name(notificationProperties.getKafka().getDlqTopic())
                .partitions(notificationProperties.getKafka().getPartitions())
                .replicas(notificationProperties.getKafka().getReplicationFactor())
                .build();
    }
}
