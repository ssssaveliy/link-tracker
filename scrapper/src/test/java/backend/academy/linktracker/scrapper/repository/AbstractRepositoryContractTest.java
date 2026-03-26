package backend.academy.linktracker.scrapper.repository;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.TestcontainersConfiguration;
import backend.academy.linktracker.scrapper.model.ScrapperLink;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
abstract class AbstractRepositoryContractTest {

    private static final Instant FIXED_TIME = Instant.parse("2020-01-01T00:00:00Z");

    @Autowired
    ChatRepository chatRepository;

    @Autowired
    ScrapperLinkRepository scrapperLinkRepository;

    @Autowired
    TagRepository tagRepository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    ApplicationContext applicationContext;

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute(
                "TRUNCATE TABLE subscription_filters, subscription_tags, subscriptions, tags, links, chats RESTART IDENTITY CASCADE");
    }

    @Test
    void addLink_persistsSubscription() {
        long chatId = 1L;
        chatRepository.save(chatId);

        scrapperLinkRepository.add(chatId, createLink(List.of("java"), List.of("new")));

        List<ScrapperLink> links = scrapperLinkRepository.findAll(chatId, 10, 0);
        assertThat(links).hasSize(1);
        assertThat(links.getFirst().getUrl()).isEqualTo("https://github.com/user/repo");
        assertThat(links.getFirst().getTags()).containsExactly("java");
        assertThat(links.getFirst().getFilters()).containsExactly("new");
    }

    @Test
    void removeLink_deletesSubscriptionAndOrphanLink() {
        long chatId = 1L;
        chatRepository.save(chatId);
        scrapperLinkRepository.add(chatId, createLink(List.of(), List.of()));

        boolean removed = scrapperLinkRepository.remove(chatId, "https://github.com/user/repo");

        assertThat(removed).isTrue();
        assertThat(scrapperLinkRepository.findAll(chatId, 10, 0)).isEmpty();
        assertThat(scrapperLinkRepository.findAllGlobal(10, 0)).isEmpty();
    }

    @Test
    void duplicateSubscription_isDetectedByExists() {
        long chatId = 1L;
        chatRepository.save(chatId);
        scrapperLinkRepository.add(chatId, createLink(List.of(), List.of()));

        assertThat(scrapperLinkRepository.exists(chatId, "https://github.com/user/repo"))
                .isTrue();
    }

    @Test
    void switchingImplementation_usesExpectedRepositories() {
        assertThat(applicationContext.getBean(ChatRepository.class).getClass().getName())
                .contains(expectedImplementationMarker());
        assertThat(applicationContext
                        .getBean(ScrapperLinkRepository.class)
                        .getClass()
                        .getName())
                .contains(expectedImplementationMarker());
        assertThat(applicationContext.getBean(TagRepository.class).getClass().getName())
                .contains(expectedImplementationMarker());
    }

    @Test
    void separateTagCrud_supportsCreateReadUpdateDelete() {
        tagRepository.save("backend");
        tagRepository.save("java");

        assertThat(tagRepository.findAll(10, 0)).containsExactly("backend", "java");
        assertThat(tagRepository.rename("backend", "spring")).isTrue();
        assertThat(tagRepository.exists("backend")).isFalse();
        assertThat(tagRepository.exists("spring")).isTrue();
        assertThat(tagRepository.delete("spring")).isTrue();
        assertThat(tagRepository.exists("spring")).isFalse();
    }

    @Test
    void updateLastUpdated_changesStoredValue() {
        long chatId = 1L;
        chatRepository.save(chatId);
        scrapperLinkRepository.add(chatId, createLink(List.of(), List.of()));

        ScrapperLink stored = scrapperLinkRepository
                .findByUrl(chatId, "https://github.com/user/repo")
                .orElseThrow();
        Instant updatedTime = FIXED_TIME.plusSeconds(3600);

        boolean updated = scrapperLinkRepository.updateLastUpdated(stored.getId(), updatedTime);

        assertThat(updated).isTrue();
        ScrapperLink reloaded = scrapperLinkRepository
                .findByUrl(chatId, "https://github.com/user/repo")
                .orElseThrow();
        assertThat(reloaded.getLastUpdated()).isEqualTo(updatedTime);
    }

    protected abstract String expectedImplementationMarker();

    private ScrapperLink createLink(List<String> tags, List<String> filters) {
        return new ScrapperLink(0L, "https://github.com/user/repo", tags, filters, FIXED_TIME, List.of());
    }
}
