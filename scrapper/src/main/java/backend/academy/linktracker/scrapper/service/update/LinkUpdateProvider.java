package backend.academy.linktracker.scrapper.service.update;

import backend.academy.linktracker.scrapper.model.TrackedResourceUpdate;
import backend.academy.linktracker.scrapper.service.LinkType;
import backend.academy.linktracker.scrapper.service.ParsedLink;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface LinkUpdateProvider {

    LinkType getSupportedType();

    Optional<Instant> fetchLastTrackedUpdate(ParsedLink parsedLink);

    List<TrackedResourceUpdate> fetchUpdates(ParsedLink parsedLink, Instant since);
}
