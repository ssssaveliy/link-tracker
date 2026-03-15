package backend.academy.linktracker.bot.dto.scrapper;

import java.util.List;

public record ListLinksResponse(
    List<LinkResponse> links,
    Integer size
) {
}
