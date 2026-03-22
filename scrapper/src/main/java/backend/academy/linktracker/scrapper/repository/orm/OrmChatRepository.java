package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.repository.ChatRepository;
import backend.academy.linktracker.scrapper.repository.orm.entity.ChatEntity;
import backend.academy.linktracker.scrapper.repository.orm.jpa.ChatJpaRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "scrapper.storage", name = "access-type", havingValue = "ORM")
public class OrmChatRepository implements ChatRepository {

    private final ChatJpaRepository chatJpaRepository;

    public OrmChatRepository(ChatJpaRepository chatJpaRepository) {
        this.chatJpaRepository = chatJpaRepository;
    }

    @Override
    public void save(long chatId) {
        chatJpaRepository.save(new ChatEntity(chatId));
    }

    @Override
    public void delete(long chatId) {
        chatJpaRepository.deleteById(chatId);
    }

    @Override
    public boolean exists(long chatId) {
        return chatJpaRepository.existsById(chatId);
    }
}
