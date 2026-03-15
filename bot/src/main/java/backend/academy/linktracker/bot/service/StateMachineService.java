package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.model.BotState;
import backend.academy.linktracker.bot.model.UserTrackSession;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class StateMachineService {

    private final ConcurrentHashMap<Long, UserTrackSession> sessions;

    public StateMachineService() {
        this.sessions = new ConcurrentHashMap<>();
    }

    public BotState getState(long chatId) {
        return sessions.getOrDefault(chatId, new UserTrackSession()).getState();
    }

    public void startTrack(long chatId) {
        sessions.put(chatId, new UserTrackSession(BotState.TRACK_WAIT_URL, null));
    }

    public void startUntrack(long chatId) {
        sessions.put(chatId, new UserTrackSession(BotState.UNTRACK_WAIT_URL, null));
    }

    public void setPendingUrl(long chatId, String url) {
        UserTrackSession session = sessions.computeIfAbsent(chatId, key -> new UserTrackSession());
        session.setPendingUrl(url);
        session.setState(BotState.TRACK_WAIT_TAGS);
    }

    public String getPendingUrl(long chatId) {
        UserTrackSession session = sessions.get(chatId);
        if (session == null) {
            return null;
        }
        return session.getPendingUrl();
    }

    public void clear(long chatId) {
        sessions.remove(chatId);
    }
}
