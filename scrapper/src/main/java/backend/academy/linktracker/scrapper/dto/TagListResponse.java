package backend.academy.linktracker.scrapper.dto;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class TagListResponse {

    private List<String> tags;
    private int size;

    public TagListResponse() {}

    public TagListResponse(List<String> tags, int size) {
        this.tags = tags;
        this.size = size;
    }
}
