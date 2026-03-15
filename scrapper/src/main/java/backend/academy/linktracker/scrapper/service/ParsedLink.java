package backend.academy.linktracker.scrapper.service;

public record ParsedLink(
    LinkType type,
    String owner,
    String repo,
    Long questionId
) {

    public static ParsedLink github(String owner, String repo) {
        return new ParsedLink(LinkType.GITHUB, owner, repo, null);
    }

    public static ParsedLink stackoverflow(long questionId) {
        return new ParsedLink(LinkType.STACKOVERFLOW, null, null, questionId);
    }
}
