package backend.academy.linktracker.scrapper.repository.sql;

import backend.academy.linktracker.scrapper.repository.ChatRepository;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "scrapper.storage", name = "access-type", havingValue = "SQL", matchIfMissing = true)
public class SqlChatRepository implements ChatRepository {

    private static final String CHAT_ID = "chatId";

    private static final String INSERT_CHAT_SQL = """
        INSERT INTO chats (chat_id)
        VALUES (:chatId)
        """;

    private static final String DELETE_CHAT_SQL = """
        DELETE FROM chats
        WHERE chat_id = :chatId
        """;

    private static final String EXISTS_CHAT_SQL = """
        SELECT EXISTS(
            SELECT 1
            FROM chats
            WHERE chat_id = :chatId
        )
        """;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public SqlChatRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void save(long chatId) {
        jdbcTemplate.update(INSERT_CHAT_SQL, Map.of(CHAT_ID, chatId));
    }

    @Override
    public void delete(long chatId) {
        jdbcTemplate.update(DELETE_CHAT_SQL, Map.of(CHAT_ID, chatId));
    }

    @Override
    public boolean exists(long chatId) {
        Boolean exists = jdbcTemplate.queryForObject(EXISTS_CHAT_SQL, Map.of(CHAT_ID, chatId), Boolean.class);
        return Boolean.TRUE.equals(exists);
    }
}
