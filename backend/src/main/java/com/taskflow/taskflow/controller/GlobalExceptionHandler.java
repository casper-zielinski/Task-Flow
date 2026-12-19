package com.taskflow.taskflow.controller;

import java.util.Arrays;
import java.util.stream.Collectors;

import com.taskflow.taskflow.dto.ErrorResponse;
import com.taskflow.taskflow.exception.InvalidParameterException;
import com.taskflow.taskflow.exception.InvalidTaskException;
import com.taskflow.taskflow.exception.TaskNotFoundException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Turns every error of every endpoint into the {@code Error} schema of openapi.yaml:
 * {@code {"status": ..., "message": ..., "errors": [...]}}.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    static final String INVALID_BODY_MESSAGE = "Request body is missing or is not valid JSON. "
            + "Allowed values: priority NIEDRIG|MITTEL|HOCH, status OFFEN|IN_BEARBEITUNG|ABGESCHLOSSEN, "
            + "dueDate yyyy-MM-dd.";
    static final String UNEXPECTED_ERROR_MESSAGE = "Unexpected error. Please try again later.";

    @ExceptionHandler(InvalidTaskException.class)
    public ResponseEntity<ErrorResponse> handleInvalidTask(InvalidTaskException e) {
        HttpStatus status = HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(new ErrorResponse(status.value(), e.getMessage(), e.getErrors()));
    }

    @ExceptionHandler(InvalidParameterException.class)
    public ResponseEntity<ErrorResponse> handleInvalidParameter(InvalidParameterException e) {
        return error(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(TaskNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleTaskNotFound(TaskNotFoundException e) {
        return error(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception e) {
        logger.error("Unexpected error", e);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, UNEXPECTED_ERROR_MESSAGE);
    }

    /** Malformed JSON, missing body or an unknown enum value. */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return handleExceptionInternal(ex, new ErrorResponse(status.value(), INVALID_BODY_MESSAGE),
                headers, status, request);
    }

    /** A path or query parameter of the wrong type, e.g. {@code /tasks/abc} or {@code ?status=FERTIG}. */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String name = ex.getPropertyName() != null ? ex.getPropertyName() : "parameter";
        String message = "Parameter '" + name + "' " + expectedValue(ex.getRequiredType()) + ".";
        return handleExceptionInternal(ex, new ErrorResponse(status.value(), message), headers, status, request);
    }

    /** All other Spring MVC exceptions: replace the default body with the Error schema. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body,
            HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        if (!(body instanceof ErrorResponse)) {
            String message = body instanceof ProblemDetail problem && problem.getDetail() != null
                    ? problem.getDetail()
                    : "Request could not be processed.";
            body = new ErrorResponse(statusCode.value(), message);
        }
        return super.handleExceptionInternal(ex, body, headers, statusCode, request);
    }

    private static String expectedValue(Class<?> type) {
        if (type != null && type.isEnum()) {
            return "must be one of: " + Arrays.stream(type.getEnumConstants())
                    .map(Object::toString)
                    .collect(Collectors.joining(", "));
        }
        if (type == Integer.class || type == int.class) {
            return "must be an integer";
        }
        return "has an invalid value";
    }

    private ResponseEntity<ErrorResponse> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ErrorResponse(status.value(), message));
    }
}
