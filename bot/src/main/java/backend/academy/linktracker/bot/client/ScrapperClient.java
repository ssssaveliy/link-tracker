package backend.academy.linktracker.bot.client;

import backend.academy.linktracker.bot.dto.scrapper.AddLinkRequest;
import backend.academy.linktracker.bot.dto.scrapper.ListLinksResponse;
import backend.academy.linktracker.bot.dto.scrapper.RemoveLinkRequest;

public interface ScrapperClient {

    void registerChat(long chatId);

    void addLink(long chatId, AddLinkRequest request);

    void removeLink(long chatId, RemoveLinkRequest request);

    ListLinksResponse getLinks(long chatId);
}
