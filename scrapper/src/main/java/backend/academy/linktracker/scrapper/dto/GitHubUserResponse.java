package backend.academy.linktracker.scrapper.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class GitHubUserResponse {

    @JsonProperty("login")
    private String login;

    public GitHubUserResponse() {}
}
