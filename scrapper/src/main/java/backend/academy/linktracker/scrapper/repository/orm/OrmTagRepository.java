package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.repository.TagRepository;
import backend.academy.linktracker.scrapper.repository.orm.entity.TagEntity;
import backend.academy.linktracker.scrapper.repository.orm.jpa.TagJpaRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "scrapper.storage", name = "access-type", havingValue = "ORM")
public class OrmTagRepository implements TagRepository {

    private final TagJpaRepository tagJpaRepository;

    public OrmTagRepository(TagJpaRepository tagJpaRepository, EntityManager entityManager) {
        this.tagJpaRepository = tagJpaRepository;
    }

    @Override
    @Transactional
    public void save(String tagName) {
        if (!tagJpaRepository.existsByName(tagName)) {
            tagJpaRepository.save(new TagEntity(tagName));
        }
    }

    @Override
    @Transactional
    public boolean delete(String tagName) {
        return tagJpaRepository.deleteByName(tagName) > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean exists(String tagName) {
        return tagJpaRepository.existsByName(tagName);
    }

    @Override
    @Transactional
    public boolean rename(String oldTagName, String newTagName) {
        return tagJpaRepository.rename(oldTagName, newTagName) > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> findAll(int limit, int offset) {
        int page = offset / limit;
        return tagJpaRepository.findAllByOrderByNameAsc(PageRequest.of(page, limit))
            .stream()
            .map(TagEntity::getName)
            .toList();
    }
}
