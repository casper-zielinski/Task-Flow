package com.taskflow.taskflow.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Error body as defined by the "Error" schema in openapi.yaml.
 * {@code errors} is only present for validation errors.
 */
public record ErrorResponse(
        int status,
        String message,
        @JsonInclude(JsonInclude.Include.NON_EMPTY) List<FieldErrorResponse> errors) {

    public ErrorResponse(int status, String message) {
        this(status, message, List.of());
    }
}
