package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.model.TrackedResourceUpdate;
import backend.academy.linktracker.scrapper.service.update.LinkUpdateProvider;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class LinkUpdateChecker {

    private static final Logger log = LoggerFactory.getLogger(LinkUpdateChecker.class);

    private final LinkParser linkParser;
    private final Map<LinkType, LinkUpdateProvider> providers;

    public LinkUpdateChecker(LinkParser linkParser, List<LinkUpdateProvider> providers) {
        this.linkParser = linkParser;
        this.providers = new EnumMap<>(LinkType.class);

        for (LinkUpdateProvider provider : providers) {
            this.providers.put(provider.getSupportedType(), provider);
        }
    }

    public Optional<Instant> fetchLastUpdated(String url) {
        ParsedLink parsedLink = linkParser.parseSupported(url);
        return fetchLastUpdated(parsedLink);
    }

    public Optional<Instant> fetchLastUpdated(ParsedLink parsedLink) {
        LinkUpdateProvider provider = providers.get(parsedLink.type());
        if (provider == null) {
            log.debug("event=link_provider_not_found type={}", parsedLink.type());
            return Optional.empty();
        }

        return provider.fetchLastTrackedUpdate(parsedLink);
    }

    public List<TrackedResourceUpdate> fetchUpdates(String url, Instant since) {
        ParsedLink parsedLink = linkParser.parseSupported(url);
        return fetchUpdates(parsedLink, since);
    }

    public List<TrackedResourceUpdate> fetchUpdates(ParsedLink parsedLink, Instant since) {
        LinkUpdateProvider provider = providers.get(parsedLink.type());
        if (provider == null) {
            log.debug("event=link_provider_not_found type={}", parsedLink.type());
            return List.of();
        }

        return provider.fetchUpdates(parsedLink, since);
    }
}
