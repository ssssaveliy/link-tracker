package backend.academy.linktracker.bot.service;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlMatching;
import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.bot.client.ScrapperClientException;
import backend.academy.linktracker.bot.dto.ApiErrorResponse;
import backend.academy.linktracker.bot.model.BotState;
import backend.academy.linktracker.bot.support.FakeScrapperClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.github.tomakehurst.wiremock.matching.UrlPattern;
import com.github.tomakehurst.wiremock.stubbing.ServeEvent;
import com.github.tomakehurst.wiremock.verification.LoggedRequest;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.GetUpdates;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

abstract class BotCommandServiceTestBase {

    protected static final String TELEGRAM_TOKEN = "test-token";

    private static final UrlPattern SEND_MESSAGE_URL = urlMatching("/bot[^/]+/sendMessage");
    private static final UrlPattern GET_UPDATES_URL = urlMatching("/bot[^/]+/getUpdates");

    private static WireMockServer wireMockServer;

    protected TelegramBot telegramBot;
    protected FakeScrapperClient fakeScrapperClient;
    protected StateMachineService stateMachineService;
    protected BotCommandService botCommandService;

    protected ObjectMapper objectMapper;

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

        telegramBot = new TelegramBot.Builder(TELEGRAM_TOKEN)
                .apiUrl(wireMockServer.baseUrl() + "/bot")
                .build();

        fakeScrapperClient = new FakeScrapperClient();
        stateMachineService = new StateMachineService();
        botCommandService = new BotCommandService(stateMachineService, fakeScrapperClient);

        objectMapper = new ObjectMapper();

        stubTelegramSendMessageOk();
    }

    protected List<Update> telegramUpdates(long chatId, String... texts) {
        stubTelegramGetUpdates(chatId, texts);

        var response = telegramBot.execute(new GetUpdates());
        assertThat(response.isOk()).as("Telegram getUpdates must be OK in test").isTrue();

        List<Update> updates = response.updates();
        assertThat(updates).isNotNull();
        assertThat(updates).hasSize(texts.length);

        return updates;
    }

    protected void handle(Update update) {
        botCommandService.handle(telegramBot, update);
    }

    protected BotState state(long chatId) {
        return stateMachineService.getState(chatId);
    }

    protected List<String> sentTelegramTexts() {
        List<String> result = new ArrayList<>();

        for (ServeEvent event : wireMockServer.getAllServeEvents()) {
            LoggedRequest request = event.getRequest();
            if (request == null) {
                continue;
            }

            String url = request.getUrl();
            if (url == null || !url.contains("sendMessage")) {
                continue;
            }

            String text = extractTextFromRequest(request);
            result.add(text);
        }

        Collections.reverse(result);
        return result;
    }

    protected ScrapperClientException scrapperError(int statusCode, String message) {
        return new ScrapperClientException(
                message,
                statusCode,
                new ApiErrorResponse("error", String.valueOf(statusCode), "TestException", message, List.of()),
                null,
                null);
    }

    private void stubTelegramSendMessageOk() {
        wireMockServer.stubFor(post(SEND_MESSAGE_URL)
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                            {
                              "ok": true,
                              "result": {
                                "message_id": 1,
                                "date": 0,
                                "chat": { "id": 1, "type": "private" },
                                "text": "ok"
                              }
                            }
                            """)));
    }

    private void stubTelegramGetUpdates(long chatId, String... texts) {
        String body = telegramGetUpdatesBody(chatId, texts);

        wireMockServer.stubFor(post(GET_UPDATES_URL)
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(body)));
    }

    private String telegramGetUpdatesBody(long chatId, String... texts) {
        StringBuilder builder = new StringBuilder();
        builder.append("{\"ok\":true,\"result\":[");

        for (int i = 0; i < texts.length; i++) {
            String textJson;
            try {
                textJson = objectMapper.writeValueAsString(texts[i]);
            } catch (Exception ex) {
                textJson = "\"<unserializable>\"";
            }

            int updateId = 1000 + i;
            int messageId = 1 + i;

            builder.append("{")
                    .append("\"update_id\":")
                    .append(updateId)
                    .append(',')
                    .append("\"message\":{")
                    .append("\"message_id\":")
                    .append(messageId)
                    .append(',')
                    .append("\"date\":0,")
                    .append("\"chat\":{\"id\":")
                    .append(chatId)
                    .append(",\"type\":\"private\"},")
                    .append("\"text\":")
                    .append(textJson)
                    .append("}}");

            if (i < texts.length - 1) {
                builder.append(',');
            }
        }

        builder.append("]}");
        return builder.toString();
    }

    private String extractTextFromRequest(LoggedRequest request) {
        String contentType = safeHeader(request);
        String body = request.getBodyAsString();

        if (contentType != null && contentType.toLowerCase().contains("application/json")) {
            return extractTextFromJsonBody(body);
        }

        if (body != null && body.contains("text=")) {
            return extractTextFromFormBody(body);
        }

        return extractTextFromJsonBody(body);
    }

    private String extractTextFromJsonBody(String body) {
        if (body == null || body.isBlank()) {
            return "";
        }

        try {
            JsonNode node = objectMapper.readTree(body);
            JsonNode text = node.get("text");
            return text == null ? "" : text.asText("");
        } catch (Exception ex) {
            return "";
        }
    }

    private String extractTextFromFormBody(String body) {
        Map<String, String> params = parseUrlEncodedForm(body);
        return params.getOrDefault("text", "");
    }

    private Map<String, String> parseUrlEncodedForm(String body) {
        Map<String, String> result = new LinkedHashMap<>();
        if (body == null || body.isBlank()) {
            return result;
        }

        String[] pairs = body.split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf('=');
            if (idx <= 0) {
                continue;
            }
            String key = decode(pair.substring(0, idx));
            String value = decode(pair.substring(idx + 1));
            result.put(key, value);
        }

        return result;
    }

    private String decode(String v) {
        try {
            return URLDecoder.decode(v, StandardCharsets.UTF_8);
        } catch (Exception ex) {
            return v;
        }
    }

    private String safeHeader(LoggedRequest request) {
        try {
            String v = request.getHeader("Content-Type");
            return v == null || v.isBlank() ? null : v;
        } catch (Exception ex) {
            return null;
        }
    }
}
