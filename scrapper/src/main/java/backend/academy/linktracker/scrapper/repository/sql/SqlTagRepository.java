package backend.academy.linktracker.scrapper.repository.sql;

import backend.academy.linktracker.scrapper.repository.TagRepository;
import java.util.List;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "scrapper.storage", name = "access-type", havingValue = "SQL", matchIfMissing = true)
public class SqlTagRepository implements TagRepository {

    private static final String TAG_NAME = "tagName";
    private static final String OLD_TAG_NAME = "oldTagName";
    private static final String NEW_TAG_NAME = "newTagName";
    private static final String LIMIT = "limit";
    private static final String OFFSET = "offset";

    private static final String INSERT_TAG_SQL = """
        INSERT INTO tags (name)
        VALUES (:tagName)
        ON CONFLICT (name) DO NOTHING
        """;

    private static final String DELETE_TAG_SQL = """
        DELETE FROM tags
        WHERE name = :tagName
        """;

    private static final String EXISTS_TAG_SQL = """
        SELECT EXISTS(
            SELECT 1
            FROM tags
            WHERE name = :tagName
        )
        """;

    private static final String RENAME_TAG_SQL = """
        UPDATE tags
        SET name = :newTagName
        WHERE name = :oldTagName
        """;

    private static final String FIND_TAGS_SQL = """
        SELECT name
        FROM tags
        ORDER BY name
        LIMIT :limit OFFSET :offset
        """;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public SqlTagRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void save(String tagName) {
        jdbcTemplate.update(INSERT_TAG_SQL, Map.of(TAG_NAME, tagName));
    }

    @Override
    public boolean delete(String tagName) {
        return jdbcTemplate.update(DELETE_TAG_SQL, Map.of(TAG_NAME, tagName)) > 0;
    }

    @Override
    public boolean exists(String tagName) {
        Boolean exists = jdbcTemplate.queryForObject(EXISTS_TAG_SQL, Map.of(TAG_NAME, tagName), Boolean.class);
        return Boolean.TRUE.equals(exists);
    }

    @Override
    public boolean rename(String oldTagName, String newTagName) {
        return jdbcTemplate.update(
            RENAME_TAG_SQL,
            Map.of(OLD_TAG_NAME, oldTagName, NEW_TAG_NAME, newTagName)
        ) > 0;
    }

    @Override
    public List<String> findAll(int limit, int offset) {
        return jdbcTemplate.query(
            FIND_TAGS_SQL,
            Map.of(LIMIT, limit, OFFSET, offset),
            (resultSet, rowNum) -> resultSet.getString("name")
        );
    }
}
