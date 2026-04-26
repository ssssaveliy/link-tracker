package backend.academy.linktracker.bot.service;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryProcessedNotificationStore implements ProcessedNotificationStore {

    private final Set<String> delivered = ConcurrentHashMap.newKeySet();
    private final ConcurrentHashMap<String, String> failures = new ConcurrentHashMap<>();

    @Override
    public boolean isDelivered(String eventId, long chatId) {
        return eventId != null && delivered.contains(key(eventId, chatId));
    }

    @Override
    public void markDelivered(String eventId, long chatId) {
        if (eventId != null) {
            delivered.add(key(eventId, chatId));
            failures.remove(key(eventId, chatId));
        }
    }

    @Override
    public void markFailed(String eventId, long chatId, String errorMessage) {
        if (eventId != null) {
            failures.put(key(eventId, chatId), errorMessage == null ? "" : errorMessage);
        }
    }

    private static String key(String eventId, long chatId) {
        return eventId + ":" + chatId;
    }
}
