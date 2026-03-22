package backend.academy.linktracker.scrapper.repository;

import java.util.List;

public interface TagRepository {

    void save(String tagName);

    boolean delete(String tagName);

    boolean exists(String tagName);

    boolean rename(String oldTagName, String newTagName);

    List<String> findAll(int limit, int offset);

    default List<String> findAll() {
        return findAll(Integer.MAX_VALUE, 0);
    }
}
