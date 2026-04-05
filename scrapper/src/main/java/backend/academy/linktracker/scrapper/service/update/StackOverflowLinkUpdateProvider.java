package backend.academy.linktracker.scrapper.service.update;

import backend.academy.linktracker.scrapper.client.StackOverflowClient;
import backend.academy.linktracker.scrapper.dto.StackOverflowAnswerItemResponse;
import backend.academy.linktracker.scrapper.dto.StackOverflowCommentItemResponse;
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
public class StackOverflowLinkUpdateProvider implements LinkUpdateProvider {

    private final StackOverflowClient stackOverflowClient;

    public StackOverflowLinkUpdateProvider(StackOverflowClient stackOverflowClient) {
        this.stackOverflowClient = stackOverflowClient;
    }

    @Override
    public LinkType getSupportedType() {
        return LinkType.STACKOVERFLOW;
    }

    @Override
    public Optional<Instant> fetchLastTrackedUpdate(ParsedLink parsedLink) {
        Optional<Instant> latestAnswer = stackOverflowClient.fetchLatestAnswerCreatedAt(parsedLink.questionId());
        Optional<Instant> latestComment =
                stackOverflowClient.fetchLatestQuestionCommentCreatedAt(parsedLink.questionId());

        return StreamUtils.max(latestAnswer, latestComment);
    }

    @Override
    public List<TrackedResourceUpdate> fetchUpdates(ParsedLink parsedLink, Instant since) {
        String title = stackOverflowClient
                .fetchQuestionTitle(parsedLink.questionId())
                .orElse("StackOverflow question #" + parsedLink.questionId());

        List<TrackedResourceUpdate> updates = new ArrayList<>();

        List<StackOverflowAnswerItemResponse> answers =
                stackOverflowClient.fetchAnswersCreatedAfter(parsedLink.questionId(), since);
        for (StackOverflowAnswerItemResponse answer : answers) {
            updates.add(new TrackedResourceUpdate(
                    TrackedResourceUpdateType.STACKOVERFLOW_ANSWER,
                    title,
                    answer.getOwner() == null ? null : answer.getOwner().getDisplayName(),
                    Instant.ofEpochSecond(answer.getCreationDate()),
                    answer.getBody()));
        }

        List<StackOverflowCommentItemResponse> comments =
                stackOverflowClient.fetchQuestionCommentsCreatedAfter(parsedLink.questionId(), since);
        for (StackOverflowCommentItemResponse comment : comments) {
            updates.add(new TrackedResourceUpdate(
                    TrackedResourceUpdateType.STACKOVERFLOW_COMMENT,
                    title,
                    comment.getOwner() == null ? null : comment.getOwner().getDisplayName(),
                    Instant.ofEpochSecond(comment.getCreationDate()),
                    comment.getBody()));
        }

        updates.sort(Comparator.comparing(TrackedResourceUpdate::createdAt));
        return updates;
    }
}
