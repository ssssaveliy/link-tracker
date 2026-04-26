package backend.academy.linktracker.scrapper.service.notification;

import backend.academy.linktracker.scrapper.dto.LinkUpdateRequest;

public interface NotificationSender {
    boolean send(LinkUpdateRequest update, String eventId);
}
