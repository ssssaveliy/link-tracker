package backend.academy.linktracker.bot.controller;

import backend.academy.linktracker.bot.dto.LinkUpdate;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import jakarta.validation.Valid;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/updates")
public class UpdateController {

    private static final Logger log = LoggerFactory.getLogger(UpdateController.class);

    private static final String UPDATE_MESSAGE_PREFIX = "Обновление по ссылке: ";
    private static final String UPDATE_MESSAGE_DESCRIPTION_PREFIX = "\n";

    private final TelegramBot telegramBot;

    public UpdateController(TelegramBot telegramBot) {
        this.telegramBot = telegramBot;
    }

    @PostMapping
    public ResponseEntity<Void> handleUpdate(@Valid @RequestBody LinkUpdate update) {
        List<Long> chatIds = update.getTgChatIds();
        String message = formatUpdateMessage(update);

        log.info("update_received id={} url={} tgChatIdsCount={}", update.getId(), update.getUrl(), chatIds.size());

        for (Long chatId : chatIds) {
            try {
                telegramBot.execute(new SendMessage(chatId, message));
                log.info("update_delivered chatId={} url={}", chatId, update.getUrl());
            } catch (Exception exception) {
                log.warn("update_delivery_failed chatId={} url={} error={}", chatId, update.getUrl(), exception.getMessage(), exception);
            }
        }

        return ResponseEntity.ok().build();
    }

    private String formatUpdateMessage(LinkUpdate update) {
        StringBuilder builder = new StringBuilder(UPDATE_MESSAGE_PREFIX).append(update.getUrl());

        if (update.getDescription() != null && !update.getDescription().isBlank()) {
            builder.append(UPDATE_MESSAGE_DESCRIPTION_PREFIX).append(update.getDescription());
        }

        return builder.toString();
    }
}
