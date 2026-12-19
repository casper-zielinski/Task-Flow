package com.taskflow.taskflow.exception;

import java.util.List;

import com.taskflow.taskflow.dto.FieldErrorResponse;

public class InvalidTaskException extends RuntimeException {

    public static final String FIELDS_INVALID_MESSAGE =
            "One or more fields are invalid. See 'errors' for what to correct.";

    private final List<FieldErrorResponse> errors;

    public InvalidTaskException(String message) {
        super(message);
        this.errors = List.of();
    }

    public InvalidTaskException(List<FieldErrorResponse> errors) {
        super(FIELDS_INVALID_MESSAGE);
        this.errors = List.copyOf(errors);
    }

    public List<FieldErrorResponse> getErrors() {
        return errors;
    }
}
