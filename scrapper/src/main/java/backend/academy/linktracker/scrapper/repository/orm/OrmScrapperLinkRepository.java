package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.model.ScrapperLink;
import backend.academy.linktracker.scrapper.repository.ScrapperLinkRepository;
import backend.academy.linktracker.scrapper.repository.orm.entity.ChatEntity;
import backend.academy.linktracker.scrapper.repository.orm.entity.LinkEntity;
import backend.academy.linktracker.scrapper.repository.orm.entity.SubscriptionEntity;
import backend.academy.linktracker.scrapper.repository.orm.entity.TagEntity;
import backend.academy.linktracker.scrapper.repository.orm.jpa.ChatJpaRepository;
import backend.academy.linktracker.scrapper.repository.orm.jpa.LinkJpaRepository;
import backend.academy.linktracker.scrapper.repository.orm.jpa.SubscriptionJpaRepository;
import backend.academy.linktracker.scrapper.repository.orm.jpa.TagJpaRepository;
import backend.academy.linktracker.scrapper.repository.support.CollectionNormalizer;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@ConditionalOnProperty(prefix = "scrapper.storage", name = "access-type", havingValue = "ORM")
public class OrmScrapperLinkRepository implements ScrapperLinkRepository {

    private final ChatJpaRepository chatJpaRepository;
    private final LinkJpaRepository linkJpaRepository;
    private final SubscriptionJpaRepository subscriptionJpaRepository;
    private final TagJpaRepository tagJpaRepository;
    private final EntityManager entityManager;

