package backend.academy.linktracker.scrapper.repository.sql;

import backend.academy.linktracker.scrapper.model.ScrapperLink;
import backend.academy.linktracker.scrapper.repository.ScrapperLinkRepository;
import backend.academy.linktracker.scrapper.repository.support.CollectionNormalizer;
import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "scrapper.storage", name = "access-type", havingValue = "SQL", matchIfMissing = true)
public class SqlScrapperLinkRepository implements ScrapperLinkRepository {

    private static final String CHAT_ID = "chatId";
    private static final String URL = "url";
    private static final String LINK_ID = "linkId";
    private static final String LAST_UPDATED = "lastUpdated";
    private static final String LIMIT = "limit";
    private static final String OFFSET = "offset";
    private static final String SUBSCRIPTION_ID = "subscriptionId";
    private static final String SUBSCRIPTION_IDS = "subscriptionIds";
    private static final String TAG_NAME = "tagName";
    private static final String FILTER_VALUE = "filterValue";

    private static final String UPSERT_LINK_SQL = """
        INSERT INTO links (url, last_updated)
        VALUES (:url, :lastUpdated)
        ON CONFLICT (url) DO NOTHING
        """;

    private static final String FIND_LINK_ID_BY_URL_SQL = """
        SELECT id
        FROM links
        WHERE url = :url
        """;

    private static final String INSERT_SUBSCRIPTION_SQL = """
        INSERT INTO subscriptions (chat_id, link_id)
        VALUES (:chatId, :linkId)
        RETURNING id
        """;

    private static final String INSERT_TAG_SQL = """
        INSERT INTO tags (name)
        VALUES (:tagName)
        ON CONFLICT (name) DO NOTHING
        """;

    private static final String INSERT_SUBSCRIPTION_TAG_SQL = """
        INSERT INTO subscription_tags (subscription_id, tag_id)
        SELECT :subscriptionId, tags.id
        FROM tags
        WHERE tags.name = :tagName
        ON CONFLICT DO NOTHING
        """;

    private static final String INSERT_SUBSCRIPTION_FILTER_SQL = """
        INSERT INTO subscription_filters (subscription_id, filter_value)
        VALUES (:subscriptionId, :filterValue)
        ON CONFLICT DO NOTHING
        """;

    private static final String EXISTS_SUBSCRIPTION_SQL = """
        SELECT EXISTS(
            SELECT 1
            FROM subscriptions s
            JOIN links l ON l.id = s.link_id
            WHERE s.chat_id = :chatId
              AND l.url = :url
        )
        """;

    private static final String FIND_CHAT_LINKS_PAGE_SQL = """
        SELECT s.id AS subscription_id,
               l.id AS link_id,
               l.url AS url,
               l.last_updated AS last_updated
        FROM subscriptions s
        JOIN links l ON l.id = s.link_id
        WHERE s.chat_id = :chatId
        ORDER BY s.id
        LIMIT :limit OFFSET :offset
        """;

    private static final String FIND_GLOBAL_LINKS_PAGE_SQL = """
        SELECT l.id,
               l.url,
               l.last_updated,
               COALESCE(array_agg(s.chat_id ORDER BY s.chat_id) FILTER (WHERE s.chat_id IS NOT NULL), ARRAY[]::BIGINT[]) AS chat_ids
        FROM links l
        LEFT JOIN subscriptions s ON s.link_id = l.id
        GROUP BY l.id, l.url, l.last_updated
        ORDER BY l.id
        LIMIT :limit OFFSET :offset
        """;

    private static final String FIND_SUBSCRIPTION_BY_CHAT_AND_URL_SQL = """
        SELECT s.id AS subscription_id,
               l.id AS link_id,
               l.url AS url,
               l.last_updated AS last_updated
        FROM subscriptions s
        JOIN links l ON l.id = s.link_id
        WHERE s.chat_id = :chatId
          AND l.url = :url
        """;

