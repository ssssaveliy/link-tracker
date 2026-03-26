package backend.academy.linktracker.scrapper.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
public class AddLinkRequest {

    @Setter
    @NotBlank(message = "link must not be blank")
    @Pattern(regexp = "^https?://.+", message = "link must start with http:// or https://")
    private String link;

    private List<@NotBlank(message = "tag must not be blank") String> tags;
    private List<@NotBlank(message = "filter must not be blank") String> filters;

    public AddLinkRequest() {
        this.tags = DtoLists.copyOrEmpty(null);
        this.filters = DtoLists.copyOrEmpty(null);
    }

    public AddLinkRequest(String link, List<String> tags, List<String> filters) {
        this.link = link;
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
