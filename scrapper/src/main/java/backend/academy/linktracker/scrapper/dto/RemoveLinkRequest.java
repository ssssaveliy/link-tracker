package backend.academy.linktracker.scrapper.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class RemoveLinkRequest {

    @NotBlank(message = "link must not be blank")
    @Pattern(regexp = "^https?://.+", message = "link must start with http:// or https://")
    private String link;

    public RemoveLinkRequest() {
    }

    public RemoveLinkRequest(String link) {
        this.link = link;
    }

}
