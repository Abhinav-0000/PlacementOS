package com.placementos.common;

import java.time.Instant;
import java.util.List;

/**
 * Standard envelope for REST API error responses. Never includes stack traces or secrets.
 */
public record ApiErrorResponse(
        boolean success,
        String errorCode,
        String message,
        List<FieldValidationError> fieldErrors,
        String path,
        String requestId,
        Instant timestamp
) {
    public static ApiErrorResponse of(
            String errorCode,
            String message,
            List<FieldValidationError> fieldErrors,
            String path,
            String requestId
    ) {
        return new ApiErrorResponse(
                false,
                errorCode,
                message,
                fieldErrors == null ? List.of() : fieldErrors,
                path,
                requestId,
                Instant.now()
        );
    }
}
