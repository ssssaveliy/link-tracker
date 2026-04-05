package backend.academy.linktracker.scrapper.model;

import java.time.Instant;

public record TrackedResourceUpdate(
        TrackedResourceUpdateType type, String title, String author, Instant createdAt, String preview) {}
