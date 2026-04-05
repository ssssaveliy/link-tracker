package backend.academy.linktracker.scrapper.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class GitHubPullRequestResponse {

    private String title;

    @JsonProperty("created_at")
    private Instant createdAt;

    private String body;

    private GitHubUserResponse user;

    public GitHubPullRequestResponse() {}
}
