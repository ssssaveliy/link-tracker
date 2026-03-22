package backend.academy.linktracker.scrapper.client;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.properties.StackoverflowProperties;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.time.Instant;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class StackOverflowClientTest {

    private static WireMockServer wireMockServer;

    private StackOverflowClient stackOverflowClient;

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

        StackoverflowProperties properties = new StackoverflowProperties();
        properties.setKey("");
        properties.setAccessToken("");

        stackOverflowClient = new StackOverflowClient(restClient, properties);
    }

    @Test
    void fetchQuestionLastActivity_http500_returnsEmpty() {
        wireMockServer.stubFor(
            get(urlEqualTo("/questions/123?site=stackoverflow"))
                .willReturn(aResponse().withStatus(500).withBody("server error"))
        );

        var result = stackOverflowClient.fetchQuestionLastActivity(123);

        assertThat(result).isEmpty();
    }

    @Test
    void fetchQuestionLastActivity_invalidJson_returnsEmpty() {
        wireMockServer.stubFor(
            get(urlEqualTo("/questions/123?site=stackoverflow"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json").withBody("not-json"))
        );

        var result = stackOverflowClient.fetchQuestionLastActivity(123);

        assertThat(result).isEmpty();
    }

    @Test
    void fetchQuestionLastActivity_validResponse_returnsInstant() {
        wireMockServer.stubFor(
            get(urlEqualTo("/questions/123?site=stackoverflow"))
                .willReturn(
                    aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"items\":[{\"last_activity_date\":1577923200}]}")
                )
        );

        var result = stackOverflowClient.fetchQuestionLastActivity(123);

        assertThat(result).contains(Instant.parse("2020-01-02T00:00:00Z"));
    }

    @Test
    void fetchQuestionLastActivity_missingItems_returnsEmpty() {
        wireMockServer.stubFor(
            get(urlEqualTo("/questions/123?site=stackoverflow"))
                .willReturn(
                    aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{}")
                )
        );

        var result = stackOverflowClient.fetchQuestionLastActivity(123);

        assertThat(result).isEmpty();
    }
}
