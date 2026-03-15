package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.LinkUpdateRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Service
public class RestBotClient implements BotClient {

    private static final Logger log = LoggerFactory.getLogger(RestBotClient.class);

    private static final String UPDATES_PATH = "/updates";

    private final RestClient botRestClient;

    public RestBotClient(@Qualifier("botRestClient") RestClient botRestClient) {
        this.botRestClient = botRestClient;
    }

    @Override
    public boolean sendUpdate(LinkUpdateRequest update) {
        try {
            botRestClient.post()
                .uri(UPDATES_PATH)
                .body(update)
                .retrieve()
                .toBodilessEntity();

            log.info(
                "event=bot_update_sent linkId={} url={} tgChatIdsCount={}",
                update.getId(),
                update.getUrl(),
                update.getTgChatIds() == null ? 0 : update.getTgChatIds().size()
            );
            return true;
        } catch (RestClientResponseException exception) {
            log.warn(
                "event=bot_update_http_error linkId={} url={} statusCode={} message={}",
                update.getId(),
                update.getUrl(),
                exception.getStatusCode().value(),
                exception.getMessage()
            );
            return false;
        } catch (RestClientException exception) {
            log.warn(
                "event=bot_update_client_error linkId={} url={} message={}",
                update.getId(),
                update.getUrl(),
                exception.getMessage()
            );
            return false;
        }
    }
}
