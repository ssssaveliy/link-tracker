package backend.academy.linktracker.scrapper.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;
import java.util.ArrayList;
import java.util.List;

@Getter
public class AddLinkRequest {

    @Setter
    @NotBlank(message = "link must not be blank")
    @Pattern(regexp = "^https?://.+", message = "link must start with http:// or https://")
    private String link;

    private List<@NotBlank(message = "tag must not be blank") String> tags;
    private List<@NotBlank(message = "filter must not be blank") String> filters;

    public AddLinkRequest() {
        this.tags = new ArrayList<>();
        this.filters = new ArrayList<>();
    }

    public AddLinkRequest(String link, List<String> tags, List<String> filters) {
        this.link = link;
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
