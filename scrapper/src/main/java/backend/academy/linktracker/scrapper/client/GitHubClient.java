package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.GitHubRepoResponse;
import backend.academy.linktracker.scrapper.properties.GithubProperties;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Service
public class GitHubClient {

    private static final Logger log = LoggerFactory.getLogger(GitHubClient.class);

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    private static final String REPO_PATH = "/repos/{owner}/{repo}";

    private final RestClient githubRestClient;
    private final GithubProperties githubProperties;

    public GitHubClient(
        @Qualifier("githubRestClient") RestClient githubRestClient,
        GithubProperties githubProperties
    ) {
        this.githubRestClient = githubRestClient;
        this.githubProperties = githubProperties;
    }

    public Optional<Instant> fetchRepositoryLastUpdated(String owner, String repo) {
        try {
            GitHubRepoResponse response = githubRestClient.get()
                .uri(REPO_PATH, owner, repo)
                .headers(headers -> {
                    String token = githubProperties.getToken();
                    if (token != null && !token.isBlank()) {
                        headers.set(AUTHORIZATION_HEADER, BEARER_PREFIX + token);
                    }
                })
                .retrieve()
                .body(GitHubRepoResponse.class);

            if (response == null) {
                log.warn("event=github_repo_empty_body owner={} repo={}", owner, repo);
                return Optional.empty();
            }

            Instant updatedAt = response.getUpdatedAt();
            if (updatedAt != null) {
                return Optional.of(updatedAt);
            }

            Instant pushedAt = response.getPushedAt();
            if (pushedAt != null) {
                return Optional.of(pushedAt);
            }

            log.warn("event=github_repo_missing_timestamps owner={} repo={}", owner, repo);
            return Optional.empty();
        } catch (RestClientResponseException exception) {
            log.warn(
                "event=github_http_error owner={} repo={} statusCode={} message={}",
                owner,
                repo,
                exception.getStatusCode().value(),
                exception.getMessage()
            );
            return Optional.empty();
        } catch (RestClientException exception) {
            log.warn(
                "event=github_client_error owner={} repo={} message={}",
                owner,
                repo,
                exception.getMessage()
            );
            return Optional.empty();
        }
    }
}
