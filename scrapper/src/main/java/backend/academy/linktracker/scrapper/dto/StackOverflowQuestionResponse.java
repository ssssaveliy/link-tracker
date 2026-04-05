package backend.academy.linktracker.scrapper.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.Getter;

@Getter
public class StackOverflowQuestionResponse {

    @JsonProperty("items")
    private List<StackOverflowQuestionItemResponse> items;

    public StackOverflowQuestionResponse() {
        this.items = new ArrayList<>();
    }

    public void setItems(List<StackOverflowQuestionItemResponse> items) {
        this.items = items == null ? new ArrayList<>() : new ArrayList<>(items);
    }

    public Optional<Instant> extractLastActivityInstant() {
        if (items.isEmpty()) {
            return Optional.empty();
        }

        return items.stream()
                .map(StackOverflowQuestionItemResponse::getLastActivityDate)
                .filter(value -> value > 0)
                .map(Instant::ofEpochSecond)
                .max(Instant::compareTo);
    }

    public Optional<String> extractTitle() {
        if (items.isEmpty()) {
            return Optional.empty();
        }

        return items.stream()
                .map(StackOverflowQuestionItemResponse::getTitle)
                .filter(title -> title != null && !title.isBlank())
                .findFirst();
    }
}
