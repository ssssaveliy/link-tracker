package backend.academy.linktracker.bot.client;

import backend.academy.linktracker.bot.dto.ApiErrorResponse;
import backend.academy.linktracker.bot.dto.scrapper.AddLinkRequest;
import backend.academy.linktracker.bot.dto.scrapper.LinkResponse;
import backend.academy.linktracker.bot.dto.scrapper.ListLinksResponse;
import backend.academy.linktracker.bot.dto.scrapper.RemoveLinkRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Service
public class RestScrapperClient implements ScrapperClient {

    private static final Logger log = LoggerFactory.getLogger(RestScrapperClient.class);

    private static final String TG_CHAT_PATH = "/tg-chat/{id}";
    private static final String LINKS_PATH = "/links";

    private static final String HEADER_TG_CHAT_ID = "Tg-Chat-Id";

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public RestScrapperClient(RestClient scrapperRestClient, ObjectMapper objectMapper) {
        this.restClient = scrapperRestClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public void registerChat(long chatId) {
        try {
            restClient.post()
                .uri(TG_CHAT_PATH, chatId)
                .retrieve()
                .toBodilessEntity();

            log.info("scrapper_register_chat_success chatId={}", chatId);
        } catch (RestClientResponseException exception) {
            int statusCode = exception.getStatusCode().value();
            if (statusCode == 409) {
                log.info("scrapper_register_chat_already_exists chatId={} statusCode={}", chatId, statusCode);
                return;
            }
            throw toScrapperClientException("Failed to register chat in scrapper", exception);
        } catch (RestClientException exception) {
            throw new ScrapperClientException(
                "Failed to register chat in scrapper (network error)",
                0,
                null,
                null,
                exception
            );
        }
    }

    @Override
    public void addLink(long chatId, AddLinkRequest request) {
        try {
            LinkResponse response = restClient.post()
                .uri(LINKS_PATH)
                .header(HEADER_TG_CHAT_ID, String.valueOf(chatId))
                .body(request)
                .retrieve()
                .body(LinkResponse.class);

            if (response == null) {
                throw new ScrapperClientException(
                    "Scrapper returned empty response body for addLink",
                    0,
                    null,
                    null,
                    null
                );
            }

            log.info("scrapper_add_link_success chatId={} url={}", chatId, request.link());
        } catch (RestClientResponseException exception) {
            throw toScrapperClientException("Failed to add link in scrapper", exception);
        } catch (RestClientException exception) {
            throw new ScrapperClientException(
                "Failed to add link in scrapper (network error)",
                0,
                null,
                null,
                exception
            );
        }
    }

    @Override
    public void removeLink(long chatId, RemoveLinkRequest request) {
        try {
            LinkResponse response = restClient.method(org.springframework.http.HttpMethod.DELETE)
                .uri(LINKS_PATH)
                .header(HEADER_TG_CHAT_ID, String.valueOf(chatId))
                .body(request)
                .retrieve()
                .body(LinkResponse.class);

            if (response == null) {
                throw new ScrapperClientException(
                    "Scrapper returned empty response body for removeLink",
                    0,
                    null,
                    null,
                    null
                );
            }

            log.info("scrapper_remove_link_success chatId={} url={}", chatId, request.link());
        } catch (RestClientResponseException exception) {
            throw toScrapperClientException("Failed to remove link in scrapper", exception);
        } catch (RestClientException exception) {
            throw new ScrapperClientException(
                "Failed to remove link in scrapper (network error)",
                0,
                null,
                null,
                exception
            );
        }
    }

    @Override
    public ListLinksResponse getLinks(long chatId) {
        try {
            ListLinksResponse response = restClient.get()
                .uri(LINKS_PATH)
                .header(HEADER_TG_CHAT_ID, String.valueOf(chatId))
                .retrieve()
                .body(ListLinksResponse.class);

            if (response == null) {
                throw new ScrapperClientException(
                    "Scrapper returned empty response body for getLinks",
                    0,
                    null,
                    null,
                    null
                );
            }

            log.info("scrapper_get_links_success chatId={} size={}", chatId, response.size());
            return response;
        } catch (RestClientResponseException exception) {
            throw toScrapperClientException("Failed to get links from scrapper", exception);
        } catch (RestClientException exception) {
            throw new ScrapperClientException(
                "Failed to get links from scrapper (network error)",
                0,
                null,
                null,
                exception
            );
        }
    }

    private ScrapperClientException toScrapperClientException(String message, RestClientResponseException exception) {
        ApiErrorResponse apiError = tryReadApiError(exception);
        String body = tryReadBody(exception);

        int statusCode = exception.getStatusCode().value();

        exception.getResponseBodyAsByteArray();
        log.warn(
            "scrapper_http_error statusCode={} responseBodyBytes={} message={}",
            statusCode,
            exception.getResponseBodyAsByteArray().length,
            exception.getMessage()
        );

        return new ScrapperClientException(message, statusCode, apiError, body, exception);
    }

    @Nullable
    private ApiErrorResponse tryReadApiError(RestClientResponseException exception) {
        byte[] bytes = exception.getResponseBodyAsByteArray();
        if (bytes.length == 0) {
            return null;
        }
        try {
            return objectMapper.readValue(bytes, ApiErrorResponse.class);
        } catch (Exception ignored) {
            return null;
        }
    }

    @Nullable
    private String tryReadBody(RestClientResponseException exception) {
        byte[] bytes = exception.getResponseBodyAsByteArray();
        if (bytes.length == 0) {
            return null;
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
