package backend.academy.linktracker.bot.model;

public enum BotState {
    NONE,
    TRACK_WAIT_URL,
    TRACK_WAIT_TAGS,
    UNTRACK_WAIT_URL
}
