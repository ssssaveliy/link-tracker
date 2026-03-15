package backend.academy.linktracker.scrapper.exception;

import org.springframework.http.HttpStatus;

public class ConflictException extends ScrapperApiException {

    private static final String DEFAULT_DESCRIPTION = "Конфликт состояния";

    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, DEFAULT_DESCRIPTION, message);
    }
}
