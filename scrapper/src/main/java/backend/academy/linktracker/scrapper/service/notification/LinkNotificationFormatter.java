package backend.academy.linktracker.scrapper.service.notification;

import backend.academy.linktracker.scrapper.model.TrackedResourceUpdate;
import backend.academy.linktracker.scrapper.model.TrackedResourceUpdateType;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.apache.commons.text.StringEscapeUtils;
import org.springframework.stereotype.Component;

@Component
public class LinkNotificationFormatter {

    private static final int PREVIEW_LIMIT = 200;
    private static final String DEFAULT_AUTHOR = "Неизвестный пользователь";
    private static final String DEFAULT_TITLE = "Без названия";
    private static final String EMPTY_PREVIEW = "Текст отсутствует";
    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneOffset.UTC);

    public String format(List<TrackedResourceUpdate> updates) {
        StringBuilder builder = new StringBuilder();
        builder.append("Найдено обновлений: ").append(updates.size());

        for (TrackedResourceUpdate update : updates) {
            builder.append(System.lineSeparator())
                    .append(System.lineSeparator())
                    .append(resolveHeader(update.type()))
                    .append(System.lineSeparator())
                    .append("Название: ")
                    .append(normalizeTitle(update.title()))
                    .append(System.lineSeparator())
                    .append("Пользователь: ")
                    .append(normalizeAuthor(update.author()))
                    .append(System.lineSeparator())
                    .append("Время создания: ")
                    .append(DATE_TIME_FORMATTER.format(update.createdAt()))
                    .append(System.lineSeparator())
                    .append("Превью: ")
                    .append(truncatePreview(update.preview()));
        }

        return builder.toString();
    }

    String truncatePreview(String value) {
        String normalized = normalizePreview(value);
        if (normalized.length() <= PREVIEW_LIMIT) {
            return normalized;
        }
        return normalized.substring(0, PREVIEW_LIMIT);
    }

    private String normalizePreview(String value) {
        if (value == null || value.isBlank()) {
            return EMPTY_PREVIEW;
        }

        String withoutTags = value.replaceAll("<[^>]+>", " ");
        String unescaped = StringEscapeUtils.unescapeHtml4(withoutTags);
        String collapsed = unescaped.replaceAll("\\s+", " ").trim();

        if (collapsed.isBlank()) {
            return EMPTY_PREVIEW;
        }

        return collapsed;
    }

    private String normalizeAuthor(String author) {
        if (author == null || author.isBlank()) {
            return DEFAULT_AUTHOR;
        }
        return author.trim();
    }

    private String normalizeTitle(String title) {
        if (title == null || title.isBlank()) {
            return DEFAULT_TITLE;
        }
        return title.trim();
    }

    private String resolveHeader(TrackedResourceUpdateType type) {
        return switch (type) {
            case GITHUB_PULL_REQUEST -> "Новый PR";
            case GITHUB_ISSUE -> "Новый Issue";
            case STACKOVERFLOW_ANSWER -> "Новый ответ";
            case STACKOVERFLOW_COMMENT -> "Новый комментарий";
        };
    }
}
