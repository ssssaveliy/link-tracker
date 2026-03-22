package backend.academy.linktracker.scrapper.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import java.util.ArrayList;
import java.util.List;

@Getter
public class ApiErrorResponse {

    @Setter
    private String description;
    @Setter
    private String code;
    @Setter
    private String exceptionName;
    @Setter
    private String exceptionMessage;

    @JsonProperty("stacktrace")
    private List<String> stacktrace;

    public ApiErrorResponse() {
        this.stacktrace = new ArrayList<>();
    }

    public ApiErrorResponse(
        String description,
        String code,
        String exceptionName,
        String exceptionMessage,
        List<String> stacktrace
    ) {
        this.description = description;
        this.code = code;
        this.exceptionName = exceptionName;
        this.exceptionMessage = exceptionMessage;
        this.stacktrace = stacktrace == null ? new ArrayList<>() : new ArrayList<>(stacktrace);
    }

    @JsonProperty("stacktrace")
    public void setStacktrace(List<String> stacktrace) {
        this.stacktrace = stacktrace == null ? new ArrayList<>() : new ArrayList<>(stacktrace);
    }
}
