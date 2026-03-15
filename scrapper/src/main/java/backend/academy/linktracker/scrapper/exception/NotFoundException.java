package backend.academy.linktracker.scrapper.exception;

import org.springframework.http.HttpStatus;

public class NotFoundException extends ScrapperApiException {

    private static final String DEFAULT_DESCRIPTION = "Ресурс не найден";

    public NotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, DEFAULT_DESCRIPTION, message);
    }
}
