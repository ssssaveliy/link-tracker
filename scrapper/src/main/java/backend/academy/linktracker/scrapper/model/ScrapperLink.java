package backend.academy.linktracker.scrapper.model;

import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
public class ScrapperLink {

    @Setter
    private long id;
    @Setter
    private String url;
    private List<String> tags;
    private List<String> filters;
    @Setter
    private Instant lastUpdated;
    private List<Long> chatIds;

    public ScrapperLink() {
        this.tags = new ArrayList<>();
        this.filters = new ArrayList<>();
        this.chatIds = new ArrayList<>();
    }

    public ScrapperLink(
        long id,
        String url,
        List<String> tags,
        List<String> filters,
        Instant lastUpdated,
        List<Long> chatIds
    ) {
        this.id = id;
        this.url = url;
        this.tags = tags == null ? new ArrayList<>() : new ArrayList<>(tags);
        this.filters = filters == null ? new ArrayList<>() : new ArrayList<>(filters);
        this.lastUpdated = lastUpdated;
        this.chatIds = chatIds == null ? new ArrayList<>() : new ArrayList<>(chatIds);
    }

    public void setTags(List<String> tags) {
        this.tags = tags == null ? new ArrayList<>() : new ArrayList<>(tags);
    }

    public void setFilters(List<String> filters) {
        this.filters = filters == null ? new ArrayList<>() : new ArrayList<>(filters);
    }

    public void setChatIds(List<Long> chatIds) {
        this.chatIds = chatIds == null ? new ArrayList<>() : new ArrayList<>(chatIds);
    }
}
