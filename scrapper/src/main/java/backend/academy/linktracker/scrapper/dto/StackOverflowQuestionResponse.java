package backend.academy.linktracker.scrapper.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class StackOverflowQuestionResponse {

    @JsonProperty("items")
    private List<Item> items;

    public StackOverflowQuestionResponse() {
        this.items = new ArrayList<>();
    }

    public List<Item> getItems() {
        return items;
    }

    public void setItems(List<Item> items) {
        this.items = items == null ? new ArrayList<>() : new ArrayList<>(items);
    }

    public Optional<Instant> extractLastActivityInstant() {
        if (items == null || items.isEmpty() || items.getFirst() == null) {
            return Optional.empty();
        }

        long epochSeconds = items.getFirst().getLastActivityDate();
        if (epochSeconds <= 0) {
            return Optional.empty();
        }

        return Optional.of(Instant.ofEpochSecond(epochSeconds));
    }

    public static class Item {

        @JsonProperty("last_activity_date")
        private long lastActivityDate;

        public Item() {
        }

        public long getLastActivityDate() {
            return lastActivityDate;
        }

        public void setLastActivityDate(long lastActivityDate) {
            this.lastActivityDate = lastActivityDate;
        }
    }
}
