package com.placementos.common;

public record FieldValidationError(
        String field,
        String message
) {
}
