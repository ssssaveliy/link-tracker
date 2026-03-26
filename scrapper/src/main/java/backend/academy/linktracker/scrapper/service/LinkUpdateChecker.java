package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.client.GitHubClient;
import backend.academy.linktracker.scrapper.client.StackOverflowClient;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class LinkUpdateChecker {

    private static final Logger log = LoggerFactory.getLogger(LinkUpdateChecker.class);

    private final LinkParser linkParser;
    private final GitHubClient gitHubClient;
    private final StackOverflowClient stackOverflowClient;

    public LinkUpdateChecker(
            LinkParser linkParser, GitHubClient gitHubClient, StackOverflowClient stackOverflowClient) {
        this.linkParser = linkParser;
        this.gitHubClient = gitHubClient;
        this.stackOverflowClient = stackOverflowClient;
    }

    public Optional<Instant> fetchLastUpdated(String url) {
        ParsedLink parsedLink;
        try {
            parsedLink = linkParser.parseSupported(url);
        } catch (Exception exception) {
            log.warn("event=link_parse_failed url={} message={}", url, exception.getMessage());
            return Optional.empty();
        }

        return fetchLastUpdated(parsedLink);
    }

    public Optional<Instant> fetchLastUpdated(ParsedLink parsedLink) {
        if (parsedLink == null) {
            return Optional.empty();
        }

        return switch (parsedLink.type()) {
            case GITHUB -> gitHubClient.fetchRepositoryLastUpdated(parsedLink.owner(), parsedLink.repo());
            case STACKOVERFLOW -> stackOverflowClient.fetchQuestionLastActivity(parsedLink.questionId());
        };
    }
}
