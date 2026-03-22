package backend.academy.linktracker.scrapper.client;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.properties.GithubProperties;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.time.Instant;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class GitHubClientTest {

    private static WireMockServer wireMockServer;

    private GitHubClient gitHubClient;

    @BeforeAll
    static void startWireMock() {
        wireMockServer = new WireMockServer(WireMockConfiguration.options().dynamicPort());
        wireMockServer.start();
    }

    @AfterAll
    static void stopWireMock() {
        if (wireMockServer != null) {
            wireMockServer.stop();
        }
    }

    @BeforeEach
    void setUp() {
        wireMockServer.resetAll();

        RestClient restClient = RestClient.builder()
            .baseUrl(wireMockServer.baseUrl())
            .build();

        GithubProperties properties = new GithubProperties();
        properties.setToken("");

        gitHubClient = new GitHubClient(restClient, properties);
    }

    @Test
    void fetchRepositoryLastUpdated_http500_returnsEmpty() {
        wireMockServer.stubFor(
            get(urlEqualTo("/repos/user/repo"))
                .willReturn(aResponse().withStatus(500).withBody("server error"))
        );

        var result = gitHubClient.fetchRepositoryLastUpdated("user", "repo");

        assertThat(result).isEmpty();
    }

    @Test
    void fetchRepositoryLastUpdated_invalidJson_returnsEmpty() {
        wireMockServer.stubFor(
            get(urlEqualTo("/repos/user/repo"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json").withBody("not-json"))
        );

        var result = gitHubClient.fetchRepositoryLastUpdated("user", "repo");

        assertThat(result).isEmpty();
    }

    @Test
    void fetchRepositoryLastUpdated_updatedAtPresent_returnsUpdatedAt() {
        wireMockServer.stubFor(
            get(urlEqualTo("/repos/user/repo"))
                .willReturn(
                    aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"updated_at\":\"2020-01-02T00:00:00Z\",\"pushed_at\":\"2020-01-01T00:00:00Z\"}")
                )
        );

        var result = gitHubClient.fetchRepositoryLastUpdated("user", "repo");

        assertThat(result).contains(Instant.parse("2020-01-02T00:00:00Z"));
    }

    @Test
    void fetchRepositoryLastUpdated_updatedAtMissing_usesPushedAt() {
        wireMockServer.stubFor(
            get(urlEqualTo("/repos/user/repo"))
                .willReturn(
                    aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"pushed_at\":\"2020-01-03T00:00:00Z\"}")
                )
        );

        var result = gitHubClient.fetchRepositoryLastUpdated("user", "repo");

        assertThat(result).contains(Instant.parse("2020-01-03T00:00:00Z"));
    }

    @Test
    void fetchRepositoryLastUpdated_emptyBody_returnsEmpty() {
        wireMockServer.stubFor(
            get(urlEqualTo("/repos/user/repo"))
                .willReturn(
                    aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{}")
                )
        );

        var result = gitHubClient.fetchRepositoryLastUpdated("user", "repo");

        assertThat(result).isEmpty();
    }
}