    public OrmScrapperLinkRepository(
            ChatJpaRepository chatJpaRepository,
            LinkJpaRepository linkJpaRepository,
            SubscriptionJpaRepository subscriptionJpaRepository,
            TagJpaRepository tagJpaRepository,
            EntityManager entityManager) {
        this.chatJpaRepository = chatJpaRepository;
        this.linkJpaRepository = linkJpaRepository;
        this.subscriptionJpaRepository = subscriptionJpaRepository;
        this.tagJpaRepository = tagJpaRepository;
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public void add(long chatId, ScrapperLink link) {
        ChatEntity chatEntity = chatJpaRepository.getReferenceById(chatId);
        LinkEntity linkEntity = linkJpaRepository
                .findByUrl(link.getUrl())
                .orElseGet(() -> linkJpaRepository.save(new LinkEntity(link.getUrl(), link.getLastUpdated())));

        if (linkEntity.getLastUpdated() == null && link.getLastUpdated() != null) {
            linkEntity.setLastUpdated(link.getLastUpdated());
            linkJpaRepository.save(linkEntity);
        }

        SubscriptionEntity subscriptionEntity = new SubscriptionEntity(chatEntity, linkEntity);
        subscriptionEntity.setTags(resolveTags(link.getTags()));
        subscriptionEntity.setFilters(new LinkedHashSet<>(CollectionNormalizer.normalizeStrings(link.getFilters())));
        subscriptionJpaRepository.save(subscriptionEntity);
    }

    @Override
    @Transactional
    public boolean remove(long chatId, String url) {
        SubscriptionEntity subscriptionEntity = subscriptionJpaRepository
                .findDetailedByChatIdAndUrl(chatId, url)
                .orElse(null);
        if (subscriptionEntity == null) {
            return false;
        }

        subscriptionJpaRepository.delete(subscriptionEntity);
        subscriptionJpaRepository.flush();
        cleanupOrphans();
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean exists(long chatId, String url) {
        return subscriptionJpaRepository.existsByChatChatIdAndLinkUrl(chatId, url);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ScrapperLink> findAll(long chatId, int limit, int offset) {
        List<Long> subscriptionIds = entityManager
                .createQuery(
                        "select subscription.id from SubscriptionEntity subscription where subscription.chat.chatId = :chatId order by subscription.id",
                        Long.class)
                .setParameter("chatId", chatId)
                .setMaxResults(limit)
                .setFirstResult(offset)
                .getResultList();

        if (subscriptionIds.isEmpty()) {
            return List.of();
        }

        List<SubscriptionEntity> subscriptions = subscriptionJpaRepository.findDetailedByIds(subscriptionIds);
        Map<Long, SubscriptionEntity> subscriptionsById = new LinkedHashMap<>();
        for (SubscriptionEntity subscription : subscriptions) {
            subscriptionsById.put(subscription.getId(), subscription);
        }

        List<ScrapperLink> result = new ArrayList<>(subscriptionIds.size());
        for (Long subscriptionId : subscriptionIds) {
            SubscriptionEntity subscription = subscriptionsById.get(subscriptionId);
            if (subscription != null) {
                result.add(toChatLink(subscription));
            }
        }

        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ScrapperLink> findAllGlobal(int limit, int offset) {
        List<Long> linkIds = entityManager
                .createQuery("select link.id from LinkEntity link order by link.id", Long.class)
                .setMaxResults(limit)
                .setFirstResult(offset)
                .getResultList();

        if (linkIds.isEmpty()) {
            return List.of();
        }

        List<LinkEntity> links = linkJpaRepository.findAllById(linkIds);
        Map<Long, LinkEntity> linksById = new LinkedHashMap<>();
        for (LinkEntity link : links) {
            linksById.put(link.getId(), link);
        }

        Map<Long, List<Long>> chatIdsByLinkId = new LinkedHashMap<>();
        for (SubscriptionEntity subscription : subscriptionJpaRepository.findAllWithChatAndLinkByLinkIds(linkIds)) {
            Long linkId = subscription.getLink().getId();
            chatIdsByLinkId
                    .computeIfAbsent(linkId, ignored -> new ArrayList<>())
                    .add(subscription.getChat().getChatId());
        }

        List<ScrapperLink> result = new ArrayList<>(linkIds.size());
        for (Long linkId : linkIds) {
            LinkEntity link = linksById.get(linkId);
            if (link != null) {
                result.add(new ScrapperLink(
                        link.getId(),
                        link.getUrl(),
                        List.of(),
                        List.of(),
                        link.getLastUpdated(),
                        CollectionNormalizer.sortLongs(chatIdsByLinkId.getOrDefault(linkId, List.of()))));
            }
        }

        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ScrapperLink> findByUrl(long chatId, String url) {
        return subscriptionJpaRepository.findDetailedByChatIdAndUrl(chatId, url).map(this::toChatLink);
    }

    @Override
    @Transactional
    public void deleteAllForChat(long chatId) {
        subscriptionJpaRepository.deleteAllByChatId(chatId);
        subscriptionJpaRepository.flush();
        cleanupOrphans();
    }

    @Override
    @Transactional
    public boolean updateLastUpdated(long linkId, Instant lastUpdated) {
        LinkEntity linkEntity = linkJpaRepository.findById(linkId).orElse(null);
        if (linkEntity == null) {
            return false;
        }

        linkEntity.setLastUpdated(lastUpdated);
        linkJpaRepository.save(linkEntity);
        return true;
    }

    private Set<TagEntity> resolveTags(List<String> tags) {
        List<String> normalizedTags = CollectionNormalizer.normalizeStrings(tags);
        if (normalizedTags.isEmpty()) {
            return Set.of();
        }

        Map<String, TagEntity> tagsByName = new LinkedHashMap<>();
        for (TagEntity tagEntity : tagJpaRepository.findByNameIn(normalizedTags)) {
            tagsByName.put(tagEntity.getName(), tagEntity);
        }

        Set<TagEntity> result = new LinkedHashSet<>();
        for (String tagName : normalizedTags) {
            TagEntity tagEntity = tagsByName.get(tagName);
            if (tagEntity == null) {
                tagEntity = tagJpaRepository.save(new TagEntity(tagName));
                tagsByName.put(tagName, tagEntity);
            }
            result.add(tagEntity);
        }

        return result;
    }

    private ScrapperLink toChatLink(SubscriptionEntity subscription) {
        return new ScrapperLink(
                subscription.getLink().getId(),
                subscription.getLink().getUrl(),
                extractTagNames(subscription.getTags()),
                CollectionNormalizer.sortStrings(subscription.getFilters()),
                subscription.getLink().getLastUpdated(),
                List.of(subscription.getChat().getChatId()));
    }

    private List<String> extractTagNames(Collection<TagEntity> tags) {
        List<String> result = new ArrayList<>();
        for (TagEntity tag : tags) {
            result.add(tag.getName());
        }
        return CollectionNormalizer.sortStrings(result);
    }

    private void cleanupOrphans() {
        linkJpaRepository.deleteOrphans();
        tagJpaRepository.deleteUnused();
        entityManager.flush();
    }
}
