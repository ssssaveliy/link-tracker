package backend.academy.linktracker.scrapper.service.notification;

import backend.academy.linktracker.scrapper.dto.LinkUpdateRequest;

public interface NotificationPayloadSerializer {
    byte[] serialize(LinkUpdateRequest update);

    String contentType();
}
