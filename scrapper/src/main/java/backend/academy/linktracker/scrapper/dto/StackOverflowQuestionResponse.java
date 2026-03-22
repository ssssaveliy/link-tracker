package backend.academy.linktracker.scrapper.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Getter
public class StackOverflowQuestionResponse {

    @JsonProperty("items")
    private List<Item> items;

    public StackOverflowQuestionResponse() {
        this.items = new ArrayList<>();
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

    @Setter
    @Getter
    public static class Item {

        @JsonProperty("last_activity_date")
        private long lastActivityDate;

        public Item() {
        }

    }
}
