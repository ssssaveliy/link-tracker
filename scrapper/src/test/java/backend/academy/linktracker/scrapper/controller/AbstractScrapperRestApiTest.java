package backend.academy.linktracker.scrapper.controller;

import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.configuration.StorageAccessType;
import backend.academy.linktracker.scrapper.dto.AddLinkRequest;
import backend.academy.linktracker.scrapper.properties.StorageProperties;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import backend.academy.linktracker.scrapper.repository.ScrapperLinkRepository;
import backend.academy.linktracker.scrapper.repository.TagRepository;
import backend.academy.linktracker.scrapper.service.ChatService;
import backend.academy.linktracker.scrapper.service.LinkUpdateChecker;
import backend.academy.linktracker.scrapper.service.ParsedLink;
import backend.academy.linktracker.scrapper.service.ScrapperLinkService;
import backend.academy.linktracker.scrapper.service.TagService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(AbstractScrapperRestApiTest.TestBeans.class)
public abstract class AbstractScrapperRestApiTest {

    protected static final long CHAT_ID = 1001L;
    protected static final String LINK_URL = "https://github.com/octocat/Hello-World";
    protected static final Instant FIXED_LAST_UPDATED = Instant.parse("2025-01-01T00:00:00Z");

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ChatRepository chatRepository;

    @Autowired
    protected ScrapperLinkRepository scrapperLinkRepository;

    @Autowired
    protected TagRepository tagRepository;

    @BeforeEach
    void registerChat() {
        chatRepository.save(CHAT_ID);
    }

    protected AddLinkRequest defaultAddLinkRequest() {
        AddLinkRequest request = new AddLinkRequest();
        request.setLink(LINK_URL);
        request.setTags(List.of("java", "backend"));
        request.setFilters(List.of("lang=ru"));
        return request;
    }

    @TestConfiguration
    static class TestBeans {

        @Bean
        StorageProperties storageProperties() {
            StorageProperties properties = new StorageProperties();
            properties.setAccessType(StorageAccessType.SQL);
            properties.setPageSize(50);
            return properties;
        }

        @Bean
        BotClient botClient() {
            return request -> true;
        }

        @Bean
        LinkUpdateChecker linkUpdateChecker() {
            return new LinkUpdateChecker(new backend.academy.linktracker.scrapper.service.LinkParser(), List.of()) {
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

        @Bean
        ChatService chatService(ChatRepository chatRepository, ScrapperLinkRepository scrapperLinkRepository) {
            return new ChatService(chatRepository, scrapperLinkRepository);
        }

        @Bean
        ScrapperLinkService scrapperLinkService(
                ChatRepository chatRepository,
                ScrapperLinkRepository scrapperLinkRepository,
                backend.academy.linktracker.scrapper.service.LinkParser linkParser,
                LinkUpdateChecker linkUpdateChecker) {
            return new ScrapperLinkService(chatRepository, scrapperLinkRepository, linkParser, linkUpdateChecker);
        }

        @Bean
        TagService tagService(TagRepository tagRepository) {
            return new TagService(tagRepository);
        }
    }
}