    private static final String FIND_TAGS_BY_SUBSCRIPTION_IDS_SQL = """
        SELECT st.subscription_id,
               t.name
        FROM subscription_tags st
        JOIN tags t ON t.id = st.tag_id
        WHERE st.subscription_id IN (:subscriptionIds)
        ORDER BY st.subscription_id, t.name
        """;

    private static final String FIND_FILTERS_BY_SUBSCRIPTION_IDS_SQL = """
        SELECT subscription_id,
               filter_value
        FROM subscription_filters
        WHERE subscription_id IN (:subscriptionIds)
        ORDER BY subscription_id, filter_value
        """;

    private static final String DELETE_SUBSCRIPTION_BY_CHAT_AND_URL_SQL = """
        DELETE FROM subscriptions
        WHERE id IN (
            SELECT s.id
            FROM subscriptions s
            JOIN links l ON l.id = s.link_id
            WHERE s.chat_id = :chatId
              AND l.url = :url
        )
        """;

    private static final String DELETE_ALL_SUBSCRIPTIONS_FOR_CHAT_SQL = """
        DELETE FROM subscriptions
        WHERE chat_id = :chatId
        """;

    private static final String DELETE_ORPHAN_LINK_SQL = """
        DELETE FROM links
        WHERE id = :linkId
          AND NOT EXISTS (
              SELECT 1
              FROM subscriptions
              WHERE link_id = :linkId
          )
        """;

    private static final String DELETE_ALL_ORPHAN_LINKS_SQL = """
        DELETE FROM links l
        WHERE NOT EXISTS (
            SELECT 1
            FROM subscriptions s
            WHERE s.link_id = l.id
        )
        """;

    private static final String DELETE_UNUSED_TAGS_SQL = """
        DELETE FROM tags t
        WHERE NOT EXISTS (
            SELECT 1
            FROM subscription_tags st
            WHERE st.tag_id = t.id
        )
        """;

    private static final String UPDATE_LAST_UPDATED_SQL = """
        UPDATE links
        SET last_updated = :lastUpdated
        WHERE id = :linkId
        """;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public SqlScrapperLinkRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void add(long chatId, ScrapperLink link) {
        if (link == null || link.getUrl() == null || link.getUrl().isBlank()) {
            throw new IllegalArgumentException("Link url must not be blank");
        }

        Map<String, Object> upsertParams = new HashMap<>();
        upsertParams.put(URL, link.getUrl());
        upsertParams.put(LAST_UPDATED, toOffsetDateTime(link.getLastUpdated()));

        jdbcTemplate.update(UPSERT_LINK_SQL, upsertParams);

        long linkId = findLinkIdByUrl(link.getUrl());
        long subscriptionId = createSubscription(chatId, linkId);

        saveTags(subscriptionId, link.getTags());
        saveFilters(subscriptionId, link.getFilters());
    }

    @Override
    public boolean remove(long chatId, String url) {
        ScrapperLink existingLink = findByUrl(chatId, url).orElse(null);
        if (existingLink == null) {
            return false;
        }

        jdbcTemplate.update(DELETE_SUBSCRIPTION_BY_CHAT_AND_URL_SQL, Map.of(CHAT_ID, chatId, URL, url));
        jdbcTemplate.update(DELETE_ORPHAN_LINK_SQL, Map.of(LINK_ID, existingLink.getId()));
        cleanupUnusedTags();
        return true;
    }

    @Override
    public boolean exists(long chatId, String url) {
        Boolean exists =
                jdbcTemplate.queryForObject(EXISTS_SUBSCRIPTION_SQL, Map.of(CHAT_ID, chatId, URL, url), Boolean.class);
        return Boolean.TRUE.equals(exists);
    }

