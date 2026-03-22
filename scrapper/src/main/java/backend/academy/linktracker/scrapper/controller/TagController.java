package backend.academy.linktracker.scrapper.controller;

import backend.academy.linktracker.scrapper.dto.TagListResponse;
import backend.academy.linktracker.scrapper.dto.TagRenameRequest;
import backend.academy.linktracker.scrapper.dto.TagRequest;
import backend.academy.linktracker.scrapper.service.TagService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/tags")
@Validated
public class TagController {

    private final TagService tagService;

    public TagController(TagService tagService) {
        this.tagService = tagService;
    }

    @GetMapping
    public ResponseEntity<TagListResponse> getTags(
        @RequestParam(defaultValue = "100") @Positive int limit,
        @RequestParam(defaultValue = "0") @PositiveOrZero int offset
    ) {
        return ResponseEntity.ok(tagService.getTagsResponse(limit, offset));
    }

    @PostMapping
    public ResponseEntity<Void> createTag(@Valid @RequestBody TagRequest request) {
        tagService.createTag(request.getName());
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{tagName}")
    public ResponseEntity<Void> renameTag(
        @PathVariable String tagName,
        @Valid @RequestBody TagRenameRequest request
    ) {
        tagService.renameTag(tagName, request.getNewName());
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{tagName}")
    public ResponseEntity<Void> deleteTag(@PathVariable String tagName) {
        tagService.deleteTag(tagName);
        return ResponseEntity.ok().build();
    }
}
