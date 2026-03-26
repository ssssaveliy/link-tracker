package backend.academy.linktracker.scrapper.dto;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
public class LinkResponse {

    @Setter
    private long id;

    @Setter
    private String url;

    private List<String> tags;
    private List<String> filters;

    public LinkResponse() {
        this.tags = DtoLists.copyOrEmpty(null);
        this.filters = DtoLists.copyOrEmpty(null);
    }

    public LinkResponse(long id, String url, List<String> tags, List<String> filters) {
        this.id = id;
        this.url = url;
        this.tags = DtoLists.copyOrEmpty(tags);
        this.filters = DtoLists.copyOrEmpty(filters);
    }

    public void setTags(List<String> tags) {
        this.tags = DtoLists.copyOrEmpty(tags);
    }

    public void setFilters(List<String> filters) {
        this.filters = DtoLists.copyOrEmpty(filters);
    }
}
