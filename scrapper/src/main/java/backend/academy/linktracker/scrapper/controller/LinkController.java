package backend.academy.linktracker.scrapper.controller;

import backend.academy.linktracker.scrapper.dto.AddLinkRequest;
import backend.academy.linktracker.scrapper.dto.LinkResponse;
import backend.academy.linktracker.scrapper.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.dto.RemoveLinkRequest;
import backend.academy.linktracker.scrapper.service.ScrapperLinkService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/links")
@Validated
public class LinkController {

    private static final String TG_CHAT_HEADER = "Tg-Chat-Id";

    private final ScrapperLinkService scrapperLinkService;

    public LinkController(ScrapperLinkService scrapperLinkService) {
        this.scrapperLinkService = scrapperLinkService;
    }

    @GetMapping
    public ResponseEntity<ListLinksResponse> getLinks(@RequestHeader(name = TG_CHAT_HEADER) @Positive long chatId) {
        return ResponseEntity.ok(scrapperLinkService.getLinks(chatId));
    }

    @PostMapping
    public ResponseEntity<LinkResponse> addLink(
        @RequestHeader(name = TG_CHAT_HEADER) @Positive long chatId,
        @Valid @RequestBody AddLinkRequest request
    ) {
        return ResponseEntity.ok(scrapperLinkService.addLink(chatId, request));
    }

    @DeleteMapping
    public ResponseEntity<LinkResponse> removeLink(
        @RequestHeader(name = TG_CHAT_HEADER) @Positive long chatId,
        @Valid @RequestBody RemoveLinkRequest request
    ) {
        return ResponseEntity.ok(scrapperLinkService.removeLink(chatId, request.getLink()));
    }
}
