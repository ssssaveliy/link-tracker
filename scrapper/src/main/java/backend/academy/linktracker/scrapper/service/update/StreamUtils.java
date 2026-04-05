package backend.academy.linktracker.scrapper.service.update;

import java.time.Instant;
import java.util.Optional;

public final class StreamUtils {

    private StreamUtils() {}

    public static Optional<Instant> max(Optional<Instant> first, Optional<Instant> second) {
        if (first.isEmpty()) {
            return second;
        }
        if (second.isEmpty()) {
            return first;
        }
        return first.orElseThrow().isAfter(second.orElseThrow()) ? first : second;
    }
}
