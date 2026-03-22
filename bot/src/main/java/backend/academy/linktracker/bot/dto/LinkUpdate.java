package backend.academy.linktracker.bot.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import java.util.List;

@Setter
@Getter
public class LinkUpdate {

    @Positive(message = "id must be positive")
    private long id;

    @NotBlank(message = "url must not be blank")
    @Pattern(regexp = "^https?://.+", message = "url must start with http:// or https://")
    private String url;

    private String description;

    @NotEmpty(message = "tgChatIds must not be empty")
    private List<@Positive(message = "tgChatId must be positive") Long> tgChatIds;

    public LinkUpdate() {}

    public LinkUpdate(long id, String url, String description, List<Long> tgChatIds) {
        this.id = id;
        this.url = url;
        this.description = description;
        this.tgChatIds = tgChatIds;
    }

}
