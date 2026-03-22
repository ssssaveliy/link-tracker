package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.model.ScrapperLink;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public interface ScrapperLinkRepository {

    void add(long chatId, ScrapperLink link);

    boolean remove(long chatId, String url);

    boolean exists(long chatId, String url);

    List<ScrapperLink> findAll(long chatId, int limit, int offset);

    List<ScrapperLink> findAllGlobal(int limit, int offset);

    Optional<ScrapperLink> findByUrl(long chatId, String url);

    void deleteAllForChat(long chatId);

    boolean updateLastUpdated(long linkId, Instant lastUpdated);

    default List<ScrapperLink> findAll(long chatId) {
        return findAll(chatId, Integer.MAX_VALUE, 0);
    }

    default List<ScrapperLink> findAllGlobal() {
        int limit = 1_000;
        int offset = 0;
        List<ScrapperLink> result = new ArrayList<>();

        while (true) {
            List<ScrapperLink> page = findAllGlobal(limit, offset);
            if (page.isEmpty()) {
                break;
            }

            result.addAll(page);
            if (page.size() < limit) {
                break;
            }

            offset += limit;
        }

        return result;
    }
}
