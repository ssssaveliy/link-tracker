package backend.academy.linktracker.scrapper.dto;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
public class LinkUpdateRequest {

    @Setter
    private long id;

    @Setter
    private String url;

    @Setter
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

    public void setTgChatIds(List<Long> tgChatIds) {
        this.tgChatIds = tgChatIds == null ? new ArrayList<>() : new ArrayList<>(tgChatIds);
    }
}
