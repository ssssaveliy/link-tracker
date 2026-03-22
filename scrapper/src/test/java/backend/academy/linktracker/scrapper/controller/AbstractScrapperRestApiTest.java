package backend.academy.linktracker.scrapper.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.academy.linktracker.scrapper.TestcontainersConfiguration;
import backend.academy.linktracker.scrapper.dto.AddLinkRequest;
import backend.academy.linktracker.scrapper.dto.ApiErrorResponse;
import backend.academy.linktracker.scrapper.dto.LinkResponse;
import backend.academy.linktracker.scrapper.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.dto.RemoveLinkRequest;
import backend.academy.linktracker.scrapper.service.LinkUpdateChecker;
import backend.academy.linktracker.scrapper.service.ParsedLink;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({AbstractScrapperRestApiTest.StubConfig.class, TestcontainersConfiguration.class})
abstract class AbstractScrapperRestApiTest {

    private static final String TG_CHAT_HEADER = "Tg-Chat-Id";
    private static final Instant FIXED_LAST_UPDATED = Instant.parse("2020-01-01T00:00:00Z");

    @Autowired
    MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute("TRUNCATE TABLE subscription_filters, subscription_tags, subscriptions, tags, links, chats RESTART IDENTITY CASCADE");
    }

    @Test
    void scenario_addAndGetLink() throws Exception {
        long chatId = 1;
        registerChat(chatId);

        AddLinkRequest addRequest = new AddLinkRequest("https://github.com/user/repo", List.of("work"), List.of());

        var addResult = mockMvc.perform(
                post("/links")
                    .header(TG_CHAT_HEADER, String.valueOf(chatId))
                    .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(addRequest))
            )
            .andExpect(status().isOk())
            .andReturn();

        LinkResponse added = objectMapper.readValue(addResult.getResponse().getContentAsString(), LinkResponse.class);
        assertThat(added.getUrl()).isEqualTo(addRequest.getLink());
        assertThat(added.getTags()).containsExactly("work");

        var getResult = mockMvc.perform(get("/links").header(TG_CHAT_HEADER, String.valueOf(chatId)))
            .andExpect(status().isOk())
            .andReturn();

        ListLinksResponse list = objectMapper.readValue(getResult.getResponse().getContentAsString(), ListLinksResponse.class);

        assertThat(list.getSize()).isEqualTo(1);
        assertThat(list.getLinks()).hasSize(1);
        assertThat(list.getLinks().getFirst().getUrl()).isEqualTo(addRequest.getLink());
        assertThat(list.getLinks().getFirst().getTags()).containsExactly("work");
    }

    @Test
    void scenario_addAndDeleteLink() throws Exception {
        long chatId = 1;
        registerChat(chatId);

        AddLinkRequest addRequest = new AddLinkRequest("https://github.com/user/repo", List.of(), List.of());
        addLink(chatId, addRequest);

        RemoveLinkRequest removeRequest = new RemoveLinkRequest(addRequest.getLink());

        mockMvc.perform(
                delete("/links")
                    .header(TG_CHAT_HEADER, String.valueOf(chatId))
                    .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(removeRequest))
            )
            .andExpect(status().isOk());

        ListLinksResponse list = getLinks(chatId);
        assertThat(list.getSize()).isEqualTo(0);
        assertThat(list.getLinks()).isEmpty();
    }

    @Test
    void scenario_deleteLinkFromNonExistingChat_returns404AndDoesNotAffectOtherChat() throws Exception {
        long chatId = 1;
        registerChat(chatId);

        AddLinkRequest addRequest = new AddLinkRequest("https://github.com/user/repo", List.of(), List.of());
        addLink(chatId, addRequest);

        long unknownChatId = 999;
        RemoveLinkRequest removeRequest = new RemoveLinkRequest(addRequest.getLink());

        mockMvc.perform(
                delete("/links")
                    .header(TG_CHAT_HEADER, String.valueOf(unknownChatId))
                    .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(removeRequest))
            )
            .andExpect(status().isNotFound());

        ListLinksResponse list = getLinks(chatId);
        assertThat(list.getLinks()).hasSize(1);
        assertThat(list.getLinks().getFirst().getUrl()).isEqualTo(addRequest.getLink());
    }

    @Test
    void scenario_addLinkToNonExistingChat_returns404() throws Exception {
        registerChat(1);

        AddLinkRequest addRequest = new AddLinkRequest("https://github.com/user/repo", List.of(), List.of());

        mockMvc.perform(
                post("/links")
                    .header(TG_CHAT_HEADER, "2")
                    .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(addRequest))
            )
            .andExpect(status().isNotFound());
    }

    @Test
    void scenario_deletedChat_returns404OnFurtherOperations() throws Exception {
        long chatId = 1;
        registerChat(chatId);

        mockMvc.perform(delete("/tg-chat/{id}", chatId)).andExpect(status().isOk());

        AddLinkRequest addRequest = new AddLinkRequest("https://github.com/user/repo", List.of(), List.of());

        mockMvc.perform(
                post("/links")
                    .header(TG_CHAT_HEADER, String.valueOf(chatId))
                    .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(addRequest))
            )
            .andExpect(status().isNotFound());
    }

    @Test
    void scenario_deleteNonExistingChat_returns404() throws Exception {
        mockMvc.perform(delete("/tg-chat/{id}", 1)).andExpect(status().isNotFound());
    }

    @Test
    void perChatTags_areNotMergedBetweenChats() throws Exception {
        long chat1 = 1;
        long chat2 = 2;

        registerChat(chat1);
        registerChat(chat2);

        String url = "https://github.com/user/repo";

        addLink(chat1, new AddLinkRequest(url, List.of("a"), List.of()));
        addLink(chat2, new AddLinkRequest(url, List.of("b"), List.of()));

        ListLinksResponse list1 = getLinks(chat1);
        ListLinksResponse list2 = getLinks(chat2);

        assertThat(list1.getLinks()).hasSize(1);
        assertThat(list1.getLinks().getFirst().getTags()).containsExactly("a");

        assertThat(list2.getLinks()).hasSize(1);
        assertThat(list2.getLinks().getFirst().getTags()).containsExactly("b");
    }

    @Test
    void addSameLinkTwice_returns409AndApiErrorResponse() throws Exception {
        long chatId = 1;
        registerChat(chatId);

        AddLinkRequest addRequest = new AddLinkRequest("https://github.com/user/repo", List.of(), List.of());
        addLink(chatId, addRequest);

        var result = mockMvc.perform(
                post("/links")
                    .header(TG_CHAT_HEADER, String.valueOf(chatId))
                    .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(addRequest))
            )
            .andExpect(status().isConflict())
            .andReturn();

        ApiErrorResponse error = objectMapper.readValue(result.getResponse().getContentAsString(), ApiErrorResponse.class);
        assertThat(error.getCode()).isEqualTo("409");
        assertThat(error.getDescription()).isNotBlank();
    }

    @Test
    void invalidAddLinkRequest_returns400AndApiErrorResponse() throws Exception {
        long chatId = 1;
        registerChat(chatId);

        String invalidBody = """
            { "tags": ["x"] }
            """;

        var result = mockMvc.perform(
                post("/links")
                    .header(TG_CHAT_HEADER, String.valueOf(chatId))
                    .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                    .content(invalidBody)
            )
            .andExpect(status().isBadRequest())
            .andReturn();

        ApiErrorResponse error = objectMapper.readValue(result.getResponse().getContentAsString(), ApiErrorResponse.class);
        assertThat(error.getCode()).isEqualTo("400");
        assertThat(error.getDescription()).isNotBlank();
        assertThat(error.getExceptionName()).isNotBlank();
        assertThat(error.getStacktrace()).isNotEmpty();
    }

    private void registerChat(long chatId) throws Exception {
        mockMvc.perform(post("/tg-chat/{id}", chatId)).andExpect(status().isOk());
    }

    private void addLink(long chatId, AddLinkRequest request) throws Exception {
        mockMvc.perform(
                post("/links")
                    .header(TG_CHAT_HEADER, String.valueOf(chatId))
                    .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isOk());
    }

    private ListLinksResponse getLinks(long chatId) throws Exception {
        var getResult = mockMvc.perform(get("/links").header(TG_CHAT_HEADER, String.valueOf(chatId)))
            .andExpect(status().isOk())
            .andReturn();

        return objectMapper.readValue(getResult.getResponse().getContentAsString(), ListLinksResponse.class);
    }

    @TestConfiguration
    static class StubConfig {
        @Bean
        @Primary
        LinkUpdateChecker linkUpdateChecker() {
            return new LinkUpdateChecker(null, null, null) {
                @Override
                public Optional<Instant> fetchLastUpdated(String url) {
                    return Optional.of(FIXED_LAST_UPDATED);
                }

                @Override
                public Optional<Instant> fetchLastUpdated(ParsedLink parsedLink) {
                    return Optional.of(FIXED_LAST_UPDATED);
                }
            };
        }
    }
}
