package backend.academy.linktracker.bot.client;

import backend.academy.linktracker.bot.dto.ApiErrorResponse;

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

    public int getStatusCode() {
        return statusCode;
    }

    public ApiErrorResponse getApiErrorResponse() {
        return apiErrorResponse;
    }

    public String getResponseBody() {
        return responseBody;
    }
}
