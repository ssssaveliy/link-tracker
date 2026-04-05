package backend.academy.linktracker.scrapper.client;

import static com.github.tomakehurst.wiremock.client.WireMock.*;

import backend.academy.linktracker.scrapper.dto.StackOverflowAnswerItemResponse;
import backend.academy.linktracker.scrapper.dto.StackOverflowCommentItemResponse;
import backend.academy.linktracker.scrapper.properties.StackoverflowProperties;
import com.github.tomakehurst.wiremock.WireMockServer;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class StackOverflowClientTest {

    private WireMockServer wireMockServer;
    private StackOverflowClient stackOverflowClient;

    @BeforeEach
    void setUp() {
        wireMockServer = new WireMockServer(0);
        wireMockServer.start();

        RestClient restClient = RestClient.builder()
                .baseUrl("http://localhost:" + wireMockServer.port())
                .build();

        StackoverflowProperties properties = new StackoverflowProperties();
        properties.setKey("");
        properties.setAccessToken("");

        stackOverflowClient = new StackOverflowClient(restClient, properties);
    }

    @AfterEach
    void tearDown() {
        wireMockServer.stop();
    }

    @Test
    void fetchQuestionLastActivity_returnsLastActivityDate_whenPresent() {
        wireMockServer.stubFor(get(urlPathEqualTo("/questions/123"))
                .withQueryParam("site", equalTo("stackoverflow"))
                .willReturn(okJson("""
                {
                  "items": [
                    {
                      "last_activity_date": 1735787045
                    }
                  ]
                }
                """)));

        Optional<Instant> actual = stackOverflowClient.fetchQuestionLastActivity(123);

        Assertions.assertTrue(actual.isPresent());
        Assertions.assertEquals(Instant.ofEpochSecond(1735787045L), actual.orElseThrow());
    }

    @Test
    void fetchQuestionLastActivity_returnsEmpty_whenNoItems() {
        wireMockServer.stubFor(get(urlPathEqualTo("/questions/123"))
                .withQueryParam("site", equalTo("stackoverflow"))
                .willReturn(okJson("""
                {
                  "items": []
                }
                """)));

        Optional<Instant> actual = stackOverflowClient.fetchQuestionLastActivity(123);

        Assertions.assertTrue(actual.isEmpty());
    }

    @Test
    void fetchQuestionLastActivity_returnsEmpty_whenServerFails() {
        wireMockServer.stubFor(get(urlPathEqualTo("/questions/123"))
                .withQueryParam("site", equalTo("stackoverflow"))
                .willReturn(serverError()));

        Optional<Instant> actual = stackOverflowClient.fetchQuestionLastActivity(123);

        Assertions.assertTrue(actual.isEmpty());
    }

    @Test
    void fetchQuestionTitle_returnsTitle() {
        wireMockServer.stubFor(get(urlPathEqualTo("/questions/123"))
                .withQueryParam("site", equalTo("stackoverflow"))
                .willReturn(okJson("""
                {
                  "items": [
                    {
                      "last_activity_date": 1735787045,
                      "title": "How to test StackOverflow client?"
                    }
                  ]
                }
                """)));

        Optional<String> actual = stackOverflowClient.fetchQuestionTitle(123);

        Assertions.assertTrue(actual.isPresent());
        Assertions.assertEquals("How to test StackOverflow client?", actual.orElseThrow());
    }

    @Test
    void fetchAnswersCreatedAfter_returnsStrictlyNewAnswersSortedAscending() {
        wireMockServer.stubFor(get(urlPathEqualTo("/questions/123/answers"))
                .withQueryParam("site", equalTo("stackoverflow"))
                .withQueryParam("sort", equalTo("creation"))
                .withQueryParam("order", equalTo("asc"))
                .withQueryParam("page", equalTo("1"))
                .withQueryParam("pagesize", equalTo("100"))
                .withQueryParam("filter", equalTo("withbody"))
                .withQueryParam("fromdate", equalTo("1735725600"))
                .willReturn(okJson("""
                {
                  "items": [
                    {
                      "answer_id": 1,
                      "creation_date": 1735725600,
                      "body": "boundary",
                      "owner": { "display_name": "old-user" }
                    },
                    {
                      "answer_id": 2,
                      "creation_date": 1735729200,
                      "body": "new answer 1",
                      "owner": { "display_name": "alice" }
                    },
                    {
                      "answer_id": 3,
                      "creation_date": 1735732800,
                      "body": "new answer 2",
                      "owner": { "display_name": "bob" }
                    }
                  ],
                  "has_more": false
                }
                """)));

        List<StackOverflowAnswerItemResponse> actual =
                stackOverflowClient.fetchAnswersCreatedAfter(123, Instant.ofEpochSecond(1735725600L));

        Assertions.assertEquals(2, actual.size());
        Assertions.assertEquals(2L, actual.get(0).getAnswerId());
        Assertions.assertEquals(3L, actual.get(1).getAnswerId());
    }

    @Test
    void fetchQuestionCommentsCreatedAfter_returnsStrictlyNewCommentsSortedAscending() {
        wireMockServer.stubFor(get(urlPathEqualTo("/questions/123/comments"))
                .withQueryParam("site", equalTo("stackoverflow"))
                .withQueryParam("sort", equalTo("creation"))
                .withQueryParam("order", equalTo("asc"))
                .withQueryParam("page", equalTo("1"))
                .withQueryParam("pagesize", equalTo("100"))
                .withQueryParam("filter", equalTo("withbody"))
                .withQueryParam("fromdate", equalTo("1735725600"))
                .willReturn(okJson("""
                {
                  "items": [
                    {
                      "comment_id": 1,
                      "creation_date": 1735725600,
                      "body": "boundary",
                      "owner": { "display_name": "old-user" }
                    },
                    {
                      "comment_id": 2,
                      "creation_date": 1735729200,
                      "body": "new comment 1",
                      "owner": { "display_name": "alice" }
                    },
                    {
                      "comment_id": 3,
                      "creation_date": 1735732800,
                      "body": "new comment 2",
                      "owner": { "display_name": "bob" }
                    }
                  ],
                  "has_more": false
                }
                """)));

        List<StackOverflowCommentItemResponse> actual =
                stackOverflowClient.fetchQuestionCommentsCreatedAfter(123, Instant.ofEpochSecond(1735725600L));

        Assertions.assertEquals(2, actual.size());
        Assertions.assertEquals(2L, actual.get(0).getCommentId());
        Assertions.assertEquals(3L, actual.get(1).getCommentId());
    }
}
