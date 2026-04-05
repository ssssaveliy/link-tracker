package backend.academy.linktracker.scrapper.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class GitHubIssueResponse {

    private String title;

    @JsonProperty("created_at")
    private Instant createdAt;

    private String body;

    private GitHubUserResponse user;

    @JsonProperty("pull_request")
    private Map<String, Object> pullRequest;

    public GitHubIssueResponse() {}

    public boolean isPullRequest() {
        return pullRequest != null && !pullRequest.isEmpty();
    }
}
