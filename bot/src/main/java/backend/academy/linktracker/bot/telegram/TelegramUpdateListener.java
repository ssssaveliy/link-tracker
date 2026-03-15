package backend.academy.linktracker.bot.telegram;

import backend.academy.linktracker.bot.service.BotCommandService;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Update;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class TelegramUpdateListener implements UpdatesListener {

    private static final Logger log = LoggerFactory.getLogger(TelegramUpdateListener.class);

    private final TelegramBot telegramBot;
    private final BotCommandService botCommandService;

    public TelegramUpdateListener(TelegramBot telegramBot, BotCommandService botCommandService) {
        this.telegramBot = telegramBot;
        this.botCommandService = botCommandService;

        this.telegramBot.setUpdatesListener(this);
    }

    @Override
    public int process(List<Update> updates) {
        for (Update update : updates) {
            try {
                botCommandService.handle(telegramBot, update);
            } catch (Exception exception) {
                Integer updateId = update == null ? null : update.updateId();
                log.warn("telegram_update_processing_failed updateId={} error={}", updateId, exception.getMessage(), exception);
            }
        }
        return UpdatesListener.CONFIRMED_UPDATES_ALL;
    }
}
