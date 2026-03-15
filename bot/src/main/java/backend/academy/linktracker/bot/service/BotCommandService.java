package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.client.ScrapperClientException;
import backend.academy.linktracker.bot.dto.scrapper.AddLinkRequest;
import backend.academy.linktracker.bot.dto.scrapper.LinkResponse;
import backend.academy.linktracker.bot.dto.scrapper.ListLinksResponse;
import backend.academy.linktracker.bot.dto.scrapper.RemoveLinkRequest;
import backend.academy.linktracker.bot.model.BotState;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class BotCommandService {

    private static final Logger log = LoggerFactory.getLogger(BotCommandService.class);

    private static final String COMMAND_START = "/start";
    private static final String COMMAND_HELP = "/help";
    private static final String COMMAND_TRACK = "/track";
    private static final String COMMAND_UNTRACK = "/untrack";
    private static final String COMMAND_LIST = "/list";
    private static final String COMMAND_CANCEL = "/cancel";

    private static final String MESSAGE_WELCOME =
        "Добро пожаловать! Используйте /help, чтобы посмотреть доступные команды.";
    private static final String MESSAGE_HELP =
        """
            /track - начать отслеживание ссылки
            /untrack - прекратить отслеживание ссылки
            /list - показать отслеживаемые ссылки
            /list <tag> - показать ссылки по тегу
            /cancel - отменить текущую операцию""";

    private static final String MESSAGE_ENTER_TRACK_URL = "Введите ссылку для отслеживания:";
    private static final String MESSAGE_ENTER_UNTRACK_URL = "Введите ссылку для удаления:";
    private static final String MESSAGE_ENTER_TAGS = "Введите теги через запятую (или пустое сообщение) либо /cancel:";
    private static final String MESSAGE_LINK_ADDED = "Ссылка добавлена";
    private static final String MESSAGE_LINK_REMOVED = "Ссылка удалена";
    private static final String MESSAGE_LINK_NOT_FOUND = "Ссылка не найдена";
    private static final String MESSAGE_LINK_ALREADY_TRACKED = "Ссылка уже отслеживается";
    private static final String MESSAGE_INVALID_URL = "Некорректная ссылка";
    private static final String MESSAGE_NO_LINKS = "Список отслеживаемых ссылок пуст";
    private static final String MESSAGE_CANCELLED = "Операция отменена";
    private static final String MESSAGE_UNKNOWN_COMMAND =
        "Неизвестная команда. Воспользуйтесь /help, чтобы посмотреть список команд.";
    private static final String MESSAGE_SCRAPPER_UNAVAILABLE =
        "Сервис Scrapper недоступен. Попробуйте позже.";

    private static final List<String> EMPTY_FILTERS = Collections.emptyList();

    private final StateMachineService stateMachineService;
    private final ScrapperClient scrapperClient;

    public BotCommandService(StateMachineService stateMachineService, ScrapperClient scrapperClient) {
        this.stateMachineService = stateMachineService;
        this.scrapperClient = scrapperClient;
    }

    public void handle(TelegramBot telegramBot, Update update) {
        if (update == null || update.message() == null) {
            return;
        }

        Message message = update.message();
        if (message.text() == null) {
            return;
        }

        long chatId = message.chat().id();
        String text = message.text().trim();

        if (text.isBlank()) {
            return;
        }

        if (isCommand(text)) {
            String command = extractCommand(text);

            if (COMMAND_CANCEL.equals(command)) {
                handleCancel(telegramBot, chatId);
                return;
            }

            BotState previousState = stateMachineService.getState(chatId);
            if (previousState != BotState.NONE) {
                stateMachineService.clear(chatId);
                log.info("dialog_cancelled_by_new_command chatId={} previousState={} newCommand={}", chatId, previousState, command);
            }

            handleCommand(telegramBot, chatId, text);
            return;
        }

        handleStateMessage(telegramBot, chatId, text);
    }

    private void handleCommand(TelegramBot telegramBot, long chatId, String text) {
        String[] parts = text.split("\\s+", 2);
        String command = parts[0];
        String args = parts.length > 1 ? parts[1].trim() : "";

        log.info("command_received chatId={} command={} argsPresent={}", chatId, command, !args.isBlank());

        switch (command) {
            case COMMAND_START -> handleStart(telegramBot, chatId);
            case COMMAND_HELP -> sendMessage(telegramBot, chatId, MESSAGE_HELP);
            case COMMAND_TRACK -> {
                stateMachineService.startTrack(chatId);
                sendMessage(telegramBot, chatId, MESSAGE_ENTER_TRACK_URL);
            }
            case COMMAND_UNTRACK -> {
                stateMachineService.startUntrack(chatId);
                sendMessage(telegramBot, chatId, MESSAGE_ENTER_UNTRACK_URL);
            }
            case COMMAND_LIST -> handleListCommand(telegramBot, chatId, args);
            default -> sendMessage(telegramBot, chatId, MESSAGE_UNKNOWN_COMMAND);
        }
    }

    private void handleStart(TelegramBot telegramBot, long chatId) {
        try {
            scrapperClient.registerChat(chatId);
        } catch (ScrapperClientException exception) {
            log.warn(
                "scrapper_register_chat_failed chatId={} statusCode={} error={}",
                chatId,
                exception.getStatusCode(),
                exception.getMessage(),
                exception
            );
            sendMessage(telegramBot, chatId, MESSAGE_SCRAPPER_UNAVAILABLE);
        } catch (Exception exception) {
            log.warn("scrapper_register_chat_failed chatId={} error={}", chatId, exception.getMessage(), exception);
            sendMessage(telegramBot, chatId, MESSAGE_SCRAPPER_UNAVAILABLE);
        }

        sendMessage(telegramBot, chatId, MESSAGE_WELCOME);
    }

    private void handleListCommand(TelegramBot telegramBot, long chatId, String tagFilter) {
        if (ensureChatRegistered(telegramBot, chatId)) {
            return;
        }

        ListLinksResponse response;
        try {
            response = scrapperClient.getLinks(chatId);
        } catch (ScrapperClientException exception) {
            log.warn(
                "scrapper_get_links_failed chatId={} statusCode={} error={}",
                chatId,
                exception.getStatusCode(),
                exception.getMessage(),
                exception
            );
            sendMessage(telegramBot, chatId, MESSAGE_SCRAPPER_UNAVAILABLE);
            return;
        } catch (Exception exception) {
            log.warn("scrapper_get_links_failed chatId={} error={}", chatId, exception.getMessage(), exception);
            sendMessage(telegramBot, chatId, MESSAGE_SCRAPPER_UNAVAILABLE);
            return;
        }

        List<LinkResponse> links = response.links() == null ? List.of() : response.links();

        if (!tagFilter.isBlank()) {
            links = filterByTag(links, tagFilter);
        }

        if (links.isEmpty()) {
            sendMessage(telegramBot, chatId, MESSAGE_NO_LINKS);
            return;
        }

        sendMessage(telegramBot, chatId, formatLinksMessage(links));
    }

    private void handleStateMessage(TelegramBot telegramBot, long chatId, String text) {
        BotState state = stateMachineService.getState(chatId);

        switch (state) {
            case TRACK_WAIT_URL -> handleTrackUrlStep(telegramBot, chatId, text);
            case TRACK_WAIT_TAGS -> handleTrackTagsStep(telegramBot, chatId, text);
            case UNTRACK_WAIT_URL -> handleUntrackStep(telegramBot, chatId, text);
            default -> sendMessage(telegramBot, chatId, MESSAGE_UNKNOWN_COMMAND);
        }
    }

    private void handleTrackUrlStep(TelegramBot telegramBot, long chatId, String url) {
        if (isValidUrl(url)) {
            sendMessage(telegramBot, chatId, MESSAGE_INVALID_URL);
            return;
        }

        stateMachineService.setPendingUrl(chatId, url);
        sendMessage(telegramBot, chatId, MESSAGE_ENTER_TAGS);
    }

    private void handleTrackTagsStep(TelegramBot telegramBot, long chatId, String tagsLine) {
        String url = stateMachineService.getPendingUrl(chatId);
        if (url == null) {
            stateMachineService.clear(chatId);
            sendMessage(telegramBot, chatId, MESSAGE_UNKNOWN_COMMAND);
            return;
        }

        if (ensureChatRegistered(telegramBot, chatId)) {
            stateMachineService.clear(chatId);
            return;
        }

        List<String> tags = parseTags(tagsLine);
        AddLinkRequest request = new AddLinkRequest(url, tags, EMPTY_FILTERS);

        try {
            scrapperClient.addLink(chatId, request);
            sendMessage(telegramBot, chatId, MESSAGE_LINK_ADDED);
            log.info("link_tracked chatId={} url={} tagsCount={}", chatId, url, tags.size());
        } catch (ScrapperClientException exception) {
            int statusCode = exception.getStatusCode();
            if (statusCode == 409) {
                sendMessage(telegramBot, chatId, MESSAGE_LINK_ALREADY_TRACKED);
                log.info("link_already_tracked chatId={} url={}", chatId, url);
            } else {
                sendMessage(telegramBot, chatId, MESSAGE_SCRAPPER_UNAVAILABLE);
                log.warn(
                    "scrapper_add_link_failed chatId={} url={} statusCode={} error={}",
                    chatId,
                    url,
                    statusCode,
                    exception.getMessage(),
                    exception
                );
            }
        } catch (Exception exception) {
            sendMessage(telegramBot, chatId, MESSAGE_SCRAPPER_UNAVAILABLE);
            log.warn("scrapper_add_link_failed chatId={} url={} error={}", chatId, url, exception.getMessage(), exception);
        } finally {
            stateMachineService.clear(chatId);
        }
    }

    private void handleUntrackStep(TelegramBot telegramBot, long chatId, String url) {
        if (isValidUrl(url)) {
            stateMachineService.clear(chatId);
            sendMessage(telegramBot, chatId, MESSAGE_INVALID_URL);
            return;
        }

        if (ensureChatRegistered(telegramBot, chatId)) {
            stateMachineService.clear(chatId);
            return;
        }

        RemoveLinkRequest request = new RemoveLinkRequest(url);

        try {
            scrapperClient.removeLink(chatId, request);
            sendMessage(telegramBot, chatId, MESSAGE_LINK_REMOVED);
            log.info("link_untracked chatId={} url={}", chatId, url);
        } catch (ScrapperClientException exception) {
            int statusCode = exception.getStatusCode();
            if (statusCode == 404) {
                sendMessage(telegramBot, chatId, MESSAGE_LINK_NOT_FOUND);
                log.info("link_untrack_not_found chatId={} url={}", chatId, url);
            } else {
                sendMessage(telegramBot, chatId, MESSAGE_SCRAPPER_UNAVAILABLE);
                log.warn(
                    "scrapper_remove_link_failed chatId={} url={} statusCode={} error={}",
                    chatId,
                    url,
                    statusCode,
                    exception.getMessage(),
                    exception
                );
            }
        } catch (Exception exception) {
            sendMessage(telegramBot, chatId, MESSAGE_SCRAPPER_UNAVAILABLE);
            log.warn("scrapper_remove_link_failed chatId={} url={} error={}", chatId, url, exception.getMessage(), exception);
        } finally {
            stateMachineService.clear(chatId);
        }
    }

    private void handleCancel(TelegramBot telegramBot, long chatId) {
        stateMachineService.clear(chatId);
        sendMessage(telegramBot, chatId, MESSAGE_CANCELLED);
    }

    private boolean ensureChatRegistered(TelegramBot telegramBot, long chatId) {
        try {
            scrapperClient.registerChat(chatId);
            return false;
        } catch (ScrapperClientException exception) {
            log.warn(
                "scrapper_register_chat_failed chatId={} statusCode={} error={}",
                chatId,
                exception.getStatusCode(),
                exception.getMessage(),
                exception
            );
            sendMessage(telegramBot, chatId, MESSAGE_SCRAPPER_UNAVAILABLE);
            return true;
        } catch (Exception exception) {
            log.warn("scrapper_register_chat_failed chatId={} error={}", chatId, exception.getMessage(), exception);
            sendMessage(telegramBot, chatId, MESSAGE_SCRAPPER_UNAVAILABLE);
            return true;
        }
    }

    private String formatLinksMessage(List<LinkResponse> links) {
        StringBuilder builder = new StringBuilder("Ваши ссылки:\n");
        for (LinkResponse link : links) {
            builder.append(link.url());

            List<String> tags = link.tags() == null ? List.of() : link.tags();
            if (!tags.isEmpty()) {
                builder.append(" | теги: ").append(String.join(", ", tags));
            }

            builder.append('\n');
        }
        return builder.toString();
    }

    private List<LinkResponse> filterByTag(List<LinkResponse> links, String tagFilter) {
        String normalized = tagFilter.trim().toLowerCase(Locale.ROOT);
        List<LinkResponse> result = new ArrayList<>();

        for (LinkResponse link : links) {
            List<String> tags = link.tags() == null ? List.of() : link.tags();
            for (String tag : tags) {
                if (tag != null && tag.toLowerCase(Locale.ROOT).equals(normalized)) {
                    result.add(link);
                    break;
                }
            }
        }

        return result;
    }

    private void sendMessage(TelegramBot telegramBot, long chatId, String text) {
        telegramBot.execute(new SendMessage(chatId, text));
    }

    private boolean isCommand(String text) {
        return text.startsWith("/");
    }

    private String extractCommand(String text) {
        String[] parts = text.split("\\s+", 2);
        return parts[0];
    }

    private boolean isValidUrl(String value) {
        try {
            URI uri = URI.create(value);
            String scheme = uri.getScheme();
            return !"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme);
        } catch (Exception exception) {
            return true;
        }
    }

    private List<String> parseTags(String rawTags) {
        if (rawTags == null || rawTags.isBlank()) {
            return List.of();
        }

        List<String> result = new ArrayList<>();
        String[] splitTags = rawTags.split(",");
        for (String splitTag : splitTags) {
            String trimmedTag = splitTag.trim();
            if (!trimmedTag.isEmpty()) {
                result.add(trimmedTag);
            }
        }
        return result;
    }
}
