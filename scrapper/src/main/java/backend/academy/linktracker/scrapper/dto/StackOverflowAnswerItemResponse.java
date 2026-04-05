package backend.academy.linktracker.scrapper.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class StackOverflowAnswerItemResponse {

    @JsonProperty("answer_id")
    private long answerId;

    @JsonProperty("creation_date")
    private long creationDate;

    private String body;

    private StackOverflowOwnerResponse owner;

    public StackOverflowAnswerItemResponse() {}
}
