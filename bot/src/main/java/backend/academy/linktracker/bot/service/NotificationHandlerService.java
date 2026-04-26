package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.dto.LinkUpdate;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class NotificationHandlerService {

    private static final Logger log = LoggerFactory.getLogger(NotificationHandlerService.class);
    private static final String UPDATE_MESSAGE_PREFIX = "Обновление по ссылке: ";
    private static final String UPDATE_MESSAGE_DESCRIPTION_PREFIX = "\n";

    private final TelegramDeliveryService telegramDeliveryService;
    private final ProcessedNotificationStore processedNotificationStore;

    public NotificationHandlerService(
            TelegramDeliveryService telegramDeliveryService, ProcessedNotificationStore processedNotificationStore) {
        this.telegramDeliveryService = telegramDeliveryService;
        this.processedNotificationStore = processedNotificationStore;
    }

    public void handle(LinkUpdate update, String eventId) {
        validate(update);

        List<Long> chatIds = update.getTgChatIds();
        String message = formatUpdateMessage(update);
        log.info(
                "update_received id={} eventId={} url={} tgChatIdsCount={}",
                update.getId(),
                eventId,
                update.getUrl(),
                chatIds.size());

        RuntimeException lastFailure = null;
        for (Long chatId : chatIds) {
            if (eventId != null && processedNotificationStore.isDelivered(eventId, chatId)) {
                log.info("update_duplicate_skipped eventId={} chatId={} url={}", eventId, chatId, update.getUrl());
                continue;
            }
            try {
                telegramDeliveryService.deliver(chatId, message, update.getUrl());
                processedNotificationStore.markDelivered(eventId, chatId);
            } catch (NotificationProcessingException exception) {
                processedNotificationStore.markFailed(eventId, chatId, exception.getMessage());
                lastFailure = exception;
                log.warn(
                        "update_delivery_failed eventId={} chatId={} url={}",
                        eventId,
                        chatId,
                        update.getUrl(),
                        exception);
            }
        }

        if (lastFailure != null) {
            throw lastFailure;
        }
    }

    private static void validate(LinkUpdate update) {
        if (update == null) {
            throw new NotificationValidationException("notification must not be null");
        }
        if (update.getId() <= 0) {
            throw new NotificationValidationException("id must be positive");
        }
        if (update.getUrl() == null
                || update.getUrl().isBlank()
                || !update.getUrl().matches("^https?://.+")) {
            throw new NotificationValidationException("url must start with http:// or https://");
        }
        if (update.getTgChatIds() == null || update.getTgChatIds().isEmpty()) {
            throw new NotificationValidationException("tgChatIds must not be empty");
        }
        for (Long chatId : update.getTgChatIds()) {
            if (chatId == null || chatId <= 0) {
                throw new NotificationValidationException("tgChatId must be positive");
            }
        }
    }

    private static String formatUpdateMessage(LinkUpdate update) {
        StringBuilder builder = new StringBuilder(UPDATE_MESSAGE_PREFIX).append(update.getUrl());
        if (update.getDescription() != null && !update.getDescription().isBlank()) {
            builder.append(UPDATE_MESSAGE_DESCRIPTION_PREFIX).append(update.getDescription());
        }
        return builder.toString();
    }
}
