package backend.academy.linktracker.scrapper.dto;

import java.util.ArrayList;
import java.util.List;

public class LinkUpdateRequest {

    private long id;
    private String url;
    private String description;
    private List<Long> tgChatIds;

    public LinkUpdateRequest() {
        this.tgChatIds = new ArrayList<>();
    }

    public LinkUpdateRequest(long id, String url, String description, List<Long> tgChatIds) {
        this.id = id;
        this.url = url;
        this.description = description;
        this.tgChatIds = tgChatIds == null ? new ArrayList<>() : new ArrayList<>(tgChatIds);
    }

    public long getId() {
        return id;
    }

    public String getUrl() {
        return url;
    }

    public String getDescription() {
        return description;
    }

    public List<Long> getTgChatIds() {
        return tgChatIds;
    }

    public void setId(long id) {
        this.id = id;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setTgChatIds(List<Long> tgChatIds) {
        this.tgChatIds = tgChatIds == null ? new ArrayList<>() : new ArrayList<>(tgChatIds);
    }
}
