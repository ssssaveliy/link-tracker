package backend.academy.linktracker.scrapper.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class StackOverflowQuestionItemResponse {

    @JsonProperty("last_activity_date")
    private long lastActivityDate;

    @JsonProperty("title")
    private String title;

    public StackOverflowQuestionItemResponse() {}
}
