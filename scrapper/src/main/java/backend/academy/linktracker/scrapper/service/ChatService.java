package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.exception.ConflictException;
import backend.academy.linktracker.scrapper.exception.NotFoundException;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import backend.academy.linktracker.scrapper.repository.ScrapperLinkRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private final ChatRepository chatRepository;
    private final ScrapperLinkRepository linkRepository;

    public ChatService(ChatRepository chatRepository, ScrapperLinkRepository linkRepository) {
        this.chatRepository = chatRepository;
        this.linkRepository = linkRepository;
    }

    @Transactional
    public void registerChat(long chatId) {
        if (chatRepository.exists(chatId)) {
            throw new ConflictException("Чат уже зарегистрирован");
        }

        chatRepository.save(chatId);
        log.info("event=chat_registered chatId={}", chatId);
    }

    @Transactional
    public void deleteChat(long chatId) {
        if (!chatRepository.exists(chatId)) {
            throw new NotFoundException("Чат не найден");
        }

        linkRepository.deleteAllForChat(chatId);
        chatRepository.delete(chatId);

        log.info("event=chat_deleted chatId={}", chatId);
    }
}
