package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.dto.LinkUpdate;

public interface NotificationPayloadDeserializer {
    LinkUpdate deserialize(byte[] payload);
}
