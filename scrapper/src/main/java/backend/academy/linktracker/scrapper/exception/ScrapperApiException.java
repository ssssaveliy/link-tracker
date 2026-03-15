package backend.academy.linktracker.scrapper.exception;

import org.springframework.http.HttpStatus;

public class ScrapperApiException extends RuntimeException {

    private final HttpStatus status;
    private final String description;

    public ScrapperApiException(HttpStatus status, String description, String message) {
        super(message);
        this.status = status;
        this.description = description;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getDescription() {
        return description;
    }
}
