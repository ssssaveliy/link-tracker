package backend.academy.linktracker.bot.model;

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

    public BotState getState() {
        return state;
    }

    public void setState(BotState state) {
        this.state = state;
    }

    public String getPendingUrl() {
        return pendingUrl;
    }

    public void setPendingUrl(String pendingUrl) {
        this.pendingUrl = pendingUrl;
    }
}
