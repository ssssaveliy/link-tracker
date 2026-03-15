package backend.academy.linktracker.scrapper.exception;

import org.springframework.http.HttpStatus;

public class BadRequestException extends ScrapperApiException {

    private static final String DEFAULT_DESCRIPTION = "Некорректные параметры запроса";

    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, DEFAULT_DESCRIPTION, message);
    }
}
