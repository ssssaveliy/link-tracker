package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.LinkUpdateRequest;

public interface BotClient {

    boolean sendUpdate(LinkUpdateRequest update);
}
