package backend.academy.linktracker.bot.client;

import backend.academy.linktracker.bot.dto.ApiErrorResponse;
import lombok.Getter;

@Getter
public class ScrapperClientException extends RuntimeException {

    private final int statusCode;
    private final ApiErrorResponse apiErrorResponse;
    private final String responseBody;

    public ScrapperClientException(
        String message,
        int statusCode,
        ApiErrorResponse apiErrorResponse,
        String responseBody,
        Throwable cause
    ) {
        super(message, cause);
        this.statusCode = statusCode;
        this.apiErrorResponse = apiErrorResponse;
        this.responseBody = responseBody;
    }

}
