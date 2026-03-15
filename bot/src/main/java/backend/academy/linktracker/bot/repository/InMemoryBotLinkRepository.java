package backend.academy.linktracker.bot.repository;

import backend.academy.linktracker.bot.model.TrackedLink;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryBotLinkRepository implements BotLinkRepository {

    private final ConcurrentHashMap<Long, List<TrackedLink>> storage;

    public InMemoryBotLinkRepository() {
        this.storage = new ConcurrentHashMap<>();
    }

    @Override
    public void add(long chatId, TrackedLink trackedLink) {
        storage.computeIfAbsent(chatId, key -> new ArrayList<>()).add(trackedLink);
    }

    @Override
    public boolean remove(long chatId, String url) {
        List<TrackedLink> links = storage.get(chatId);
        if (links == null) {
            return false;
        }
        return links.removeIf(link -> link.url().equals(url));
    }

    @Override
    public boolean exists(long chatId, String url) {
        return findByUrl(chatId, url).isPresent();
    }

    @Override
    public List<TrackedLink> findAll(long chatId) {
        List<TrackedLink> links = storage.get(chatId);
        if (links == null) {
            return List.of();
        }
        return new ArrayList<>(links);
    }

    @Override
    public List<TrackedLink> findByTag(long chatId, String tag) {
        List<TrackedLink> links = findAll(chatId);
        List<TrackedLink> result = new ArrayList<>();

        for (TrackedLink link : links) {
            if (link.tags().contains(tag)) {
                result.add(link);
            }
        }

        return result;
    }

    @Override
    public Optional<TrackedLink> findByUrl(long chatId, String url) {
        List<TrackedLink> links = storage.get(chatId);
        if (links == null) {
            return Optional.empty();
        }

        for (TrackedLink link : links) {
            if (link.url().equals(url)) {
                return Optional.of(link);
            }
        }

        return Optional.empty();
    }
}
