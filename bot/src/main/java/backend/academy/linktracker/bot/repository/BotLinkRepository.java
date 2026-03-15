package backend.academy.linktracker.bot.repository;

import backend.academy.linktracker.bot.model.TrackedLink;
import java.util.List;
import java.util.Optional;

public interface BotLinkRepository {

    void add(long chatId, TrackedLink trackedLink);

    boolean remove(long chatId, String url);

    boolean exists(long chatId, String url);

    List<TrackedLink> findAll(long chatId);

    List<TrackedLink> findByTag(long chatId, String tag);

    Optional<TrackedLink> findByUrl(long chatId, String url);
}
