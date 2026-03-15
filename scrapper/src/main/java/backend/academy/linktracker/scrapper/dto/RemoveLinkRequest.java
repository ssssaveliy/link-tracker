package backend.academy.linktracker.scrapper.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class RemoveLinkRequest {

    @NotBlank(message = "link must not be blank")
    @Pattern(regexp = "^https?://.+", message = "link must start with http:// or https://")
    private String link;

    public RemoveLinkRequest() {
    }

    public RemoveLinkRequest(String link) {
        this.link = link;
    }

    public String getLink() {
        return link;
    }

    public void setLink(String link) {
        this.link = link;
    }
}
