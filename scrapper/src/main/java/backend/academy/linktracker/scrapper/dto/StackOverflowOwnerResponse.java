package backend.academy.linktracker.scrapper.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class StackOverflowOwnerResponse {

    @JsonProperty("display_name")
    private String displayName;

    public StackOverflowOwnerResponse() {}
}
