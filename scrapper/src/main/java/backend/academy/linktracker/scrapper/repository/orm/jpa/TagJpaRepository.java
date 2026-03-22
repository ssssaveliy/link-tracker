package backend.academy.linktracker.scrapper.repository.orm.jpa;

import backend.academy.linktracker.scrapper.repository.orm.entity.TagEntity;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TagJpaRepository extends JpaRepository<TagEntity, Long> {

    boolean existsByName(String name);

    List<TagEntity> findByNameIn(Collection<String> names);

    List<TagEntity> findAllByOrderByNameAsc(Pageable pageable);

    @Modifying
    int deleteByName(String name);

    @Modifying
    @Query("""
        update TagEntity tag
        set tag.name = :newName
        where tag.name = :oldName
        """)
    int rename(@Param("oldName") String oldName, @Param("newName") String newName);

    @Modifying
    @Query("""
        delete from TagEntity tag
        where not exists (
            select 1
            from SubscriptionEntity subscription
            join subscription.tags subscriptionTag
            where subscriptionTag = tag
        )
        """)
    int deleteUnused();
}
