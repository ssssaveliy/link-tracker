package backend.academy.linktracker.bot.service;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class TelegramDeliveryService {

    private static final Logger log = LoggerFactory.getLogger(TelegramDeliveryService.class);

    private final TelegramBot telegramBot;

    public TelegramDeliveryService(TelegramBot telegramBot) {
        this.telegramBot = telegramBot;
    }

    public void deliver(long chatId, String message, String url) {
        try {
            telegramBot.execute(new SendMessage(chatId, message));
            log.info("update_delivered chatId={} url={}", chatId, url);
        } catch (Exception exception) {
            throw new NotificationProcessingException("Telegram delivery failed for chatId=" + chatId, exception);
        }
    }
}
