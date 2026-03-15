package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.model.ScrapperLink;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryScrapperLinkRepository implements ScrapperLinkRepository {

    private static final Logger log = LoggerFactory.getLogger(InMemoryScrapperLinkRepository.class);

    private static final List<String> EMPTY_STRING_LIST = List.of();
    private static final List<Long> EMPTY_LONG_LIST = List.of();

    private final ConcurrentHashMap<String, ScrapperLink> globalLinksByUrl;

    private final ConcurrentHashMap<Long, ConcurrentHashMap<String, Subscription>> subscriptionsByChat;

    private final ConcurrentHashMap<String, Set<Long>> chatIdsByUrl;

    private final ConcurrentHashMap<Long, String> urlById;

    private final AtomicLong idSequence;

    public InMemoryScrapperLinkRepository() {
        this.globalLinksByUrl = new ConcurrentHashMap<>();
        this.subscriptionsByChat = new ConcurrentHashMap<>();
        this.chatIdsByUrl = new ConcurrentHashMap<>();
        this.urlById = new ConcurrentHashMap<>();
        this.idSequence = new AtomicLong(0);
    }

    @Override
    public void add(long chatId, ScrapperLink link) {
        if (link == null || link.getUrl() == null || link.getUrl().isBlank()) {
            throw new IllegalArgumentException("Link url must not be blank");
        }

        String url = link.getUrl();

        ScrapperLink global = globalLinksByUrl.computeIfAbsent(url, ignored -> createGlobalLink(url, link.getLastUpdated()));

        Instant incomingLastUpdated = link.getLastUpdated();
        if (global.getLastUpdated() == null && incomingLastUpdated != null) {
            global.setLastUpdated(incomingLastUpdated);
        }

        Subscription subscription = new Subscription(safeStringList(link.getTags()), safeStringList(link.getFilters()));
        subscriptionsByChat
            .computeIfAbsent(chatId, ignored -> new ConcurrentHashMap<>())
            .put(url, subscription);

        chatIdsByUrl
            .computeIfAbsent(url, ignored -> ConcurrentHashMap.newKeySet())
            .add(chatId);

        refreshGlobalChatIds(url);

        log.info("event=subscription_added chatId={} url={} linkId={}", chatId, url, global.getId());
    }

    @Override
    public boolean remove(long chatId, String url) {
        if (url == null || url.isBlank()) {
            return false;
        }

        ConcurrentHashMap<String, Subscription> chatSubscriptions = subscriptionsByChat.get(chatId);
        if (chatSubscriptions == null || chatSubscriptions.remove(url) == null) {
            return false;
        }

        if (chatSubscriptions.isEmpty()) {
            subscriptionsByChat.remove(chatId);
        }

        Set<Long> chatIds = chatIdsByUrl.get(url);
        if (chatIds != null) {
            chatIds.remove(chatId);

            if (chatIds.isEmpty()) {
                chatIdsByUrl.remove(url);

                ScrapperLink removedGlobal = globalLinksByUrl.remove(url);
                if (removedGlobal != null) {
                    urlById.remove(removedGlobal.getId());
                }

                log.info("event=global_link_removed url={}", url);
                return true;
            }
        }

        refreshGlobalChatIds(url);

        log.info("event=subscription_removed chatId={} url={}", chatId, url);
        return true;
    }

    @Override
    public boolean exists(long chatId, String url) {
        if (url == null || url.isBlank()) {
            return false;
        }
        Map<String, Subscription> subs = subscriptionsByChat.get(chatId);
        return subs != null && subs.containsKey(url);
    }

    @Override
    public List<ScrapperLink> findAll(long chatId) {
        Map<String, Subscription> subs = subscriptionsByChat.get(chatId);
        if (subs == null || subs.isEmpty()) {
            return List.of();
        }

        List<ScrapperLink> result = new ArrayList<>(subs.size());

        for (Map.Entry<String, Subscription> entry : subs.entrySet()) {
            String url = entry.getKey();
            Subscription subscription = entry.getValue();

            ScrapperLink global = globalLinksByUrl.get(url);
            if (global == null) {
                continue;
            }

            result.add(buildChatView(chatId, global, subscription));
        }

        return result;
    }

    @Override
    public List<ScrapperLink> findAllGlobal() {
        refreshAllGlobalChatIds();

        List<ScrapperLink> result = new ArrayList<>(globalLinksByUrl.size());
        for (ScrapperLink global : globalLinksByUrl.values()) {
            result.add(copyGlobal(global));
        }
        return result;
    }

    @Override
    public Optional<ScrapperLink> findByUrl(long chatId, String url) {
        if (url == null || url.isBlank()) {
            return Optional.empty();
        }

        Map<String, Subscription> subs = subscriptionsByChat.get(chatId);
        if (subs == null) {
            return Optional.empty();
        }

        Subscription subscription = subs.get(url);
        if (subscription == null) {
            return Optional.empty();
        }

        ScrapperLink global = globalLinksByUrl.get(url);
        if (global == null) {
            return Optional.empty();
        }

        return Optional.of(buildChatView(chatId, global, subscription));
    }

    @Override
    public void deleteAllForChat(long chatId) {
        Map<String, Subscription> subs = subscriptionsByChat.remove(chatId);
        if (subs == null || subs.isEmpty()) {
            return;
        }

        for (String url : subs.keySet()) {
            Set<Long> chatIds = chatIdsByUrl.get(url);
            if (chatIds == null) {
                continue;
            }

            chatIds.remove(chatId);

            if (chatIds.isEmpty()) {
                chatIdsByUrl.remove(url);

                ScrapperLink removedGlobal = globalLinksByUrl.remove(url);
                if (removedGlobal != null) {
                    urlById.remove(removedGlobal.getId());
                }

                log.info("event=global_link_removed_after_chat_delete url={}", url);
            } else {
                refreshGlobalChatIds(url);
            }
        }

        log.info("event=chat_subscriptions_deleted chatId={} urlsCount={}", chatId, subs.size());
    }

    @Override
    public boolean updateLastUpdated(long linkId, Instant lastUpdated) {
        if (linkId <= 0) {
            return false;
        }

        String url = urlById.get(linkId);
        if (url == null) {
            return false;
        }

        ScrapperLink global = globalLinksByUrl.get(url);
        if (global == null) {
            return false;
        }

        global.setLastUpdated(lastUpdated);
        log.info("event=last_updated_updated linkId={} url={} lastUpdated={}", linkId, url, lastUpdated);
        return true;
    }

    private ScrapperLink createGlobalLink(String url, Instant lastUpdated) {
        long id = idSequence.incrementAndGet();

        ScrapperLink link = new ScrapperLink(
            id,
            url,
            EMPTY_STRING_LIST,
            EMPTY_STRING_LIST,
            lastUpdated,
            EMPTY_LONG_LIST
        );

        urlById.put(id, url);

        log.info("event=global_link_created url={} linkId={}", url, id);
        return link;
    }

    private ScrapperLink buildChatView(long chatId, ScrapperLink global, Subscription subscription) {
        return new ScrapperLink(
            global.getId(),
            global.getUrl(),
            subscription.tags(),
            subscription.filters(),
            global.getLastUpdated(),
            List.of(chatId)
        );
    }

    private ScrapperLink copyGlobal(ScrapperLink global) {
        List<Long> chatIds = global.getChatIds() == null ? List.of() : new ArrayList<>(global.getChatIds());

        return new ScrapperLink(
            global.getId(),
            global.getUrl(),
            EMPTY_STRING_LIST,
            EMPTY_STRING_LIST,
            global.getLastUpdated(),
            chatIds
        );
    }

    private void refreshGlobalChatIds(String url) {
        ScrapperLink global = globalLinksByUrl.get(url);
        if (global == null) {
            return;
        }

        Set<Long> chatIds = chatIdsByUrl.get(url);
        if (chatIds == null || chatIds.isEmpty()) {
            global.setChatIds(EMPTY_LONG_LIST);
            return;
        }

        global.setChatIds(new ArrayList<>(chatIds));
    }

    private void refreshAllGlobalChatIds() {
        for (String url : globalLinksByUrl.keySet()) {
            refreshGlobalChatIds(url);
        }
    }

    private List<String> safeStringList(List<String> list) {
        if (list == null || list.isEmpty()) {
            return List.of();
        }
        return new ArrayList<>(list);
    }

    private record Subscription(List<String> tags, List<String> filters) {
    }
}
