package backend.academy.linktracker.scrapper.repository.orm.jpa;

import backend.academy.linktracker.scrapper.repository.orm.entity.SubscriptionEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SubscriptionJpaRepository extends JpaRepository<SubscriptionEntity, Long> {

    boolean existsByChatChatIdAndLinkUrl(Long chatId, String url);

    @Query("""
        select distinct subscription
        from SubscriptionEntity subscription
        join fetch subscription.link link
        left join fetch subscription.tags tags
        left join fetch subscription.filters filters
        where subscription.id in :ids
        """)
    List<SubscriptionEntity> findDetailedByIds(@Param("ids") Collection<Long> ids);

    @Query("""
        select distinct subscription
        from SubscriptionEntity subscription
        join fetch subscription.link link
        left join fetch subscription.tags tags
        left join fetch subscription.filters filters
        where subscription.chat.chatId = :chatId
          and link.url = :url
        """)
    Optional<SubscriptionEntity> findDetailedByChatIdAndUrl(@Param("chatId") Long chatId, @Param("url") String url);

    @Query("""
        select subscription
        from SubscriptionEntity subscription
        join fetch subscription.chat chat
        join fetch subscription.link link
        where link.id in :linkIds
        order by subscription.id
        """)
    List<SubscriptionEntity> findAllWithChatAndLinkByLinkIds(@Param("linkIds") Collection<Long> linkIds);

    @Modifying
    @Query("delete from SubscriptionEntity subscription where subscription.chat.chatId = :chatId")
    int deleteAllByChatId(@Param("chatId") Long chatId);
}
