package backend.academy.linktracker.scrapper.service.notification;

import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.dto.LinkUpdateRequest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(prefix = "app.notification", name = "transport", havingValue = "http")
public class HttpNotificationSender implements NotificationSender {

    private final BotClient botClient;

    public HttpNotificationSender(BotClient botClient) {
        this.botClient = botClient;
    }

    @Override
    public boolean send(LinkUpdateRequest update, String eventId) {
        return botClient.sendUpdate(update);
    }
}