    @Override
    public List<ScrapperLink> findAll(long chatId, int limit, int offset) {
        List<SubscriptionRow> rows = jdbcTemplate.query(
                FIND_CHAT_LINKS_PAGE_SQL,
                Map.of(CHAT_ID, chatId, LIMIT, limit, OFFSET, offset),
                (resultSet, rowNum) -> mapSubscriptionRow(resultSet));

        return buildChatLinks(rows, chatId);
    }

    @Override
    public List<ScrapperLink> findAllGlobal(int limit, int offset) {
        return jdbcTemplate.query(
                FIND_GLOBAL_LINKS_PAGE_SQL,
                Map.of(LIMIT, limit, OFFSET, offset),
                (resultSet, rowNum) -> mapGlobalLink(resultSet));
    }

    @Override
    public Optional<ScrapperLink> findByUrl(long chatId, String url) {
        SubscriptionRow row;
        try {
            row = jdbcTemplate.queryForObject(
                    FIND_SUBSCRIPTION_BY_CHAT_AND_URL_SQL,
                    Map.of(CHAT_ID, chatId, URL, url),
                    (resultSet, rowNum) -> mapSubscriptionRow(resultSet));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }

        if (row == null) {
            return Optional.empty();
        }

        List<ScrapperLink> links = buildChatLinks(List.of(row), chatId);
        if (links.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(links.getFirst());
    }

    @Override
    public void deleteAllForChat(long chatId) {
        jdbcTemplate.update(DELETE_ALL_SUBSCRIPTIONS_FOR_CHAT_SQL, Map.of(CHAT_ID, chatId));
        jdbcTemplate.update(DELETE_ALL_ORPHAN_LINKS_SQL, Map.of());
        cleanupUnusedTags();
    }

    @Override
    public boolean updateLastUpdated(long linkId, Instant lastUpdated) {
        Map<String, Object> updateParams = new HashMap<>();
        updateParams.put(LINK_ID, linkId);
        updateParams.put(LAST_UPDATED, toOffsetDateTime(lastUpdated));

        return jdbcTemplate.update(UPDATE_LAST_UPDATED_SQL, updateParams) > 0;
    }

    private long findLinkIdByUrl(String url) {
        Long linkId = jdbcTemplate.queryForObject(FIND_LINK_ID_BY_URL_SQL, Map.of(URL, url), Long.class);
        if (linkId == null) {
            throw new IllegalStateException("Link id must be resolved after insert");
        }
        return linkId;
    }

    private long createSubscription(long chatId, long linkId) {
        Long subscriptionId = jdbcTemplate.queryForObject(
                INSERT_SUBSCRIPTION_SQL, Map.of(CHAT_ID, chatId, LINK_ID, linkId), Long.class);
        if (subscriptionId == null) {
            throw new IllegalStateException("Subscription id must be generated");
        }

        return subscriptionId;
    }

    private void saveTags(long subscriptionId, List<String> tags) {
        for (String tag : CollectionNormalizer.normalizeStrings(tags)) {
            Map<String, Object> parameters = Map.of(SUBSCRIPTION_ID, subscriptionId, TAG_NAME, tag);
            jdbcTemplate.update(INSERT_TAG_SQL, Map.of(TAG_NAME, tag));
            jdbcTemplate.update(INSERT_SUBSCRIPTION_TAG_SQL, parameters);
        }
    }

    private void saveFilters(long subscriptionId, List<String> filters) {
        for (String filter : CollectionNormalizer.normalizeStrings(filters)) {
            jdbcTemplate.update(
                    INSERT_SUBSCRIPTION_FILTER_SQL, Map.of(SUBSCRIPTION_ID, subscriptionId, FILTER_VALUE, filter));
        }
    }

    private List<ScrapperLink> buildChatLinks(List<SubscriptionRow> rows, long chatId) {
        if (rows.isEmpty()) {
            return List.of();
        }

        List<Long> subscriptionIds = new ArrayList<>(rows.size());
        for (SubscriptionRow row : rows) {
            subscriptionIds.add(row.subscriptionId());
        }

        Map<Long, List<String>> tagsBySubscriptionId = loadTags(subscriptionIds);
        Map<Long, List<String>> filtersBySubscriptionId = loadFilters(subscriptionIds);

        List<ScrapperLink> result = new ArrayList<>(rows.size());
        for (SubscriptionRow row : rows) {
            result.add(new ScrapperLink(
                    row.linkId(),
                    row.url(),
                    tagsBySubscriptionId.getOrDefault(row.subscriptionId(), List.of()),
                    filtersBySubscriptionId.getOrDefault(row.subscriptionId(), List.of()),
                    row.lastUpdated(),
                    List.of(chatId)));
        }

        return result;
    }

    private Map<Long, List<String>> loadTags(Collection<Long> subscriptionIds) {
        if (subscriptionIds.isEmpty()) {
            return Map.of();
        }

        Map<Long, List<String>> result = new LinkedHashMap<>();
        jdbcTemplate.query(FIND_TAGS_BY_SUBSCRIPTION_IDS_SQL, Map.of(SUBSCRIPTION_IDS, subscriptionIds), resultSet -> {
            long subscriptionId = resultSet.getLong("subscription_id");
            result.computeIfAbsent(subscriptionId, ignored -> new ArrayList<>()).add(resultSet.getString("name"));
        });
        return result;
    }

    private Map<Long, List<String>> loadFilters(Collection<Long> subscriptionIds) {
        if (subscriptionIds.isEmpty()) {
            return Map.of();
        }

        Map<Long, List<String>> result = new LinkedHashMap<>();
        jdbcTemplate.query(
                FIND_FILTERS_BY_SUBSCRIPTION_IDS_SQL, Map.of(SUBSCRIPTION_IDS, subscriptionIds), resultSet -> {
                    long subscriptionId = resultSet.getLong("subscription_id");
                    result.computeIfAbsent(subscriptionId, ignored -> new ArrayList<>())
                            .add(resultSet.getString("filter_value"));
                });
        return result;
    }

    private void cleanupUnusedTags() {
        jdbcTemplate.update(DELETE_UNUSED_TAGS_SQL, Map.of());
    }

    private SubscriptionRow mapSubscriptionRow(ResultSet resultSet) throws SQLException {
        return new SubscriptionRow(
                resultSet.getLong("subscription_id"),
                resultSet.getLong("link_id"),
                resultSet.getString("url"),
                resultSet.getObject("last_updated", OffsetDateTime.class) == null
                        ? null
                        : resultSet
                                .getObject("last_updated", OffsetDateTime.class)
                                .toInstant());
    }

    private ScrapperLink mapGlobalLink(ResultSet resultSet) throws SQLException {
        Array chatIdsArray = resultSet.getArray("chat_ids");
        List<Long> chatIds = new ArrayList<>();
        if (chatIdsArray != null) {
            Object arrayObject = chatIdsArray.getArray();
            if (arrayObject instanceof Long[] values) {
                for (Long value : values) {
                    if (value != null) {
                        chatIds.add(value);
                    }
                }
            } else if (arrayObject instanceof Object[] values) {
                for (Object value : values) {
                    if (value instanceof Number number) {
                        chatIds.add(number.longValue());
                    }
                }
            }
        }

        return new ScrapperLink(
                resultSet.getLong("id"),
                resultSet.getString("url"),
                List.of(),
                List.of(),
                resultSet.getObject("last_updated", OffsetDateTime.class) == null
                        ? null
                        : resultSet
                                .getObject("last_updated", OffsetDateTime.class)
                                .toInstant(),
                CollectionNormalizer.sortLongs(chatIds));
    }

    private record SubscriptionRow(long subscriptionId, long linkId, String url, Instant lastUpdated) {}

    private OffsetDateTime toOffsetDateTime(Instant instant) {
        return instant == null ? null : instant.atOffset(ZoneOffset.UTC);
    }
}
