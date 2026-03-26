package backend.academy.linktracker.scrapper.exception;

import backend.academy.linktracker.scrapper.dto.ApiErrorResponse;
import jakarta.validation.ConstraintViolationException;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class RestExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(RestExceptionHandler.class);

    private static final String DESCRIPTION_BAD_REQUEST = "Некорректные параметры запроса";
    private static final String DESCRIPTION_CONFLICT = "Конфликт состояния";
    private static final String DESCRIPTION_INTERNAL_ERROR = "Внутренняя ошибка сервиса";

    private static final int MAX_STACKTRACE_LINES = 20;

    @ExceptionHandler(ScrapperApiException.class)
    public ResponseEntity<ApiErrorResponse> handleScrapperApiException(ScrapperApiException exception) {
        HttpStatus status = exception.getStatus();

        ApiErrorResponse body = new ApiErrorResponse(
                exception.getDescription(),
                String.valueOf(status.value()),
                exception.getClass().getSimpleName(),
                exception.getMessage(),
                toStacktrace(exception));

        log.info(
                "event=rest_error statusCode={} exception={} message={}",
                status.value(),
                exception.getClass().getSimpleName(),
                exception.getMessage());

        return ResponseEntity.status(status).body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException exception) {
        List<String> details = new ArrayList<>();
        for (ObjectError error : exception.getBindingResult().getAllErrors()) {
            details.add(error.getDefaultMessage());
        }

        String message = details.isEmpty() ? exception.getMessage() : String.join("; ", details);

        ApiErrorResponse body = new ApiErrorResponse(
                DESCRIPTION_BAD_REQUEST,
                String.valueOf(HttpStatus.BAD_REQUEST.value()),
                exception.getClass().getSimpleName(),
                message,
                toStacktrace(exception));

        log.info("event=rest_bad_request_validation message={}", message);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler({
        ConstraintViolationException.class,
        MissingRequestHeaderException.class,
        HttpMessageNotReadableException.class
    })
    public ResponseEntity<ApiErrorResponse> handleBadRequest(Exception exception) {
        ApiErrorResponse body = new ApiErrorResponse(
                DESCRIPTION_BAD_REQUEST,
                String.valueOf(HttpStatus.BAD_REQUEST.value()),
                exception.getClass().getSimpleName(),
                exception.getMessage(),
                toStacktrace(exception));

        log.info(
                "event=rest_bad_request exception={} message={}",
                exception.getClass().getSimpleName(),
                exception.getMessage());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataIntegrityViolation(DataIntegrityViolationException exception) {
        ApiErrorResponse body = new ApiErrorResponse(
                DESCRIPTION_CONFLICT,
                String.valueOf(HttpStatus.CONFLICT.value()),
                exception.getClass().getSimpleName(),
                exception.getMostSpecificCause() == null
                        ? exception.getMessage()
                        : exception.getMostSpecificCause().getMessage(),
                toStacktrace(exception));

        log.info(
                "event=rest_conflict exception={} message={}",
                exception.getClass().getSimpleName(),
                exception.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception exception) {
        ApiErrorResponse body = new ApiErrorResponse(
                DESCRIPTION_INTERNAL_ERROR,
                String.valueOf(HttpStatus.INTERNAL_SERVER_ERROR.value()),
                exception.getClass().getSimpleName(),
                exception.getMessage(),
                toStacktrace(exception));

        log.warn("event=rest_internal_error exception={}", exception.getClass().getSimpleName(), exception);

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }

    private List<String> toStacktrace(Exception exception) {
        StackTraceElement[] elements = exception.getStackTrace();
        List<String> result = new ArrayList<>();
        int limit = Math.min(elements.length, MAX_STACKTRACE_LINES);
        for (int i = 0; i < limit; i++) {
            result.add(elements[i].toString());
        }
        return result;
    }
}
