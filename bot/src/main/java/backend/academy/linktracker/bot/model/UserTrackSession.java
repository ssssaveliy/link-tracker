package backend.academy.linktracker.bot.model;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class UserTrackSession {

    private BotState state;
    private String pendingUrl;

    public UserTrackSession() {
        this.state = BotState.NONE;
        this.pendingUrl = null;
    }

    public UserTrackSession(BotState state, String pendingUrl) {
        this.state = state;
        this.pendingUrl = pendingUrl;
    }

}
