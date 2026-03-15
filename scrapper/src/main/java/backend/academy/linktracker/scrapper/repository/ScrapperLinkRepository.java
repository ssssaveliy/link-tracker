package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.model.ScrapperLink;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ScrapperLinkRepository {

    void add(long chatId, ScrapperLink link);

    boolean remove(long chatId, String url);

    boolean exists(long chatId, String url);

    List<ScrapperLink> findAll(long chatId);

    List<ScrapperLink> findAllGlobal();

    Optional<ScrapperLink> findByUrl(long chatId, String url);

    void deleteAllForChat(long chatId);

    boolean updateLastUpdated(long linkId, Instant lastUpdated);
}
