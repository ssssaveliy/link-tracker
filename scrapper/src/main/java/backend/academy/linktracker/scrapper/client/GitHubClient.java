package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.GitHubIssueResponse;
import backend.academy.linktracker.scrapper.dto.GitHubPullRequestResponse;
import backend.academy.linktracker.scrapper.dto.GitHubRepoResponse;
import backend.academy.linktracker.scrapper.properties.GithubProperties;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class GitHubClient {

    private static final Logger log = LoggerFactory.getLogger(GitHubClient.class);

    private static final int PAGE_SIZE = 100;
    private static final String GITHUB_API_VERSION = "2022-11-28";
    private static final String ACCEPT_HEADER_VALUE = "application/vnd.github+json";

    private final RestClient restClient;
    private final GithubProperties githubProperties;

    public GitHubClient(RestClient gitHubRestClient, GithubProperties githubProperties) {
        this.restClient = gitHubRestClient;
        this.githubProperties = githubProperties;
    }

    public Optional<Instant> fetchRepositoryLastUpdated(String owner, String repo) {
        try {
            GitHubRepoResponse response = applyGithubHeaders(restClient.get().uri(uriBuilder -> uriBuilder
                            .path("/repos/{owner}/{repo}")
                            .build(owner, repo)))
                    .retrieve()
                    .body(GitHubRepoResponse.class);

            if (response == null) {
                return Optional.empty();
            }

            Instant updatedAt = response.getUpdatedAt();
            Instant pushedAt = response.getPushedAt();

            if (updatedAt == null) {
                return Optional.ofNullable(pushedAt);
            }
            if (pushedAt == null) {
                return Optional.of(updatedAt);
            }

            return Optional.of(updatedAt.isAfter(pushedAt) ? updatedAt : pushedAt);
        } catch (RestClientException exception) {
            log.warn(
                    "event=github_repository_fetch_failed owner={} repo={} message={}",
                    owner,
                    repo,
                    exception.getMessage());
            return Optional.empty();
        }
    }

    public Optional<Instant> fetchLatestPullRequestCreatedAt(String owner, String repo) {
        try {
            List<GitHubPullRequestResponse> page = fetchPullRequestPage(owner, repo, 1);
            return page.stream()
                    .map(GitHubPullRequestResponse::getCreatedAt)
                    .filter(java.util.Objects::nonNull)
                    .max(Comparator.naturalOrder());
        } catch (RestClientException exception) {
            log.warn(
                    "event=github_pull_requests_fetch_failed owner={} repo={} message={}",
                    owner,
                    repo,
                    exception.getMessage());
            return Optional.empty();
        }
    }

    public Optional<Instant> fetchLatestIssueCreatedAt(String owner, String repo) {
        try {
            List<GitHubIssueResponse> page = fetchIssuePage(owner, repo, 1);
            return page.stream()
                    .filter(issue -> !issue.isPullRequest())
                    .map(GitHubIssueResponse::getCreatedAt)
                    .filter(java.util.Objects::nonNull)
                    .max(Comparator.naturalOrder());
        } catch (RestClientException exception) {
            log.warn(
                    "event=github_issues_fetch_failed owner={} repo={} message={}",
                    owner,
                    repo,
                    exception.getMessage());
            return Optional.empty();
        }
    }

    public List<GitHubPullRequestResponse> fetchPullRequestsCreatedAfter(String owner, String repo, Instant since) {
        List<GitHubPullRequestResponse> result = new ArrayList<>();
        int page = 1;
        boolean hasMore = true;

        while (hasMore) {
            List<GitHubPullRequestResponse> batch = fetchPullRequestPage(owner, repo, page);
            if (batch.isEmpty()) {
                break;
            }

            hasMore = batch.size() == PAGE_SIZE;
            boolean reachedOldItems = false;

            for (GitHubPullRequestResponse item : batch) {
                Instant createdAt = item.getCreatedAt();
                if (createdAt == null) {
                    continue;
                }

                if (createdAt.isAfter(since)) {
                    result.add(item);
                } else {
                    reachedOldItems = true;
                }
            }

            if (reachedOldItems) {
                break;
            }

            page++;
        }

        result.sort(Comparator.comparing(GitHubPullRequestResponse::getCreatedAt));
        return result;
    }

    public List<GitHubIssueResponse> fetchIssuesCreatedAfter(String owner, String repo, Instant since) {
        List<GitHubIssueResponse> result = new ArrayList<>();
        int page = 1;
        boolean hasMore = true;

        while (hasMore) {
            List<GitHubIssueResponse> batch = fetchIssuePage(owner, repo, page);
            if (batch.isEmpty()) {
                break;
            }

            hasMore = batch.size() == PAGE_SIZE;
            boolean reachedOldItems = false;

            for (GitHubIssueResponse item : batch) {
                if (item.isPullRequest()) {
                    continue;
                }

                Instant createdAt = item.getCreatedAt();
                if (createdAt == null) {
                    continue;
                }

                if (createdAt.isAfter(since)) {
                    result.add(item);
                } else {
                    reachedOldItems = true;
                }
            }

            if (reachedOldItems) {
                break;
            }

            page++;
        }

        result.sort(Comparator.comparing(GitHubIssueResponse::getCreatedAt));
        return result;
    }

    private List<GitHubPullRequestResponse> fetchPullRequestPage(String owner, String repo, int page) {
        GitHubPullRequestResponse[] response = applyGithubHeaders(
                        restClient.get().uri(uriBuilder -> uriBuilder
                                .path("/repos/{owner}/{repo}/pulls")
                                .queryParam("state", "all")
                                .queryParam("sort", "created")
                                .queryParam("direction", "desc")
                                .queryParam("per_page", PAGE_SIZE)
                                .queryParam("page", page)
                                .build(owner, repo)))
                .retrieve()
                .body(GitHubPullRequestResponse[].class);

        if (response == null || response.length == 0) {
            return List.of();
        }
        return Arrays.asList(response);
    }

    private List<GitHubIssueResponse> fetchIssuePage(String owner, String repo, int page) {
        GitHubIssueResponse[] response = applyGithubHeaders(restClient.get().uri(uriBuilder -> uriBuilder
                        .path("/repos/{owner}/{repo}/issues")
                        .queryParam("state", "all")
                        .queryParam("sort", "created")
                        .queryParam("direction", "desc")
                        .queryParam("per_page", PAGE_SIZE)
                        .queryParam("page", page)
                        .build(owner, repo)))
                .retrieve()
                .body(GitHubIssueResponse[].class);

        if (response == null || response.length == 0) {
            return List.of();
        }
        return Arrays.asList(response);
    }

    private RestClient.RequestHeadersSpec<?> applyGithubHeaders(RestClient.RequestHeadersSpec<?> request) {
        request.header(HttpHeaders.ACCEPT, ACCEPT_HEADER_VALUE);
        request.header("X-GitHub-Api-Version", GITHUB_API_VERSION);

        String token = githubProperties.getToken();
        if (token != null && !token.isBlank()) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        request.accept(MediaType.APPLICATION_JSON);
        return request;
    }
}
