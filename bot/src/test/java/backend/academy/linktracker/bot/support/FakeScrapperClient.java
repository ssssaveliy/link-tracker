package backend.academy.linktracker.bot.support;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.dto.scrapper.AddLinkRequest;
import backend.academy.linktracker.bot.dto.scrapper.ListLinksResponse;
import backend.academy.linktracker.bot.dto.scrapper.RemoveLinkRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class FakeScrapperClient implements ScrapperClient {

    public record RegisterCall(long chatId) {}

    public record AddCall(long chatId, AddLinkRequest request) {}

    public record RemoveCall(long chatId, RemoveLinkRequest request) {}

    public record GetLinksCall(long chatId) {}

    private final CopyOnWriteArrayList<RegisterCall> registerCalls = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<AddCall> addCalls = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<RemoveCall> removeCalls = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<GetLinksCall> getLinksCalls = new CopyOnWriteArrayList<>();

    private volatile RuntimeException registerChatException;
    private volatile RuntimeException addLinkException;
    private volatile RuntimeException removeLinkException;
    private volatile RuntimeException getLinksException;

    private volatile ListLinksResponse getLinksResponse = new ListLinksResponse(List.of(), 0);

    @Override
    public void registerChat(long chatId) {
        registerCalls.add(new RegisterCall(chatId));
        if (registerChatException != null) {
            throw registerChatException;
        }
    }

    @Override
    public void addLink(long chatId, AddLinkRequest request) {
        addCalls.add(new AddCall(chatId, request));
        if (addLinkException != null) {
            throw addLinkException;
        }
    }

    @Override
    public void removeLink(long chatId, RemoveLinkRequest request) {
        removeCalls.add(new RemoveCall(chatId, request));
        if (removeLinkException != null) {
            throw removeLinkException;
        }
    }

    @Override
    public ListLinksResponse getLinks(long chatId) {
        getLinksCalls.add(new GetLinksCall(chatId));
        if (getLinksException != null) {
            throw getLinksException;
        }
        return getLinksResponse;
    }

    public List<RegisterCall> getRegisterCalls() {
        return new ArrayList<>(registerCalls);
    }

    public List<AddCall> getAddCalls() {
        return new ArrayList<>(addCalls);
    }

    public List<RemoveCall> getRemoveCalls() {
        return new ArrayList<>(removeCalls);
    }

    public List<GetLinksCall> getGetLinksCalls() {
        return new ArrayList<>(getLinksCalls);
    }

    public void givenGetLinksResponse(ListLinksResponse response) {
        this.getLinksResponse = response;
    }

    public void givenRegisterChatException(RuntimeException exception) {
        this.registerChatException = exception;
    }

    public void givenAddLinkException(RuntimeException exception) {
        this.addLinkException = exception;
    }

    public void givenRemoveLinkException(RuntimeException exception) {
        this.removeLinkException = exception;
    }

    public void givenGetLinksException(RuntimeException exception) {
        this.getLinksException = exception;
    }

    public void reset() {
        registerCalls.clear();
        addCalls.clear();
        removeCalls.clear();
        getLinksCalls.clear();
        registerChatException = null;
        addLinkException = null;
        removeLinkException = null;
        getLinksException = null;
        getLinksResponse = new ListLinksResponse(List.of(), 0);
    }
}
