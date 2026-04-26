package backend.academy.linktracker.bot.controller;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlMatching;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.academy.linktracker.bot.dto.ApiErrorResponse;
import backend.academy.linktracker.bot.service.InMemoryProcessedNotificationStore;
import backend.academy.linktracker.bot.service.NotificationHandlerService;
import backend.academy.linktracker.bot.service.TelegramDeliveryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.pengrad.telegrambot.TelegramBot;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@WebMvcTest(controllers = UpdateController.class)
@Import({
    RestExceptionHandler.class,
    NotificationHandlerService.class,
    TelegramDeliveryService.class,
    InMemoryProcessedNotificationStore.class,
    UpdateControllerWebMvcTest.TestConfig.class
})
class UpdateControllerWebMvcTest {

    private static final String TELEGRAM_TOKEN = "test-token";

    private static WireMockServer wireMockServer;

    @Autowired
    MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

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
    void resetWireMock() {
        wireMockServer.resetAll();
        wireMockServer.stubFor(
                post(urlMatching("/bot[^/]+/sendMessage"))
                        .willReturn(
                                aResponse()
                                        .withStatus(200)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody(
                                                "{\"ok\":true,\"result\":{\"message_id\":1,\"date\":0,\"chat\":{\"id\":1,\"type\":\"private\"},\"text\":\"ok\"}}")));
    }

    @Test
    void postUpdates_validBody_returns200Ok() throws Exception {
        String body = """
            {
              "id": 1,
              "url": "https://github.com/user/repo",
              "description": "updated",
              "tgChatIds": [1, 2]
            }
            """;

        mockMvc.perform(MockMvcRequestBuilders.post("/updates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        wireMockServer.verify(2, postRequestedFor(urlMatching("/bot[^/]+/sendMessage")));
    }

    @Test
    void postUpdates_invalidBody_returns400AndApiErrorResponse() throws Exception {
        String body = """
            {
              "id": 0,
              "url": "https://github.com/user/repo",
              "description": "updated",
              "tgChatIds": []
            }
            """;

        var mvcResult = mockMvc.perform(MockMvcRequestBuilders.post("/updates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andReturn();

        String responseBody = mvcResult.getResponse().getContentAsString();
        ApiErrorResponse error = objectMapper.readValue(responseBody, ApiErrorResponse.class);

        assertThat(error.code()).isEqualTo("BAD_REQUEST");
        assertThat(error.description()).isNotBlank();
        assertThat(error.exceptionName()).isNotBlank();
        assertThat(error.stacktrace()).isNotEmpty();

        wireMockServer.verify(0, postRequestedFor(urlMatching("/bot[^/]+/sendMessage")));
    }

    @TestConfiguration
    static class TestConfig {
        @Bean
        @Primary
        TelegramBot telegramBot() {
            return new TelegramBot.Builder(TELEGRAM_TOKEN)
                    .apiUrl(wireMockServer.baseUrl() + "/bot")
                    .build();
        }
    }
}
