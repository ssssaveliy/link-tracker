package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.StackOverflowAnswerItemResponse;
import backend.academy.linktracker.scrapper.dto.StackOverflowAnswerResponse;
import backend.academy.linktracker.scrapper.dto.StackOverflowCommentItemResponse;
import backend.academy.linktracker.scrapper.dto.StackOverflowCommentResponse;
import backend.academy.linktracker.scrapper.dto.StackOverflowQuestionResponse;
import backend.academy.linktracker.scrapper.properties.StackoverflowProperties;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class StackOverflowClient {

    private static final Logger log = LoggerFactory.getLogger(StackOverflowClient.class);

    private static final String SITE = "stackoverflow";
    private static final String BODY_FILTER = "withbody";
    private static final int PAGE_SIZE = 100;

    private final RestClient restClient;
    private final StackoverflowProperties properties;

    public StackOverflowClient(RestClient stackOverflowRestClient, StackoverflowProperties properties) {
        this.restClient = stackOverflowRestClient;
        this.properties = properties;
    }

    public Optional<Instant> fetchQuestionLastActivity(long questionId) {
        try {
            StackOverflowQuestionResponse response = restClient
                    .get()
                    .uri(uriBuilder ->
                            buildBaseUri(uriBuilder, "/questions/{id}").build(questionId))
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(StackOverflowQuestionResponse.class);

            if (response == null) {
                return Optional.empty();
            }

            return response.extractLastActivityInstant();
        } catch (RestClientException exception) {
            log.warn(
                    "event=stackoverflow_question_fetch_failed questionId={} message={}",
                    questionId,
                    exception.getMessage());
            return Optional.empty();
        }
    }

    public Optional<String> fetchQuestionTitle(long questionId) {
        try {
            StackOverflowQuestionResponse response = restClient
                    .get()
                    .uri(uriBuilder ->
                            buildBaseUri(uriBuilder, "/questions/{id}").build(questionId))
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(StackOverflowQuestionResponse.class);

            if (response == null) {
                return Optional.empty();
            }

            return response.extractTitle();
        } catch (RestClientException exception) {
            log.warn(
                    "event=stackoverflow_question_title_fetch_failed questionId={} message={}",
                    questionId,
                    exception.getMessage());
            return Optional.empty();
        }
    }

    public Optional<Instant> fetchLatestAnswerCreatedAt(long questionId) {
        try {
            StackOverflowAnswerResponse response = fetchAnswersResponse(questionId, "desc", 1, null);
            if (response == null || response.getItems().isEmpty()) {
                return Optional.empty();
            }

            return response.getItems().stream()
                    .map(StackOverflowAnswerItemResponse::getCreationDate)
                    .filter(value -> value > 0)
                    .map(Instant::ofEpochSecond)
                    .max(Comparator.naturalOrder());
        } catch (RestClientException exception) {
            log.warn(
                    "event=stackoverflow_answers_fetch_failed questionId={} message={}",
                    questionId,
                    exception.getMessage());
            return Optional.empty();
        }
    }

    public Optional<Instant> fetchLatestQuestionCommentCreatedAt(long questionId) {
        try {
            StackOverflowCommentResponse response = fetchCommentsResponse(questionId, "desc", 1, null);
            if (response == null || response.getItems().isEmpty()) {
                return Optional.empty();
            }

            return response.getItems().stream()
                    .map(StackOverflowCommentItemResponse::getCreationDate)
                    .filter(value -> value > 0)
                    .map(Instant::ofEpochSecond)
                    .max(Comparator.naturalOrder());
        } catch (RestClientException exception) {
            log.warn(
                    "event=stackoverflow_comments_fetch_failed questionId={} message={}",
                    questionId,
                    exception.getMessage());
            return Optional.empty();
        }
    }

    public List<StackOverflowAnswerItemResponse> fetchAnswersCreatedAfter(long questionId, Instant since) {
        List<StackOverflowAnswerItemResponse> result = new ArrayList<>();
        int page = 1;
        boolean hasMore = true;
        long fromDate = toInstant(since).getEpochSecond();

        while (hasMore) {
            StackOverflowAnswerResponse response = fetchAnswerPage(questionId, page, fromDate);
            if (response == null || response.getItems().isEmpty()) {
                break;
            }

            for (StackOverflowAnswerItemResponse item : response.getItems()) {
                Instant createdAt = Instant.ofEpochSecond(item.getCreationDate());
                if (createdAt.isAfter(since)) {
                    result.add(item);
                }
            }

            hasMore = response.isHasMore();
            page++;
        }

        result.sort(Comparator.comparingLong(StackOverflowAnswerItemResponse::getCreationDate));
        return result;
    }

    public List<StackOverflowCommentItemResponse> fetchQuestionCommentsCreatedAfter(long questionId, Instant since) {
        List<StackOverflowCommentItemResponse> result = new ArrayList<>();
        int page = 1;
        boolean hasMore = true;
        long fromDate = toInstant(since).getEpochSecond();

        while (hasMore) {
            StackOverflowCommentResponse response = fetchCommentPage(questionId, page, fromDate);
            if (response == null || response.getItems().isEmpty()) {
                break;
            }

            for (StackOverflowCommentItemResponse item : response.getItems()) {
                Instant createdAt = Instant.ofEpochSecond(item.getCreationDate());
                if (createdAt.isAfter(since)) {
                    result.add(item);
                }
            }

            hasMore = response.isHasMore();
            page++;
        }

        result.sort(Comparator.comparingLong(StackOverflowCommentItemResponse::getCreationDate));
        return result;
    }

    private StackOverflowAnswerResponse fetchAnswerPage(long questionId, int page, Long fromDate) {
        return fetchAnswersResponse(questionId, "asc", page, fromDate);
    }

    private StackOverflowCommentResponse fetchCommentPage(long questionId, int page, Long fromDate) {
        return fetchCommentsResponse(questionId, "asc", page, fromDate);
    }

    private StackOverflowAnswerResponse fetchAnswersResponse(long questionId, String order, int page, Long fromDate) {
        return restClient
                .get()
                .uri(uriBuilder -> {
                    var builder = buildBaseUri(uriBuilder, "/questions/{id}/answers")
                            .queryParam("sort", "creation")
                            .queryParam("order", order)
                            .queryParam("page", page)
                            .queryParam("pagesize", PAGE_SIZE)
                            .queryParam("filter", BODY_FILTER);

                    if (fromDate != null) {
                        builder.queryParam("fromdate", fromDate);
                    }

                    return builder.build(questionId);
                })
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(StackOverflowAnswerResponse.class);
    }

    private StackOverflowCommentResponse fetchCommentsResponse(long questionId, String order, int page, Long fromDate) {
        return restClient
                .get()
                .uri(uriBuilder -> {
                    var builder = buildBaseUri(uriBuilder, "/questions/{id}/comments")
                            .queryParam("sort", "creation")
                            .queryParam("order", order)
                            .queryParam("page", page)
                            .queryParam("pagesize", PAGE_SIZE)
                            .queryParam("filter", BODY_FILTER);

                    if (fromDate != null) {
                        builder.queryParam("fromdate", fromDate);
                    }

                    return builder.build(questionId);
                })
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(StackOverflowCommentResponse.class);
    }

    private org.springframework.web.util.UriBuilder buildBaseUri(
            org.springframework.web.util.UriBuilder uriBuilder, String pathTemplate) {
        var builder = uriBuilder.path(pathTemplate).queryParam("site", SITE);

        String key = properties.getKey();
        if (key != null && !key.isBlank()) {
            builder.queryParam("key", key);
        }

        String accessToken = properties.getAccessToken();
        if (accessToken != null && !accessToken.isBlank()) {
            builder.queryParam("access_token", accessToken);
        }

        return builder;
    }

    private Instant toInstant(Instant instant) {
        return instant == null ? Instant.EPOCH : instant;
    }
}
