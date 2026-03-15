package backend.academy.linktracker.scrapper.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class ScrapperLink {

    private long id;
    private String url;
    private List<String> tags;
    private List<String> filters;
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

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags == null ? new ArrayList<>() : new ArrayList<>(tags);
    }

    public List<String> getFilters() {
        return filters;
    }

    public void setFilters(List<String> filters) {
        this.filters = filters == null ? new ArrayList<>() : new ArrayList<>(filters);
    }

    public Instant getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(Instant lastUpdated) {
        this.lastUpdated = lastUpdated;
    }

    public List<Long> getChatIds() {
        return chatIds;
    }

    public void setChatIds(List<Long> chatIds) {
        this.chatIds = chatIds == null ? new ArrayList<>() : new ArrayList<>(chatIds);
    }
}
