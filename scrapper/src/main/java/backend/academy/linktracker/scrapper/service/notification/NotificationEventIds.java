package backend.academy.linktracker.scrapper.service.notification;

import backend.academy.linktracker.scrapper.dto.LinkUpdateRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;

public final class NotificationEventIds {

    private NotificationEventIds() {}

    public static String forUpdate(LinkUpdateRequest update, Instant lastUpdated) {
        String source = update.getId() + "|" + lastUpdated + "|" + update.getUrl() + "|" + update.getDescription();
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return "link-update-" + HexFormat.of().formatHex(digest.digest(source.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 algorithm is required", exception);
        }
    }
}
