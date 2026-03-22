package backend.academy.linktracker.scrapper.dto;

import lombok.Getter;
import lombok.Setter;
import java.util.List;

@Setter
@Getter
public class TagListResponse {

    private List<String> tags;
    private int size;

    public TagListResponse() {
    }

    public TagListResponse(List<String> tags, int size) {
        this.tags = tags;
        this.size = size;
    }

}
