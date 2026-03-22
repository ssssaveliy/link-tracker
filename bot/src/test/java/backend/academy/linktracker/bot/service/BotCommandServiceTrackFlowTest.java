package backend.academy.linktracker.bot.service;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.bot.dto.scrapper.AddLinkRequest;
import backend.academy.linktracker.bot.model.BotState;
import backend.academy.linktracker.bot.support.FakeScrapperClient;
import com.pengrad.telegrambot.model.Update;
import java.util.List;
import org.junit.jupiter.api.Test;

class BotCommandServiceTrackFlowTest extends BotCommandServiceTestBase {

    private static final String MSG_ENTER_TRACK_URL = "Введите ссылку для отслеживания:";
    private static final String MSG_ENTER_TAGS =
        "Введите теги через запятую (или пустое сообщение) либо /cancel:";
    private static final String MSG_LINK_ADDED = "Ссылка добавлена";
    private static final String MSG_LINK_ALREADY_TRACKED = "Ссылка уже отслеживается";
    private static final String MSG_INVALID_URL = "Некорректная ссылка";
    private static final String MSG_CANCELLED = "Операция отменена";
    private static final String MSG_NO_LINKS = "Список отслеживаемых ссылок пуст";

    @Test
    void trackDialogue_success_addsLinkAndSendsExpectedMessages() {
        long chatId = 100;
        String url = "https://github.com/user/repo";
        String tagsLine = "работа, баг";

        List<Update> updates = telegramUpdates(chatId, "/track", url, tagsLine);

        handle(updates.get(0));
        assertThat(state(chatId)).isEqualTo(BotState.TRACK_WAIT_URL);

        handle(updates.get(1));
        assertThat(state(chatId)).isEqualTo(BotState.TRACK_WAIT_TAGS);
        assertThat(stateMachineService.getPendingUrl(chatId)).isEqualTo(url);

        handle(updates.get(2));
        assertThat(state(chatId)).isEqualTo(BotState.NONE);

        assertThat(fakeScrapperClient.getRegisterCalls())
            .hasSize(1)
            .first()
            .returns(chatId, FakeScrapperClient.RegisterCall::chatId);

        assertThat(fakeScrapperClient.getAddCalls()).hasSize(1);
        var addCall = fakeScrapperClient.getAddCalls().getFirst();

        assertThat(addCall.chatId()).isEqualTo(chatId);
        AddLinkRequest request = addCall.request();
        assertThat(request.link()).isEqualTo(url);
        assertThat(request.tags()).containsExactly("работа", "баг");
        assertThat(request.filters()).isEmpty();

        assertThat(sentTelegramTexts()).containsExactly(
            MSG_ENTER_TRACK_URL,
            MSG_ENTER_TAGS,
            MSG_LINK_ADDED
        );
    }

    @Test
    void trackDialogue_invalidUrl_doesNotCallScrapperAndKeepsWaitingForUrl() {
        long chatId = 101;

        List<Update> updates = telegramUpdates(chatId, "/track", "tbank://github.com/user/repo");

        handle(updates.get(0));
        handle(updates.get(1));

        assertThat(state(chatId)).isEqualTo(BotState.TRACK_WAIT_URL);
        assertThat(fakeScrapperClient.getRegisterCalls()).isEmpty();
        assertThat(fakeScrapperClient.getAddCalls()).isEmpty();

        assertThat(sentTelegramTexts()).containsExactly(
            MSG_ENTER_TRACK_URL,
            MSG_INVALID_URL
        );
    }

    @Test
    void trackDialogue_alreadyTrackedLink_sendsConflictMessageAndClearsState() {
        long chatId = 102;
        String url = "https://github.com/user/repo";

        fakeScrapperClient.givenAddLinkException(scrapperError(409, "conflict"));

        List<Update> updates = telegramUpdates(chatId, "/track", url, "a");

        handle(updates.get(0));
        handle(updates.get(1));
        handle(updates.get(2));

        assertThat(state(chatId)).isEqualTo(BotState.NONE);

        assertThat(fakeScrapperClient.getRegisterCalls()).hasSize(1);
        assertThat(fakeScrapperClient.getAddCalls()).hasSize(1);

        assertThat(sentTelegramTexts()).containsExactly(
            MSG_ENTER_TRACK_URL,
            MSG_ENTER_TAGS,
            MSG_LINK_ALREADY_TRACKED
        );
    }

    @Test
    void cancelCommand_clearsTrackDialogue() {
        long chatId = 103;

        List<Update> updates = telegramUpdates(chatId, "/track", "/cancel");

        handle(updates.get(0));
        assertThat(state(chatId)).isEqualTo(BotState.TRACK_WAIT_URL);

        handle(updates.get(1));

        assertThat(state(chatId)).isEqualTo(BotState.NONE);
        assertThat(fakeScrapperClient.getRegisterCalls()).isEmpty();
        assertThat(fakeScrapperClient.getAddCalls()).isEmpty();

        assertThat(sentTelegramTexts()).containsExactly(
            MSG_ENTER_TRACK_URL,
            MSG_CANCELLED
        );
    }

    @Test
    void newCommandDuringTrack_cancelsDialogueAndProcessesNewCommand() {
        long chatId = 104;

        fakeScrapperClient.givenGetLinksResponse(
            new backend.academy.linktracker.bot.dto.scrapper.ListLinksResponse(List.of(), 0)
        );

        List<Update> updates = telegramUpdates(chatId, "/track", "/list");

        handle(updates.get(0));
        assertThat(state(chatId)).isEqualTo(BotState.TRACK_WAIT_URL);

        handle(updates.get(1));

        assertThat(state(chatId)).isEqualTo(BotState.NONE);

        assertThat(fakeScrapperClient.getRegisterCalls()).hasSize(1);
        assertThat(fakeScrapperClient.getGetLinksCalls()).hasSize(1);

        assertThat(sentTelegramTexts()).containsExactly(
            MSG_ENTER_TRACK_URL,
            MSG_NO_LINKS
        );
    }
}
