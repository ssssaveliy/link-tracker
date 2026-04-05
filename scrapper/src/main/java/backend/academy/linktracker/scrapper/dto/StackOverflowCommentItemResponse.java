package backend.academy.linktracker.scrapper.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class StackOverflowCommentItemResponse {

    @JsonProperty("comment_id")
    private long commentId;

    @JsonProperty("creation_date")
    private long creationDate;

    private String body;

    private StackOverflowOwnerResponse owner;

    public StackOverflowCommentItemResponse() {}
}
