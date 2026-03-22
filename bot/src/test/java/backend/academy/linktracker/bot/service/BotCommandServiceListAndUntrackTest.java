package backend.academy.linktracker.bot.service;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.bot.dto.scrapper.LinkResponse;
import backend.academy.linktracker.bot.dto.scrapper.ListLinksResponse;
import backend.academy.linktracker.bot.model.BotState;
import com.pengrad.telegrambot.model.Update;
import java.util.List;
import org.junit.jupiter.api.Test;

class BotCommandServiceListAndUntrackTest extends BotCommandServiceTestBase {

    private static final String MSG_ENTER_UNTRACK_URL = "Введите ссылку для удаления:";
    private static final String MSG_LINK_REMOVED = "Ссылка удалена";
    private static final String MSG_LINK_NOT_FOUND = "Ссылка не найдена";
    private static final String MSG_INVALID_URL = "Некорректная ссылка";
    private static final String MSG_NO_LINKS = "Список отслеживаемых ссылок пуст";
    private static final String MSG_UNKNOWN_COMMAND =
        "Неизвестная команда. Воспользуйтесь /help, чтобы посмотреть список команд.";

    @Test
    void listWithLinks_sendsFormattedListMessage() {
        long chatId = 200;

        var links = List.of(
            new LinkResponse(1L, "https://github.com/user1/repo1", List.of("work", "bug"), List.of()),
            new LinkResponse(2L, "https://stackoverflow.com/questions/1", List.of(), List.of())
        );
        fakeScrapperClient.givenGetLinksResponse(new ListLinksResponse(links, links.size()));

        List<Update> updates = telegramUpdates(chatId, "/list");

        handle(updates.getFirst());

        assertThat(fakeScrapperClient.getRegisterCalls()).hasSize(1);
        assertThat(fakeScrapperClient.getGetLinksCalls()).hasSize(1);

        assertThat(sentTelegramTexts()).hasSize(1);
        String message = sentTelegramTexts().getFirst();

        assertThat(message).startsWith("Ваши ссылки:\n");
        assertThat(message).contains("https://github.com/user1/repo1");
        assertThat(message).contains("теги: work, bug");
        assertThat(message).contains("https://stackoverflow.com/questions/1");
    }

    @Test
    void listEmpty_sendsNoLinksMessage() {
        long chatId = 201;
        fakeScrapperClient.givenGetLinksResponse(new ListLinksResponse(List.of(), 0));

        List<Update> updates = telegramUpdates(chatId, "/list");

        handle(updates.getFirst());

        assertThat(sentTelegramTexts()).containsExactly(MSG_NO_LINKS);
    }

    @Test
    void listWithTagFilter_filtersByTag() {
        long chatId = 202;

        var links = List.of(
            new LinkResponse(1L, "https://github.com/user1/repo1", List.of("work", "bug"), List.of()),
            new LinkResponse(2L, "https://github.com/user2/repo2", List.of("docs"), List.of())
        );
        fakeScrapperClient.givenGetLinksResponse(new ListLinksResponse(links, links.size()));

        List<Update> updates = telegramUpdates(chatId, "/list bug");

        handle(updates.getFirst());

        assertThat(sentTelegramTexts()).hasSize(1);
        String message = sentTelegramTexts().getFirst();

        assertThat(message).contains("https://github.com/user1/repo1");
        assertThat(message).doesNotContain("https://github.com/user2/repo2");
    }

    @Test
    void untrackSuccess_removesLinkAndClearsState() {
        long chatId = 203;
        String url = "https://github.com/user/repo";

        List<Update> updates = telegramUpdates(chatId, "/untrack", url);

        handle(updates.get(0));
        assertThat(state(chatId)).isEqualTo(BotState.UNTRACK_WAIT_URL);

        handle(updates.get(1));

        assertThat(state(chatId)).isEqualTo(BotState.NONE);
        assertThat(fakeScrapperClient.getRegisterCalls()).hasSize(1);
        assertThat(fakeScrapperClient.getRemoveCalls()).hasSize(1);

        assertThat(sentTelegramTexts()).containsExactly(
            MSG_ENTER_UNTRACK_URL,
            MSG_LINK_REMOVED
        );
    }

    @Test
    void untrackNotFound_sendsNotFoundMessage() {
        long chatId = 204;
        String url = "https://github.com/user/repo";

        fakeScrapperClient.givenRemoveLinkException(scrapperError(404, "not found"));

        List<Update> updates = telegramUpdates(chatId, "/untrack", url);

        handle(updates.get(0));
        handle(updates.get(1));

        assertThat(state(chatId)).isEqualTo(BotState.NONE);
        assertThat(sentTelegramTexts()).containsExactly(
            MSG_ENTER_UNTRACK_URL,
            MSG_LINK_NOT_FOUND
        );
    }

    @Test
    void untrackInvalidUrl_sendsInvalidUrlAndClearsState() {
        long chatId = 205;
        List<Update> updates = telegramUpdates(chatId, "/untrack", "tbank://github.com/user/repo");

        handle(updates.get(0));
        handle(updates.get(1));

        assertThat(state(chatId)).isEqualTo(BotState.NONE);
        assertThat(fakeScrapperClient.getRegisterCalls()).isEmpty();
        assertThat(fakeScrapperClient.getRemoveCalls()).isEmpty();

        assertThat(sentTelegramTexts()).containsExactly(
            MSG_ENTER_UNTRACK_URL,
            MSG_INVALID_URL
        );
    }

    @Test
    void unknownCommand_sendsUnknownCommandNotification() {
        long chatId = 206;
        List<Update> updates = telegramUpdates(chatId, "/what");

        handle(updates.getFirst());

        assertThat(sentTelegramTexts()).containsExactly(MSG_UNKNOWN_COMMAND);
        assertThat(fakeScrapperClient.getRegisterCalls()).isEmpty();
    }

    @Test
    void plainTextWithoutActiveDialogue_isTreatedAsUnknownCommand() {
        long chatId = 207;
        List<Update> updates = telegramUpdates(chatId, "hello");

        handle(updates.getFirst());

        assertThat(sentTelegramTexts()).containsExactly(MSG_UNKNOWN_COMMAND);
        assertThat(fakeScrapperClient.getRegisterCalls()).isEmpty();
    }
}
