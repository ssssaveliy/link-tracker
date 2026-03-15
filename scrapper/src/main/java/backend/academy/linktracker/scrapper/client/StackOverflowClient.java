package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.StackOverflowQuestionResponse;
import backend.academy.linktracker.scrapper.properties.StackoverflowProperties;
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
public class StackOverflowClient {

    private static final Logger log = LoggerFactory.getLogger(StackOverflowClient.class);

    private static final String QUESTIONS_PATH = "/questions/{id}";

    private static final String QUERY_SITE = "site";
    private static final String QUERY_SITE_VALUE = "stackoverflow";

    private static final String QUERY_KEY = "key";
    private static final String QUERY_ACCESS_TOKEN = "access_token";

    private final RestClient stackoverflowRestClient;
    private final StackoverflowProperties properties;

    public StackOverflowClient(
        @Qualifier("stackoverflowRestClient") RestClient stackoverflowRestClient,
        StackoverflowProperties properties
    ) {
        this.stackoverflowRestClient = stackoverflowRestClient;
        this.properties = properties;
    }

    public Optional<Instant> fetchQuestionLastActivity(long questionId) {
        try {
            StackOverflowQuestionResponse response = stackoverflowRestClient.get()
                .uri(uriBuilder -> {
                    var builder = uriBuilder.path(QUESTIONS_PATH)
                        .queryParam(QUERY_SITE, QUERY_SITE_VALUE);

                    String key = properties.getKey();
                    if (key != null && !key.isBlank()) {
                        builder = builder.queryParam(QUERY_KEY, key);
                    }

                    String accessToken = properties.getAccessToken();
                    if (accessToken != null && !accessToken.isBlank()) {
                        builder = builder.queryParam(QUERY_ACCESS_TOKEN, accessToken);
                    }

                    return builder.build(questionId);
                })
                .retrieve()
                .body(StackOverflowQuestionResponse.class);

            if (response == null) {
                log.warn("event=stackoverflow_empty_body questionId={}", questionId);
                return Optional.empty();
            }

            return response.extractLastActivityInstant();
        } catch (RestClientResponseException exception) {
            log.warn(
                "event=stackoverflow_http_error questionId={} statusCode={} message={}",
                questionId,
                exception.getStatusCode().value(),
                exception.getMessage()
            );
            return Optional.empty();
        } catch (RestClientException exception) {
            log.warn(
                "event=stackoverflow_client_error questionId={} message={}",
                questionId,
                exception.getMessage()
            );
            return Optional.empty();
        }
    }
}
