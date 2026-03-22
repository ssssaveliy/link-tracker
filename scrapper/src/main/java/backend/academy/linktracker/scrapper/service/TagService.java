package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.dto.TagListResponse;
import backend.academy.linktracker.scrapper.exception.BadRequestException;
import backend.academy.linktracker.scrapper.exception.ConflictException;
import backend.academy.linktracker.scrapper.exception.NotFoundException;
import backend.academy.linktracker.scrapper.repository.TagRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TagService {

    private static final String TAG_MUST_NOT_BE_BLANK = "Название тега не должно быть пустым";
    private static final String TAG_ALREADY_EXISTS = "Тег уже существует";
    private static final String TAG_NOT_FOUND = "Тег не найден";
    private static final String NEW_TAG_EQUALS_OLD = "Новое название тега совпадает со старым";

    private final TagRepository tagRepository;

    public TagService(TagRepository tagRepository) {
        this.tagRepository = tagRepository;
    }

    @Transactional
    public void createTag(String tagName) {
        String normalizedTagName = normalizeTagName(tagName);
        if (tagRepository.exists(normalizedTagName)) {
            throw new ConflictException(TAG_ALREADY_EXISTS);
        }

        tagRepository.save(normalizedTagName);
    }

    @Transactional
    public void renameTag(String oldTagName, String newTagName) {
        String normalizedOldName = normalizeTagName(oldTagName);
        String normalizedNewName = normalizeTagName(newTagName);

        if (normalizedOldName.equals(normalizedNewName)) {
            throw new ConflictException(NEW_TAG_EQUALS_OLD);
        }

        if (!tagRepository.exists(normalizedOldName)) {
            throw new NotFoundException(TAG_NOT_FOUND);
        }

        if (tagRepository.exists(normalizedNewName)) {
            throw new ConflictException(TAG_ALREADY_EXISTS);
        }

        boolean renamed = tagRepository.rename(normalizedOldName, normalizedNewName);
        if (!renamed) {
            throw new NotFoundException(TAG_NOT_FOUND);
        }
    }

    @Transactional
    public void deleteTag(String tagName) {
        String normalizedTagName = normalizeTagName(tagName);
        if (!tagRepository.delete(normalizedTagName)) {
            throw new NotFoundException(TAG_NOT_FOUND);
        }
    }

    @Transactional(readOnly = true)
    public List<String> getTags(int limit, int offset) {
        validatePaging(limit, offset);
        return tagRepository.findAll(limit, offset);
    }

    @Transactional(readOnly = true)
    public TagListResponse getTagsResponse(int limit, int offset) {
        List<String> tags = getTags(limit, offset);
        return new TagListResponse(tags, tags.size());
    }

    private String normalizeTagName(String tagName) {
        if (tagName == null) {
            throw new BadRequestException(TAG_MUST_NOT_BE_BLANK);
        }

        String normalized = tagName.trim();
        if (normalized.isEmpty()) {
            throw new BadRequestException(TAG_MUST_NOT_BE_BLANK);
        }

        return normalized;
    }

    private void validatePaging(int limit, int offset) {
        if (limit <= 0) {
            throw new BadRequestException("limit должен быть положительным");
        }
        if (offset < 0) {
            throw new BadRequestException("offset не может быть отрицательным");
        }
    }
}
