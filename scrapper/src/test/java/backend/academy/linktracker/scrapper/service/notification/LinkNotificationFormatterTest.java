package backend.academy.linktracker.scrapper.service.notification;

import backend.academy.linktracker.scrapper.model.TrackedResourceUpdate;
import backend.academy.linktracker.scrapper.model.TrackedResourceUpdateType;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class LinkNotificationFormatterTest {

    private final LinkNotificationFormatter formatter = new LinkNotificationFormatter();

    @Test
    void format_truncatesPreviewToTwoHundredCharacters_andStripsHtml() {
        String rawPreview = "<p>" + "a".repeat(250) + "</p>";
        TrackedResourceUpdate update = new TrackedResourceUpdate(
                TrackedResourceUpdateType.GITHUB_PULL_REQUEST,
                "PR title",
                "octocat",
                Instant.parse("2025-01-01T00:00:00Z"),
                rawPreview);

        String formatted = formatter.format(List.of(update));

        Assertions.assertTrue(formatted.contains("Новый PR"));
        Assertions.assertTrue(formatted.contains("Название: PR title"));
        Assertions.assertTrue(formatted.contains("Пользователь: octocat"));
        Assertions.assertTrue(formatted.contains("Время создания: 2025-01-01 00:00:00"));
        Assertions.assertFalse(formatted.contains("<p>"));

        String previewLine = formatted
                .lines()
                .filter(line -> line.startsWith("Превью: "))
                .findFirst()
                .orElseThrow();

        Assertions.assertEquals(200, previewLine.substring("Превью: ".length()).length());
    }

    @Test
    void format_usesFallbacksForBlankTitleAuthorAndPreview() {
        TrackedResourceUpdate update = new TrackedResourceUpdate(
                TrackedResourceUpdateType.STACKOVERFLOW_COMMENT,
                "   ",
                "",
                Instant.parse("2025-01-01T00:00:00Z"),
                "   ");

        String formatted = formatter.format(List.of(update));

        Assertions.assertTrue(formatted.contains("Новый комментарий"));
        Assertions.assertTrue(formatted.contains("Название: Без названия"));
        Assertions.assertTrue(formatted.contains("Пользователь: Неизвестный пользователь"));
        Assertions.assertTrue(formatted.contains("Превью: Текст отсутствует"));
    }
}
