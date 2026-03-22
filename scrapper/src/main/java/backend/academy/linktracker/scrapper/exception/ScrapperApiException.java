package backend.academy.linktracker.scrapper.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class ScrapperApiException extends RuntimeException {

    private final HttpStatus status;
    private final String description;

    public ScrapperApiException(HttpStatus status, String description, String message) {
        super(message);
        this.status = status;
        this.description = description;
    }

}
