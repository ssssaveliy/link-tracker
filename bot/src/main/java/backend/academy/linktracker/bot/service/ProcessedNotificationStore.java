package backend.academy.linktracker.bot.service;

public interface ProcessedNotificationStore {
    boolean isDelivered(String eventId, long chatId);

    void markDelivered(String eventId, long chatId);

    void markFailed(String eventId, long chatId, String errorMessage);
}
