package backend.academy.linktracker.bot.controller;

import backend.academy.linktracker.bot.dto.ApiErrorResponse;
import jakarta.validation.ConstraintViolationException;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class RestExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(RestExceptionHandler.class);

    private static final String ERROR_DESCRIPTION_BAD_REQUEST = "Некорректные параметры запроса";
    private static final String ERROR_CODE_BAD_REQUEST = "BAD_REQUEST";

    private static final int MAX_STACKTRACE_LINES = 20;

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException exception) {
        List<String> details = new ArrayList<>();
        for (ObjectError error : exception.getBindingResult().getAllErrors()) {
            details.add(error.getDefaultMessage());
        }

        ApiErrorResponse body = new ApiErrorResponse(
                ERROR_DESCRIPTION_BAD_REQUEST,
                ERROR_CODE_BAD_REQUEST,
                exception.getClass().getSimpleName(),
                String.join("; ", details),
                toStacktrace(exception));

        log.info("rest_bad_request_validation_error message={}", body.exceptionMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraintViolation(ConstraintViolationException exception) {
        ApiErrorResponse body = new ApiErrorResponse(
                ERROR_DESCRIPTION_BAD_REQUEST,
                ERROR_CODE_BAD_REQUEST,
                exception.getClass().getSimpleName(),
                exception.getMessage(),
                toStacktrace(exception));

        log.info("rest_bad_request_constraint_violation message={}", body.exceptionMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleNotReadable(HttpMessageNotReadableException exception) {
        ApiErrorResponse body = new ApiErrorResponse(
                ERROR_DESCRIPTION_BAD_REQUEST,
                ERROR_CODE_BAD_REQUEST,
                exception.getClass().getSimpleName(),
                exception.getMessage(),
                toStacktrace(exception));

        log.info("rest_bad_request_malformed_json message={}", body.exceptionMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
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
