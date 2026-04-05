package backend.academy.linktracker.scrapper.service.update;

import backend.academy.linktracker.scrapper.client.GitHubClient;
import backend.academy.linktracker.scrapper.dto.GitHubIssueResponse;
import backend.academy.linktracker.scrapper.dto.GitHubPullRequestResponse;
import backend.academy.linktracker.scrapper.model.TrackedResourceUpdate;
import backend.academy.linktracker.scrapper.model.TrackedResourceUpdateType;
import backend.academy.linktracker.scrapper.service.LinkType;
import backend.academy.linktracker.scrapper.service.ParsedLink;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class GitHubLinkUpdateProvider implements LinkUpdateProvider {

    private final GitHubClient gitHubClient;

    public GitHubLinkUpdateProvider(GitHubClient gitHubClient) {
        this.gitHubClient = gitHubClient;
    }

    @Override
    public LinkType getSupportedType() {
        return LinkType.GITHUB;
    }

    @Override
    public Optional<Instant> fetchLastTrackedUpdate(ParsedLink parsedLink) {
        Optional<Instant> latestPullRequest =
                gitHubClient.fetchLatestPullRequestCreatedAt(parsedLink.owner(), parsedLink.repo());
        Optional<Instant> latestIssue = gitHubClient.fetchLatestIssueCreatedAt(parsedLink.owner(), parsedLink.repo());

        return StreamUtils.max(latestPullRequest, latestIssue);
    }

    @Override
    public List<TrackedResourceUpdate> fetchUpdates(ParsedLink parsedLink, Instant since) {
        List<TrackedResourceUpdate> updates = new ArrayList<>();

        List<GitHubPullRequestResponse> pullRequests =
                gitHubClient.fetchPullRequestsCreatedAfter(parsedLink.owner(), parsedLink.repo(), since);
        for (GitHubPullRequestResponse pullRequest : pullRequests) {
            updates.add(new TrackedResourceUpdate(
                    TrackedResourceUpdateType.GITHUB_PULL_REQUEST,
                    pullRequest.getTitle(),
                    pullRequest.getUser() == null ? null : pullRequest.getUser().getLogin(),
                    pullRequest.getCreatedAt(),
                    pullRequest.getBody()));
        }

        List<GitHubIssueResponse> issues =
                gitHubClient.fetchIssuesCreatedAfter(parsedLink.owner(), parsedLink.repo(), since);
        for (GitHubIssueResponse issue : issues) {
            updates.add(new TrackedResourceUpdate(
                    TrackedResourceUpdateType.GITHUB_ISSUE,
                    issue.getTitle(),
                    issue.getUser() == null ? null : issue.getUser().getLogin(),
                    issue.getCreatedAt(),
                    issue.getBody()));
        }

        updates.sort(Comparator.comparing(TrackedResourceUpdate::createdAt));
        return updates;
    }
}
