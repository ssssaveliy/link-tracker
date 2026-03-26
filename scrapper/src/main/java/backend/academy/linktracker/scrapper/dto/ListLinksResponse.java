package backend.academy.linktracker.scrapper.dto;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
public class ListLinksResponse {

    private List<LinkResponse> links;

    @Setter
    private int size;

    public ListLinksResponse() {
        this.links = new ArrayList<>();
        this.size = 0;
    }

    public ListLinksResponse(List<LinkResponse> links, int size) {
        this.links = links == null ? new ArrayList<>() : new ArrayList<>(links);
        this.size = size;
    }

    public void setLinks(List<LinkResponse> links) {
        this.links = links == null ? new ArrayList<>() : new ArrayList<>(links);
    }
}
