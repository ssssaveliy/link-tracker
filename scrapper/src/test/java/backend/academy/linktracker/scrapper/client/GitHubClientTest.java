package backend.academy.linktracker.scrapper.client;

import static com.github.tomakehurst.wiremock.client.WireMock.*;

import backend.academy.linktracker.scrapper.dto.GitHubIssueResponse;
import backend.academy.linktracker.scrapper.dto.GitHubPullRequestResponse;
import backend.academy.linktracker.scrapper.properties.GithubProperties;
import com.github.tomakehurst.wiremock.WireMockServer;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class GitHubClientTest {

    private WireMockServer wireMockServer;
    private GitHubClient gitHubClient;

    @BeforeEach
    void setUp() {
        wireMockServer = new WireMockServer(0);
        wireMockServer.start();

        RestClient restClient = RestClient.builder()
                .baseUrl("http://localhost:" + wireMockServer.port())
                .build();

        GithubProperties properties = new GithubProperties();
        properties.setToken("");

        gitHubClient = new GitHubClient(restClient, properties);
    }

    @AfterEach
    void tearDown() {
        wireMockServer.stop();
    }

    @Test
    void fetchRepositoryLastUpdated_returnsUpdatedAt_whenPresent() {
        wireMockServer.stubFor(get(urlEqualTo("/repos/test-owner/test-repo")).willReturn(okJson("""
                {
                  "updated_at": "2025-01-02T03:04:05Z",
                  "pushed_at": "2025-01-01T00:00:00Z"
                }
                """)));

        Optional<Instant> actual = gitHubClient.fetchRepositoryLastUpdated("test-owner", "test-repo");

        Assertions.assertTrue(actual.isPresent());
        Assertions.assertEquals(Instant.parse("2025-01-02T03:04:05Z"), actual.orElseThrow());
    }

    @Test
    void fetchRepositoryLastUpdated_returnsPushedAt_whenUpdatedAtMissing() {
        wireMockServer.stubFor(get(urlEqualTo("/repos/test-owner/test-repo")).willReturn(okJson("""
                {
                  "pushed_at": "2025-02-03T04:05:06Z"
                }
                """)));

        Optional<Instant> actual = gitHubClient.fetchRepositoryLastUpdated("test-owner", "test-repo");

        Assertions.assertTrue(actual.isPresent());
        Assertions.assertEquals(Instant.parse("2025-02-03T04:05:06Z"), actual.orElseThrow());
    }

    @Test
    void fetchRepositoryLastUpdated_returnsEmpty_whenBodyIsEmpty() {
        wireMockServer.stubFor(get(urlEqualTo("/repos/test-owner/test-repo"))
                .willReturn(aResponse().withStatus(200).withBody("{}")));

        Optional<Instant> actual = gitHubClient.fetchRepositoryLastUpdated("test-owner", "test-repo");

        Assertions.assertTrue(actual.isEmpty());
    }

    @Test
    void fetchRepositoryLastUpdated_returnsEmpty_whenServerFails() {
        wireMockServer.stubFor(get(urlEqualTo("/repos/test-owner/test-repo")).willReturn(serverError()));

        Optional<Instant> actual = gitHubClient.fetchRepositoryLastUpdated("test-owner", "test-repo");

        Assertions.assertTrue(actual.isEmpty());
    }

    @Test
    void fetchRepositoryLastUpdated_returnsEmpty_whenTimestampsInvalid() {
        wireMockServer.stubFor(get(urlEqualTo("/repos/test-owner/test-repo")).willReturn(okJson("""
                {
                  "updated_at": "invalid",
                  "pushed_at": "also-invalid"
                }
                """)));

        Optional<Instant> actual = gitHubClient.fetchRepositoryLastUpdated("test-owner", "test-repo");

        Assertions.assertTrue(actual.isEmpty());
    }

    @Test
    void fetchPullRequestsCreatedAfter_returnsOnlyNewItemsSortedAscending() {
        wireMockServer.stubFor(get(urlPathEqualTo("/repos/test-owner/test-repo/pulls"))
                .withQueryParam("state", equalTo("all"))
                .withQueryParam("sort", equalTo("created"))
                .withQueryParam("direction", equalTo("desc"))
                .withQueryParam("per_page", equalTo("100"))
                .withQueryParam("page", equalTo("1"))
                .willReturn(okJson("""
                [
                  {
                    "title": "Newest PR",
                    "created_at": "2025-01-01T12:00:00Z",
                    "body": "Newest body",
                    "user": { "login": "alice" }
                  },
                  {
                    "title": "Older PR",
                    "created_at": "2025-01-01T11:00:00Z",
                    "body": "Older body",
                    "user": { "login": "bob" }
                  },
                  {
                    "title": "Boundary PR",
                    "created_at": "2025-01-01T10:00:00Z",
                    "body": "Boundary body",
                    "user": { "login": "carol" }
                  }
                ]
                """)));

        List<GitHubPullRequestResponse> actual = gitHubClient.fetchPullRequestsCreatedAfter(
                "test-owner", "test-repo", Instant.parse("2025-01-01T10:30:00Z"));

        Assertions.assertEquals(2, actual.size());
        Assertions.assertEquals("Older PR", actual.get(0).getTitle());
        Assertions.assertEquals("Newest PR", actual.get(1).getTitle());
    }

    @Test
    void fetchIssuesCreatedAfter_skipsPullRequestsFromIssuesEndpoint() {
        wireMockServer.stubFor(get(urlPathEqualTo("/repos/test-owner/test-repo/issues"))
                .withQueryParam("state", equalTo("all"))
                .withQueryParam("sort", equalTo("created"))
                .withQueryParam("direction", equalTo("desc"))
                .withQueryParam("per_page", equalTo("100"))
                .withQueryParam("page", equalTo("1"))
                .willReturn(okJson("""
                [
                  {
                    "title": "Real issue",
                    "created_at": "2025-01-01T12:00:00Z",
                    "body": "Issue body",
                    "user": { "login": "alice" }
                  },
                  {
                    "title": "Issue-backed PR",
                    "created_at": "2025-01-01T11:00:00Z",
                    "body": "PR body",
                    "user": { "login": "bob" },
                    "pull_request": { "url": "https://api.github.com/repos/test-owner/test-repo/pulls/1" }
                  }
                ]
                """)));

        List<GitHubIssueResponse> actual =
                gitHubClient.fetchIssuesCreatedAfter("test-owner", "test-repo", Instant.parse("2025-01-01T10:00:00Z"));

        Assertions.assertEquals(1, actual.size());
        Assertions.assertEquals("Real issue", actual.getFirst().getTitle());
    }

    @Test
    void fetchLatestIssueCreatedAt_skipsLeadingPullRequests() {
        wireMockServer.stubFor(get(urlPathEqualTo("/repos/test-owner/test-repo/issues"))
                .withQueryParam("state", equalTo("all"))
                .withQueryParam("sort", equalTo("created"))
                .withQueryParam("direction", equalTo("desc"))
                .withQueryParam("per_page", equalTo("100"))
                .withQueryParam("page", equalTo("1"))
                .willReturn(okJson("""
                [
                  {
                    "title": "Issue-backed PR",
                    "created_at": "2025-01-01T12:00:00Z",
                    "pull_request": { "url": "https://api.github.com/repos/test-owner/test-repo/pulls/1" }
                  },
                  {
                    "title": "Real issue",
                    "created_at": "2025-01-01T11:00:00Z"
                  }
                ]
                """)));

        Optional<Instant> actual = gitHubClient.fetchLatestIssueCreatedAt("test-owner", "test-repo");

        Assertions.assertTrue(actual.isPresent());
        Assertions.assertEquals(Instant.parse("2025-01-01T11:00:00Z"), actual.orElseThrow());
    }
}
