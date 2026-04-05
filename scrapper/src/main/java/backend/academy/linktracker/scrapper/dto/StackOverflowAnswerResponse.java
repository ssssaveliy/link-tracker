package backend.academy.linktracker.scrapper.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
public class StackOverflowAnswerResponse {

    @JsonProperty("items")
    private List<StackOverflowAnswerItemResponse> items;

    @JsonProperty("has_more")
    @Setter
    private boolean hasMore;

    public StackOverflowAnswerResponse() {
        this.items = new ArrayList<>();
    }

    public void setItems(List<StackOverflowAnswerItemResponse> items) {
        this.items = items == null ? new ArrayList<>() : new ArrayList<>(items);
    }
}
