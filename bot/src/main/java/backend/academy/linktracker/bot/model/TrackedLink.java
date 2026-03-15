package backend.academy.linktracker.bot.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public record TrackedLink(String url, List<String> tags) {

    public TrackedLink(String url, List<String> tags) {
        this.url = url;
        this.tags = new ArrayList<>(tags);
    }

    @Override
    public List<String> tags() {
        return Collections.unmodifiableList(tags);
    }
}
