package backend.academy.linktracker.scrapper.dto;

import lombok.Getter;
import lombok.Setter;
import java.util.ArrayList;
import java.util.List;

@Getter
public class LinkResponse {

    @Setter
    private long id;
    @Setter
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

    public void setTags(List<String> tags) {
        this.tags = tags == null ? new ArrayList<>() : new ArrayList<>(tags);
    }

    public void setFilters(List<String> filters) {
        this.filters = filters == null ? new ArrayList<>() : new ArrayList<>(filters);
    }
}
