package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.dto.AddLinkRequest;
import backend.academy.linktracker.scrapper.dto.LinkResponse;
import backend.academy.linktracker.scrapper.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.exception.BadRequestException;
import backend.academy.linktracker.scrapper.exception.ConflictException;
import backend.academy.linktracker.scrapper.exception.NotFoundException;
import backend.academy.linktracker.scrapper.model.ScrapperLink;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import backend.academy.linktracker.scrapper.repository.ScrapperLinkRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScrapperLinkService {

    private static final Logger log = LoggerFactory.getLogger(ScrapperLinkService.class);

    private static final String CHAT_NOT_FOUND = "Чат не найден";
    private static final String LINK_ALREADY_TRACKED = "Ссылка уже отслеживается";
    private static final String LINK_NOT_FOUND = "Ссылка не найдена";
    private static final String INVALID_REQUEST_BODY = "Некорректное тело запроса";

    private final ChatRepository chatRepository;
    private final ScrapperLinkRepository scrapperLinkRepository;
    private final LinkParser linkParser;
    private final LinkUpdateChecker linkUpdateChecker;

    public ScrapperLinkService(
        ChatRepository chatRepository,
        ScrapperLinkRepository scrapperLinkRepository,
        LinkParser linkParser,
        LinkUpdateChecker linkUpdateChecker
    ) {
        this.chatRepository = chatRepository;
        this.scrapperLinkRepository = scrapperLinkRepository;
        this.linkParser = linkParser;
        this.linkUpdateChecker = linkUpdateChecker;
    }

    @Transactional(readOnly = true)
    public ListLinksResponse getLinks(long chatId) {
        requireChatExists(chatId);

        List<ScrapperLink> links = scrapperLinkRepository.findAll(chatId);
        List<LinkResponse> responses = new ArrayList<>(links.size());

        for (ScrapperLink link : links) {
            responses.add(mapToLinkResponse(link));
        }

        log.info("event=get_links chatId={} size={}", chatId, responses.size());
        return new ListLinksResponse(responses, responses.size());
    }

    @Transactional
    public LinkResponse addLink(long chatId, AddLinkRequest request) {
        requireChatExists(chatId);

        if (request == null) {
            throw new BadRequestException(INVALID_REQUEST_BODY);
        }

        String url = request.getLink();

        ParsedLink parsedLink = linkParser.parseSupported(url);

        if (scrapperLinkRepository.exists(chatId, url)) {
            throw new ConflictException(LINK_ALREADY_TRACKED);
        }

        Instant initialUpdated = linkUpdateChecker.fetchLastUpdated(parsedLink).orElse(Instant.now());

        ScrapperLink link = new ScrapperLink();
        link.setUrl(url);
        link.setTags(request.getTags());
        link.setFilters(request.getFilters());
        link.setLastUpdated(initialUpdated);
        link.setChatIds(List.of(chatId));

        scrapperLinkRepository.add(chatId, link);

        ScrapperLink stored = scrapperLinkRepository.findByUrl(chatId, url)
            .orElseThrow(() -> new IllegalStateException("Link must exist after add"));

        log.info(
            "event=link_added chatId={} linkId={} url={} tagsCount={} filtersCount={} lastUpdated={}",
            chatId,
            stored.getId(),
            stored.getUrl(),
            stored.getTags() == null ? 0 : stored.getTags().size(),
            stored.getFilters() == null ? 0 : stored.getFilters().size(),
            initialUpdated
        );

        return mapToLinkResponse(stored);
    }

    @Transactional
    public LinkResponse removeLink(long chatId, String url) {
        requireChatExists(chatId);

        ScrapperLink found = scrapperLinkRepository.findByUrl(chatId, url)
            .orElseThrow(() -> new NotFoundException(LINK_NOT_FOUND));

        boolean removed = scrapperLinkRepository.remove(chatId, url);
        if (!removed) {
            throw new NotFoundException(LINK_NOT_FOUND);
        }

        log.info("event=link_removed chatId={} linkId={} url={}", chatId, found.getId(), url);
        return mapToLinkResponse(found);
    }

    private void requireChatExists(long chatId) {
        if (!chatRepository.exists(chatId)) {
            throw new NotFoundException(CHAT_NOT_FOUND);
        }
    }

    private LinkResponse mapToLinkResponse(ScrapperLink link) {
        return new LinkResponse(
            link.getId(),
            link.getUrl(),
            link.getTags(),
            link.getFilters()
        );
    }
}
