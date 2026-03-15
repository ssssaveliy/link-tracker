package backend.academy.linktracker.scrapper.dto;

import java.util.ArrayList;
import java.util.List;

public class LinkResponse {

    private long id;
    private String url;
    private List<String> tags;
    private List<String> filters;

    public LinkResponse() {
        this.tags = new ArrayList<>();
        this.filters = new ArrayList<>();
    }

    public LinkResponse(long id, String url, List<String> tags, List<String> filters) {
        this.id = id;
        this.url = url;
        this.tags = tags == null ? new ArrayList<>() : new ArrayList<>(tags);
        this.filters = filters == null ? new ArrayList<>() : new ArrayList<>(filters);
    }

    public long getId() {
        return id;
    }

    public String getUrl() {
        return url;
    }

    public List<String> getTags() {
        return tags;
    }

    public List<String> getFilters() {
        return filters;
    }

    public void setId(long id) {
        this.id = id;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public void setTags(List<String> tags) {
        this.tags = tags == null ? new ArrayList<>() : new ArrayList<>(tags);
    }

    public void setFilters(List<String> filters) {
        this.filters = filters == null ? new ArrayList<>() : new ArrayList<>(filters);
    }
}
