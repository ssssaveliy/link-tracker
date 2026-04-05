package backend.academy.linktracker.scrapper.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
public class StackOverflowCommentResponse {

    @JsonProperty("items")
    private List<StackOverflowCommentItemResponse> items;

    @JsonProperty("has_more")
    @Setter
    private boolean hasMore;

    public StackOverflowCommentResponse() {
        this.items = new ArrayList<>();
    }

    public void setItems(List<StackOverflowCommentItemResponse> items) {
        this.items = items == null ? new ArrayList<>() : new ArrayList<>(items);
    }
}
